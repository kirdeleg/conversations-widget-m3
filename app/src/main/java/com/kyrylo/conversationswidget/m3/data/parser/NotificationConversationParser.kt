package com.kyrylo.conversationswidget.m3.data.parser

import android.app.Notification
import android.content.Context
import android.graphics.drawable.Icon
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.kyrylo.conversationswidget.m3.data.model.ConversationItem

data class ParsedConversation(
    val item: ConversationItem,
    val avatarIcon: Icon?,
)

/**
 * Parses Android notifications into unified ConversationItem entries:
 * 1) Primary path: NotificationCompat.MessagingStyle (Telegram, Google Messages, Slack, WhatsApp, Signal, etc.)
 * 2) Reliable fallback: EXTRA_TITLE / EXTRA_TEXT_LINES / EXTRA_BIG_TEXT / EXTRA_TEXT (Viber & others)
 */
class NotificationConversationParser(
    private val context: Context,
) {
    private val packageManager = context.packageManager

    fun parse(
        sbn: StatusBarNotification,
        previousItem: ConversationItem? = null,
        lastReadTimestamp: Long = 0L,
        isUkrainian: Boolean = true,
    ): ParsedConversation? {
        val notification = sbn.notification ?: return null
        val extras = notification.extras ?: return null

        val flags = notification.flags
        val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
        val isOngoing = (flags and Notification.FLAG_ONGOING_EVENT) != 0
        val isForegroundService = (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
        val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val progressIndeterminate = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val hasProgress = progressMax > 0 || progressIndeterminate

        val appLabel = resolveAppLabel(sbn.packageName)

        // 1. Primary MessagingStyle parser
        val messagingStyle = runCatching {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        }.getOrNull()

        if (messagingStyle != null && messagingStyle.messages.isNotEmpty()) {
            val messages = messagingStyle.messages
            val lastMessage = messages.last()
            val rawText = lastMessage.text?.toString()?.trim().orEmpty()
            val previewText = rawText.ifEmpty {
                NotificationFilterRules.mediaPlaceholderForMime(lastMessage.dataMimeType, isUkrainian)
            }

            val senderName = lastMessage.person?.name?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            val conversationTitle = messagingStyle.conversationTitle?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            val isGroup = messagingStyle.isGroupConversation ||
                (conversationTitle != null && senderName != null && !conversationTitle.equals(senderName, ignoreCase = true))

            val title = conversationTitle
                ?: senderName
                ?: extractFallbackTitle(extras)
                ?: appLabel

            if (NotificationFilterRules.shouldIgnoreNotification(
                    isGroupSummary = isGroupSummary,
                    isOngoing = isOngoing,
                    isForegroundService = isForegroundService,
                    category = notification.category,
                    hasProgress = hasProgress,
                    title = title,
                    text = previewText,
                )
            ) {
                return null
            }

            val key = NotificationFilterRules.buildConversationKey(
                packageName = sbn.packageName,
                shortcutId = notification.shortcutId,
                tag = sbn.tag,
                title = title,
            )

            val freshMessagesCount = if (lastReadTimestamp > 0L) {
                messages.count { it.timestamp > lastReadTimestamp }.coerceAtLeast(1)
            } else {
                messages.size.coerceAtLeast(1)
            }
            val notifNumber = notification.number
            val unreadCount = when {
                notifNumber in 1..999 && notifNumber > freshMessagesCount -> notifNumber
                else -> freshMessagesCount
            }.coerceIn(1, 99)

            val timestamp = lastMessage.timestamp.takeIf { it > 0L }
                ?: sbn.postTime.takeIf { it > 0L }
                ?: System.currentTimeMillis()

            val personIcon = if (!isGroup) {
                lastMessage.person?.icon?.toIcon(context)
            } else {
                null
            }
            val avatarIcon = personIcon ?: notification.getLargeIcon() ?: lastMessage.person?.icon?.toIcon(context)

            return ParsedConversation(
                item = ConversationItem(
                    key = key,
                    notificationKey = sbn.key,
                    packageName = sbn.packageName,
                    appLabel = appLabel,
                    title = title,
                    senderName = if (isGroup) senderName else null,
                    previewText = previewText,
                    timestampMillis = timestamp,
                    unreadCount = unreadCount,
                    isGroup = isGroup,
                    avatarPath = previousItem?.avatarPath,
                    isDemo = false,
                ),
                avatarIcon = avatarIcon,
            )
        }

        // 2. Fallback parser (Viber, InboxStyle, BigTextStyle, classic notifications)
        val rawTitle = extractFallbackTitle(extras) ?: return null
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            .orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val plainText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()

        val rawPreview = when {
            textLines.isNotEmpty() -> textLines.last()
            bigText.isNotEmpty() -> bigText.lineSequence().lastOrNull { it.isNotBlank() }?.trim() ?: bigText
            plainText.isNotEmpty() -> plainText
            else -> ""
        }

        val cleanedPreview = NotificationFilterRules.stripDuplicatePrefix(rawTitle, rawPreview)
            .ifEmpty { rawPreview }

        if (NotificationFilterRules.shouldIgnoreNotification(
                isGroupSummary = isGroupSummary,
                isOngoing = isOngoing,
                isForegroundService = isForegroundService,
                category = notification.category,
                hasProgress = hasProgress,
                title = rawTitle,
                text = cleanedPreview,
            )
        ) {
            return null
        }

        // Detect Viber/classic group format "GroupName: Sender" or "Sender: message" in preview
        val (title, senderName, previewText, isGroup) = splitFallbackGroupIfPresent(rawTitle, cleanedPreview)

        val key = NotificationFilterRules.buildConversationKey(
            packageName = sbn.packageName,
            shortcutId = notification.shortcutId,
            tag = sbn.tag,
            title = title,
        )

        val timestamp = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
        val lineCountHint = textLines.size.coerceAtLeast(0)
        val notifNumber = notification.number.takeIf { it in 1..999 } ?: 0
        val incrementalHint = if (previousItem != null && previousItem.timestampMillis < timestamp) {
            previousItem.unreadCount + 1
        } else {
            previousItem?.unreadCount?.coerceAtLeast(1) ?: 1
        }
        val unreadCount = maxOf(lineCountHint, notifNumber, incrementalHint).coerceIn(1, 99)

        return ParsedConversation(
            item = ConversationItem(
                key = key,
                notificationKey = sbn.key,
                packageName = sbn.packageName,
                appLabel = appLabel,
                title = title,
                senderName = senderName,
                previewText = previewText.ifEmpty {
                    NotificationFilterRules.mediaPlaceholderForMime(null, isUkrainian)
                },
                timestampMillis = timestamp,
                unreadCount = unreadCount,
                isGroup = isGroup,
                avatarPath = previousItem?.avatarPath,
                isDemo = false,
            ),
            avatarIcon = notification.getLargeIcon(),
        )
    }

    private fun extractFallbackTitle(extras: android.os.Bundle): String? {
        return extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    }

    private data class FallbackParts(
        val title: String,
        val senderName: String?,
        val previewText: String,
        val isGroup: Boolean,
    )

    private fun splitFallbackGroupIfPresent(rawTitle: String, rawPreview: String): FallbackParts {
        // Common Viber / Slack / WhatsApp fallback pattern: title = "ChatName: Sender" or preview = "Sender: text"
        val colonIdx = rawPreview.indexOf(": ")
        if (colonIdx in 2..28) {
            val possibleSender = rawPreview.substring(0, colonIdx).trim()
            val rest = rawPreview.substring(colonIdx + 2).trim()
            if (rest.isNotEmpty() && !possibleSender.contains("http", ignoreCase = true)) {
                return FallbackParts(
                    title = rawTitle,
                    senderName = possibleSender,
                    previewText = rest,
                    isGroup = !possibleSender.equals(rawTitle, ignoreCase = true),
                )
            }
        }
        return FallbackParts(
            title = rawTitle,
            senderName = null,
            previewText = rawPreview,
            isGroup = false,
        )
    }

    private fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrElse {
            packageName.substringAfterLast('.')
        }
    }
}
