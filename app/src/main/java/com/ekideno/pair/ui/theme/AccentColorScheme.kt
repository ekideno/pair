package com.ekideno.pair.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.ekideno.pair.data.prefs.AccentColor
import com.ekideno.pair.data.prefs.ThemeMode

/**
 * Builds the app-wide Material 3 [ColorScheme]. The accent drives not only
 * primary but also the container/secondary roles derived from it. Those roles
 * paint the selection highlights (bottom bar indicator, day chips), so leaving
 * them at the Material baseline would keep those highlights fixed whatever
 * accent the user picks. Everything else uses the Material baseline scheme.
 */
fun accentColorScheme(accent: AccentColor, darkTheme: Boolean, amoled: Boolean = false): ColorScheme {
    val effectiveDark = darkTheme || amoled
    val seed = Color(accent.seedArgb)
    val primary = Color(if (effectiveDark) accent.darkArgb else accent.seedArgb)
    val onPrimary: Color
    val primaryContainer: Color
    val onPrimaryContainer: Color
    val secondaryContainer: Color
    val onSecondaryContainer: Color
    if (effectiveDark) {
        onPrimary = seed.toward(Color.Black, 0.65f)
        primaryContainer = seed.toward(Color.Black, 0.40f)
        secondaryContainer = seed.toward(Color.Black, 0.55f)
        onPrimaryContainer = primary.toward(Color.White, 0.25f)
        onSecondaryContainer = onPrimaryContainer
    } else {
        onPrimary = Color.White
        primaryContainer = seed.toward(Color.White, 0.70f)
        secondaryContainer = seed.toward(Color.White, 0.80f)
        onPrimaryContainer = seed.toward(Color.Black, 0.45f)
        onSecondaryContainer = onPrimaryContainer
    }
    val scheme = if (effectiveDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = primary,
            onSecondary = onPrimary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer
        )
    }
    return if (amoled) {
        scheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceVariant = Color.Black,
            surfaceContainer = Color.Black,
            surfaceContainerLow = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerHigh = Color.Black,
            surfaceContainerHighest = Color.Black
        )
    } else {
        scheme
    }
}

/** Blends this color toward [target] by [fraction] (0 = this color, 1 = [target]). */
private fun Color.toward(target: Color, fraction: Float): Color = Color(
    red = red + (target.red - red) * fraction,
    green = green + (target.green - green) * fraction,
    blue = blue + (target.blue - blue) * fraction,
    alpha = 1f
)