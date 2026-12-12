package com.ekideno.pair.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ekideno.pair.data.prefs.AccentColor
import com.ekideno.pair.data.prefs.AppearancePrefs
import com.ekideno.pair.data.prefs.AppearanceSettings
import com.ekideno.pair.data.prefs.LessonTimeMode
import com.ekideno.pair.data.prefs.SegmentsStyle
import com.ekideno.pair.data.prefs.ThemeMode
import com.ekideno.pair.data.prefs.UiVariant
import com.ekideno.pair.data.prefs.UserPrefs
import com.ekideno.pair.receiver.ScheduleSync
import com.ekideno.pair.ui.theme.amoledCardBorder
import com.ekideno.pair.ui.theme.dynamicColorSupported
import kotlinx.coroutines.launch
import com.ekideno.pair.data.lesson.LessonRepository
import com.ekideno.pair.widget.PairWidgetUpdater

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    appearance: AppearancePrefs,
    appearanceSettings: AppearanceSettings
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val onHaptic = rememberHapticConfirm()
    var liveUpdates by remember { mutableStateOf(UserPrefs.liveUpdatesEnabled(context)) }
    var showBreaks by remember { mutableStateOf(UserPrefs.showBreaks(context)) }
    var haptics by remember { mutableStateOf(UserPrefs.hapticsEnabled(context)) }
    var segmentsStyle by remember { mutableStateOf(UserPrefs.segmentsStyle(context)) }
    var reminders by remember { mutableStateOf(UserPrefs.remindersEnabled(context)) }
    var timeMode by remember { mutableStateOf(UserPrefs.timeMode(context)) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            item { SectionHeader("Внешний вид") }
            item {
                SettingsCard {
                    ThemeModeRow(
                        label = "Тема оформления",
                        current = appearance.themeMode.label,
                        onClick = {
                            onHaptic()
                            showThemeDialog = true
                        }
                    )
                }
            }
            item {
                SettingsCard {
                    AppearanceColorHeader(selected = appearance.accentColor)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    AccentColorSelector(
                        selected = appearance.accentColor,
                        enabled = !(appearance.dynamicColor && dynamicColorSupported()),
                        onSelect = { color ->
                            onHaptic()
                            scope.launch { appearanceSettings.setAccentColor(color) }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Цвета устройства",
                        subtitle = if (dynamicColorSupported()) {
                            "Использовать акцентные цвета из системной палитры Android"
                        } else {
                            "Требуется Android 12 или выше"
                        },
                        checked = appearance.dynamicColor,
                        enabled = dynamicColorSupported(),
                        onChange = { enabled ->
                            onHaptic()
                            scope.launch { appearanceSettings.setDynamicColor(enabled) }
                        }
                    )
                }
            }

            item { SectionHeader("Уведомления") }
            item {
                SettingsCard {
                    SettingsSwitchRow(
                        title = "Live Update",
                        subtitle = "Показывать текущую пару и прогресс дня",
                        checked = liveUpdates,
                        onChange = {
                            liveUpdates = it
                            UserPrefs.setLiveUpdatesEnabled(context, it)
                            ScheduleSync.sync(context)
                            onHaptic()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Напоминания за 5 минут",
                        subtitle = "Отдельное уведомление перед началом пары",
                        checked = reminders,
                        enabled = liveUpdates,
                        onChange = {
                            reminders = it
                            UserPrefs.setRemindersEnabled(context, it)
                            ScheduleSync.sync(context)
                            onHaptic()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = "Показывать перерывы",
                        subtitle = "Уведомление с прогрессом перерыва между парами",
                        checked = showBreaks,
                        onChange = {
                            showBreaks = it
                            UserPrefs.setShowBreaks(context, it)
                            onHaptic()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRadioRow(
                        title = "Зазоры между парами",
                        subtitle = "Сегменты дневного бара разделены промежутками",
                        selected = segmentsStyle == SegmentsStyle.GAPS,
                        onClick = {
                            segmentsStyle = SegmentsStyle.GAPS
                            UserPrefs.setSegmentsStyle(context, SegmentsStyle.GAPS)
                            onHaptic()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRadioRow(
                        title = "Квадраты вместо зазоров",
                        subtitle = "Между сегментами маленькие квадратные маркеры",
                        selected = segmentsStyle == SegmentsStyle.POINTS,
                        onClick = {
                            segmentsStyle = SegmentsStyle.POINTS
                            UserPrefs.setSegmentsStyle(context, SegmentsStyle.POINTS)
                            onHaptic()
                        }
                    )
                }
            }

            item { SectionHeader("Интерфейс") }
            item {
                SettingsCard {
                    SettingsSwitchRow(
                        title = "Вибрация",
                        subtitle = "Тактильный отклик при нажатиях",
                        checked = haptics,
                        onChange = {
                            haptics = it
                            UserPrefs.setHapticsEnabled(context, it)
                            onHaptic()
                        }
                    )
                }
            }

            item { SectionHeader("Вариант интерфейса") }
            item {
                SettingsCard {
                    UiVariant.entries.forEachIndexed { index, variant ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsRadioRow(
                            title = variant.label,
                            subtitle = variant.subtitle,
                            selected = variant == appearance.uiVariant,
                            onClick = {
                                onHaptic()
                                scope.launch { appearanceSettings.setUiVariant(variant) }
                            }
                        )
                    }
                }
            }

            item { SectionHeader("Время пары") }
            item {
                SettingsCard {
                    SettingsRadioRow(
                        title = "Вручную",
                        subtitle = "Выбор времени начала и конца через часы",
                        selected = timeMode == LessonTimeMode.TIME,
                        onClick = {
                            timeMode = LessonTimeMode.TIME
                            UserPrefs.setTimeMode(context, LessonTimeMode.TIME)
                            onHaptic()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsRadioRow(
                        title = "По номеру пары",
                        subtitle = "Выбор из 6 фиксированных слотов расписания",
                        selected = timeMode == LessonTimeMode.PAIR,
                        onClick = {
                            timeMode = LessonTimeMode.PAIR
                            UserPrefs.setTimeMode(context, LessonTimeMode.PAIR)
                            onHaptic()
                        }
                    )
                }
            }

            item { SectionHeader("Данные") }
            item {
                SettingsCard {
                    SettingsActionRow(
                        title = "Экспорт в JSON",
                        subtitle = "Сохранить расписание в файл",
                        icon = Icons.Filled.Download,
                        onClick = {
                            onHaptic()
                            onExport()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        title = "Импорт из JSON",
                        subtitle = "Загрузить расписание из файла",
                        icon = Icons.Filled.Upload,
                        onClick = {
                            onHaptic()
                            onImport()
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        title = "Сбросить расписание",
                        subtitle = "Удалить все пары",
                        icon = Icons.Filled.Delete,
                        onClick = {
                            onHaptic()
                            showResetDialog = true
                        }
                    )
                }
            }

            item { SectionHeader("О приложении") }
            item {
                SettingsCard {
                    SettingsActionRow(
                        title = "Версия",
                        subtitle = "0.2",
                        icon = Icons.Filled.Info,
                        onClick = {}
                    )
                }
            }
        }

        if (showThemeDialog) {
            AlertDialog(
                onDismissRequest = { showThemeDialog = false },
                title = { Text("Тема оформления") },
                text = {
                    Column {
                        ThemeMode.entries.forEachIndexed { index, mode ->
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsRadioRow(
                                title = mode.label,
                                subtitle = mode.subtitle,
                                selected = mode == appearance.themeMode,
                                onClick = {
                                    onHaptic()
                                    scope.launch { appearanceSettings.setThemeMode(mode) }
                                    showThemeDialog = false
                                }
                            )
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = { showThemeDialog = false }) {
                        Text("Отмена")
                    }
                }
            )
        }

        if (showResetDialog) {
            AlertDialog(
                onDismissRequest = { showResetDialog = false },
                title = { Text("Сбросить расписание") },
                text = { Text("Удалить все пары? Это действие нельзя отменить.") },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            LessonRepository.clear()
                            PairWidgetUpdater.refresh(context)
                        }
                        ScheduleSync.sync(context)
                        showResetDialog = false
                        onHaptic()
                    }) {
                        Text("Сбросить", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetDialog = false }) {
                        Text("Отмена")
                    }
                }
            )
        }
    }
}

@Composable
private fun SettingsRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        RadioIndicator(selected = selected)
    }
}

@Composable
private fun RadioIndicator(selected: Boolean) {
    val innerColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        label = "radioInner"
    )
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(
                width = 2.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            )
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(innerColor)
        )
    }
}

@Composable
private fun AppearanceColorHeader(selected: AccentColor) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "Цвет оформления",
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = selected.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(Color(selected.seedArgb))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun AccentColorSelector(
    selected: AccentColor,
    enabled: Boolean,
    onSelect: (AccentColor) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AccentColor.entries.forEach { accent ->
            val color = Color(accent.seedArgb)
            val isSelected = accent == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(color)
                    .alpha(if (enabled) 1f else 0.4f)
                    .clickable(
                        enabled = enabled,
                        interactionSource = null,
                        indication = null,
                        onClick = { onSelect(accent) }
                    )
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = accent.accentForeground,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/** Foreground color for the check mark, chosen for contrast with the seed itself. */
private val AccentColor.accentForeground: Color
    get() = if (Color(seedArgb).luminance() > 0.5f) Color.Black else Color.White

@Composable
private fun ThemeModeRow(
    label: String,
    current: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = current,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.large,
        border = amoledCardBorder()
    ) {
        Column(Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .alpha(if (enabled) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        CompositionLocalProvider(
            // Hide the pressed circle on the thumb; the built-in slide animation
            // of the Switch itself is preserved.
            LocalRippleConfiguration provides RippleConfiguration(color = Color.Transparent)
        ) {
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                enabled = enabled
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}