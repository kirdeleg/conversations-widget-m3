package com.kyrylo.conversationswidget.m3.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.service.notification.StatusBarNotification
import androidx.glance.appwidget.updateAll
import com.kyrylo.conversationswidget.m3.data.LocaleHelper
import com.kyrylo.conversationswidget.m3.data.cache.AvatarCacheManager
import com.kyrylo.conversationswidget.m3.data.cache.PendingIntentCache
import com.kyrylo.conversationswidget.m3.data.model.AppLanguage
import com.kyrylo.conversationswidget.m3.data.model.ConversationItem
import com.kyrylo.conversationswidget.m3.data.model.DisplayMode
import com.kyrylo.conversationswidget.m3.data.model.InstalledAppInfo
import com.kyrylo.conversationswidget.m3.data.model.KnownMessengers
import com.kyrylo.conversationswidget.m3.data.model.PersistedWidgetState
import com.kyrylo.conversationswidget.m3.data.parser.NotificationConversationParser
import com.kyrylo.conversationswidget.m3.widget.ConversationsGlanceWidget
import com.kyrylo.conversationswidget.m3.data.store.ConversationsPreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class WidgetDisplayState(
    val conversations: List<ConversationItem>,
    val displayMode: DisplayMode,
    val demoMode: Boolean,
    val enabledPackagesCount: Int,
    val language: AppLanguage = AppLanguage.SYSTEM,
) {
    val totalUnread: Int
        get() = conversations.sumOf { it.unreadCount }

    val messengerSummary: List<Pair<String, Int>>
        get() {
            val grouped = linkedMapOf<String, Int>()
            for (item in conversations) {
                val weight = if (item.unreadCount > 0) item.unreadCount else 0
                if (weight > 0) {
                    grouped[item.shortAppBadge] = (grouped[item.shortAppBadge] ?: 0) + weight
                }
            }
            if (grouped.isEmpty() && conversations.isNotEmpty()) {
                for (item in conversations) {
                    grouped[item.shortAppBadge] = (grouped[item.shortAppBadge] ?: 0) + 1
                }
            }
            return grouped.entries.map { it.key to it.value }
        }
}

class ConversationsRepository(
    private val context: Context,
    val preferencesStore: ConversationsPreferencesStore,
    val avatarCache: AvatarCacheManager,
    val pendingIntentCache: PendingIntentCache,
) {
    private val parser = NotificationConversationParser(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()

    private val _listenerConnected = MutableStateFlow(false)
    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()

    @Volatile
    private var widgetUpdateJob: Job? = null

    val persistedStateFlow: Flow<PersistedWidgetState> = preferencesStore.stateFlow

    val widgetDisplayFlow: Flow<WidgetDisplayState> = persistedStateFlow.map { state ->
        buildDisplayState(state)
    }

    fun buildDisplayState(state: PersistedWidgetState): WidgetDisplayState {
        val isUk = LocaleHelper.isUkrainian(state.settings.language)
        val visible = if (state.settings.demoMode) {
            DemoConversationsProvider.buildDemoList(state.settings.displayMode, isUkrainian = isUk)
        } else {
            val enabled = state.settings.enabledPackages
            val filteredByApp = state.conversations.filter { it.packageName in enabled }
            when (state.settings.displayMode) {
                DisplayMode.UNREAD_ONLY -> filteredByApp.filter { it.unreadCount > 0 }
                DisplayMode.RECENT_CONVERSATIONS -> filteredByApp
            }.sortedWith(
                compareByDescending<ConversationItem> { it.unreadCount > 0 }
                    .thenByDescending { it.timestampMillis }
            )
        }
        return WidgetDisplayState(
            conversations = visible,
            displayMode = state.settings.displayMode,
            demoMode = state.settings.demoMode,
            enabledPackagesCount = state.settings.enabledPackages.size,
            language = state.settings.language,
        )
    }

    suspend fun ensureDefaultAppsInitialized() {
        val snapshot = preferencesStore.getSnapshot()
        if (!snapshot.settings.defaultsInitialized) {
            val installedDefaults = findInstalledDefaultPackages()
            preferencesStore.initializeDefaultPackagesIfNeeded(installedDefaults)
        }
    }

    fun findInstalledDefaultPackages(): Set<String> {
        val pm = context.packageManager
        return KnownMessengers.DEFAULT_PACKAGES.filterTo(linkedSetOf()) { pkg ->
            runCatching {
                pm.getPackageInfo(pkg, 0)
                true
            }.getOrDefault(false)
        }
    }

    fun queryInstalledApps(enabledPackages: Set<String>): List<InstalledAppInfo> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = runCatching {
            pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0))
        }.getOrDefault(emptyList())

        val myPkg = context.packageName
        val popularRank = KnownMessengers.POPULAR_PACKAGES
            .withIndex()
            .associate { (idx, pkg) -> pkg to idx }

        val byPkg = linkedMapOf<String, InstalledAppInfo>()
        for (resolveInfo in resolved) {
            val pkg = resolveInfo.activityInfo?.packageName ?: continue
            if (pkg == myPkg || pkg in byPkg) continue
            val label = runCatching { resolveInfo.loadLabel(pm)?.toString() }
                .getOrNull()
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?: pkg.substringAfterLast('.')
            byPkg[pkg] = InstalledAppInfo(
                packageName = pkg,
                label = label,
                isPopularMessenger = pkg in popularRank,
                isDefaultMessenger = pkg in KnownMessengers.DEFAULT_PACKAGES,
                isEnabled = pkg in enabledPackages,
            )
        }

        // Also include any default messenger that may exist without standard launcher entry
        for (pkg in KnownMessengers.DEFAULT_PACKAGES) {
            if (pkg in byPkg) continue
            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull() ?: continue
            val label = pm.getApplicationLabel(appInfo).toString()
            byPkg[pkg] = InstalledAppInfo(
                packageName = pkg,
                label = label,
                isPopularMessenger = true,
                isDefaultMessenger = true,
                isEnabled = pkg in enabledPackages,
            )
        }

        return byPkg.values.sortedWith(
            compareByDescending<InstalledAppInfo> { it.isPopularMessenger }
                .thenBy { popularRank[it.packageName] ?: Int.MAX_VALUE }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.label }
        )
    }

    fun setListenerConnected(connected: Boolean) {
        _listenerConnected.value = connected
    }

    suspend fun onNotificationPosted(sbn: StatusBarNotification) {
        writeMutex.withLock {
            ensureDefaultAppsInitialized()
            val snapshot = preferencesStore.getSnapshot()
            if (sbn.packageName !in snapshot.settings.enabledPackages) return

            val existingByNotifKey = pendingIntentCache.resolveConversationKey(sbn.key)
            val existingItem = snapshot.conversations.firstOrNull {
                it.key == existingByNotifKey || it.notificationKey == sbn.key
            }

            val parsed = parser.parse(
                sbn = sbn,
                previousItem = existingItem,
                lastReadTimestamp = existingItem?.let { pendingIntentCache.getLastReadTimestamp(it.key) } ?: 0L,
                isUkrainian = LocaleHelper.isUkrainian(snapshot.settings.language),
            ) ?: return

            val avatarPath = avatarCache.saveAvatar(parsed.item.key, parsed.avatarIcon)
                ?: existingItem?.avatarPath
                ?: snapshot.conversations.firstOrNull { it.key == parsed.item.key }?.avatarPath

            avatarCache.getOrCacheAppIcon(parsed.item.packageName)

            val merged = parsed.item.copy(avatarPath = avatarPath)
            pendingIntentCache.put(
                conversationKey = merged.key,
                notificationKey = sbn.key,
                contentIntent = sbn.notification?.contentIntent,
            )

            val updatedList = preferencesStore.updateConversations { current ->
                val mutable = current.filterNot { it.key == merged.key }.toMutableList()
                mutable.add(0, merged)
                mutable
            }
            avatarCache.pruneUnusedAvatars(updatedList.mapNotNull { it.avatarPath }.toSet())
        }
        scheduleWidgetUpdate()
    }

    suspend fun onNotificationRemoved(sbn: StatusBarNotification) {
        var changed = false
        writeMutex.withLock {
            val snapshot = preferencesStore.getSnapshot()
            val knownKey = pendingIntentCache.resolveConversationKey(sbn.key)
                ?: snapshot.conversations.firstOrNull { it.notificationKey == sbn.key }?.key
                ?: runCatching { parser.parse(sbn)?.item?.key }.getOrNull()

            val convKey = pendingIntentCache.markRemoved(
                notificationKey = sbn.key,
                fallbackConversationKey = knownKey,
            ) ?: return

            val hadItem = snapshot.conversations.any { it.key == convKey && it.unreadCount > 0 }
            if (hadItem) {
                changed = true
                preferencesStore.updateConversations { current ->
                    current.map { item ->
                        if (item.key == convKey) {
                            item.copy(unreadCount = 0, notificationKey = "")
                        } else {
                            item
                        }
                    }
                }
            }
        }
        if (changed) {
            scheduleWidgetUpdate()
        }
    }

    suspend fun syncActiveNotifications(activeSbns: Array<StatusBarNotification>?) {
        writeMutex.withLock {
            ensureDefaultAppsInitialized()
            val snapshot = preferencesStore.getSnapshot()
            val enabled = snapshot.settings.enabledPackages
            val activeMap = linkedMapOf<String, ConversationItem>()

            val sortedSbns = activeSbns.orEmpty().sortedBy { it.postTime }
            for (sbn in sortedSbns) {
                if (sbn.packageName !in enabled) continue
                val existing = snapshot.conversations.firstOrNull { it.notificationKey == sbn.key }
                val parsed = parser.parse(
                    sbn = sbn,
                    previousItem = existing,
                    lastReadTimestamp = existing?.let { pendingIntentCache.getLastReadTimestamp(it.key) } ?: 0L,
                    isUkrainian = LocaleHelper.isUkrainian(snapshot.settings.language),
                ) ?: continue

                val avatarPath = avatarCache.saveAvatar(parsed.item.key, parsed.avatarIcon)
                    ?: existing?.avatarPath
                    ?: snapshot.conversations.firstOrNull { it.key == parsed.item.key }?.avatarPath

                avatarCache.getOrCacheAppIcon(parsed.item.packageName)

                val item = parsed.item.copy(avatarPath = avatarPath)
                activeMap[item.key] = item
                pendingIntentCache.put(
                    conversationKey = item.key,
                    notificationKey = sbn.key,
                    contentIntent = sbn.notification?.contentIntent,
                )
            }

            pendingIntentCache.retainOnlyActive(activeMap.keys)

            val updatedList = preferencesStore.updateConversations { current ->
                val retained = current
                    .filterNot { it.key in activeMap }
                    .map { item ->
                        if (item.unreadCount > 0) item.copy(unreadCount = 0, notificationKey = "") else item
                    }
                activeMap.values.toList() + retained
            }
            avatarCache.pruneUnusedAvatars(updatedList.mapNotNull { it.avatarPath }.toSet())
        }
        scheduleWidgetUpdate(immediate = true)
    }

    suspend fun setPackageEnabled(packageName: String, enabled: Boolean) {
        preferencesStore.setPackageEnabled(packageName, enabled)
        scheduleWidgetUpdate(immediate = true)
    }

    suspend fun resetToDefaultPackages() {
        val installedDefaults = findInstalledDefaultPackages()
        preferencesStore.setEnabledPackages(installedDefaults)
        scheduleWidgetUpdate(immediate = true)
    }

    suspend fun setDisplayMode(mode: DisplayMode) {
        preferencesStore.setDisplayMode(mode)
        scheduleWidgetUpdate(immediate = true)
    }

    suspend fun setDemoMode(enabled: Boolean) {
        preferencesStore.setDemoMode(enabled)
        scheduleWidgetUpdate(immediate = true)
    }

    suspend fun setLanguage(language: AppLanguage) {
        preferencesStore.setLanguage(language)
        LocaleHelper.applySystemAppLocale(context, language)
        scheduleWidgetUpdate(immediate = true)
    }

    suspend fun clearHistory() {
        writeMutex.withLock {
            pendingIntentCache.clear()
            preferencesStore.clearConversations()
            avatarCache.pruneUnusedAvatars(emptySet())
        }
        scheduleWidgetUpdate(immediate = true)
    }

    fun scheduleWidgetUpdate(immediate: Boolean = false) {
        widgetUpdateJob?.cancel()
        widgetUpdateJob = scope.launch {
            if (!immediate) delay(180L)
            refreshAllWidgetsNow()
        }
    }

    suspend fun refreshAllWidgetsNow() {
        runCatching {
            ConversationsGlanceWidget().updateAll(context)
        }
    }
}
