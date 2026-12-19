package com.note.fehrist

import com.note.fehrist.data.AccountCatalog
import com.note.fehrist.data.AccountDomain
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.quiz.Question
import com.note.fehrist.quiz.QuestionKind
import com.note.fehrist.quiz.Quiz
import com.note.fehrist.quiz.QuizConfig
import com.note.fehrist.quiz.QuizLevel
import com.note.fehrist.quiz.QuizMode
import com.note.fehrist.quiz.QuizScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class QuizTest {

    private val catalog = AccountCatalog(AccountCatalog.parse(File("src/main/assets/accounts.json").readText()))

    private fun config(domain: AccountDomain = AccountDomain.CREDIT, level: QuizLevel = QuizLevel.NORMAL, mode: QuizMode = QuizMode.MIXED) =
        QuizConfig(domain, null, mode, level, 20)

    @Test
    fun everyQuestionHasFourDistinctOptionsWithTheAnswer() {
        for (domain in AccountDomain.entries) for (level in QuizLevel.entries) for (language in AppLanguage.entries) {
            val questions = Quiz.generate(catalog, config(domain, level), language, Random(42))
            assertEquals("$domain $level $language", 20, questions.size)
            assertEquals(20, questions.map { it.key }.distinct().size)
            for (q in questions) {
                assertEquals(Quiz.OPTIONS_PER_QUESTION, q.options.size)
                assertTrue(q.key in q.options)
                val labels = q.options.map {
                    val account = catalog.find(it)!!.account
                    if (q.kind == QuestionKind.NAME) AccountCatalog.normalize(account.name[language]) else account.number
                }
                assertEquals("same label twice in $q", 4, labels.distinct().size)
            }
        }
    }

    @Test
    fun rangesAreNeverAsked() {
        val pool = Quiz.pool(catalog, AccountDomain.ISLAMIC, null, AppLanguage.RU)
        assertTrue(pool.size > 100)
        assertFalse(pool.any { '–' in it.account.number })
    }

    @Test
    fun hardLevelTakesWrongAnswersFromTheSameGroupWhenPossible() {
        val questions = Quiz.generate(catalog, config(level = QuizLevel.HARD), AppLanguage.RU, Random(1))
        val sameGroup = questions.sumOf { q ->
            val parent = catalog.find(q.key)!!.parent
            q.options.count { it != q.key && catalog.find(it)!!.parent === parent }
        }
        // Most wrong answers come from the same group (small groups borrow from the section).
        assertTrue(sameGroup > questions.size)
    }

    @Test
    fun retryUsesOnlyTheGivenQuestions() {
        val first = Quiz.generate(catalog, config(), AppLanguage.TJ, Random(7)).take(3)
        val retry = Quiz.generate(catalog, config(), AppLanguage.TJ, Random(8), only = first)
        assertEquals(first.map { it.key to it.kind }, retry.map { it.key to it.kind })
    }

    @Test
    fun hintRemovesTwoWrongOptions() {
        val q = Question(QuestionKind.NAME, "a", listOf("b", "a", "c", "d"))
        repeat(10) {
            val hidden = Quiz.pickHidden(q, Random(it))
            assertEquals(2, hidden.size)
            assertFalse("a" in hidden)
        }
    }

    @Test
    fun recordsAndScoring() {
        assertTrue(Quiz.isBetter(QuizScore(5, 10), null))
        assertTrue(Quiz.isBetter(QuizScore(8, 10), QuizScore(7, 10)))
        assertTrue(Quiz.isBetter(QuizScore(20, 20), QuizScore(10, 10)))
        assertFalse(Quiz.isBetter(QuizScore(7, 10), QuizScore(7, 10)))
        val q = listOf(Question(QuestionKind.NAME, "a", emptyList()), Question(QuestionKind.NAME, "b", emptyList()))
        assertEquals(1, Quiz.countCorrect(q, listOf("a", "x")))
        assertEquals(1, Quiz.countCorrect(q, listOf("a")))
        assertEquals(listOf(10, 20, 25), Quiz.sizesFor(25))
        assertEquals(Quiz.SIZES, Quiz.sizesFor(1000))
        assertEquals("credit|*|mixed|easy|10", QuizConfig(AccountDomain.CREDIT, null, QuizMode.MIXED, QuizLevel.EASY, 10).key)
    }
}
