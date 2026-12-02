package com.note.fehrist

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.note.fehrist.ui.Strings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class WelcomeTest {

    init {
        // Start from a clean install: no saved settings.
        File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "datastore").deleteRecursively()
    }

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun firstLaunchAsksForLanguageAndOpensTheChart() {
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(Strings.Tajik.welcomeTitle)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("language_tj").performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(Strings.Tajik.appTitle)).fetchSemanticsNodes().isNotEmpty() }
    }
}
