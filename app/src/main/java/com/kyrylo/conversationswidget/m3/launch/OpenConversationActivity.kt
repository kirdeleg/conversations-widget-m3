package com.kyrylo.conversationswidget.m3.launch

import android.app.Activity
import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import com.kyrylo.conversationswidget.m3.ConversationsWidgetApp
import com.kyrylo.conversationswidget.m3.MainActivity
import com.kyrylo.conversationswidget.m3.R
import com.kyrylo.conversationswidget.m3.service.ConversationsNotificationListener

/**
 * Transparent single-shot launcher invoked when tapping any conversation on the widget.
 * Sends the saved notification contentIntent directly to open that exact chat,
 * and falls back cleanly to launching the messenger app if the PendingIntent has expired.
 */
class OpenConversationActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleLaunchIntent(intent)
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun handleLaunchIntent(launchIntent: Intent?) {
        val conversationKey = launchIntent?.getStringExtra(EXTRA_CONVERSATION_KEY).orEmpty()
        val packageName = launchIntent?.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        val isDemo = launchIntent?.getBooleanExtra(EXTRA_IS_DEMO, false) == true

        if (isDemo) {
            Toast.makeText(this, getString(R.string.demo_tap_toast), Toast.LENGTH_SHORT).show()
            val openApp = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            runCatching { startActivity(openApp) }
            return
        }

        val app = applicationContext as? ConversationsWidgetApp
        val pendingIntent = app?.container?.pendingIntentCache?.get(conversationKey)

        val openedExactChat = if (pendingIntent != null) {
            sendPendingIntentSafely(pendingIntent)
        } else {
            false
        }

        if (!openedExactChat && packageName.isNotEmpty()) {
            // Re-sync in case process restarted and listener has live notifications ready for next tap
            ConversationsNotificationListener.requestSyncOrRebind(applicationContext)
            val fallback = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            if (fallback != null) {
                runCatching { startActivity(fallback) }
            }
        }
    }

    private fun sendPendingIntentSafely(pendingIntent: PendingIntent): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                    )
                    .toBundle()
                pendingIntent.send(this, 0, null, null, null, null, options)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                @Suppress("DEPRECATION")
                val options = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    )
                    .toBundle()
                pendingIntent.send(this, 0, null, null, null, null, options)
            } else {
                pendingIntent.send()
            }
            true
        }.getOrDefault(false)
    }

    companion object {
        const val EXTRA_CONVERSATION_KEY = "extra_conversation_key"
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_IS_DEMO = "extra_is_demo"

        fun createIntent(
            context: Context,
            conversationKey: String,
            packageName: String,
            isDemo: Boolean,
        ): Intent {
            return Intent(context, OpenConversationActivity::class.java).apply {
                putExtra(EXTRA_CONVERSATION_KEY, conversationKey)
                putExtra(EXTRA_PACKAGE_NAME, packageName)
                putExtra(EXTRA_IS_DEMO, isDemo)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
        }
    }
}
