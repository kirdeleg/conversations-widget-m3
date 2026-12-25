package com.kyrylo.conversationswidget.m3.data

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.kyrylo.conversationswidget.m3.data.model.AppLanguage
import java.util.Locale

object LocaleHelper {

    fun resolveLocale(language: AppLanguage): Locale {
        return when (language) {
            AppLanguage.SYSTEM -> Locale.getDefault()
            AppLanguage.UKRAINIAN -> Locale.forLanguageTag("uk")
            AppLanguage.ENGLISH -> Locale.ENGLISH
        }
    }

    fun isUkrainian(language: AppLanguage): Boolean {
        return resolveLocale(language).language.equals("uk", ignoreCase = true)
    }

    fun isUkrainian(context: Context): Boolean {
        val locales = context.resources.configuration.locales
        val primary = if (!locales.isEmpty) locales[0] else Locale.getDefault()
        return primary.language.equals("uk", ignoreCase = true)
    }

    /**
     * Wraps a Context with the selected app language so both Glance widgets and Compose UI
     * resolve string resources and relative timestamps consistently in EN or UK.
     */
    fun localizedContext(base: Context, language: AppLanguage): Context {
        if (language == AppLanguage.SYSTEM) return base
        val locale = resolveLocale(language)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    /**
     * Applies Android 13+ per-app system locale when supported.
     */
    fun applySystemAppLocale(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val lm = context.getSystemService(LocaleManager::class.java)
                val list = when (language) {
                    AppLanguage.SYSTEM -> LocaleList.getEmptyLocaleList()
                    AppLanguage.UKRAINIAN -> LocaleList.forLanguageTags("uk")
                    AppLanguage.ENGLISH -> LocaleList.forLanguageTags("en")
                }
                lm?.applicationLocales = list
            }
        }
    }
}
