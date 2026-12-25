package com.kyrylo.conversationswidget.m3.widget

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat

/**
 * Pure Material You / Dynamic Color palette resolved from Android 12+ system tonal resources.
 * Zero hardcoded brand or accent colors — adapts automatically to wallpaper and light/dark theme.
 */
data class WidgetDynamicPalette(
    @param:ColorInt val widgetSurface: Int,
    @param:ColorInt val cardContainer: Int,
    @param:ColorInt val cardContainerUnread: Int,
    @param:ColorInt val chipContainer: Int,
    @param:ColorInt val onChipContainer: Int,
    @param:ColorInt val primary: Int,
    @param:ColorInt val onPrimary: Int,
    @param:ColorInt val primaryContainer: Int,
    @param:ColorInt val onPrimaryContainer: Int,
    @param:ColorInt val secondaryContainer: Int,
    @param:ColorInt val onSecondaryContainer: Int,
    @param:ColorInt val tertiaryContainer: Int,
    @param:ColorInt val onTertiaryContainer: Int,
    @param:ColorInt val onSurface: Int,
    @param:ColorInt val onSurfaceVariant: Int,
    @param:ColorInt val outlineVariant: Int,
) {
    fun monogramColorsFor(seed: Int): Pair<Int, Int> {
        return when ((seed and Int.MAX_VALUE) % 3) {
            0 -> primaryContainer to onPrimaryContainer
            1 -> secondaryContainer to onSecondaryContainer
            else -> tertiaryContainer to onTertiaryContainer
        }
    }

    companion object {
        fun resolve(context: Context): WidgetDynamicPalette {
            val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES

            fun sys(resId: Int): Int = ContextCompat.getColor(context, resId)

            return if (isDark) {
                WidgetDynamicPalette(
                    widgetSurface = sys(android.R.color.system_neutral1_900),
                    cardContainer = sys(android.R.color.system_neutral1_800),
                    cardContainerUnread = sys(android.R.color.system_neutral2_800),
                    chipContainer = sys(android.R.color.system_accent2_800),
                    onChipContainer = sys(android.R.color.system_accent2_100),
                    primary = sys(android.R.color.system_accent1_200),
                    onPrimary = sys(android.R.color.system_accent1_800),
                    primaryContainer = sys(android.R.color.system_accent1_700),
                    onPrimaryContainer = sys(android.R.color.system_accent1_100),
                    secondaryContainer = sys(android.R.color.system_accent2_700),
                    onSecondaryContainer = sys(android.R.color.system_accent2_100),
                    tertiaryContainer = sys(android.R.color.system_accent3_700),
                    onTertiaryContainer = sys(android.R.color.system_accent3_100),
                    onSurface = sys(android.R.color.system_neutral1_50),
                    onSurfaceVariant = sys(android.R.color.system_neutral2_200),
                    outlineVariant = sys(android.R.color.system_neutral2_700),
                )
            } else {
                WidgetDynamicPalette(
                    widgetSurface = sys(android.R.color.system_neutral1_50),
                    cardContainer = sys(android.R.color.system_neutral1_0),
                    cardContainerUnread = sys(android.R.color.system_accent1_50),
                    chipContainer = sys(android.R.color.system_accent2_100),
                    onChipContainer = sys(android.R.color.system_accent2_800),
                    primary = sys(android.R.color.system_accent1_600),
                    onPrimary = sys(android.R.color.system_neutral1_0),
                    primaryContainer = sys(android.R.color.system_accent1_100),
                    onPrimaryContainer = sys(android.R.color.system_accent1_900),
                    secondaryContainer = sys(android.R.color.system_accent2_100),
                    onSecondaryContainer = sys(android.R.color.system_accent2_900),
                    tertiaryContainer = sys(android.R.color.system_accent3_100),
                    onTertiaryContainer = sys(android.R.color.system_accent3_900),
                    onSurface = sys(android.R.color.system_neutral1_900),
                    onSurfaceVariant = sys(android.R.color.system_neutral2_700),
                    outlineVariant = sys(android.R.color.system_neutral2_200),
                )
            }
        }
    }
}
