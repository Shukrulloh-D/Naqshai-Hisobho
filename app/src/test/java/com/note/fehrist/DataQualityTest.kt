package com.note.fehrist

import com.note.fehrist.data.AccountCatalog
import com.note.fehrist.data.AccountDomain
import com.note.fehrist.data.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Validates the bundled reference data in `src/main/assets/accounts.json`. */
class DataQualityTest {

    private val accounts = AccountCatalog.parse(File("src/main/assets/accounts.json").readText())
    private val catalog = AccountCatalog(accounts)
    private val cyrillic = Regex("[\\u0400-\\u04FF]")
    // Letters of the Russian alphabet that do not exist in the Tajik alphabet.
    private val russianOnly = Regex("[щыьцЩЫЬЦ]")

    private fun report(problems: List<String>) =
        "${problems.size} problem(s):\n" + problems.take(30).joinToString("\n")

    @Test
    fun bothChartsArePresent() {
        assertTrue(catalog.entries(AccountDomain.CREDIT).size > 800)
        assertTrue(catalog.entries(AccountDomain.BUDGET).size > 1200)
        assertTrue(catalog.entries(AccountDomain.ISLAMIC).size > 2600)
        assertTrue(catalog.entries(AccountDomain.BUSINESS).size > 240)
    }

    @Test
    fun keysAreUnique() {
        val duplicates = accounts.groupBy { it.key }.filterValues { it.size > 1 }.keys
        assertTrue("Duplicate accounts: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun numbersHaveExpectedFormat() {
        val digits = mapOf(
            AccountDomain.CREDIT to 5, AccountDomain.BUDGET to 6, AccountDomain.ISLAMIC to 6, AccountDomain.BUSINESS to 5,
        )
        val problems = accounts.filter {
            val n = digits.getValue(it.domain)
            val plain = it.number.length == n && it.number.all(Char::isDigit)
            // Headings without their own number in the official documents show the range of their accounts.
            val range = Regex("\\d{$n}–\\d{$n}").matches(it.number) &&
                it.domain in setOf(AccountDomain.ISLAMIC, AccountDomain.BUSINESS)
            !plain && !range
        }.map { it.key }
        assertTrue(report(problems), problems.isEmpty())
    }

    @Test
    fun everyNameIsTranslated() {
        val problems = accounts.flatMap { a ->
            AppLanguage.entries.filter { a.name[it].isBlank() }.map { "${a.key} name.${it.code}" }
        }
        assertTrue(report(problems), problems.isEmpty())
    }

    @Test
    fun descriptionsAreCompleteWhenPresent() {
        // The business guidance (Order No. 41) is official in Tajik and Russian only; the app shows Russian in English mode.
        val problems = accounts.filter { !it.description.isBlank() }.flatMap { a ->
            AppLanguage.entries
                .filter { a.description[it].isBlank() }
                .filterNot { it == AppLanguage.EN && a.domain == AccountDomain.BUSINESS }
                .map { "${a.key} desc.${it.code}" }
        }
        assertTrue(report(problems), problems.isEmpty())
    }

    @Test
    fun englishTextHasNoCyrillic() {
        val problems = accounts.filter {
            cyrillic.containsMatchIn(it.name.en) || cyrillic.containsMatchIn(it.description.en)
        }.map { "${it.key}: ${it.name.en}" }
        assertTrue(report(problems), problems.isEmpty())
    }

    @Test
    fun tajikTextHasNoRussianOnlyLetters() {
        val problems = accounts.filter {
            // Official texts sometimes give a Russian term in brackets: «(давальческое сырьё)».
            val text = it.description.tj.replace(Regex("\\([^()]*\\)"), "")
            russianOnly.containsMatchIn(it.name.tj) || russianOnly.containsMatchIn(text)
        }.map { "${it.key}: ${it.name.tj}" }
        assertTrue(report(problems), problems.isEmpty())
    }

    @Test
    fun textIsTidy() {
        val problems = accounts.flatMap { a ->
            AppLanguage.entries.flatMap { lang ->
                listOf("name" to a.name[lang], "desc" to a.description[lang]).mapNotNull { (field, text) ->
                    when {
                        text != text.trim() -> "${a.key} $field.${lang.code}: untrimmed"
                        "  " in text -> "${a.key} $field.${lang.code}: double space"
                        text.contains(" ,") || text.contains(" .") -> "${a.key} $field.${lang.code}: space before punctuation"
                        else -> null
                    }
                }
            }
        }
        assertTrue(report(problems), problems.isEmpty())
    }

    @Test
    fun descriptionsDoNotRepeatTheName() {
        // The business guidance is quoted as published, definitions included («Воситаҳои асосӣ – ин …»).
        val problems = accounts.filter { it.domain != AccountDomain.BUSINESS }.flatMap { a ->
            AppLanguage.entries.mapNotNull { lang ->
                val name = a.name[lang].lowercase()
                val desc = a.description[lang].lowercase()
                val repeated = desc.startsWith(name) && desc.drop(name.length).trimStart().startsWith("–")
                if (desc.isNotEmpty() && name.length > 8 && repeated) "${a.key} desc.${lang.code}" else null
            }
        }
        assertTrue(report(problems), problems.isEmpty())
    }

    @Test
    fun noPlaceholderTranslations() {
        val placeholder = Regex("Same as above|as above, but|Ҳамин мазмун|Аналогично", RegexOption.IGNORE_CASE)
        val problems = accounts.flatMap { a ->
            // A placeholder is a whole short text («Аналогично счету …»), not a word inside a long one.
            AppLanguage.entries.filter { a.description[it].length < 200 && placeholder.containsMatchIn(a.description[it]) }.map { "${a.key} desc.${it.code}" }
        }
        assertTrue(report(problems), problems.isEmpty())
    }

    @Test
    fun descriptionsAreNotShoutedHeadings() {
        val heading = Regex("^[\\p{Lu}\\s()/–—-]{12,}")
        val problems = accounts.flatMap { a ->
            AppLanguage.entries.filter { heading.containsMatchIn(a.description[it]) }.map { "${a.key} desc.${it.code}" }
        }
        assertTrue(report(problems), problems.isEmpty())
    }

    @Test
    fun islamicChartIsSeparateAndComplete() {
        val islamic = catalog.entries(AccountDomain.ISLAMIC)
        // Every explicit parent exists in the same chart; nothing points into the conventional chart.
        val numbers = islamic.map { it.account.number }.toSet()
        val dangling = islamic.mapNotNull { it.account.parentNumber }.filter { it !in numbers }
        assertTrue("Unknown parents: $dangling", dangling.isEmpty())
        assertEquals(listOf("100000", "200000", "300000", "400000", "500000", "900000"), catalog.sections(AccountDomain.ISLAMIC).map { it.account.number })
        assertTrue(catalog.search(AccountDomain.CREDIT, "мурабаха", AppLanguage.RU).isEmpty())
        assertTrue(catalog.search(AccountDomain.ISLAMIC, "мурабаха", AppLanguage.RU).size > 100)
        val explicit = setOf(AccountDomain.ISLAMIC, AccountDomain.BUSINESS)
        assertTrue(accounts.none { it.domain !in explicit && it.parentNumber != null })
    }

    @Test
    fun businessChartFollowsTheMinistryDocument() {
        val sections = catalog.sections(AccountDomain.BUSINESS)
        assertEquals(7, sections.size) // six sections + 70000 «summary of income and expenses»
        assertEquals("Раздел 1. Активы", sections.first().account.name[AppLanguage.RU])
        val cash = catalog.find("business:10110")!!
        assertEquals(listOf("Раздел 1. Активы", "Оборотные активы", "Денежные средства в кассе"),
            cash.ancestors.map { it.account.name[AppLanguage.RU] })
    }

    @Test
    fun businessAccountsHaveTheMinistryGuidance() {
        val described = accounts.filter { it.domain == AccountDomain.BUSINESS && !it.description.isBlank() }
        assertTrue(described.size >= 90)
        val cash = catalog.find("business:10100")!!.account.description
        assertTrue(cash.ru.startsWith("Счета 10100 «Денежные средства в кассе» предназначены"))
        assertTrue(cash.tj.startsWith("Ҳисобҳои 10100 «Воситаҳои пулӣ дар хазина»"))
        // The Russian text keeps the outdated number 77000; it is aligned with the chart.
        assertTrue(described.none { "77000" in it.description.ru })
    }

    @Test
    fun noMixedScriptWords() {
        val mixed = Regex("\\p{IsCyrillic}+[A-Za-z]+\\p{IsCyrillic}*|[A-Za-z]+\\p{IsCyrillic}+")
        val problems = accounts.flatMap { a ->
            listOf(AppLanguage.TJ, AppLanguage.RU).flatMap { lang ->
                listOf(a.name[lang], a.description[lang]).mapNotNull { t -> mixed.find(t)?.let { "${a.key}: ${it.value}" } }
            }
        }
        assertTrue(report(problems), problems.isEmpty())
    }

    @Test
    fun everyNonRootAccountHasAParent() {
        for (domain in AccountDomain.entries) {
            val roots = catalog.entries(domain).filter { it.parent == null }.map { it.account.number }
            // Roots are the top-level classes: 10000, 20000, ... / 100000, 200000, ...
            val problems = roots.filter { it.trimEnd('0').length > 1 && '–' !in it }
            assertEquals("Orphan accounts in $domain: $problems", emptyList<String>(), problems)
        }
    }
}
