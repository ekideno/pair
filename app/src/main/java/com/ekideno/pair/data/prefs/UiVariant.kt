package com.ekideno.pair.data.prefs

/**
 * Visual style of the app's UI. [CLASSIC] is the legacy design; [MATERIAL3] is
 * the reworked Material 3 layout. Both share the same business logic — only the
 * presentation layer differs.
 */
enum class UiVariant(val label: String, val subtitle: String) {
    CLASSIC("Текущий", "Существующий интерфейс без изменений"),
    MATERIAL3("Material 3", "Современный Material Design 3")
}