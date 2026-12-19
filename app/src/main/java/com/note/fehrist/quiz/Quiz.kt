package com.note.fehrist.quiz

import com.note.fehrist.data.AccountCatalog
import com.note.fehrist.data.AccountDomain
import com.note.fehrist.data.AppLanguage
import kotlin.random.Random

/** MIXED — both kinds; NAME — a number is shown, pick the name; NUMBER — a name is shown, pick the number. */
enum class QuizMode { MIXED, NAME, NUMBER }

/**
 * Where wrong answers come from: EASY — other sections (clearly different), NORMAL — the same section,
 * HARD — the same group (almost identical, exam level).
 */
enum class QuizLevel { EASY, NORMAL, HARD }

enum class QuestionKind { NAME, NUMBER }

data class QuizConfig(
    val domain: AccountDomain,
    /** Key of a top-level section, or null for the whole chart. */
    val section: String?,
    val mode: QuizMode,
    val level: QuizLevel,
    val size: Int,
) {
    /** Records are kept per set of settings; the format matches the web version. */
    val key: String
        get() = "${domain.code}|${section ?: "*"}|${mode.name.lowercase()}|${level.name.lowercase()}|$size"
}

data class Question(val kind: QuestionKind, val key: String, val options: List<String>)

data class QuizScore(val correct: Int, val total: Int) {
    val ratio: Double get() = if (total == 0) 0.0 else correct.toDouble() / total
}

/** The same rules as the web version (src/features/quiz/model in naqshai-hisobho-web). */
object Quiz {
    const val OPTIONS_PER_QUESTION = 4
    val SIZES = listOf(10, 20, 30, 50)

    /** About 10 seconds per question. */
    fun minutesFor(size: Int): Int = maxOf(1, Math.round(size / 6f))

    /** Accounts that can be asked about: a real number (not a range) and a name in the current language. */
    fun pool(
        catalog: AccountCatalog,
        domain: AccountDomain,
        section: String?,
        language: AppLanguage,
    ): List<AccountCatalog.Entry> = catalog.entries(domain).filter {
        '–' !in it.account.number && it.account.name[language].isNotBlank() &&
            (section == null || it.root.account.key == section)
    }

    /** Sizes offered for a pool: the standard ones, capped by the number of accounts available. */
    fun sizesFor(poolSize: Int): List<Int> =
        if (poolSize > SIZES.last()) SIZES else SIZES.filter { it < poolSize } + poolSize

    fun generate(
        catalog: AccountCatalog,
        config: QuizConfig,
        language: AppLanguage,
        random: Random = Random.Default,
        only: List<Question>? = null,
    ): List<Question> {
        val pool = pool(catalog, config.domain, config.section, language)
        if (pool.size < OPTIONS_PER_QUESTION) return emptyList()

        val nameOf = { e: AccountCatalog.Entry -> AccountCatalog.normalize(e.account.name[language]) }
        val nameCount = pool.groupingBy(nameOf).eachCount()
        // "Other expenses" appears in many groups: a number can't be guessed from such a name.
        val hasUniqueName = { e: AccountCatalog.Entry -> nameCount[nameOf(e)] == 1 }

        val targets: List<Pair<AccountCatalog.Entry, QuestionKind>> = only?.mapNotNull { q ->
            catalog.find(q.key)?.let { it to q.kind }
        } ?: pool.shuffled(random).take(config.size).map { entry ->
            val kind = when (config.mode) {
                QuizMode.MIXED -> if (random.nextBoolean()) QuestionKind.NAME else QuestionKind.NUMBER
                QuizMode.NAME -> QuestionKind.NAME
                QuizMode.NUMBER -> QuestionKind.NUMBER
            }
            entry to if (kind == QuestionKind.NUMBER && !hasUniqueName(entry)) QuestionKind.NAME else kind
        }

        return targets.map { (entry, kind) ->
            val options = (listOf(entry) + distractors(entry, pool, kind, config.level, nameOf, random)).shuffled(random)
            Question(kind, entry.account.key, options.map { it.account.key })
        }
    }

    private fun distractors(
        entry: AccountCatalog.Entry,
        pool: List<AccountCatalog.Entry>,
        kind: QuestionKind,
        level: QuizLevel,
        nameOf: (AccountCatalog.Entry) -> String,
        random: Random,
    ): List<AccountCatalog.Entry> {
        val root = entry.root
        // Tried in order until three wrong answers are found.
        val tiers = when (level) {
            QuizLevel.EASY -> listOf(pool.filter { it.root !== root }, pool.filter { it.parent !== entry.parent }, pool)
            QuizLevel.NORMAL -> listOf(
                pool.filter { it.root === root && it.parent !== entry.parent },
                pool.filter { it.root === root },
                pool,
            )
            QuizLevel.HARD -> listOf(pool.filter { it.parent === entry.parent }, pool.filter { it.root === root }, pool)
        }
        val label = { e: AccountCatalog.Entry -> if (kind == QuestionKind.NAME) nameOf(e) else e.account.number }
        val used = mutableSetOf(label(entry))
        val result = mutableListOf<AccountCatalog.Entry>()
        for (tier in tiers) {
            for (e in tier.shuffled(random)) {
                if (result.size == OPTIONS_PER_QUESTION - 1) return result
                if (used.add(label(e))) result.add(e)
            }
        }
        return result
    }

    fun countCorrect(questions: List<Question>, answers: List<String>): Int =
        questions.indices.count { it < answers.size && answers[it] == questions[it].key }

    /** The two wrong options removed by the 50/50 hint. */
    fun pickHidden(question: Question, random: Random = Random.Default): List<String> {
        val wrong = question.options.filter { it != question.key }.toMutableList()
        wrong.removeAt(random.nextInt(wrong.size))
        return wrong
    }

    /** A better share of right answers, or the same share on a longer quiz. */
    fun isBetter(result: QuizScore, best: QuizScore?): Boolean =
        best == null || result.ratio > best.ratio || (result.ratio == best.ratio && result.total > best.total)
}
