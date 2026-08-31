package com.ekideno.pair.data.prefs

/**
 * Predefined accent colors the user can pick. For each one we keep the brand
 * [seedArgb] used in swatches/light theme and a lighter [darkArgb] variant that
 * works as the M3 primary on a dark surface. Adding a theme color is just
 * adding another entry here.
 */
enum class AccentColor(val label: String, val seedArgb: Int, val darkArgb: Int) {
    BLUE("Синий", 0xFF2196F3.toInt(), 0xFF90CAF9.toInt()),
    PURPLE("Фиолетовый", 0xFF673AB7.toInt(), 0xFFB39DDB.toInt()),
    GREEN("Зелёный", 0xFF43A047.toInt(), 0xFFA5D6A7.toInt()),
    ORANGE("Оранжевый", 0xFFFB8C00.toInt(), 0xFFFFCC80.toInt()),
    RED("Красный", 0xFFE53935.toInt(), 0xFFEF9A9A.toInt()),
    PINK("Розовый", 0xFFD81B60.toInt(), 0xFFF48FB1.toInt());
}