package com.kyrylo.conversationswidget.m3.service

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.kyrylo.conversationswidget.m3.ConversationsWidgetApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

class ConversationsNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val repository
        get() = (applicationContext as? ConversationsWidgetApp)?.container?.repository

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstance = WeakReference(this)
        val repo = repository ?: return
        repo.setListenerConnected(true)
        serviceScope.launch {
            val active = runCatching { activeNotifications }.getOrNull()
            repo.syncActiveNotifications(active)
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        repository?.setListenerConnected(false)
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        runCatching {
            requestRebind(ComponentName(this, ConversationsNotificationListener::class.java))
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val repo = repository ?: return
        serviceScope.launch {
            repo.onNotificationPosted(sbn)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val repo = repository ?: return
        serviceScope.launch {
            repo.onNotificationRemoved(sbn)
        }
    }

    override fun onDestroy() {
        repository?.setListenerConnected(false)
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    fun requestResyncNow() {
        val repo = repository ?: return
        serviceScope.launch {
            val active = runCatching { activeNotifications }.getOrNull()
            repo.syncActiveNotifications(active)
        }
    }

    companion object {
        @Volatile
        private var activeInstance: WeakReference<ConversationsNotificationListener>? = null

        fun isNotificationAccessEnabled(context: Context): Boolean {
            val enabledListeners = runCatching {
                Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            }.getOrNull().orEmpty()
            val myComponent = ComponentName(context, ConversationsNotificationListener::class.java)
            return enabledListeners.split(':').any { entry ->
                val parsed = ComponentName.unflattenFromString(entry)
                parsed == myComponent || entry.contains(context.packageName)
            }
        }

        fun requestSyncOrRebind(context: Context) {
            val live = activeInstance?.get()
            if (live != null) {
                live.requestResyncNow()
            } else if (isNotificationAccessEnabled(context)) {
                runCatching {
                    requestRebind(ComponentName(context, ConversationsNotificationListener::class.java))
                }
            }
        }
    }
}
