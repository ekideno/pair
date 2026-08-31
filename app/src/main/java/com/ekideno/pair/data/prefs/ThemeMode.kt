package com.ekideno.pair.data.prefs

/** Theme mode chosen by the user in «Внешний вид» settings. */
enum class ThemeMode(val label: String, val subtitle: String) {
    SYSTEM("Системная", "Следовать настройке Android"),
    LIGHT("Светлая", "Всегда светлое оформление"),
    DARK("Тёмная", "Всегда тёмное оформление"),
    AMOLED("AMOLED", "Чистый чёрный");

    /**
     * Resolves whether the UI should use a dark color scheme.
     * [systemDark] is only consulted for [SYSTEM]; explicit modes win.
     */
    fun resolveDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
        AMOLED -> true
    }
}