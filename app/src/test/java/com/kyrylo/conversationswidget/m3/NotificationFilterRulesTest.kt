package com.kyrylo.conversationswidget.m3

import com.kyrylo.conversationswidget.m3.data.model.ConversationItem
import com.kyrylo.conversationswidget.m3.data.model.DisplayMode
import com.kyrylo.conversationswidget.m3.data.model.KnownMessengers
import com.kyrylo.conversationswidget.m3.data.parser.NotificationFilterRules
import com.kyrylo.conversationswidget.m3.data.repository.DemoConversationsProvider
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationFilterRulesTest {

    @Test
    fun ignoresGroupSummaryAndOngoingAndProgress() {
        assertTrue(
            NotificationFilterRules.shouldIgnoreNotification(
                isGroupSummary = true,
                isOngoing = false,
                isForegroundService = false,
                category = "msg",
                hasProgress = false,
                title = "Telegram",
                text = "3 нових повідомлення",
            )
        )
        assertTrue(
            NotificationFilterRules.shouldIgnoreNotification(
                isGroupSummary = false,
                isOngoing = true,
                isForegroundService = false,
                category = "msg",
                hasProgress = false,
                title = "Viber",
                text = "Дзвінок",
            )
        )
        assertTrue(
            NotificationFilterRules.shouldIgnoreNotification(
                isGroupSummary = false,
                isOngoing = false,
                isForegroundService = false,
                category = "msg",
                hasProgress = true,
                title = "Telegram",
                text = "Завантаження відео",
            )
        )
    }

    @Test
    fun ignoresMissedCallsAndCallsInUkEnRu() {
        val samples = listOf(
            "Олег" to "Пропущений дзвінок",
            "Анастасія" to "Пропущений відеодзвінок",
            "John" to "Missed voice call",
            "Viber" to "Вхідний дзвінок",
            "Сергій" to "Пропущенный вызов",
        )
        for ((title, text) in samples) {
            assertTrue(
                "Expected call to be ignored: $title / $text",
                NotificationFilterRules.shouldIgnoreNotification(
                    isGroupSummary = false,
                    isOngoing = false,
                    isForegroundService = false,
                    category = null,
                    hasProgress = false,
                    title = title,
                    text = text,
                )
            )
        }
    }

    @Test
    fun ignoresReactionsInUkEnRu() {
        val samples = listOf(
            "Олег" to "Олег поставив 👍 до вашого повідомлення",
            "Настя" to "ставить ❤️ вашому «і тобі швидкого одужання»",
            "Максим" to "Максим відреагував ❤️ на повідомлення",
            "Anna" to "Reacted 😂 to \"See you soon\"",
            "Viber" to "Ірина подобається ваше повідомлення",
            "Slack" to "John reacted with :thumbsup:",
            "Олена" to "Отреагировала 🔥 на сообщение",
        )
        for ((title, text) in samples) {
            assertTrue(
                "Expected reaction to be ignored: $title / $text",
                NotificationFilterRules.shouldIgnoreNotification(
                    isGroupSummary = false,
                    isOngoing = false,
                    isForegroundService = false,
                    category = "msg",
                    hasProgress = false,
                    title = title,
                    text = text,
                )
            )
        }
    }

    @Test
    fun acceptsRealMessages() {
        val realSamples = listOf(
            "Анастасія" to "Захопи, будь ласка, каву ☕",
            "#android-release" to "Релізна збірка готова",
            "Сім'я" to "Збираємось у неділю о 14:00",
            "Нова Пошта" to "Посилка прибула у поштомат #4218",
        )
        for ((title, text) in realSamples) {
            assertFalse(
                "Expected real message to pass: $title / $text",
                NotificationFilterRules.shouldIgnoreNotification(
                    isGroupSummary = false,
                    isOngoing = false,
                    isForegroundService = false,
                    category = "msg",
                    hasProgress = false,
                    title = title,
                    text = text,
                )
            )
        }
    }

    @Test
    fun buildsStableDeduplicationKeys() {
        assertEquals(
            "org.telegram.messenger:sc:chat_42",
            NotificationFilterRules.buildConversationKey(
                packageName = KnownMessengers.TELEGRAM,
                shortcutId = "chat_42",
                tag = "ignored_tag",
                title = "Анастасія",
            )
        )
        assertEquals(
            "com.viber.voip:title:сім'я",
            NotificationFilterRules.buildConversationKey(
                packageName = KnownMessengers.VIBER,
                shortcutId = null,
                tag = null,
                title = "  Сім'я  ",
            )
        )
    }

    @Test
    fun stripsDuplicatePrefixFromViberLines() {
        assertEquals(
            "Привіт, як справи?",
            NotificationFilterRules.stripDuplicatePrefix("Мама", "Мама: Привіт, як справи?"),
        )
        assertEquals(
            "Олег: Привіт",
            NotificationFilterRules.stripDuplicatePrefix("Сім'я", "Олег: Привіт"),
        )
    }

    @Test
    fun formatsRelativeTimeInUkrainianAndEnglish() {
        val now = 1_700_000_000_000L
        assertEquals("щойно", NotificationFilterRules.formatRelativeTime(now - 15_000L, now, isUkrainian = true))
        assertEquals("7 хв", NotificationFilterRules.formatRelativeTime(now - 7 * 60_000L, now, isUkrainian = true))
        assertEquals("3 год", NotificationFilterRules.formatRelativeTime(now - 3 * 3_600_000L, now, isUkrainian = true))
        assertEquals("вчора", NotificationFilterRules.formatRelativeTime(now - 26 * 3_600_000L, now, isUkrainian = true))
        assertEquals("4 дн", NotificationFilterRules.formatRelativeTime(now - 4 * 86_400_000L, now, isUkrainian = true))

        assertEquals("now", NotificationFilterRules.formatRelativeTime(now - 15_000L, now, isUkrainian = false))
        assertEquals("7m", NotificationFilterRules.formatRelativeTime(now - 7 * 60_000L, now, isUkrainian = false))
        assertEquals("3h", NotificationFilterRules.formatRelativeTime(now - 3 * 3_600_000L, now, isUkrainian = false))
        assertEquals("yesterday", NotificationFilterRules.formatRelativeTime(now - 26 * 3_600_000L, now, isUkrainian = false))
        assertEquals("4d", NotificationFilterRules.formatRelativeTime(now - 4 * 86_400_000L, now, isUkrainian = false))

        assertEquals("Фото", NotificationFilterRules.mediaPlaceholderForMime("image/jpeg", isUkrainian = true))
        assertEquals("Photo", NotificationFilterRules.mediaPlaceholderForMime("image/jpeg", isUkrainian = false))
        assertEquals("Voice message", NotificationFilterRules.mediaPlaceholderForMime("audio/ogg", isUkrainian = false))
    }

    @Test
    fun serializationRoundTripPreservesConversations() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val demoUk = DemoConversationsProvider.buildDemoList(DisplayMode.RECENT_CONVERSATIONS, isUkrainian = true, nowMillis = 1_700_000_000_000L)
        val demoEn = DemoConversationsProvider.buildDemoList(DisplayMode.RECENT_CONVERSATIONS, isUkrainian = false, nowMillis = 1_700_000_000_000L)
        assertEquals(demoUk, json.decodeFromString<List<ConversationItem>>(json.encodeToString(demoUk)))
        assertEquals(demoEn.size, demoUk.size)
        assertTrue(demoEn.any { it.title == "Anastasiia" })

        val unreadOnly = DemoConversationsProvider.buildDemoList(DisplayMode.UNREAD_ONLY, isUkrainian = false, nowMillis = 1_700_000_000_000L)
        assertTrue(unreadOnly.all { it.unreadCount > 0 })
        assertTrue(demoEn.size > unreadOnly.size)
    }
}
