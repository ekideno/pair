package com.ekideno.pair.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ekideno.pair.data.prefs.AppearancePrefs
import com.ekideno.pair.data.prefs.ThemeMode

/** True in the AMOLED theme, where every surface is pure black. */
val LocalAmoledTheme = compositionLocalOf { false }

/**
 * Border for cards in the AMOLED theme: on pure-black surfaces a card's
 * container cannot be told apart from the background, so it gets an outline
 * in the divider color ([androidx.compose.material3.ColorScheme.outlineVariant],
 * the same color as the lesson-list dividers). Null in other themes.
 */
@Composable
fun amoledCardBorder(): BorderStroke? =
    if (LocalAmoledTheme.current) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    } else {
        null
    }

/** [border] with the divider color in the AMOLED theme; untouched otherwise. */
@Composable
fun Modifier.amoledOutline(shape: Shape): Modifier =
    if (LocalAmoledTheme.current) {
        border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
    } else {
        this
    }

/** Dynamic color (Android 12+ wallpaper palette) is only available on API 31+. */
fun dynamicColorSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Single theme entry point: reads the reactive [AppearancePrefs] and composes
 * the whole app under a Material 3 [ColorScheme]. Called from the activity root,
 * so any settings change recomposes everything below it.
 */
@Composable
fun PairTheme(
    appearance: AppearancePrefs,
    content: @Composable () -> Unit
) {
    val darkTheme = appearance.themeMode.resolveDark(isSystemInDarkTheme())
    val context = LocalContext.current
    val isAmoled = appearance.themeMode == ThemeMode.AMOLED
    val colorScheme = if (appearance.dynamicColor && dynamicColorSupported()) {
        val base = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (isAmoled) base.copy(
            background = androidx.compose.ui.graphics.Color.Black,
            surface = androidx.compose.ui.graphics.Color.Black,
            surfaceVariant = androidx.compose.ui.graphics.Color.Black,
            surfaceContainer = androidx.compose.ui.graphics.Color.Black,
            surfaceContainerLow = androidx.compose.ui.graphics.Color.Black,
            surfaceContainerLowest = androidx.compose.ui.graphics.Color.Black,
            surfaceContainerHigh = androidx.compose.ui.graphics.Color.Black,
            surfaceContainerHighest = androidx.compose.ui.graphics.Color.Black
        ) else base
    } else {
        accentColorScheme(appearance.accentColor, darkTheme, amoled = isAmoled)
    }
    ThemeColorCache.update(context, colorScheme.primary.toArgb())
    MaterialTheme(colorScheme = colorScheme) {
        CompositionLocalProvider(LocalAmoledTheme provides isAmoled) {
            content()
        }
    }
}