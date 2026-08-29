package com.ekideno.pair.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ekideno.pair.data.model.LessonType
import com.ekideno.pair.data.model.WeekType
import java.time.DayOfWeek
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
                OutlinedTextField(
                    value = form.start,
                    onValueChange = { value -> viewModel.update { it.copy(start = value) } },
                    label = { Text("Начало") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = form.end,
                    onValueChange = { value -> viewModel.update { it.copy(end = value) } },
                    label = { Text("Конец") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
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
            (1..7).forEach { d ->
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
