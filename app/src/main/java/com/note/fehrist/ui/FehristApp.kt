package com.note.fehrist.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel as screenViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.note.fehrist.MainViewModel
import com.note.fehrist.data.Settings
import com.note.fehrist.quiz.QuizScreen
import com.note.fehrist.quiz.QuizViewModel
import com.note.fehrist.ui.detail.AccountDetailScreen
import com.note.fehrist.ui.list.AccountListScreen
import com.note.fehrist.ui.settings.SettingsScreen
import com.note.fehrist.ui.welcome.WelcomeScreen

private object Routes {
    const val LIST = "list"
    const val SETTINGS = "settings"
    const val QUIZ = "quiz"
    const val DETAIL = "account/{key}"
    fun detail(key: String) = "account/$key"
}

/** From this width (tablets, foldables, phones in landscape) the list and the account are shown side by side. */
val TwoPaneMinWidth: Dp = 720.dp
private val ListPaneWidth: Dp = 400.dp

@Composable
fun FehristApp(viewModel: MainViewModel, settings: Settings) {
    val navController = rememberNavController()
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val strings = LocalStrings.current

    // Ignore repeated taps: popping the start destination would leave an empty screen.
    fun back() {
        if (navController.previousBackStackEntry != null) navController.popBackStack()
    }

    if (!settings.onboarded) {
        WelcomeScreen(onLanguageChosen = { viewModel.completeOnboarding(it) })
        return
    }

    Surface(color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val twoPane = maxWidth >= TwoPaneMinWidth
            // Account shown in the right pane on wide screens.
            var selected by rememberSaveable { mutableStateOf<String?>(null) }

            fun openAccount(key: String) {
                viewModel.onAccountOpened(key)
                if (twoPane) selected = key else navController.navigate(Routes.detail(key))
            }

            NavHost(navController, startDestination = Routes.LIST) {
                composable(Routes.LIST) {
                    val list = @Composable {
                        val state by viewModel.listState.collectAsStateWithLifecycle()
                        val query by viewModel.query.collectAsStateWithLifecycle()
                        val onlyFavorites by viewModel.onlyFavorites.collectAsStateWithLifecycle()
                        val section by viewModel.section.collectAsStateWithLifecycle()
                        AccountListScreen(
                            loading = state.loading,
                            items = state.items,
                            searching = state.searching,
                            sections = state.sections,
                            section = section,
                            onSectionChange = viewModel::setSection,
                            recent = state.recent,
                            onClearRecent = { viewModel.clearRecent() },
                            query = query,
                            onQueryChange = viewModel::setQuery,
                            domain = settings.domain,
                            availableDomains = catalog?.domains.orEmpty(),
                            onDomainChange = { viewModel.setDomain(it) },
                            onlyFavorites = onlyFavorites,
                            onOnlyFavoritesChange = viewModel::setOnlyFavorites,
                            favorites = settings.favorites,
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            language = settings.language,
                            selectedKey = if (twoPane) selected else null,
                            onOpenAccount = ::openAccount,
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                            onOpenQuiz = { navController.navigate(Routes.QUIZ) { launchSingleTop = true } },
                        )
                    }
                    if (!twoPane) {
                        list()
                    } else {
                        Row(Modifier.fillMaxSize()) {
                            Box(Modifier.width(ListPaneWidth).fillMaxHeight()) { list() }
                            VerticalDivider()
                            Box(Modifier.weight(1f).fillMaxHeight().testTag("detail_pane")) {
                                val key = selected
                                if (key == null) {
                                    Text(
                                        strings.chooseAccount,
                                        modifier = Modifier.align(Alignment.Center),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    AccountDetailScreen(
                                        loading = catalog == null,
                                        entry = catalog?.find(key),
                                        language = settings.language,
                                        isFavorite = key in settings.favorites,
                                        onToggleFavorite = { viewModel.toggleFavorite(key) },
                                        onOpenAccount = ::openAccount,
                                        onBack = { selected = null },
                                    )
                                }
                            }
                        }
                    }
                }
                composable(Routes.DETAIL) { backStackEntry ->
                    val key = backStackEntry.arguments?.getString("key").orEmpty()
                    AccountDetailScreen(
                        loading = catalog == null,
                        entry = catalog?.find(key),
                        language = settings.language,
                        isFavorite = key in settings.favorites,
                        onToggleFavorite = { viewModel.toggleFavorite(key) },
                        onOpenAccount = ::openAccount,
                        onBack = ::back,
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        language = settings.language,
                        onLanguageChange = { viewModel.setLanguage(it) },
                        themeMode = settings.themeMode,
                        onThemeModeChange = { viewModel.setThemeMode(it) },
                        textSize = settings.textSize,
                        onTextSizeChange = { viewModel.setTextSize(it) },
                        onBack = ::back,
                    )
                }
                composable(Routes.QUIZ) {
                    // Scoped to this screen: opening an account from the quiz and coming back keeps the progress.
                    val quizViewModel: QuizViewModel = screenViewModel()
                    QuizScreen(
                        viewModel = quizViewModel,
                        catalog = catalog,
                        language = settings.language,
                        listDomain = settings.domain,
                        onOpenAccount = { navController.navigate(Routes.detail(it)) },
                        onBack = ::back,
                    )
                }
            }
        }
    }
}
