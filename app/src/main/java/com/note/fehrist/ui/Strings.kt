package com.note.fehrist.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.note.fehrist.data.AccountDomain
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.data.TextSize
import com.note.fehrist.data.ThemeMode

/**
 * UI texts. The language is chosen inside the app (independently of the system locale),
 * so texts live here rather than in Android string resources.
 */
data class Strings(
    val appTitle: String,
    val searchHint: String,
    val clearSearch: String,
    val settings: String,
    val back: String,
    val favorites: String,
    val addToFavorites: String,
    val removeFromFavorites: String,
    val noFavorites: String,
    val nothingFound: String,
    val foundCount: (Int) -> String,
    val creditDomain: String,
    val budgetDomain: String,
    val islamicDomain: String,
    val islamicDomainFull: String,
    val islamicBasis: String,
    val businessDomain: String,
    val businessDomainFull: String,
    val businessBasis: String,
    val chart: String,
    val groupDescription: (String) -> String,
    val shareApp: String,
    val chooseAccount: String,
    val officialTextInRussian: String,
    val shareAppHint: String,
    val shareAppError: String,
    val shareAppMessage: String,
    val privacyPolicy: String,
    val creditDomainFull: String,
    val budgetDomainFull: String,
    val account: String,
    val description: String,
    val noDescription: String,
    val subaccounts: String,
    val inOtherLanguages: String,
    val copy: String,
    val copied: String,
    val share: String,
    val notFound: String,
    val language: String,
    val theme: String,
    val themeSystem: String,
    val themeLight: String,
    val themeDark: String,
    val about: String,
    val aboutText: String,
    val legalBasisTitle: String,
    val legalBasis: String,
    val budgetBasis: String,
    val feedbackHint: String,
    val feedbackButton: String,
    val version: (String) -> String,
    val disclaimer: String,
    val welcomeTitle: String,
    val welcomeText: String,
    val chooseLanguage: String,
    val allSections: String,
    val recent: String,
    val clear: String,
    val textSize: String,
    val textSizeName: (TextSize) -> String,
    val dataSource: String,
    val sourcesTitle: String,
    val sourceName: (AccountDomain) -> String,
    val accountsCount: (Int) -> String,
) {
    fun domainShort(domain: AccountDomain) = when (domain) {
        AccountDomain.CREDIT -> creditDomain
        AccountDomain.ISLAMIC -> islamicDomain
        AccountDomain.BUSINESS -> businessDomain
        AccountDomain.BUDGET -> budgetDomain
    }

    fun domainFull(domain: AccountDomain) = when (domain) {
        AccountDomain.CREDIT -> creditDomainFull
        AccountDomain.ISLAMIC -> islamicDomainFull
        AccountDomain.BUSINESS -> businessDomainFull
        AccountDomain.BUDGET -> budgetDomainFull
    }

    fun themeMode(mode: ThemeMode) = when (mode) {
        ThemeMode.SYSTEM -> themeSystem
        ThemeMode.LIGHT -> themeLight
        ThemeMode.DARK -> themeDark
    }

    companion object {
        fun of(language: AppLanguage): Strings = when (language) {
            AppLanguage.TJ -> Tajik
            AppLanguage.RU -> Russian
            AppLanguage.EN -> English
        }

        val Tajik = Strings(
            appTitle = "Нақшаи ҳисобҳо",
            searchHint = "Рақам ё ном, масалан 10101",
            clearSearch = "Тоза кардан",
            settings = "Танзимот",
            back = "Бозгашт",
            favorites = "Интихобшудаҳо",
            addToFavorites = "Ба интихобшудаҳо илова кардан",
            removeFromFavorites = "Аз интихобшудаҳо хориҷ кардан",
            noFavorites = "Ҳоло ҳисоби интихобшуда нест. Барои илова кардан ситораро пахш кунед.",
            nothingFound = "Ҳеҷ чиз ёфт нашуд",
            foundCount = { "Ёфт шуд: $it" },
            creditDomain = "Қарзӣ",
            budgetDomain = "Буҷетӣ",
            islamicDomain = "Исломӣ",
            businessDomain = "Корхонаҳо",
            businessDomainFull = "Нақшаи ҳисобҳои субъектҳои хоҷагидорӣ (корхонаҳо)",
            businessBasis = "Корхонаҳо: Нақшаи ҳисобҳои баҳисобгирии муҳосибии фаъолияти молиявӣ-хоҷагии субъектҳои хоҷагидорӣ, фармоиши Вазорати молияи Ҷумҳурии Тоҷикистон аз 27.05.2011, №41 (moliya.tj).",
            chart = "Нақшаи ҳисобҳо",
            groupDescription = { "Тавсифи гурӯҳи $it" },
            shareApp = "Барномаро ба дӯст фиристед",
            chooseAccount = "Ҳисобро аз рӯйхат интихоб кунед",
            officialTextInRussian = "Матни расмӣ ба забони русӣ",
            shareAppHint = "Ба дӯстатон истиноди барномаро дар Google Play фиристед – вай онро аз он ҷо насб мекунад.",
            shareAppError = "Фиристодан нашуд",
            shareAppMessage = "Naqshai Hisobho – нақшаи ҳисобҳои муҳосибии Ҷумҳурии Тоҷикистон, бе интернет:",
            privacyPolicy = "Сиёсати махфият",
            islamicDomainFull = "Нақшаи ҳисобҳои ташкилотҳои қарзии исломӣ",
            islamicBasis = "Ташкилотҳои қарзии исломӣ: Феҳрасти ҳисобҳои тавозунӣ барои ташкилотҳои қарзии исломӣ, ки бо қарори Раёсати Бонки миллии Тоҷикистон аз 12.04.2018, №45 тасдиқ ва дар Вазорати адлия 18.05.2018 таҳти №930 ба қайд гирифта шудааст (танҳо номҳо).",
            creditDomainFull = "Нақшаи ҳисобҳои ташкилотҳои қарзӣ",
            budgetDomainFull = "Нақшаи ҳисобҳои муассисаҳои буҷетӣ",
            account = "Ҳисоб",
            description = "Тавсиф",
            noDescription = "Барои ин ҳисоб тавсиф пешбинӣ нашудааст.",
            subaccounts = "Ҳисобҳои дохилӣ",
            inOtherLanguages = "Дар забонҳои дигар",
            copy = "Нусха бардоштан",
            copied = "Нусха бардошта шуд",
            share = "Фиристодан",
            notFound = "Ҳисоб ёфт нашуд",
            language = "Забон",
            theme = "Мавзӯъ",
            themeSystem = "Мувофиқи система",
            themeLight = "Равшан",
            themeDark = "Торик",
            about = "Дар бораи барнома",
            aboutText = "Маълумотномаи офлайнии нақшаҳои ҳисобҳои муҳосибии Ҷумҳурии Тоҷикистон бо се забон: тоҷикӣ, русӣ ва англисӣ.",
            legalBasisTitle = "Асоси меъёрӣ",
            legalBasis = "Ташкилотҳои қарзӣ: Қоидаҳои баҳисобгирии муҳосибӣ дар ташкилотҳои қарзии Ҷумҳурии Тоҷикистон, ки бо қарори Раёсати Бонки миллии Тоҷикистон аз 30.06.2010, №181 тасдиқ шуда, дар Вазорати адлияи Ҷумҳурии Тоҷикистон 01.09.2010 таҳти №587 ба қайд гирифта шудаанд. Бо тағйиру иловаҳо: №53 аз 31.03.2011 (№587а аз 31.05.2011), №36 аз 10.02.2012 (№587б аз 14.02.2012), №149 аз 08.11.2017 (№587в аз 11.12.2017).",
            budgetBasis = "Муассисаҳои буҷетӣ: Нақшаи ягонаи ҳисобҳои баҳисобгирии муҳосибӣ дар ташкилоту муассисаҳои буҷетӣ ва хазинадорӣ, фармоиши Вазири молия аз 26.01.2015, №173 (moliya.tj; танҳо номҳо).",
            feedbackHint = "Агар хато ёбед ё пешниҳод дошта бошед, ба мо нависед.",
            feedbackButton = "Навиштан дар Telegram",
            version = { "Версия $it" },
            disclaimer = "Барнома расмӣ нест ва Бонки миллии Тоҷикистон, Вазорати молия ё дигар мақоми давлатиро намояндагӣ намекунад. Барнома хусусияти маълумотӣ дорад. Барои истифодаи расмӣ ба матни амалкунандаи санадҳои меъёрӣ (истинодҳои боло) муроҷиат намоед.",
            sourcesTitle = "Санадҳои расмӣ (манбаъ)",
            sourceName = { d -> when (d) {
                AccountDomain.CREDIT -> "Бонки миллии Тоҷикистон: санадҳои меъёрӣ (ташкилотҳои қарзӣ)"
                AccountDomain.ISLAMIC -> "Бонки миллии Тоҷикистон: қарори №45 аз 12.04.2018 (PDF)"
                AccountDomain.BUSINESS -> "Вазорати молия: фармоиши №41 аз 27.05.2011"
                AccountDomain.BUDGET -> "Вазорати молия: фармоиши №173 аз 26.01.2015"
            } },
            welcomeTitle = "Хуш омадед!",
            welcomeText = "Нақшаи ҳисобҳои муҳосибии Ҷумҳурии Тоҷикистон – дар телефони шумо, бе интернет.",
            chooseLanguage = "Забонро интихоб кунед",
            allSections = "Ҳама",
            recent = "Охирин дидашуда",
            clear = "Тоза кардан",
            textSize = "Андозаи ҳарф",
            textSizeName = { when (it) { TextSize.NORMAL -> "Муқаррарӣ"; TextSize.LARGE -> "Калон"; TextSize.LARGEST -> "Хеле калон" } },
            dataSource = "Манбаъ: санадҳои расмии Бонки миллии Тоҷикистон (nbt.tj) ва Вазорати молияи Ҷумҳурии Тоҷикистон (moliya.tj).",
            accountsCount = { "$it ҳисоб" },
        )

        val Russian = Strings(
            appTitle = "План счетов",
            searchHint = "Номер или название, напр. 10101",
            clearSearch = "Очистить",
            settings = "Настройки",
            back = "Назад",
            favorites = "Избранное",
            addToFavorites = "Добавить в избранное",
            removeFromFavorites = "Удалить из избранного",
            noFavorites = "В избранном пока ничего нет. Нажмите на звёздочку, чтобы добавить счёт.",
            nothingFound = "Ничего не найдено",
            foundCount = { "Найдено: $it" },
            creditDomain = "Кредитные",
            budgetDomain = "Бюджетные",
            islamicDomain = "Исламские",
            businessDomain = "Предприятия",
            businessDomainFull = "План счетов хозяйствующих субъектов (предприятий)",
            businessBasis = "Предприятия: План счетов бухгалтерского учета финансово-хозяйственной деятельности хозяйствующих субъектов, распоряжение Министерства финансов Республики Таджикистан от 27.05.2011 №41 (moliya.tj).",
            chart = "План счетов",
            groupDescription = { "Описание группы $it" },
            shareApp = "Поделиться приложением",
            chooseAccount = "Выберите счет в списке",
            officialTextInRussian = "Официальный текст на русском языке",
            shareAppHint = "Отправьте другу ссылку на приложение в Google Play – он установит его оттуда.",
            shareAppError = "Не удалось отправить",
            shareAppMessage = "Naqshai Hisobho – планы бухгалтерских счетов Республики Таджикистан, без интернета:",
            privacyPolicy = "Политика конфиденциальности",
            islamicDomainFull = "План счетов исламских кредитных организаций",
            islamicBasis = "Исламские кредитные организации: Реестр балансовых счетов для исламских кредитных организаций, утвержденный постановлением Правления Национального банка Таджикистана от 12.04.2018 №45 и зарегистрированный в Министерстве юстиции 18.05.2018 за №930 (только названия).",
            creditDomainFull = "План счетов кредитных организаций",
            budgetDomainFull = "План счетов бюджетных учреждений",
            account = "Счёт",
            description = "Описание",
            noDescription = "Для этого счёта описание не предусмотрено.",
            subaccounts = "Вложенные счета",
            inOtherLanguages = "На других языках",
            copy = "Копировать",
            copied = "Скопировано",
            share = "Поделиться",
            notFound = "Счёт не найден",
            language = "Язык",
            theme = "Тема",
            themeSystem = "Как в системе",
            themeLight = "Светлая",
            themeDark = "Тёмная",
            about = "О приложении",
            aboutText = "Офлайн-справочник планов бухгалтерских счетов Республики Таджикистан на трёх языках: таджикском, русском и английском.",
            legalBasisTitle = "Нормативная основа",
            legalBasis = "Кредитные организации: Правила ведения бухгалтерского учёта в кредитных организациях Республики Таджикистан, утверждённые постановлением Правления Национального банка Таджикистана от 30.06.2010 №181 и зарегистрированные в Министерстве юстиции Республики Таджикистан 01.09.2010 за №587. С изменениями и дополнениями: №53 от 31.03.2011 (№587а от 31.05.2011), №36 от 10.02.2012 (№587б от 14.02.2012), №149 от 08.11.2017 (№587в от 11.12.2017).",
            budgetBasis = "Бюджетные учреждения: Единый план счетов бухгалтерского учета в бюджетных организациях и казначействе, приказ Министра финансов от 26.01.2015 №173 (moliya.tj; только названия, официальный текст — на таджикском).",
            feedbackHint = "Нашли неточность или есть предложение? Напишите нам.",
            feedbackButton = "Написать в Telegram",
            version = { "Версия $it" },
            disclaimer = "Приложение не является официальным и не представляет Национальный банк Таджикистана, Министерство финансов или иной государственный орган. Приложение носит справочный характер. Для официального использования сверяйтесь с действующей редакцией нормативных актов (ссылки выше).",
            sourcesTitle = "Официальные документы (источники)",
            sourceName = { d -> when (d) {
                AccountDomain.CREDIT -> "Национальный банк Таджикистана: нормативные акты (кредитные организации)"
                AccountDomain.ISLAMIC -> "Национальный банк Таджикистана: постановление №45 от 12.04.2018 (PDF)"
                AccountDomain.BUSINESS -> "Министерство финансов: распоряжение №41 от 27.05.2011"
                AccountDomain.BUDGET -> "Министерство финансов: приказ №173 от 26.01.2015"
            } },
            welcomeTitle = "Добро пожаловать!",
            welcomeText = "План бухгалтерских счетов Республики Таджикистан – в вашем телефоне, без интернета.",
            chooseLanguage = "Выберите язык",
            allSections = "Все",
            recent = "Недавно просмотренные",
            clear = "Очистить",
            textSize = "Размер шрифта",
            textSizeName = { when (it) { TextSize.NORMAL -> "Обычный"; TextSize.LARGE -> "Крупный"; TextSize.LARGEST -> "Очень крупный" } },
            dataSource = "Источник: официальные документы Национального банка Таджикистана (nbt.tj) и Министерства финансов Республики Таджикистан (moliya.tj).",
            accountsCount = { "Счетов: $it" },
        )

        val English = Strings(
            appTitle = "Chart of Accounts",
            searchHint = "Number or name, e.g. 10101",
            clearSearch = "Clear",
            settings = "Settings",
            back = "Back",
            favorites = "Favorites",
            addToFavorites = "Add to favorites",
            removeFromFavorites = "Remove from favorites",
            noFavorites = "No favorites yet. Tap the star to add an account.",
            nothingFound = "Nothing found",
            foundCount = { "Found: $it" },
            creditDomain = "Banks",
            budgetDomain = "Budget",
            islamicDomain = "Islamic",
            businessDomain = "Business",
            businessDomainFull = "Chart of accounts for business entities",
            businessBasis = "Business entities: Chart of accounts for financial and economic activities of business entities, Order No. 41 of the Ministry of Finance of the Republic of Tajikistan of 27 May 2011 (moliya.tj). English names are translations.",
            chart = "Chart of accounts",
            groupDescription = { "Description of group $it" },
            shareApp = "Share the app",
            chooseAccount = "Choose an account from the list",
            officialTextInRussian = "No official English text – the official Russian text is shown.",
            shareAppHint = "Send your friend a link to the app on Google Play to install it from there.",
            shareAppError = "Could not share the app",
            shareAppMessage = "Naqshai Hisobho – the charts of accounts of the Republic of Tajikistan, offline:",
            privacyPolicy = "Privacy policy",
            islamicDomainFull = "Chart of accounts for Islamic credit institutions",
            islamicBasis = "Islamic credit institutions: Register of balance sheet accounts for Islamic credit institutions, approved by Resolution No. 45 of the Board of the National Bank of Tajikistan of 12 April 2018 and registered with the Ministry of Justice on 18 May 2018 under No. 930 (names only).",
            creditDomainFull = "Chart of accounts for credit institutions",
            budgetDomainFull = "Chart of accounts for budget institutions",
            account = "Account",
            description = "Description",
            noDescription = "No description is provided for this account.",
            subaccounts = "Sub-accounts",
            inOtherLanguages = "In other languages",
            copy = "Copy",
            copied = "Copied",
            share = "Share",
            notFound = "Account not found",
            language = "Language",
            theme = "Theme",
            themeSystem = "System default",
            themeLight = "Light",
            themeDark = "Dark",
            about = "About",
            aboutText = "An offline reference of the accounting charts of accounts of the Republic of Tajikistan in three languages: Tajik, Russian and English.",
            legalBasisTitle = "Legal basis",
            legalBasis = "Credit institutions: Accounting Rules for Credit Institutions of the Republic of Tajikistan, approved by Resolution No. 181 of the Board of the National Bank of Tajikistan of 30 June 2010 and registered with the Ministry of Justice of the Republic of Tajikistan on 1 September 2010 under No. 587. As amended: No. 53 of 31 March 2011 (No. 587a of 31 May 2011), No. 36 of 10 February 2012 (No. 587b of 14 February 2012), No. 149 of 8 November 2017 (No. 587v of 11 December 2017).",
            budgetBasis = "Budget institutions: Unified chart of accounts for budget organizations and the Treasury, Order No. 173 of the Minister of Finance of 26 January 2015 (moliya.tj; names only, the official text is in Tajik).",
            feedbackHint = "Found a mistake or have a suggestion? Let us know.",
            feedbackButton = "Message us on Telegram",
            version = { "Version $it" },
            disclaimer = "This is not an official app and it does not represent the National Bank of Tajikistan, the Ministry of Finance or any other government entity. It is for reference only. For official use, consult the current version of the regulations (links above).",
            sourcesTitle = "Official documents (sources)",
            sourceName = { d -> when (d) {
                AccountDomain.CREDIT -> "National Bank of Tajikistan: regulations (credit institutions)"
                AccountDomain.ISLAMIC -> "National Bank of Tajikistan: Resolution No. 45 of 12.04.2018 (PDF)"
                AccountDomain.BUSINESS -> "Ministry of Finance: Order No. 41 of 27.05.2011"
                AccountDomain.BUDGET -> "Ministry of Finance: Order No. 173 of 26.01.2015"
            } },
            welcomeTitle = "Welcome!",
            welcomeText = "The accounting charts of accounts of the Republic of Tajikistan – on your phone, offline.",
            chooseLanguage = "Choose your language",
            allSections = "All",
            recent = "Recently viewed",
            clear = "Clear",
            textSize = "Text size",
            textSizeName = { when (it) { TextSize.NORMAL -> "Normal"; TextSize.LARGE -> "Large"; TextSize.LARGEST -> "Extra large" } },
            dataSource = "Source: official documents of the National Bank of Tajikistan (nbt.tj) and the Ministry of Finance of the Republic of Tajikistan (moliya.tj). English texts are translations.",
            accountsCount = { "$it accounts" },
        )
    }
}

/** Product name: Tajik for "chart of accounts", in Latin letters, the same in every language. */
const val APP_BRAND = "Naqshai Hisobho"

val LocalStrings = staticCompositionLocalOf { Strings.Tajik }
