package com.kyrylo.conversationswidget.m3.data.repository

import com.kyrylo.conversationswidget.m3.data.model.ConversationItem
import com.kyrylo.conversationswidget.m3.data.model.DisplayMode
import com.kyrylo.conversationswidget.m3.data.model.KnownMessengers

object DemoConversationsProvider {

    fun buildDemoList(
        displayMode: DisplayMode,
        isUkrainian: Boolean = true,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<ConversationItem> {
        val minute = 60_000L
        val hour = 60 * minute
        val all = if (isUkrainian) {
            listOf(
                ConversationItem(
                    key = "demo:tg:anastasiia",
                    packageName = KnownMessengers.TELEGRAM,
                    appLabel = "Telegram",
                    title = "Анастасія",
                    previewText = "Захопи, будь ласка, каву по дорозі додому ☕",
                    timestampMillis = nowMillis - 2 * minute,
                    unreadCount = 3,
                    isGroup = false,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:slack:android_team",
                    packageName = KnownMessengers.SLACK,
                    appLabel = "Slack",
                    title = "#android-release",
                    senderName = "Максим",
                    previewText = "Релізна збірка пройшла R8 без помилок, можна викатувати сьогодні ввечері.",
                    timestampMillis = nowMillis - 11 * minute,
                    unreadCount = 2,
                    isGroup = true,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:viber:family",
                    packageName = KnownMessengers.VIBER,
                    appLabel = "Viber",
                    title = "Сім'я",
                    senderName = "Мама",
                    previewText = "На неділю збираємось о 14:00, напишіть хто буде!",
                    timestampMillis = nowMillis - 34 * minute,
                    unreadCount = 4,
                    isGroup = true,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:sms:nova_poshta",
                    packageName = KnownMessengers.GOOGLE_MESSAGES,
                    appLabel = "Повідомлення",
                    title = "Нова Пошта",
                    previewText = "Посилка №20450918 прибула у поштомат #4218. Термін зберігання — 3 дні.",
                    timestampMillis = nowMillis - 1 * hour - 15 * minute,
                    unreadCount = 1,
                    isGroup = false,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:tg:oleg",
                    packageName = KnownMessengers.TELEGRAM,
                    appLabel = "Telegram",
                    title = "Олег Коваленко",
                    previewText = "Скинув фото з тренування, глянеш коли матимеш час",
                    timestampMillis = nowMillis - 2 * hour - 40 * minute,
                    unreadCount = 1,
                    isGroup = false,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:slack:design",
                    packageName = KnownMessengers.SLACK,
                    appLabel = "Slack",
                    title = "Ірина (Design)",
                    previewText = "Оновила токени Material 3 Expressive у Figma — подивись новий віджет.",
                    timestampMillis = nowMillis - 5 * hour,
                    unreadCount = 0,
                    isGroup = false,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:viber:service",
                    packageName = KnownMessengers.VIBER,
                    appLabel = "Viber",
                    title = "Сервіс Авто",
                    previewText = "Дякуємо за запис, чекаємо завтра о 10:30.",
                    timestampMillis = nowMillis - 26 * hour,
                    unreadCount = 0,
                    isGroup = false,
                    isDemo = true,
                ),
            )
        } else {
            listOf(
                ConversationItem(
                    key = "demo:tg:anastasiia",
                    packageName = KnownMessengers.TELEGRAM,
                    appLabel = "Telegram",
                    title = "Anastasiia",
                    previewText = "Could you grab a coffee on your way home? ☕",
                    timestampMillis = nowMillis - 2 * minute,
                    unreadCount = 3,
                    isGroup = false,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:slack:android_team",
                    packageName = KnownMessengers.SLACK,
                    appLabel = "Slack",
                    title = "#android-release",
                    senderName = "Max",
                    previewText = "Release build passed R8 cleanly, ready to ship tonight.",
                    timestampMillis = nowMillis - 11 * minute,
                    unreadCount = 2,
                    isGroup = true,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:viber:family",
                    packageName = KnownMessengers.VIBER,
                    appLabel = "Viber",
                    title = "Family",
                    senderName = "Mom",
                    previewText = "Dinner is at 2 PM on Sunday, let us know who's coming!",
                    timestampMillis = nowMillis - 34 * minute,
                    unreadCount = 4,
                    isGroup = true,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:sms:delivery",
                    packageName = KnownMessengers.GOOGLE_MESSAGES,
                    appLabel = "Messages",
                    title = "Parcel Locker",
                    previewText = "Your package #20450918 has arrived at locker #4218. Ready for pickup.",
                    timestampMillis = nowMillis - 1 * hour - 15 * minute,
                    unreadCount = 1,
                    isGroup = false,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:tg:oleg",
                    packageName = KnownMessengers.TELEGRAM,
                    appLabel = "Telegram",
                    title = "Alex Kovalenko",
                    previewText = "Sent the photos from our run, take a look when you have a minute",
                    timestampMillis = nowMillis - 2 * hour - 40 * minute,
                    unreadCount = 1,
                    isGroup = false,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:slack:design",
                    packageName = KnownMessengers.SLACK,
                    appLabel = "Slack",
                    title = "Iryna (Design)",
                    previewText = "Updated Material 3 Expressive tokens in Figma — check out the widget.",
                    timestampMillis = nowMillis - 5 * hour,
                    unreadCount = 0,
                    isGroup = false,
                    isDemo = true,
                ),
                ConversationItem(
                    key = "demo:viber:service",
                    packageName = KnownMessengers.VIBER,
                    appLabel = "Viber",
                    title = "Auto Service",
                    previewText = "Thanks for booking, see you tomorrow at 10:30 AM.",
                    timestampMillis = nowMillis - 26 * hour,
                    unreadCount = 0,
                    isGroup = false,
                    isDemo = true,
                ),
            )
        }

        return if (displayMode == DisplayMode.UNREAD_ONLY) {
            all.filter { it.unreadCount > 0 }
        } else {
            all
        }
    }
}
