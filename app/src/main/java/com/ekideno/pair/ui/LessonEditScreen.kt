package com.ekideno.pair.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ekideno.pair.data.model.LessonType
import com.ekideno.pair.data.model.WeekType
import com.ekideno.pair.data.prefs.LessonTimeMode
import com.ekideno.pair.data.prefs.UserPrefs
import com.ekideno.pair.domain.PairSlots
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonEditScreen(
    viewModel: LessonEditViewModel,
    onDone: () -> Unit,
    onReschedule: () -> Unit
) {
    val form by viewModel.formState.collectAsState()
    val onHaptic = rememberHapticConfirm()
    val context = LocalContext.current
    val timeMode = remember { UserPrefs.timeMode(context) }

    LaunchedEffect(Unit) {
        if (timeMode == LessonTimeMode.PAIR && !viewModel.isEditing && form.pairNumber == null) {
            val first = PairSlots.slots.firstOrNull()
            if (first != null) {
                viewModel.update {
                    it.copy(
                        pairNumber = first.number,
                        start = LessonFormState.format(first.start),
                        end = LessonFormState.format(first.end)
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (viewModel.isEditing) "Редактировать пару" else "Добавить пару") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = form.subject,
                onValueChange = { value -> viewModel.update { it.copy(subject = value) } },
                label = { Text("Предмет") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            DayDropdown(form.dayOfWeek) { value -> viewModel.update { it.copy(dayOfWeek = value) } }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (timeMode == LessonTimeMode.PAIR) {
                    PairNumberField(
                        selected = form.pairNumber,
                        modifier = Modifier.weight(1f),
                        onSelect = { number ->
                            val slot = PairSlots.rangeFor(number)
                            viewModel.update {
                                it.copy(
                                    pairNumber = number,
                                    start = slot?.let { s -> LessonFormState.format(s.start) } ?: it.start,
                                    end = slot?.let { s -> LessonFormState.format(s.end) } ?: it.end
                                )
                            }
                        }
                    )
                } else {
                    TimeField(
                        value = form.start,
                        label = "Начало",
                        modifier = Modifier.weight(1f),
                        onSelect = { value ->
                            viewModel.update { it.copy(start = value, pairNumber = null) }
                        }
                    )
                    TimeField(
                        value = form.end,
                        label = "Конец",
                        modifier = Modifier.weight(1f),
                        onSelect = { value ->
                            viewModel.update { it.copy(end = value, pairNumber = null) }
                        }
                    )
                }
            }

            OutlinedTextField(
                value = form.room,
                onValueChange = { value -> viewModel.update { it.copy(room = value) } },
                label = { Text("Аудитория") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = form.teacher,
                onValueChange = { value -> viewModel.update { it.copy(teacher = value) } },
                label = { Text("Преподаватель") },
                modifier = Modifier.fillMaxWidth()
            )

            TypeDropdown(form.type) { value -> viewModel.update { it.copy(type = value) } }

            WeekDropdown(form.weekType) { value -> viewModel.update { it.copy(weekType = value) } }

            if (!form.isValid()) {
                Text(
                    text = "Заполните предмет и корректное время",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = {
                        onHaptic()
                        viewModel.save {
                            onReschedule()
                            onDone()
                        }
                    },
                    enabled = form.isValid(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Сохранить")
                }
                if (viewModel.isEditing) {
                    OutlinedButton(
                        onClick = {
                            onHaptic()
                            viewModel.delete {
                                onReschedule()
                                onDone()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Удалить")
                    }
                }
            }
        }
    }
}

private fun dayName(day: Int): String =
    DayOfWeek.of(day).getDisplayName(TextStyle.FULL, Locale.getDefault()).replaceFirstChar { it.uppercase() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PairNumberField(
    selected: Int?,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit
) {
    val label = selected?.let { n ->
        val slot = PairSlots.rangeFor(n)
        if (slot != null) "Пара $n · ${LessonFormState.format(slot.start)}–${LessonFormState.format(slot.end)}"
        else "Пара $n"
    } ?: "Пара не выбрана"

    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Номер пары") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PairSlots.slots.forEach { slot ->
                DropdownMenuItem(
                    text = {
                        Text("Пара ${slot.number} · ${LessonFormState.format(slot.start)}–${LessonFormState.format(slot.end)}")
                    },
                    onClick = { onSelect(slot.number); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeField(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit
) {
    var showPicker by remember { mutableStateOf(false) }
    val onHaptic = rememberHapticConfirm()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(pressed) {
        if (pressed) {
            onHaptic()
            showPicker = true
        }
    }

    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        enabled = true,
        label = { Text(label) },
        trailingIcon = {
            Icon(
                Icons.Filled.Schedule,
                contentDescription = "Выбрать время"
            )
        },
        interactionSource = interactionSource,
        modifier = modifier.fillMaxWidth()
    )

    if (showPicker) {
        val initial = LessonFormState.parse(value)
        val current = remember(showPicker) {
            mutableStateOf(
                TimePickerState(
                    initialHour = initial?.hour ?: 10,
                    initialMinute = initial?.minute ?: 0,
                    is24Hour = true
                )
            )
        }
        var useInput by remember(showPicker) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, modifier = Modifier.weight(1f))
                    TextButton(onClick = { useInput = !useInput }) {
                        Icon(
                            imageVector = if (useInput) Icons.Filled.Schedule else Icons.Filled.Keyboard,
                            contentDescription = if (useInput) "Клавиатура" else "Циферблат"
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (useInput) "Циферблат" else "Ввод")
                    }
                }
            },
            text = {
                if (useInput) {
                    TimeInput(state = current.value)
                } else {
                    TimePicker(state = current.value)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val t = LocalTime.of(current.value.hour, current.value.minute)
                    onSelect(LessonFormState.format(t))
                    showPicker = false
                }) {
                    Text("ОК")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayDropdown(selected: Int, onSelect: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = dayName(selected),
            onValueChange = {},
            readOnly = true,
            label = { Text("День") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (1..5).forEach { d ->
                DropdownMenuItem(
                    text = { Text(dayName(d)) },
                    onClick = { onSelect(d); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypeDropdown(selected: LessonType, onSelect: (LessonType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Тип занятия") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            LessonType.entries.forEach { t ->
                DropdownMenuItem(
                    text = { Text(t.label) },
                    onClick = { onSelect(t); expanded = false }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeekDropdown(selected: WeekType, onSelect: (WeekType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = selected.label,
            onValueChange = {},
            readOnly = true,
            label = { Text("Неделя") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            WeekType.entries.forEach { w ->
                DropdownMenuItem(
                    text = { Text(w.label) },
                    onClick = { onSelect(w); expanded = false }
                )
            }
        }
    }
}
