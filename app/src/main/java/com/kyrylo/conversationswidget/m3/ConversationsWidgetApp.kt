package com.kyrylo.conversationswidget.m3

import android.app.Application
import com.kyrylo.conversationswidget.m3.data.cache.AvatarCacheManager
import com.kyrylo.conversationswidget.m3.data.cache.PendingIntentCache
import com.kyrylo.conversationswidget.m3.data.repository.ConversationsRepository
import com.kyrylo.conversationswidget.m3.data.store.ConversationsPreferencesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val preferencesStore = ConversationsPreferencesStore(application)
    val avatarCache = AvatarCacheManager(application)
    val pendingIntentCache = PendingIntentCache()
    val repository = ConversationsRepository(
        context = application,
        preferencesStore = preferencesStore,
        avatarCache = avatarCache,
        pendingIntentCache = pendingIntentCache,
    )
}

class ConversationsWidgetApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.ensureDefaultAppsInitialized()
        }
    }
}
