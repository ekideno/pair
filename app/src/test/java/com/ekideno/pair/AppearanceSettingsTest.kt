package com.ekideno.pair

import com.ekideno.pair.data.prefs.AccentColor
import com.ekideno.pair.data.prefs.ThemeMode
import com.ekideno.pair.ui.theme.accentColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceSettingsTest {

    @Test
    fun `all theme modes resolve a concrete dark flag`() {
        assertEquals(true, ThemeMode.SYSTEM.resolveDark(systemDark = true))
        assertEquals(false, ThemeMode.SYSTEM.resolveDark(systemDark = false))
        assertEquals(false, ThemeMode.LIGHT.resolveDark(systemDark = true))
        assertEquals(true, ThemeMode.DARK.resolveDark(systemDark = false))
        assertEquals(true, ThemeMode.AMOLED.resolveDark(systemDark = false))
    }

    @Test
    fun `amoled scheme uses black background and surface`() {
        AccentColor.entries.forEach { accent ->
            val scheme = accentColorScheme(accent, darkTheme = true, amoled = true)
            assertEquals("background for $accent", androidx.compose.ui.graphics.Color.Black, scheme.background)
            assertEquals("surface for $accent", androidx.compose.ui.graphics.Color.Black, scheme.surface)
        }
    }

    @Test
    fun `dark scheme differs from light scheme for every accent`() {
        AccentColor.entries.forEach { accent ->
            val light = accentColorScheme(accent, darkTheme = false)
            val dark = accentColorScheme(accent, darkTheme = true)
            assertNotEquals("primary for $accent", light.primary, dark.primary)
            assertNotEquals("surface for $accent", light.surface, dark.surface)
        }
    }

    @Test
    fun `every accent produces a unique primary color`() {
        val primaries = AccentColor.entries.map { accentColorScheme(it, darkTheme = false).primary }
        primaries.forEach { color ->
            assertEquals("primary duplicated", 1, primaries.count { it == color })
        }
    }

    @Test
    fun `scheme exposes all Material 3 roles`() {
        AccentColor.entries.forEach { accent ->
            listOf(false, true).forEach { dark ->
                val scheme = accentColorScheme(accent, darkTheme = dark)
                assertTrue("primaryContainer for $accent", scheme.primaryContainer != scheme.primary)
                assertTrue("onPrimary for $accent", scheme.onPrimary != scheme.primary)
                assertTrue("surfaceContainer for $accent", scheme.surfaceContainer != scheme.surface)
                assertTrue("onSurface for $accent", scheme.onSurface != scheme.surface)
                assertTrue("error for $accent", scheme.error != scheme.primary)
            }
        }
    }
}