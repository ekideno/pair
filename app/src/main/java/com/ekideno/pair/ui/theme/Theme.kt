package com.ekideno.pair.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.ekideno.pair.data.prefs.AppearancePrefs
import com.ekideno.pair.data.prefs.ThemeMode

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
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}