package com.ekideno.pair.ui.theme

import android.content.Context

/**
 * Last resolved theme primary color (ARGB), written by [PairTheme] on every
 * composition. Lets non-composable code — like the Live Update notification —
 * reuse the exact color the UI renders, including the dynamic-color palette.
 *
 * The color is also persisted to SharedPreferences (under [PREFS_NAME]) so that
 * a process freshly started by an alarm (app backgrounded/killed) can restore
 * the same color the UI was rendering, instead of falling back to the accent
 * seed and silently ignoring the dynamic-color palette.
 */
object ThemeColorCache {
    private const val PREFS_NAME = "pair_theme_cache"
    private const val KEY_PRIMARY_ARGB = "primary_argb"

    @Volatile
    var currentPrimaryArgb: Int = 0
        private set

    /** In-memory color resolved by the last composition, or 0 if none yet. */
    fun current(): Int = currentPrimaryArgb

    /** Persisted color from the last composition, or 0 if never rendered. */
    fun persisted(context: Context): Int =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_PRIMARY_ARGB, 0)

    fun update(context: Context, primaryArgb: Int) {
        if (primaryArgb == 0 || primaryArgb == currentPrimaryArgb) return
        currentPrimaryArgb = primaryArgb
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_PRIMARY_ARGB, primaryArgb)
            .apply()
    }
}