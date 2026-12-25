package com.kyrylo.conversationswidget.m3.data.store

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kyrylo.conversationswidget.m3.data.model.AppLanguage
import com.kyrylo.conversationswidget.m3.data.model.ConversationItem
import com.kyrylo.conversationswidget.m3.data.model.DisplayMode
import com.kyrylo.conversationswidget.m3.data.model.PersistedWidgetState
import com.kyrylo.conversationswidget.m3.data.model.WidgetSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.conversationsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "conversations_widget_prefs"
)

class ConversationsPreferencesStore(
    private val context: Context,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private object Keys {
        val ENABLED_PACKAGES = stringSetPreferencesKey("enabled_packages")
        val DEFAULTS_INITIALIZED = booleanPreferencesKey("defaults_initialized")
        val DISPLAY_MODE = stringPreferencesKey("display_mode")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val LANGUAGE = stringPreferencesKey("app_language")
        val CONVERSATIONS_JSON = stringPreferencesKey("conversations_json")
    }

    val stateFlow: Flow<PersistedWidgetState> = context.conversationsDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs -> mapPreferences(prefs) }

    suspend fun getSnapshot(): PersistedWidgetState = stateFlow.first()

    suspend fun initializeDefaultPackagesIfNeeded(defaultInstalledPackages: Set<String>) {
        context.conversationsDataStore.edit { prefs ->
            if (prefs[Keys.DEFAULTS_INITIALIZED] != true) {
                prefs[Keys.ENABLED_PACKAGES] = defaultInstalledPackages
                prefs[Keys.DEFAULTS_INITIALIZED] = true
            }
        }
    }

    suspend fun setPackageEnabled(packageName: String, enabled: Boolean) {
        context.conversationsDataStore.edit { prefs ->
            val current = prefs[Keys.ENABLED_PACKAGES].orEmpty().toMutableSet()
            if (enabled) current.add(packageName) else current.remove(packageName)
            prefs[Keys.ENABLED_PACKAGES] = current
            prefs[Keys.DEFAULTS_INITIALIZED] = true
        }
    }

    suspend fun setEnabledPackages(packages: Set<String>) {
        context.conversationsDataStore.edit { prefs ->
            prefs[Keys.ENABLED_PACKAGES] = packages
            prefs[Keys.DEFAULTS_INITIALIZED] = true
        }
    }

    suspend fun setDisplayMode(mode: DisplayMode) {
        context.conversationsDataStore.edit { prefs ->
            prefs[Keys.DISPLAY_MODE] = mode.name
        }
    }

    suspend fun setDemoMode(enabled: Boolean) {
        context.conversationsDataStore.edit { prefs ->
            prefs[Keys.DEMO_MODE] = enabled
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.conversationsDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.name
        }
    }

    suspend fun updateConversations(
        transform: (List<ConversationItem>) -> List<ConversationItem>,
    ): List<ConversationItem> {
        var result: List<ConversationItem> = emptyList()
        context.conversationsDataStore.edit { prefs ->
            val current = decodeConversations(prefs[Keys.CONVERSATIONS_JSON])
            val updated = transform(current)
                .sortedByDescending { it.timestampMillis }
                .take(MAX_STORED_CONVERSATIONS)
            result = updated
            prefs[Keys.CONVERSATIONS_JSON] = json.encodeToString(updated)
        }
        return result
    }

    suspend fun clearConversations() {
        context.conversationsDataStore.edit { prefs ->
            prefs[Keys.CONVERSATIONS_JSON] = "[]"
        }
    }

    private fun mapPreferences(prefs: Preferences): PersistedWidgetState {
        val mode = prefs[Keys.DISPLAY_MODE]
            ?.let { raw -> runCatching { DisplayMode.valueOf(raw) }.getOrNull() }
            ?: DisplayMode.UNREAD_ONLY

        val language = prefs[Keys.LANGUAGE]
            ?.let { raw -> runCatching { AppLanguage.valueOf(raw) }.getOrNull() }
            ?: AppLanguage.SYSTEM

        val settings = WidgetSettings(
            enabledPackages = prefs[Keys.ENABLED_PACKAGES].orEmpty(),
            defaultsInitialized = prefs[Keys.DEFAULTS_INITIALIZED] == true,
            displayMode = mode,
            demoMode = prefs[Keys.DEMO_MODE] == true,
            language = language,
        )
        val conversations = decodeConversations(prefs[Keys.CONVERSATIONS_JSON])
        return PersistedWidgetState(
            settings = settings,
            conversations = conversations,
        )
    }

    private fun decodeConversations(raw: String?): List<ConversationItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<ConversationItem>>(raw)
        }.getOrDefault(emptyList())
    }

    companion object {
        const val MAX_STORED_CONVERSATIONS = 30
    }
}
