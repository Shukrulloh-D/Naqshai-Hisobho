package com.note.fehrist

import com.note.fehrist.data.Account
import com.note.fehrist.data.AccountCatalog
import com.note.fehrist.data.AccountDomain
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.data.Localized
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountCatalogTest {

    private fun acc(number: String, ru: String, domain: AccountDomain = AccountDomain.CREDIT, desc: String = "") =
        Account(number, domain, Localized(tj = "$ru tj", ru = ru, en = "$ru en"), Localized(desc, desc, desc))

    private val catalog = AccountCatalog(
        listOf(
            acc("10101", "Касса - национальная валюта", desc = "Наличность в хранилище"),
            acc("10000", "Активы"),
            acc("10100", "Наличность"),
            acc("10105", "Касса - иностранная валюта"),
            acc("10200", "Счета в банках"),
            acc("20000", "Обязательства"),
            acc("110000", "Краткосрочные активы", AccountDomain.BUDGET),
            acc("111000", "Денежные средства", AccountDomain.BUDGET),
            acc("111141", "Чеки в рублях", AccountDomain.BUDGET),
            acc("111140", "Чеки в иностранной валюте", AccountDomain.BUDGET),
        )
    )

    @Test
    fun hierarchyIsDerivedFromNumbers() {
        val cash = catalog.find("credit:10101")!!
        assertEquals("10100", cash.parent?.account?.number)
        assertEquals(listOf("10000", "10100"), cash.ancestors.map { it.account.number })
        assertEquals(2, cash.depth)
        assertEquals(listOf("10101", "10105"), catalog.find("credit:10100")!!.children.map { it.account.number })
        assertNull(catalog.find("credit:20000")!!.parent)
        assertEquals("10000", catalog.find("credit:10200")!!.parent?.account?.number)
    }

    @Test
    fun hierarchyWorksForSixDigitBudgetNumbers() {
        val cheque = catalog.find("budget:111141")!!
        assertEquals(listOf("110000", "111000", "111140"), cheque.ancestors.map { it.account.number })
    }

    @Test
    fun entriesAreSortedAndSeparatedByDomain() {
        assertEquals(
            listOf("10000", "10100", "10101", "10105", "10200", "20000"),
            catalog.entries(AccountDomain.CREDIT).map { it.account.number },
        )
        assertEquals(4, catalog.entries(AccountDomain.BUDGET).size)
        assertNull(catalog.find("credit:111141"))
    }

    @Test
    fun explicitParentsKeepDocumentOrder() {
        fun isl(number: String, ru: String, parent: String?) =
            Account(number, AccountDomain.ISLAMIC, Localized(ru, ru, ru), parentNumber = parent)
        val c = AccountCatalog(
            listOf(
                isl("100000", "Активы", null),
                isl("105000", "Корсчета", "100000"),
                isl("105100", "Размещения", "100000"),
                isl("105101", "Размещения в банках", "105100"),
                isl("109001–109003", "Мурабаха", "100000"),
                isl("109001", "Мурабаха А", "109001–109003"),
            )
        )
        assertEquals("100000", c.find("islamic:105100")!!.parent!!.account.number) // not 105000
        assertEquals(listOf("100000", "105100"), c.find("islamic:105101")!!.ancestors.map { it.account.number })
        assertEquals("109001–109003", c.find("islamic:109001")!!.parent!!.account.number)
        assertEquals(listOf("100000", "105000", "105100", "105101", "109001–109003", "109001"),
            c.entries(AccountDomain.ISLAMIC).map { it.account.number })
    }

    @Test
    fun sectionsAreTopLevelAccounts() {
        assertEquals(listOf("10000", "20000"), catalog.sections(AccountDomain.CREDIT).map { it.account.number })
        assertEquals("10000", catalog.find("credit:10105")!!.root.account.number)
    }

    @Test
    fun searchCanBeLimitedToOneSection() {
        val all = catalog.search(AccountDomain.CREDIT, "", AppLanguage.RU, section = "credit:10000")
        assertEquals(listOf("10000", "10100", "10101", "10105", "10200"), all.map { it.account.number })
        assertTrue(catalog.search(AccountDomain.CREDIT, "Обязательства", AppLanguage.RU, section = "credit:10000").isEmpty())
    }

    @Test
    fun emptyQueryReturnsEverything() {
        assertEquals(6, catalog.search(AccountDomain.CREDIT, "  ", AppLanguage.RU).size)
    }

    @Test
    fun numberPrefixMatchesComeFirst() {
        val result = catalog.search(AccountDomain.CREDIT, "101", AppLanguage.RU).map { it.account.number }
        assertEquals(listOf("10100", "10101", "10105"), result)
    }

    @Test
    fun nameMatchesRankAboveDescriptionMatches() {
        val result = catalog.search(AccountDomain.CREDIT, "наличность", AppLanguage.RU).map { it.account.number }
        assertEquals(listOf("10100", "10101"), result)
    }

    @Test
    fun allTermsMustMatch() {
        val result = catalog.search(AccountDomain.CREDIT, "касса иностранная", AppLanguage.RU).map { it.account.number }
        assertEquals(listOf("10105"), result)
    }

    @Test
    fun searchFoldsCaseYoAndTajikLetters() {
        assertEquals("елка", AccountCatalog.normalize("ЁЛКА"))
        assertEquals("хисоби кутохмуддат", AccountCatalog.normalize("Ҳисоби  кӯтоҳмуддат"))
        assertEquals("чек к г и", AccountCatalog.normalize("Ҷек Қ Ғ Ӣ"))
        assertTrue(catalog.search(AccountDomain.CREDIT, "КАССА", AppLanguage.RU).isNotEmpty())
    }

    @Test
    fun searchIncludesOtherLanguages() {
        val result = catalog.search(AccountDomain.CREDIT, "Активы en", AppLanguage.TJ).map { it.account.number }
        assertEquals(listOf("10000"), result)
    }

    @Test
    fun parseReadsNestedFormatAndSkipsInvalidRecords() {
        val json = """
            [
              {"number": "10000", "domain": "credit", "name": {"tj": "Дороиҳо", "ru": "Активы", "en": "Assets"}},
              {"number": "10101", "domain": "credit", "name": {"tj": "Т", "ru": "Р", "en": "E"},
               "desc": {"tj": " тавсиф ", "ru": "описание", "en": "description"}},
              {"number": "", "domain": "credit", "name": {}},
              {"number": "1", "domain": "unknown", "name": {}}
            ]
        """.trimIndent()
        val accounts = AccountCatalog.parse(json)
        assertEquals(2, accounts.size)
        assertEquals("Assets", accounts[0].name[AppLanguage.EN])
        assertTrue(accounts[0].description.isBlank())
        assertEquals("тавсиф", accounts[1].description[AppLanguage.TJ])
        assertEquals("credit:10101", accounts[1].key)
    }

    @Test
    fun languageFromLocale() {
        assertEquals(AppLanguage.TJ, AppLanguage.fromLocale("tg-TJ"))
        assertEquals(AppLanguage.RU, AppLanguage.fromLocale("ru-RU"))
        assertEquals(AppLanguage.EN, AppLanguage.fromLocale("en-US"))
        assertEquals(AppLanguage.RU, AppLanguage.fromLocale("uz-UZ"))
    }
}
