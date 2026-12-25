package com.kyrylo.conversationswidget.m3.data.cache

import android.app.PendingIntent
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory store for live notification contentIntents (PendingIntents cannot be serialized to disk).
 * Also maintains notificationKey -> conversationKey mapping so onNotificationRemoved() can match
 * dismissed/read notifications reliably even when extras are stripped.
 */
class PendingIntentCache {

    private val contentIntents = ConcurrentHashMap<String, PendingIntent>()
    private val notificationKeyToConversationKey = ConcurrentHashMap<String, String>()
    private val lastReadTimestamps = ConcurrentHashMap<String, Long>()

    fun put(conversationKey: String, notificationKey: String, contentIntent: PendingIntent?) {
        if (notificationKey.isNotEmpty()) {
            notificationKeyToConversationKey[notificationKey] = conversationKey
        }
        if (contentIntent != null) {
            contentIntents[conversationKey] = contentIntent
        }
    }

    fun get(conversationKey: String): PendingIntent? = contentIntents[conversationKey]

    fun hasLiveIntent(conversationKey: String): Boolean = contentIntents.containsKey(conversationKey)

    fun resolveConversationKey(notificationKey: String): String? =
        notificationKeyToConversationKey[notificationKey]

    fun markRemoved(notificationKey: String, fallbackConversationKey: String? = null): String? {
        val convKey = notificationKeyToConversationKey.remove(notificationKey) ?: fallbackConversationKey
        if (convKey != null) {
            contentIntents.remove(convKey)
            lastReadTimestamps[convKey] = System.currentTimeMillis()
        }
        return convKey
    }

    fun getLastReadTimestamp(conversationKey: String): Long =
        lastReadTimestamps[conversationKey] ?: 0L

    fun retainOnlyActive(activeConversationKeys: Set<String>) {
        contentIntents.keys.retainAll(activeConversationKeys)
        notificationKeyToConversationKey.entries.removeIf { it.value !in activeConversationKeys }
    }

    fun clear() {
        contentIntents.clear()
        notificationKeyToConversationKey.clear()
    }
}
