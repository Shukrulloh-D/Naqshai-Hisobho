package com.note.fehrist.ui.detail

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.note.fehrist.data.Account
import com.note.fehrist.data.AccountCatalog
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.ui.AppIcons
import com.note.fehrist.ui.LocalStrings
import com.note.fehrist.ui.Strings
import com.note.fehrist.ui.list.FavoriteColor
import com.note.fehrist.ui.list.NumberBadge
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailScreen(
    loading: Boolean,
    entry: AccountCatalog.Entry?,
    language: AppLanguage,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenAccount: (String) -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        entry?.account?.number ?: "",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    if (entry != null) {
                        IconButton(onClick = onToggleFavorite) {
                            Icon(
                                if (isFavorite) Icons.Filled.Star else AppIcons.StarBorder,
                                contentDescription = if (isFavorite) strings.removeFromFavorites else strings.addToFavorites,
                                tint = if (isFavorite) FavoriteColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = {
                            val text = shareText(entry, language, strings)
                            scope.launch {
                                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(entry.account.number, text)))
                                snackbar.showSnackbar(strings.copied)
                            }
                        }) {
                            Icon(AppIcons.ContentCopy, contentDescription = strings.copy)
                        }
                        IconButton(onClick = {
                            val intent = Intent(Intent.ACTION_SEND)
                                .setType("text/plain")
                                .putExtra(Intent.EXTRA_TEXT, shareText(entry, language, strings))
                            context.startActivity(Intent.createChooser(intent, strings.share))
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = strings.share)
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (entry == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                if (loading) CircularProgressIndicator()
                else Text(strings.notFound, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }
        val account = entry.account
        val ownDescription = descriptionOf(account, language)
        // Accounts without their own text show the description of the closest group that has one.
        val describedBy = if (ownDescription.isNotBlank()) null
        else entry.ancestors.lastOrNull { descriptionOf(it.account, language).isNotBlank() }
        val description = ownDescription.ifBlank { describedBy?.let { descriptionOf(it.account, language) }.orEmpty() }
        // The Ministry of Finance publishes some texts only in Tajik and Russian.
        val shownInRussian = language == AppLanguage.EN && description.isNotBlank() &&
            (describedBy?.account ?: account).description.en.isBlank()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .wrapContentWidth()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (entry.ancestors.isNotEmpty()) {
                item(key = "path") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        entry.ancestors.forEach { ancestor ->
                            Text(
                                "${ancestor.account.number} · ${ancestor.account.name[language]}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenAccount(ancestor.account.key) }
                                    .padding(vertical = 4.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            item(key = "header") {
                SelectionContainer {
                    Column {
                        NumberBadge(account.number, strong = true)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            strings.domainFull(account.domain),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(account.name[language], style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }

            item(key = "description") {
                Section(describedBy?.let { strings.groupDescription(it.account.number) } ?: strings.description) {
                    if (shownInRussian) {
                        Text(
                            strings.officialTextInRussian,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    SelectionContainer {
                        Text(
                            description.ifBlank { strings.noDescription },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (description.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            item(key = "translations") {
                Section(strings.inOtherLanguages) {
                    SelectionContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppLanguage.entries.filter { it != language }.forEach { other ->
                                Column {
                                    Text(
                                        other.nativeName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(account.name[other], style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                }
            }

            if (entry.children.isNotEmpty()) {
                item(key = "children-title") {
                    Text(
                        "${strings.subaccounts} · ${entry.children.size}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                item(key = "children") {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                        entry.children.forEachIndexed { index, child ->
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ChildRow(child, language) { onOpenAccount(child.account.key) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun ChildRow(child: AccountCatalog.Entry, language: AppLanguage, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            child.account.number,
            modifier = Modifier.widthIn(min = 64.dp),
            style = MaterialTheme.typography.titleSmall,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            child.account.name[language],
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outline,
        )
    }
}

internal fun shareText(entry: AccountCatalog.Entry, language: AppLanguage, strings: Strings): String {
    val account = entry.account
    return buildString {
        append(strings.account).append(' ').append(account.number).append(" — ").append(account.name[language])
        val description = descriptionOf(account, language)
        if (description.isNotBlank()) append("\n\n").append(description)
    }
}

/** Description in [language]; English falls back to the official Russian text where no English exists. */
internal fun descriptionOf(account: Account, language: AppLanguage): String =
    account.description[language].ifBlank {
        if (language == AppLanguage.EN) account.description[AppLanguage.RU] else ""
    }
