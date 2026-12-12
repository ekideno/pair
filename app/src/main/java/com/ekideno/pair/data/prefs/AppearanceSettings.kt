package com.ekideno.pair.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Reactive snapshot of the user's appearance preferences. */
data class AppearancePrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColor: AccentColor = AccentColor.BLUE,
    val dynamicColor: Boolean = false,
    val uiVariant: UiVariant = UiVariant.CLASSIC
)

private val Context.appearanceDataStore by preferencesDataStore(name = "appearance_settings")

/**
 * Jetpack DataStore-backed storage for appearance preferences. Exposes a cold
 * [settings] flow so a theme change propagates to the whole UI without restart.
 * Writes are suspend and queued sequentially by DataStore.
 */
class AppearanceSettings(context: Context) {

    private val appContext = context.applicationContext

    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val accentColorKey = stringPreferencesKey("accent_color")
    private val dynamicColorKey = booleanPreferencesKey("dynamic_color")
    private val uiVariantKey = stringPreferencesKey("ui_variant")

    val settings: Flow<AppearancePrefs> = appContext.appearanceDataStore.data.map { prefs ->
        AppearancePrefs(
            themeMode = prefs[themeModeKey]
                ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: ThemeMode.SYSTEM,
            accentColor = prefs[accentColorKey]
                ?.let { name -> AccentColor.entries.firstOrNull { it.name == name } }
                ?: AccentColor.BLUE,
            dynamicColor = prefs[dynamicColorKey] ?: false,
            uiVariant = prefs[uiVariantKey]
                ?.let { name -> UiVariant.entries.firstOrNull { it.name == name } }
                ?: UiVariant.CLASSIC
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.appearanceDataStore.edit { it[themeModeKey] = mode.name }
    }

    suspend fun setAccentColor(color: AccentColor) {
        appContext.appearanceDataStore.edit { it[accentColorKey] = color.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        appContext.appearanceDataStore.edit { it[dynamicColorKey] = enabled }
    }

    suspend fun setUiVariant(variant: UiVariant) {
        appContext.appearanceDataStore.edit { it[uiVariantKey] = variant.name }
    }
}