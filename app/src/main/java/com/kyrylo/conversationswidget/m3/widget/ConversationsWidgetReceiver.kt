package com.kyrylo.conversationswidget.m3.widget

import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.kyrylo.conversationswidget.m3.ConversationsWidgetApp
import com.kyrylo.conversationswidget.m3.service.ConversationsNotificationListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ConversationsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ConversationsGlanceWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_LOCALE_CHANGED,
            -> {
                val app = context.applicationContext as? ConversationsWidgetApp ?: return
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        ConversationsNotificationListener.requestSyncOrRebind(context.applicationContext)
                        app.container.repository.refreshAllWidgetsNow()
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
