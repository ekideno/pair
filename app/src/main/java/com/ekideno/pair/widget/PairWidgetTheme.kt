package com.ekideno.pair.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.glance.color.ColorProviders
import androidx.glance.material3.ColorProviders as materialColorProviders
import androidx.glance.unit.ColorProvider
import com.ekideno.pair.data.prefs.AccentColor
import com.ekideno.pair.data.prefs.AppearancePrefs
import com.ekideno.pair.ui.theme.accentColorScheme
import com.ekideno.pair.ui.theme.dynamicColorSupported

/**
 * Material 3 palette for the widget. Glance's [ColorProviders] exposes the core
 * roles but not the M3 container roles ([androidx.compose.material3.ColorScheme.surfaceContainer]),
 * so those are carried separately. Reuses the app's [accentColorScheme] so the
 * widget never diverges from the in-app theme.
 */
data class PairWidgetPalette(
    val providers: ColorProviders,
    val surfaceContainer: ColorProvider,
    val progressTrack: ColorProvider,
    val progressFill: ColorProvider
)

object PairWidgetTheme {

    fun palette(appearance: AppearancePrefs, dark: Boolean): PairWidgetPalette {
        val scheme = accentColorScheme(appearance.accentColor, dark)
        return PairWidgetPalette(
            providers = materialColorProviders(light = scheme, dark = scheme),
            surfaceContainer = fixed(scheme.surfaceContainer),
            // Like the notification bar: a neutral onSurface at low opacity reads
            // clearly against the card while staying distinct from the primary fill.
            progressTrack = fixed(scheme.onSurface.copy(alpha = 0.35f)),
            // Like the notification bar: the vivid brand accent beats the muted M3 primary.
            progressFill = fixed(Color(brightAccent(appearance.accentColor, dark)))
        )
    }

    /** Resolves whether the user forced light/dark, falling back to the system. */
    fun resolveDark(appearance: AppearancePrefs, context: Context): Boolean {
        val uiMode = context.resources.configuration.uiMode
        val systemDark = (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        return appearance.themeMode.resolveDark(systemDark)
    }

    /**
     * Bright, saturated fill for the progress bar. In the dark theme the pastel
     * [AccentColor.darkArgb] looks washed out, so the brand seed is lightened
     * toward white instead of desaturated.
     */
    private fun brightAccent(accent: AccentColor, dark: Boolean): Int = when {
        !dark -> accent.seedArgb
        else -> mixTowardWhite(accent.seedArgb, 0.35f).toArgb()
    }

    private fun mixTowardWhite(colorArgb: Int, fraction: Float): Color =
        lerp(Color(colorArgb), Color.White, fraction)

    /** Dynamic wallpaper colors only when the user enabled them and the device supports them. */
    fun useDynamicColors(appearance: AppearancePrefs): Boolean =
        appearance.dynamicColor && dynamicColorSupported()

    private fun fixed(color: Color): ColorProvider = ColorProvider(color = color)
}