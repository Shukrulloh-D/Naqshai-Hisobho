package com.note.fehrist.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Immutable, pre-indexed chart of accounts.
 *
 * Hierarchy is derived from the numbers themselves: an account's parent is the closest
 * account whose number, without trailing zeros, is a prefix of this account's number
 * (10101 → 10100 → 10000; 111141 → 111140 → 111100 → 111000 → 110000).
 */
class AccountCatalog(accounts: List<Account>) {

    class Entry(
        val account: Account,
        val parent: Entry?,
        val depth: Int,
        internal val searchIndex: String,
    ) {
        val children = mutableListOf<Entry>()

        /** Top-level section (class) the account belongs to; the account itself for a section. */
        val root: Entry
            get() = generateSequence(this) { it.parent }.last()

        /** Ancestors from the root down to the direct parent. */
        val ancestors: List<Entry>
            get() = generateSequence(parent) { it.parent }.toList().asReversed()
    }

    private val byDomain: Map<AccountDomain, List<Entry>>
    private val byKey: Map<String, Entry>

    init {
        val result = mutableMapOf<AccountDomain, List<Entry>>()
        for ((domain, list) in accounts.groupBy { it.domain }) {
            result[domain] = if (list.any { it.parentNumber != null }) buildExplicit(list) else buildByNumber(list)
        }
        byDomain = result
        byKey = result.values.flatten().associateBy { it.account.key }
    }

    val domains: Set<AccountDomain> get() = byDomain.keys

    /** Hierarchy from the numbers: 10101 → 10100 → 10000. */
    private fun buildByNumber(list: List<Account>): List<Entry> {
        val stack = ArrayList<Entry>()
        return list.sortedBy { it.number }.map { account ->
            val stem = account.number.trimEnd('0')
            while (stack.isNotEmpty()) {
                val top = stack.last()
                val topStem = top.account.number.trimEnd('0')
                if (topStem.length < stem.length && stem.startsWith(topStem)) break
                stack.removeAt(stack.lastIndex)
            }
            val parent = stack.lastOrNull()
            Entry(account, parent, stack.size, buildSearchIndex(account)).also {
                parent?.children?.add(it)
                stack.add(it)
            }
        }
    }

    /** Hierarchy given by the data (Islamic chart); the document order is kept. */
    private fun buildExplicit(list: List<Account>): List<Entry> {
        val byNumber = HashMap<String, Entry>()
        return list.map { account ->
            val parent = account.parentNumber?.let { byNumber[it] }
            val depth = if (parent == null) 0 else parent.depth + 1
            Entry(account, parent, depth, buildSearchIndex(account)).also {
                parent?.children?.add(it)
                byNumber[account.number] = it
            }
        }
    }

    fun entries(domain: AccountDomain): List<Entry> = byDomain[domain].orEmpty()

    fun find(key: String): Entry? = byKey[key]

    /** Top-level sections of a chart (assets, liabilities, ...). */
    fun sections(domain: AccountDomain): List<Entry> = entries(domain).filter { it.parent == null }

    /**
     * Ranked search inside one domain. Number-prefix matches come first, then matches in the
     * account name, then matches in the description. Case, «ё» and Tajik-specific letters are
     * folded, so «хисоб» finds «ҳисоб».
     */
    fun search(domain: AccountDomain, query: String, language: AppLanguage, section: String? = null): List<Entry> {
        val scope = if (section == null) entries(domain) else entries(domain).filter { it.root.account.key == section }
        val q = normalize(query.trim())
        if (q.isEmpty()) return scope
        val digits = q.filter { !it.isWhitespace() }
        val numberQuery = digits.isNotEmpty() && digits.all { it.isDigit() }
        val terms = q.split(' ').filter { it.isNotEmpty() }

        val ranked = ArrayList<Pair<Int, Entry>>()
        for (entry in scope) {
            val rank = when {
                numberQuery && entry.account.number.startsWith(digits) -> 0
                numberQuery && entry.account.number.contains(digits) -> 1
                terms.all { normalize(entry.account.name[language]).contains(it) } -> 2
                terms.all { entry.searchIndex.contains(it) } -> 3
                else -> continue
            }
            ranked += rank to entry
        }
        // sortedBy is stable, so accounts keep their numeric order inside one rank.
        return ranked.sortedBy { it.first }.map { it.second }
    }

    companion object {
        private val FOLD = mapOf(
            'ё' to 'е', 'ҳ' to 'х', 'ҷ' to 'ч', 'қ' to 'к', 'ғ' to 'г', 'ӣ' to 'и', 'ӯ' to 'у',
            '–' to '-', '—' to '-',
        )

        fun normalize(text: String): String {
            val sb = StringBuilder(text.length)
            var lastSpace = false
            for (c in text.lowercase()) {
                val folded = FOLD[c] ?: c
                if (folded.isWhitespace()) {
                    if (!lastSpace) sb.append(' ')
                    lastSpace = true
                } else {
                    sb.append(folded)
                    lastSpace = false
                }
            }
            return sb.toString()
        }

        private fun buildSearchIndex(account: Account): String = normalize(
            listOf(
                account.number,
                account.name.tj, account.name.ru, account.name.en,
                account.description.tj, account.description.ru, account.description.en,
            ).joinToString(" ")
        )

        /** Parses the bundled `accounts.json`. Records with an unknown domain or no number are skipped. */
        fun parse(json: String): List<Account> {
            val array = JSONArray(json)
            return (0 until array.length()).mapNotNull { i ->
                val obj = array.getJSONObject(i)
                val number = obj.optString("number").trim()
                val domain = AccountDomain.fromCode(obj.optString("domain"))
                if (number.isEmpty() || domain == null) return@mapNotNull null
                Account(
                    number = number,
                    domain = domain,
                    name = obj.optJSONObject("name").toLocalized(),
                    description = obj.optJSONObject("desc").toLocalized(),
                    parentNumber = obj.optString("parent").takeIf { it.isNotEmpty() },
                )
            }
        }

        private fun JSONObject?.toLocalized(): Localized {
            if (this == null) return Localized.EMPTY
            return Localized(
                tj = optString("tj").trim(),
                ru = optString("ru").trim(),
                en = optString("en").trim(),
            )
        }
    }
}
