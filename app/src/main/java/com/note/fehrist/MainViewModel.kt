package com.note.fehrist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.note.fehrist.data.AccountCatalog
import com.note.fehrist.data.AccountDomain
import com.note.fehrist.data.AppLanguage
import com.note.fehrist.data.Settings
import com.note.fehrist.data.SettingsRepository
import com.note.fehrist.data.TextSize
import com.note.fehrist.data.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ListState(
    val loading: Boolean = true,
    val items: List<AccountCatalog.Entry> = emptyList(),
    val searching: Boolean = false,
    val sections: List<AccountCatalog.Entry> = emptyList(),
    val recent: List<AccountCatalog.Entry> = emptyList(),
)

private data class Filter(val query: String, val onlyFavorites: Boolean, val section: String?)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)

    /** Null until DataStore has been read once, so the UI never flashes default settings. */
    val settings: StateFlow<Settings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _catalog = MutableStateFlow<AccountCatalog?>(null)
    val catalog: StateFlow<AccountCatalog?> = _catalog.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _onlyFavorites = MutableStateFlow(false)
    val onlyFavorites: StateFlow<Boolean> = _onlyFavorites.asStateFlow()

    /** Key of the selected top-level section, or null for the whole chart. */
    private val _section = MutableStateFlow<String?>(null)
    val section: StateFlow<String?> = _section.asStateFlow()

    @OptIn(FlowPreview::class)
    private val filter = combine(
        _query.debounce { if (it.isEmpty()) 0L else 120L },
        _onlyFavorites,
        _section,
    ) { query, onlyFavorites, section -> Filter(query, onlyFavorites, section) }

    val listState: StateFlow<ListState> = combine(_catalog, settings, filter) { catalog, settings, f ->
        if (catalog == null || settings == null) return@combine ListState()
        val section = f.section?.takeIf { key -> catalog.find(key)?.account?.domain == settings.domain }
        var items = catalog.search(settings.domain, f.query, settings.language, section)
        if (f.onlyFavorites) items = items.filter { it.account.key in settings.favorites }
        ListState(
            loading = false,
            items = items,
            searching = f.query.isNotBlank(),
            sections = catalog.sections(settings.domain),
            recent = settings.recent.mapNotNull { catalog.find(it) }.filter { it.account.domain == settings.domain },
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListState())

    init {
        viewModelScope.launch {
            _catalog.value = withContext(Dispatchers.IO) {
                val json = application.assets.open("accounts.json").bufferedReader().use { it.readText() }
                AccountCatalog(AccountCatalog.parse(json))
            }
        }
    }

    fun setQuery(value: String) {
        _query.value = value
    }

    fun setOnlyFavorites(value: Boolean) {
        _onlyFavorites.value = value
    }

    fun setSection(key: String?) {
        _section.value = key
    }

    fun completeOnboarding(language: AppLanguage) = viewModelScope.launch { repository.completeOnboarding(language) }

    fun setLanguage(language: AppLanguage) = viewModelScope.launch { repository.setLanguage(language) }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }

    fun setTextSize(size: TextSize) = viewModelScope.launch { repository.setTextSize(size) }

    fun setDomain(domain: AccountDomain) = viewModelScope.launch {
        _section.value = null
        repository.setDomain(domain)
    }

    fun toggleFavorite(key: String) = viewModelScope.launch { repository.toggleFavorite(key) }

    fun onAccountOpened(key: String) = viewModelScope.launch { repository.addRecent(key) }

    fun clearRecent() = viewModelScope.launch { repository.clearRecent() }
}
