package com.note.fehrist.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.note.fehrist.BuildConfig
import com.note.fehrist.data.AccountDomain
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.data.TextSize
import com.note.fehrist.data.ThemeMode
import com.note.fehrist.ui.APP_BRAND
import com.note.fehrist.ui.welcome.AppLogo
import com.note.fehrist.ui.LocalStrings

private const val TELEGRAM_URL = "https://t.me/fehristihisobho"
private const val PRIVACY_POLICY_URL = "https://shukrulloh-d.github.io/fehrist-privacy/"

// Official sources of the data (Google Play: government information must link to its source).
private val SOURCE_URLS = linkedMapOf(
    AccountDomain.CREDIT to "https://nbt.tj/",
    AccountDomain.ISLAMIC to "https://nbt.tj/files/islamik_banking/FEHRAST%20HT_TQI.pdf",
    AccountDomain.BUSINESS to "https://moliya.tj/Documents/Index/366",
    AccountDomain.BUDGET to "https://moliya.tj/Documents/Index/366",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    textSize: TextSize,
    onTextSizeChange: (TextSize) -> Unit,
    onShareApp: () -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.settings) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .wrapContentWidth()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.shareApp, style = MaterialTheme.typography.titleMedium)
                    Text(strings.shareAppHint, style = MaterialTheme.typography.bodyMedium)
                    FilledTonalButton(onClick = onShareApp, modifier = Modifier.fillMaxWidth().testTag("share_app")) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.shareApp)
                    }
                }
            }

            Group(strings.language) {
                AppLanguage.entries.forEach { lang ->
                    Choice(lang.nativeName, selected = lang == language) { onLanguageChange(lang) }
                }
            }

            Group(strings.theme) {
                ThemeMode.entries.forEach { mode ->
                    Choice(strings.themeMode(mode), selected = mode == themeMode) { onThemeModeChange(mode) }
                }
            }

            Group(strings.textSize) {
                TextSize.entries.forEach { size ->
                    Choice(strings.textSizeName(size), selected = size == textSize) { onTextSizeChange(size) }
                }
            }

            Group(strings.about) {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppLogo(size = 48)
                        Spacer(Modifier.width(12.dp))
                        Text(APP_BRAND, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    Text(strings.aboutText, style = MaterialTheme.typography.bodyMedium)
                    Text(strings.legalBasisTitle, style = MaterialTheme.typography.titleSmall)
                    Text(strings.legalBasis, style = MaterialTheme.typography.bodySmall)
                    Text(strings.islamicBasis, style = MaterialTheme.typography.bodySmall)
                    Text(strings.businessBasis, style = MaterialTheme.typography.bodySmall)
                    Text(strings.budgetBasis, style = MaterialTheme.typography.bodySmall)
                    Text(strings.dataSource, style = MaterialTheme.typography.bodySmall)
                    Text(strings.sourcesTitle, style = MaterialTheme.typography.titleSmall)
                    Column {
                        SOURCE_URLS.forEach { (domain, url) ->
                            TextButton(onClick = { uriHandler.openUri(url) }) {
                                Text(strings.sourceName(domain), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Text(
                        strings.disclaimer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(strings.feedbackHint, style = MaterialTheme.typography.bodyMedium)
                    FilledTonalButton(
                        onClick = { uriHandler.openUri(TELEGRAM_URL) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(strings.feedbackButton) }
                    TextButton(
                        onClick = { uriHandler.openUri(PRIVACY_POLICY_URL) },
                        modifier = Modifier.testTag("privacy_policy"),
                    ) { Text(strings.privacyPolicy) }
                    Text(
                        strings.version(BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp),
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Column(Modifier.padding(vertical = 8.dp).selectableGroup()) { content() }
        }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 8.dp))
    }
}
