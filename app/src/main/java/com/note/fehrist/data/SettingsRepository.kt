package com.note.fehrist.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Text size multiplier chosen by the user (on top of the system font scale). */
enum class TextSize(val scale: Float) { NORMAL(1f), LARGE(1.15f), LARGEST(1.3f) }

data class Settings(
    val onboarded: Boolean,
    val language: AppLanguage,
    val themeMode: ThemeMode,
    val textSize: TextSize,
    val domain: AccountDomain,
    val favorites: Set<String>,
    /** Recently opened account keys, most recent first. */
    val recent: List<String>,
)

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {

    private val store = context.applicationContext.settingsStore

    val settings: Flow<Settings> = store.data.map { prefs ->
        Settings(
            onboarded = prefs[ONBOARDED] ?: false,
            // Most users are Tajik, while phones in Tajikistan usually run in Russian or English.
            language = prefs[LANGUAGE]?.let { code -> AppLanguage.entries.firstOrNull { it.name == code } }
                ?: AppLanguage.TJ,
            themeMode = prefs[THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            textSize = prefs[TEXT_SIZE]?.let { runCatching { TextSize.valueOf(it) }.getOrNull() }
                ?: TextSize.NORMAL,
            domain = prefs[DOMAIN]?.let { runCatching { AccountDomain.valueOf(it) }.getOrNull() }
                ?: AccountDomain.CREDIT,
            favorites = prefs[FAVORITES].orEmpty(),
            recent = prefs[RECENT]?.split(',')?.filter { it.isNotBlank() }.orEmpty(),
        )
    }

    suspend fun completeOnboarding(language: AppLanguage) = store.edit {
        it[LANGUAGE] = language.name
        it[ONBOARDED] = true
    }

    suspend fun setLanguage(language: AppLanguage) = store.edit { it[LANGUAGE] = language.name }

    suspend fun setThemeMode(mode: ThemeMode) = store.edit { it[THEME] = mode.name }

    suspend fun setTextSize(size: TextSize) = store.edit { it[TEXT_SIZE] = size.name }

    suspend fun setDomain(domain: AccountDomain) = store.edit { it[DOMAIN] = domain.name }

    suspend fun toggleFavorite(key: String) = store.edit { prefs ->
        val current = prefs[FAVORITES].orEmpty()
        prefs[FAVORITES] = if (key in current) current - key else current + key
    }

    suspend fun addRecent(key: String) = store.edit { prefs ->
        val current = prefs[RECENT]?.split(',')?.filter { it.isNotBlank() }.orEmpty()
        prefs[RECENT] = (listOf(key) + (current - key)).take(MAX_RECENT).joinToString(",")
    }

    suspend fun clearRecent() = store.edit { it.remove(RECENT) }

    private companion object {
        const val MAX_RECENT = 10
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme_mode")
        val TEXT_SIZE = stringPreferencesKey("text_size")
        val DOMAIN = stringPreferencesKey("account_domain")
        val FAVORITES = stringSetPreferencesKey("favorites")
        val RECENT = stringPreferencesKey("recent")
    }
}
