package com.note.fehrist

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.data.SettingsRepository
import com.note.fehrist.ui.FehristApp
import com.note.fehrist.ui.LocalStrings
import com.note.fehrist.ui.Strings
import com.note.fehrist.ui.theme.FehristTheme
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The same app on a small phone with huge fonts, a phone in landscape and a tablet. */
@RunWith(AndroidJUnit4::class)
class ScreenSizesTest {

    @get:Rule
    val compose = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val ru = Strings.Russian

    @Before
    fun setUp() = runBlocking { SettingsRepository(app).completeOnboarding(AppLanguage.RU) }

    private fun launch(override: DeviceConfigurationOverride) {
        val viewModel = MainViewModel(app)
        compose.setContent {
            DeviceConfigurationOverride(override) {
                val settings by viewModel.settings.collectAsState()
                settings?.let {
                    FehristTheme(darkTheme = false) {
                        CompositionLocalProvider(LocalStrings provides Strings.of(it.language)) {
                            FehristApp(viewModel, it)
                        }
                    }
                }
            }
        }
        compose.waitUntil(10_000) { compose.onAllNodes(hasText("Касса – национальная валюта")).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun smallPhoneWithLargestFonts() {
        launch(DeviceConfigurationOverride.ForcedSize(DpSize(320.dp, 568.dp)) then DeviceConfigurationOverride.FontScale(2f))
        compose.onNodeWithTag("search").assertIsDisplayed()
        compose.onNodeWithTag("domains").assertIsDisplayed()
        compose.onAllNodesWithText("Касса – национальная валюта").onFirst().performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(ru.description)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun tabletShowsListAndAccountSideBySide() {
        launch(DeviceConfigurationOverride.ForcedSize(DpSize(1280.dp, 800.dp)))
        compose.onNodeWithText(ru.chooseAccount).assertIsDisplayed()
        compose.onNodeWithTag("search").performTextInput("10101")
        compose.waitUntil(10_000) { compose.onAllNodes(hasText("Касса – национальная валюта")).fetchSemanticsNodes().size == 1 }
        compose.onAllNodesWithText("Касса – национальная валюта").onFirst().performClick()
        // The list stays visible next to the opened account.
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(ru.description)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("search").assertIsDisplayed()
        compose.onNodeWithTag("detail_pane").assertIsDisplayed()
    }

    @Test
    fun phoneInLandscape() {
        launch(DeviceConfigurationOverride.ForcedSize(DpSize(780.dp, 360.dp)))
        compose.onNodeWithTag("search").assertIsDisplayed()
        compose.onNodeWithTag("detail_pane").assertIsDisplayed()
    }
}
