package com.ekideno.pair.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.ekideno.pair.data.prefs.AccentColor

/**
 * Builds the app-wide Material 3 [ColorScheme]. Deliberately minimal for now:
 * only the accent-driven primary is set, everything else uses the Material
 * baseline scheme. Full seed-based tonal generation can be added later on top.
 */
fun accentColorScheme(accent: AccentColor, darkTheme: Boolean): ColorScheme {
    val primary = Color(if (darkTheme) accent.darkArgb else accent.seedArgb)
    return if (darkTheme) {
        darkColorScheme(primary = primary)
    } else {
        lightColorScheme(primary = primary)
    }
}