package com.kyrylo.conversationswidget.m3.data.parser

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure Kotlin filtering, deduplication, and formatting rules for notifications.
 * Kept Android-free so every edge case is verified by fast JVM unit tests.
 */
object NotificationFilterRules {

    private val IGNORED_CATEGORIES = setOf(
        "call",
        "transport",
        "progress",
        "service",
        "sys",
        "alarm",
        "navigation",
        "workout",
        "stopwatch",
        "status",
        "err",
    )

    private val CALL_PATTERNS = listOf(
        Regex("""(?iu)\b(missed|incoming|ongoing|outgoing|active)\s+(video\s+|voice\s+|audio\s+)?calls?\b"""),
        Regex("""(?iu)\b(video|voice|audio)\s+call\b"""),
        Regex("""(?iu)(пропущен(ий|і|их)\s+(відео|аудіо|голосовий\s+)?дзвін(ок|ки|ків)|вхідн(ий|і)\s+(відео)?дзвін(ок|ки)|триває\s+дзвінок|активний\s+дзвінок|дзвонить)"""),
        Regex("""(?iu)(пропущенн(ый|ые)\s+(видео)?(вызов|звонок)|входящ(ий|ие)\s+(видео)?(вызов|звонок)|идет\s+звонок)"""),
        Regex("""(?iu)^(calling|ringing|виклик|дзвінок|звонок)\.{0,3}$"""),
    )

    private val REACTION_PATTERNS = listOf(
        Regex("""(?iu)\breacted\b.*(\bto\b|\bwith\b)?"""),
        Regex("""(?iu)\b(liked|loved|laughed\s+at|emphasized|questioned|disliked)\s+(a\s+message|your\s+message|["«“])"""),
        Regex("""(?iu)(відреагував|відреагувала|відреагували|реагував|реагувала|поставив\s+реакцію|поставила\s+реакцію|додав\s+реакцію|додала\s+реакцію)"""),
        Regex("""(?iu)(вподобав|вподобала|лайкнув|лайкнула|подобається\s+ваше\s+повідомлення)"""),
        Regex("""(?iu)(отреагировал|отреагировала|поставил\s+реакцию|поставила\s+реакцию|нравится\s+(ваше\s+)?сообщение)"""),
        // Telegram-style Ukrainian/Russian: "Олег поставив 👍 до ...", "ставить ❤️ вашому «...»"
        Regex("""(?iu)(^|\s)(поставив|поставила|ставить|поставил|поставила|ставит)\s+[^\p{L}\p{N}\s]+"""),
    )

    private val SERVICE_PATTERNS = listOf(
        Regex("""(?iu)(синхронізація|синхронізується|syncing|synchronizing|chats\s+synced)"""),
        Regex("""(?iu)(резервна\s+копія|резервне\s+копіювання|backing\s+up|backup\s+in\s+progress)"""),
        Regex("""(?iu)(перевірка\s+нових\s+повідомлень|checking\s+for\s+new\s+messages|оновлення\s+повідомлень|updating\s+messages)"""),
        Regex("""(?iu)(завантаження|downloading|uploading|надсилання\s+файлу|sending\s+media)"""),
        Regex("""(?iu)(підключення|connecting\.\.\.|waiting\s+for\s+network|очікування\s+мережі)"""),
        Regex("""(?iu)(viber\s+працює|viber\s+is\s+running|telegram\s+web\s+is\s+active|whatsapp\s+web\s+is\s+currently\s+active)"""),
        Regex("""(?iu)(набирає\s+повідомлення|друкує\.{0,3}|is\s+typing|typing\.{0,3}|записує\s+голосове|recording\s+audio)"""),
    )

    private val GENERIC_SUMMARY_PATTERN = Regex(
        """(?iu)^\d+\s+(new\s+)?(messages?|нов(их|і|е)\s+повідомлен(ня|ь)|сообщен(ий|ия|ие))(\s+(from|in|у|в|із|від)\s+\d+\s+(chats?|conversations?|чатах|чатів|бесідах))?$"""
    )

    fun shouldIgnoreNotification(
        isGroupSummary: Boolean,
        isOngoing: Boolean,
        isForegroundService: Boolean,
        category: String?,
        hasProgress: Boolean,
        title: String?,
        text: String?,
    ): Boolean {
        if (isGroupSummary || isOngoing || isForegroundService || hasProgress) {
            return true
        }
        val normalizedCategory = category?.trim()?.lowercase(Locale.ROOT)
        if (normalizedCategory != null && normalizedCategory in IGNORED_CATEGORIES) {
            return true
        }
        val cleanTitle = title?.trim().orEmpty()
        val cleanText = text?.trim().orEmpty()
        if (cleanTitle.isEmpty() && cleanText.isEmpty()) {
            return true
        }
        if (GENERIC_SUMMARY_PATTERN.matches(cleanText)) {
            return true
        }

        val combined = "$cleanTitle\n$cleanText"
        if (CALL_PATTERNS.any { it.containsMatchIn(cleanText) || it.containsMatchIn(cleanTitle) }) {
            return true
        }
        if (REACTION_PATTERNS.any { it.containsMatchIn(cleanText) || it.containsMatchIn(combined) }) {
            return true
        }
        if (SERVICE_PATTERNS.any { it.containsMatchIn(cleanText) || it.containsMatchIn(cleanTitle) }) {
            return true
        }
        return false
    }

    /**
     * Builds a stable deduplication key so updates for the same conversation replace
     * each other cleanly rather than creating duplicates.
     */
    fun buildConversationKey(
        packageName: String,
        shortcutId: String?,
        tag: String?,
        title: String,
    ): String {
        val cleanShortcut = shortcutId?.trim().orEmpty()
        if (cleanShortcut.isNotEmpty()) {
            return "$packageName:sc:$cleanShortcut"
        }
        val cleanTag = tag?.trim().orEmpty()
        if (cleanTag.isNotEmpty() && cleanTag.length <= 96 && !cleanTag.equals("null", ignoreCase = true)) {
            return "$packageName:tag:$cleanTag"
        }
        val normalizedTitle = title
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), " ")
        return "$packageName:title:$normalizedTitle"
    }

    /**
     * Strips redundant "Title: " prefix when fallback InboxStyle lines repeat the contact name.
     */
    fun stripDuplicatePrefix(title: String, line: String): String {
        val cleanTitle = title.trim()
        val cleanLine = line.trim()
        if (cleanTitle.isEmpty()) return cleanLine
        val prefix = "$cleanTitle:"
        return if (cleanLine.startsWith(prefix, ignoreCase = true)) {
            cleanLine.substring(prefix.length).trim()
        } else {
            cleanLine
        }
    }

    fun mediaPlaceholderForMime(mimeType: String?, isUkrainian: Boolean = true): String {
        val lower = mimeType?.lowercase(Locale.ROOT).orEmpty()
        return if (isUkrainian) {
            when {
                lower.startsWith("image/gif") -> "GIF"
                lower.startsWith("image/") -> "Фото"
                lower.startsWith("video/") -> "Відео"
                lower.startsWith("audio/") -> "Голосове повідомлення"
                lower.startsWith("application/") -> "Документ"
                lower.isNotEmpty() -> "Медіафайл"
                else -> "Нове повідомлення"
            }
        } else {
            when {
                lower.startsWith("image/gif") -> "GIF"
                lower.startsWith("image/") -> "Photo"
                lower.startsWith("video/") -> "Video"
                lower.startsWith("audio/") -> "Voice message"
                lower.startsWith("application/") -> "Document"
                lower.isNotEmpty() -> "Media"
                else -> "New message"
            }
        }
    }

    fun formatRelativeTime(
        timestampMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        isUkrainian: Boolean = true,
    ): String {
        val diff = (nowMillis - timestampMillis).coerceAtLeast(0L)
        val minuteMs = 60_000L
        val hourMs = 60 * minuteMs
        val dayMs = 24 * hourMs
        return if (isUkrainian) {
            when {
                diff < minuteMs -> "щойно"
                diff < hourMs -> "${diff / minuteMs} хв"
                diff < dayMs -> "${diff / hourMs} год"
                diff < 2 * dayMs -> "вчора"
                diff < 7 * dayMs -> "${diff / dayMs} дн"
                else -> SimpleDateFormat("dd.MM", Locale.forLanguageTag("uk")).format(Date(timestampMillis))
            }
        } else {
            when {
                diff < minuteMs -> "now"
                diff < hourMs -> "${diff / minuteMs}m"
                diff < dayMs -> "${diff / hourMs}h"
                diff < 2 * dayMs -> "yesterday"
                diff < 7 * dayMs -> "${diff / dayMs}d"
                else -> SimpleDateFormat("MMM d", Locale.ENGLISH).format(Date(timestampMillis))
            }
        }
    }

    fun formatRelativeTimeUk(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String =
        formatRelativeTime(timestampMillis, nowMillis, isUkrainian = true)
}
