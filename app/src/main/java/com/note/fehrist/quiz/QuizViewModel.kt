package com.note.fehrist.quiz

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.note.fehrist.data.AccountCatalog
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.data.QuizRecords
import com.note.fehrist.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuizProgress(
    val config: QuizConfig,
    val questions: List<Question>,
    /** answers[i] — key of the option chosen for question i. */
    val answers: List<String> = emptyList(),
    /** Options removed by the 50/50 hint, by question index. */
    val hidden: Map<Int, List<String>> = emptyMap(),
    /** Practice of mistakes: does not count for records. */
    val practice: Boolean = false,
    val startedAt: Long,
)

sealed interface QuizState {
    data object Setup : QuizState
    data class Play(val progress: QuizProgress, val index: Int) : QuizState
    data class Result(val progress: QuizProgress, val durationMs: Long, val newBest: Boolean) : QuizState
}

class QuizViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)

    /** Null until DataStore has been read, so the setup screen starts with the last settings. */
    val records: StateFlow<QuizRecords?> = repository.quizRecords
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _state = MutableStateFlow<QuizState>(QuizState.Setup)
    val state: StateFlow<QuizState> = _state.asStateFlow()

    fun start(catalog: AccountCatalog, config: QuizConfig, language: AppLanguage, only: List<Question>? = null) {
        val questions = Quiz.generate(catalog, config, language, only = only)
        if (questions.isEmpty()) return
        if (only == null) viewModelScope.launch { repository.rememberQuizConfig(config) }
        _state.value = QuizState.Play(
            QuizProgress(config, questions, practice = only != null, startedAt = SystemClock.elapsedRealtime()),
            index = 0,
        )
    }

    fun hint() = _state.update { state ->
        if (state !is QuizState.Play) return@update state
        val p = state.progress
        if (p.answers.size > state.index || state.index in p.hidden) return@update state
        state.copy(progress = p.copy(hidden = p.hidden + (state.index to Quiz.pickHidden(p.questions[state.index]))))
    }

    fun answer(key: String) = _state.update { state ->
        if (state !is QuizState.Play || state.progress.answers.size > state.index) return@update state
        state.copy(progress = state.progress.copy(answers = state.progress.answers + key))
    }

    fun next() {
        val state = _state.value as? QuizState.Play ?: return
        if (state.progress.answers.size <= state.index) return
        if (state.index == state.progress.questions.lastIndex) finish() else _state.value = state.copy(index = state.index + 1)
    }

    /** Leaving in the middle shows the result for the questions already answered. */
    fun quit() {
        val state = _state.value as? QuizState.Play ?: return
        if (state.progress.answers.isEmpty()) _state.value = QuizState.Setup else finish()
    }

    fun toSetup() {
        _state.value = QuizState.Setup
    }

    private fun finish() {
        val state = _state.value as? QuizState.Play ?: return
        val p = state.progress
        val durationMs = SystemClock.elapsedRealtime() - p.startedAt
        val complete = p.answers.size == p.questions.size
        _state.value = QuizState.Result(p, durationMs, newBest = false)
        // Only complete quizzes count for records, not practice of mistakes.
        if (complete && !p.practice) {
            viewModelScope.launch {
                val newBest = repository.submitQuizResult(p.config, QuizScore(Quiz.countCorrect(p.questions, p.answers), p.questions.size))
                _state.update { if (it is QuizState.Result && it.progress === p) it.copy(newBest = newBest) else it }
            }
        }
    }
}
