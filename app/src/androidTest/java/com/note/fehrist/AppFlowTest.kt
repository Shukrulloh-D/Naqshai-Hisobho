package com.note.fehrist

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.data.SettingsRepository
import com.note.fehrist.data.ThemeMode
import com.note.fehrist.ui.Strings
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.platform.app.InstrumentationRegistry

@RunWith(AndroidJUnit4::class)
class AppFlowTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val ru = Strings.Russian

    @Before
    fun resetSettings() = runBlocking {
        val repo = SettingsRepository(InstrumentationRegistry.getInstrumentation().targetContext)
        repo.completeOnboarding(AppLanguage.RU)
        repo.setThemeMode(ThemeMode.SYSTEM)
    }

    private fun waitForText(text: String) {
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun searchByNumberOpensAccountDetails() {
        waitForText(ru.appTitle)
        compose.onNodeWithTag("search").performTextInput("10101")
        waitForText("Касса – национальная валюта")
        compose.onAllNodesWithText("Касса – национальная валюта").onFirst().performClick()

        waitForText(ru.description)
        compose.onNodeWithText(ru.inOtherLanguages).assertIsDisplayed()
        compose.onNodeWithText("Cash on hand – national currency").assertIsDisplayed()
        compose.onNodeWithContentDescription(ru.back).performClick()
        waitForText(ru.appTitle)
    }

    @Test
    fun quizCanBeAnsweredToTheEnd() {
        waitForText(ru.appTitle)
        compose.onNodeWithTag("open_quiz").performClick()
        waitForText(ru.quizStepWhat)
        compose.onNodeWithTag("quiz_start").performClick()
        waitForText(ru.quizProgress(1, 10))
        compose.onNodeWithTag("quiz_hint").performClick()
        repeat(10) {
            // After the hint some options are gone: pick the first one still shown.
            val n = (1..4).first { compose.onAllNodes(hasTestTag("quiz_option_$it")).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("quiz_option_$n").performClick()
            compose.onNodeWithTag("quiz_next").performClick()
        }
        waitForText(ru.quizReview)
    }

    @Test
    fun budgetChartIsAvailable() {
        waitForText(ru.budgetDomain)
        compose.onNodeWithText(ru.budgetDomain).performClick()
        compose.onNodeWithTag("search").performTextInput("111141")
        waitForText("Чеки в российских рублях")
    }

    @Test
    fun languageCanBeSwitchedInSettings() {
        waitForText(ru.appTitle)
        compose.onNodeWithContentDescription(ru.settings).performClick()
        waitForText(ru.language)
        compose.onNodeWithText(AppLanguage.TJ.nativeName).performClick()
        waitForText(Strings.Tajik.settings)
        compose.onNodeWithContentDescription(Strings.Tajik.back).performClick()
        waitForText(Strings.Tajik.appTitle)
    }

    @Test
    fun favoritesFilterShowsEmptyStateAndToggles() {
        waitForText(ru.appTitle)
        compose.onNodeWithTag("search").performTextInput("10103")
        waitForText("В банкоматах – национальная валюта")
        compose.onAllNodes(hasContentDescription(ru.addToFavorites)).onFirst().performClick()
        compose.onNodeWithText(ru.favorites).performClick()
        waitForText("В банкоматах – национальная валюта")
        compose.onAllNodes(hasContentDescription(ru.removeFromFavorites)).onFirst().performClick()
        waitForText(ru.nothingFound)
    }
}
