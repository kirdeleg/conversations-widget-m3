package com.kyrylo.conversationswidget.m3.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class DisplayMode {
    UNREAD_ONLY,
    RECENT_CONVERSATIONS,
}

@Serializable
enum class AppLanguage {
    SYSTEM,
    UKRAINIAN,
    ENGLISH,
}

enum class AvatarShape {
    CLOVER,
    COOKIE_8,
    SQUIRCLE,
    SOFT_BURST,
}

enum class WidgetSizePreset(val label: String) {
    SIZE_4X1("4×1"),
    SIZE_2X2("2×2"),
    SIZE_4X3("4×3"),
    SIZE_4X4("4×4"),
}

@Serializable
data class ConversationItem(
    val key: String,
    val notificationKey: String = "",
    val packageName: String,
    val appLabel: String,
    val title: String,
    val senderName: String? = null,
    val previewText: String,
    val timestampMillis: Long,
    val unreadCount: Int = 1,
    val isGroup: Boolean = false,
    val avatarPath: String? = null,
    val isDemo: Boolean = false,
) {
    val shortAppBadge: String
        get() = KnownMessengers.shortBadgeFor(packageName, appLabel)

    val formattedPreview: String
        get() {
            val sender = senderName?.trim().orEmpty()
            return if (isGroup && sender.isNotEmpty() && !sender.equals(title.trim(), ignoreCase = true)) {
                "$sender: $previewText"
            } else {
                previewText
            }
        }

    val initials: String
        get() {
            val parts = title
                .trim()
                .split(Regex("\\s+"))
                .filter { it.isNotEmpty() }
            return when {
                parts.isEmpty() -> "?"
                parts.size == 1 -> parts[0].take(2).uppercase()
                else -> "${parts[0].first()}${parts[1].first()}".uppercase()
            }
        }

    val expressiveShape: AvatarShape
        get() {
            val shapes = AvatarShape.entries
            val idx = (key.hashCode() and Int.MAX_VALUE) % shapes.size
            return shapes[idx]
        }
}

@Serializable
data class WidgetSettings(
    val enabledPackages: Set<String> = emptySet(),
    val defaultsInitialized: Boolean = false,
    val displayMode: DisplayMode = DisplayMode.UNREAD_ONLY,
    val demoMode: Boolean = false,
    val language: AppLanguage = AppLanguage.SYSTEM,
)

data class PersistedWidgetState(
    val settings: WidgetSettings = WidgetSettings(),
    val conversations: List<ConversationItem> = emptyList(),
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isPopularMessenger: Boolean,
    val isDefaultMessenger: Boolean,
    val isEnabled: Boolean,
)

object KnownMessengers {
    const val TELEGRAM = "org.telegram.messenger"
    const val TELEGRAM_WEB = "org.telegram.messenger.web"
    const val SLACK = "com.Slack"
    const val GOOGLE_MESSAGES = "com.google.android.apps.messaging"
    const val VIBER = "com.viber.voip"

    /** Automatically enabled on first launch if installed on the device. */
    val DEFAULT_PACKAGES: Set<String> = linkedSetOf(
        TELEGRAM,
        TELEGRAM_WEB,
        SLACK,
        GOOGLE_MESSAGES,
        VIBER,
    )

    /** Pinned at the top of the app picker list for 1-tap activation. */
    val POPULAR_PACKAGES: List<String> = listOf(
        TELEGRAM,
        TELEGRAM_WEB,
        SLACK,
        GOOGLE_MESSAGES,
        VIBER,
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.thoughtcrime.securesms", // Signal
        "com.instagram.android",
        "com.discord",
        "com.facebook.orca", // Messenger
        "org.thunderdog.challegram", // Telegram X
        "com.microsoft.teams",
        "com.snapchat.android",
        "im.vector.app", // Element
        "ch.threema.app",
        "com.skype.raider",
        "com.samsung.android.messaging",
    )

    private val SHORT_BADGES = mapOf(
        TELEGRAM to "TG",
        TELEGRAM_WEB to "TG",
        "org.thunderdog.challegram" to "TGX",
        SLACK to "Slack",
        GOOGLE_MESSAGES to "SMS",
        "com.samsung.android.messaging" to "SMS",
        VIBER to "Viber",
        "com.whatsapp" to "WA",
        "com.whatsapp.w4b" to "WA",
        "org.thoughtcrime.securesms" to "Signal",
        "com.instagram.android" to "IG",
        "com.discord" to "DC",
        "com.facebook.orca" to "FB",
        "com.microsoft.teams" to "Teams",
    )

    fun shortBadgeFor(packageName: String, appLabel: String): String {
        SHORT_BADGES[packageName]?.let { return it }
        val clean = appLabel.trim()
        return if (clean.length <= 6) clean else clean.take(5)
    }
}
