package com.kyrylo.conversationswidget.m3.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kyrylo.conversationswidget.m3.ConversationsWidgetApp
import com.kyrylo.conversationswidget.m3.data.model.AppLanguage
import com.kyrylo.conversationswidget.m3.data.model.DisplayMode
import com.kyrylo.conversationswidget.m3.data.model.InstalledAppInfo
import com.kyrylo.conversationswidget.m3.data.model.WidgetSettings
import com.kyrylo.conversationswidget.m3.data.model.WidgetSizePreset
import com.kyrylo.conversationswidget.m3.data.repository.WidgetDisplayState
import com.kyrylo.conversationswidget.m3.service.ConversationsNotificationListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val notificationAccessGranted: Boolean = false,
    val listenerConnected: Boolean = false,
    val settings: WidgetSettings = WidgetSettings(),
    val displayState: WidgetDisplayState = WidgetDisplayState(
        conversations = emptyList(),
        displayMode = DisplayMode.UNREAD_ONLY,
        demoMode = false,
        enabledPackagesCount = 0,
    ),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = true,
    val searchQuery: String = "",
    val selectedPreviewSize: WidgetSizePreset = WidgetSizePreset.SIZE_4X3,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ConversationsWidgetApp
    private val container = app.container
    private val repository = container.repository

    private val accessGrantedFlow = MutableStateFlow(
        ConversationsNotificationListener.isNotificationAccessEnabled(application)
    )
    private val installedAppsRawFlow = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val isLoadingAppsFlow = MutableStateFlow(true)
    private val searchQueryFlow = MutableStateFlow("")
    private val previewSizeFlow = MutableStateFlow(WidgetSizePreset.SIZE_4X3)

    private data class EnvSlice(
        val accessGranted: Boolean,
        val listenerConnected: Boolean,
        val searchQuery: String,
        val previewSize: WidgetSizePreset,
        val isLoadingApps: Boolean,
    )

    private val envFlow = combine(
        accessGrantedFlow,
        repository.listenerConnected,
        searchQueryFlow,
        previewSizeFlow,
        isLoadingAppsFlow,
    ) { access, connected, query, size, loading ->
        EnvSlice(access, connected, query, size, loading)
    }

    val uiState: StateFlow<MainUiState> = combine(
        repository.persistedStateFlow,
        installedAppsRawFlow,
        envFlow,
    ) { persisted, rawApps, env ->
        val enabled = persisted.settings.enabledPackages
        val syncedApps = rawApps.map { it.copy(isEnabled = it.packageName in enabled) }
        MainUiState(
            notificationAccessGranted = env.accessGranted,
            listenerConnected = env.listenerConnected,
            settings = persisted.settings,
            displayState = repository.buildDisplayState(persisted),
            installedApps = syncedApps,
            isLoadingApps = env.isLoadingApps,
            searchQuery = env.searchQuery,
            selectedPreviewSize = env.previewSize,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(
            notificationAccessGranted = accessGrantedFlow.value,
        ),
    )

    init {
        refreshEnvironment()
        loadInstalledApps()
    }

    fun refreshEnvironment() {
        val granted = ConversationsNotificationListener.isNotificationAccessEnabled(getApplication())
        accessGrantedFlow.value = granted
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureDefaultAppsInitialized()
            if (granted) {
                ConversationsNotificationListener.requestSyncOrRebind(getApplication())
            }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            isLoadingAppsFlow.value = true
            val apps = withContext(Dispatchers.IO) {
                repository.ensureDefaultAppsInitialized()
                val enabled = repository.preferencesStore.getSnapshot().settings.enabledPackages
                repository.queryInstalledApps(enabled)
            }
            installedAppsRawFlow.value = apps
            isLoadingAppsFlow.value = false
        }
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun selectPreviewSize(preset: WidgetSizePreset) {
        previewSizeFlow.value = preset
    }

    fun setPackageEnabled(packageName: String, enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setPackageEnabled(packageName, enabled)
            if (enabled) {
                ConversationsNotificationListener.requestSyncOrRebind(getApplication())
            }
        }
    }

    fun resetToDefaultPackages() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.resetToDefaultPackages()
            ConversationsNotificationListener.requestSyncOrRebind(getApplication())
        }
    }

    fun setDisplayMode(mode: DisplayMode) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setDisplayMode(mode)
        }
    }

    fun setDemoMode(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setDemoMode(enabled)
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setLanguage(language)
        }
    }

    fun resyncNow() {
        viewModelScope.launch(Dispatchers.IO) {
            ConversationsNotificationListener.requestSyncOrRebind(getApplication())
            repository.refreshAllWidgetsNow()
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearHistory()
        }
    }

    fun hasLivePendingIntent(conversationKey: String): Boolean {
        return container.pendingIntentCache.hasLiveIntent(conversationKey)
    }

    companion object {
        /** Explicit factory prevents AGP 9 / R8 Full Mode reflection crashes on AndroidViewModel. */
        fun factory(application: Application): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
                        return MainViewModel(application) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
        }
    }
}
