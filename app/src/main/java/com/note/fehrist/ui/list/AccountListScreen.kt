package com.note.fehrist.ui.list

import androidx.compose.material3.FilledTonalButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.note.fehrist.data.AccountCatalog
import com.note.fehrist.data.AccountDomain
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.ui.AppIcons
import com.note.fehrist.ui.LocalStrings
import com.note.fehrist.ui.welcome.AppLogo
import kotlinx.coroutines.launch

val FavoriteColor = Color(0xFFF5B400)

private const val RECENT_SHOWN = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountListScreen(
    loading: Boolean,
    items: List<AccountCatalog.Entry>,
    searching: Boolean,
    sections: List<AccountCatalog.Entry>,
    section: String?,
    onSectionChange: (String?) -> Unit,
    recent: List<AccountCatalog.Entry>,
    onClearRecent: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    domain: AccountDomain,
    availableDomains: Set<AccountDomain>,
    onDomainChange: (AccountDomain) -> Unit,
    onlyFavorites: Boolean,
    onOnlyFavoritesChange: (Boolean) -> Unit,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit,
    language: AppLanguage,
    onOpenAccount: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenQuiz: () -> Unit,
    selectedKey: String? = null,
) {
    val strings = LocalStrings.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val showScrollUp by remember { derivedStateOf { listState.firstVisibleItemIndex > 8 } }
    val flat = searching || onlyFavorites
    val showRecent = !flat && section == null && recent.isNotEmpty()

    // A new filter produces a new list: start it from the top. The saved key keeps the scroll
    // position when the screen is re-entered (e.g. after returning from account details).
    val filterKey = "${domain.name}|$onlyFavorites|$query|$section"
    var lastFilterKey by rememberSaveable { mutableStateOf(filterKey) }
    LaunchedEffect(filterKey) {
        if (filterKey != lastFilterKey) {
            lastFilterKey = filterKey
            listState.scrollToItem(0)
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppLogo(size = 32)
                        Spacer(Modifier.width(12.dp))
                        Text(strings.appTitle, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    // A tonal pill with an icon, like the quiz button in the web header.
                    FilledTonalButton(
                        onClick = onOpenQuiz,
                        contentPadding = PaddingValues(start = 10.dp, end = 14.dp),
                        modifier = Modifier.height(36.dp).testTag("open_quiz"),
                    ) {
                        Icon(AppIcons.School, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.quiz, style = MaterialTheme.typography.labelLarge)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = strings.settings)
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            AnimatedVisibility(visible = showScrollUp, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
                SmallFloatingActionButton(onClick = { scope.launch { listState.animateScrollToItem(0) } }) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null)
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding()
                .fillMaxSize()
        ) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                SearchField(query, onQueryChange, onSearch = { focusManager.clearFocus() })
                Spacer(Modifier.height(12.dp))
                if (availableDomains.size > 1) {
                    DomainSelector(
                        domains = AccountDomain.entries.filter { it in availableDomains },
                        selected = domain,
                        onSelect = onDomainChange,
                    )
                    Text(
                        strings.domainFull(domain),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp, start = 4.dp),
                    )
                }
            }
            FilterRow(
                sections = sections,
                section = section,
                onSectionChange = onSectionChange,
                onlyFavorites = onlyFavorites,
                onOnlyFavoritesChange = onOnlyFavoritesChange,
                language = language,
            )
            if (!loading && (flat || section != null)) {
                Text(
                    if (flat) strings.foundCount(items.size) else strings.accountsCount(items.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, bottom = 6.dp),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                items.isEmpty() -> EmptyState(if (onlyFavorites && !searching) strings.noFavorites else strings.nothingFound)

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().testTag("account_list"),
                    contentPadding = PaddingValues(bottom = 88.dp),
                ) {
                    if (showRecent) {
                        item(key = "recent-title", contentType = "title") {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    strings.recent,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = onClearRecent) { Text(strings.clear) }
                            }
                        }
                        items(recent.take(RECENT_SHOWN), key = { "recent-" + it.account.key }, contentType = { 2 }) { entry ->
                            AccountRow(
                                entry = entry,
                                language = language,
                                flat = true,
                                isFavorite = entry.account.key in favorites,
                                onToggleFavorite = { onToggleFavorite(entry.account.key) },
                                onClick = { onOpenAccount(entry.account.key) },
                            )
                        }
                        item(key = "recent-divider", contentType = "divider") {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                    items(items, key = { it.account.key }, contentType = { if (it.depth == 0) 0 else 1 }) { entry ->
                        AccountRow(
                            entry = entry,
                            language = language,
                            flat = flat,
                            isFavorite = entry.account.key in favorites,
                            selected = entry.account.key == selectedKey,
                            onToggleFavorite = { onToggleFavorite(entry.account.key) },
                            onClick = { onOpenAccount(entry.account.key) },
                        )
                    }
                }
            }
        }
    }
}

/** Chart switch: chips scroll horizontally, so four charts fit any width and any font size. */
@Composable
private fun DomainSelector(domains: List<AccountDomain>, selected: AccountDomain, onSelect: (AccountDomain) -> Unit) {
    val strings = LocalStrings.current
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("domains")) {
        items(domains, key = { it.code }) { d ->
            FilterChip(
                selected = d == selected,
                onClick = { onSelect(d) },
                label = {
                    Text(
                        strings.domainShort(d),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
    }
}

@Composable
private fun FilterRow(
    sections: List<AccountCatalog.Entry>,
    section: String?,
    onSectionChange: (String?) -> Unit,
    onlyFavorites: Boolean,
    onOnlyFavoritesChange: (Boolean) -> Unit,
    language: AppLanguage,
) {
    val strings = LocalStrings.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "favorites") {
            FilterChip(
                selected = onlyFavorites,
                onClick = { onOnlyFavoritesChange(!onlyFavorites) },
                label = { Text(strings.favorites) },
                leadingIcon = {
                    Icon(
                        if (onlyFavorites) Icons.Filled.Star else AppIcons.StarBorder,
                        contentDescription = null,
                        tint = if (onlyFavorites) FavoriteColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
            )
        }
        item(key = "all") {
            FilterChip(selected = section == null, onClick = { onSectionChange(null) }, label = { Text(strings.allSections) })
        }
        items(sections, key = { it.account.key }) { s ->
            FilterChip(
                selected = section == s.account.key,
                onClick = { onSectionChange(if (section == s.account.key) null else s.account.key) },
                label = { Text(sectionLabel(s.account.name[language]), maxLines = 1) },
            )
        }
    }
}

/** "Часть 2. ОБЯЗАТЕЛЬСТВА" → "Обязательства": chips need short, calm labels. */
fun sectionLabel(name: String): String {
    val text = name.substringAfter(". ", name).trim()
    return if (text.length > 1 && text.uppercase() == text) text.lowercase().replaceFirstChar { it.uppercase() } else text
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit) {
    val strings = LocalStrings.current
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().testTag("search"),
        placeholder = { Text(strings.searchHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = strings.clearSearch)
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
    )
}

@Composable
fun NumberBadge(number: String, strong: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Text(
        number,
        modifier = Modifier
            .widthIn(min = 72.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (strong) colors.primary else colors.primaryContainer)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        color = if (strong) colors.onPrimary else colors.onPrimaryContainer,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun AccountRow(
    entry: AccountCatalog.Entry,
    language: AppLanguage,
    flat: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    val strings = LocalStrings.current
    val account = entry.account
    val isHeader = entry.depth == 0 && !flat
    val indent = if (flat) 0.dp else (12 * (entry.depth - 1).coerceIn(0, 3)).dp
    val colors = MaterialTheme.colorScheme

    Row(
        Modifier
            .fillMaxWidth()
            .then(
                when {
                    selected -> Modifier.background(colors.secondaryContainer)
                    isHeader -> Modifier.background(colors.surfaceContainer)
                    else -> Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(start = 16.dp + indent, end = 4.dp, top = if (isHeader) 12.dp else 10.dp, bottom = if (isHeader) 12.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NumberBadge(account.number, strong = isHeader)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                account.name[language],
                style = if (isHeader) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                fontWeight = if (isHeader || entry.children.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (flat && entry.parent != null) {
                Text(
                    entry.parent.account.name[language],
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                if (isFavorite) Icons.Filled.Star else AppIcons.StarBorder,
                contentDescription = if (isFavorite) strings.removeFromFavorites else strings.addToFavorites,
                tint = if (isFavorite) FavoriteColor else colors.outline,
            )
        }
    }
}

@Composable
private fun EmptyState(text: String) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
