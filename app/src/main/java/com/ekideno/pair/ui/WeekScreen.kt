package com.ekideno.pair.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ekideno.pair.domain.ScheduleManager
import com.ekideno.pair.domain.WeekHelper
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WeekScreen(
    viewModel: ScheduleViewModel,
    onEditLesson: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val weekOffset by viewModel.weekOffset.collectAsState()

    val monday = startOfWeek(LocalDate.now(), weekOffset)
    val days = (0..6).map { monday.plusDays(it.toLong()) }

    var selectedDayIndex by rememberSaveable { mutableStateOf((LocalDate.now().dayOfWeek.value - 1).coerceIn(0, 6)) }
    val selectedDate = days.getOrElse(selectedDayIndex) { LocalDate.now() }

    val dayLessons = ScheduleManager.lessonsForDay(state.lessons, selectedDate)
    val upper = WeekHelper.isUpperWeek(selectedDate)

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 8.dp)
        ) {
            if (dayLessons.isEmpty()) {
                item {
                    Text(
                        text = "Занятий нет",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(dayLessons, key = { it.id }) { lesson ->
                    LessonRow(
                        lesson = lesson,
                        onClick = { onEditLesson(lesson.id) }
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(days.size) { index ->
                val day = days[index]
                FilterChip(
                    selected = index == selectedDayIndex,
                    onClick = { selectedDayIndex = index },
                    label = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
                            Text(
                                text = day.dayOfMonth.toString(),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors()
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { viewModel.setWeekOffset(weekOffset - 1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Предыдущая неделя")
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${days.first().format(shortFmt)} – ${days.last().format(shortFmt)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (upper) "Верхняя неделя" else "Нижняя неделя",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = { viewModel.setWeekOffset(weekOffset + 1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Следующая неделя")
            }
        }
    }
}

private fun startOfWeek(date: LocalDate, weekOffset: Int): LocalDate {
    val offset = java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
    val thisMonday = date.with(offset)
    return thisMonday.plusWeeks(weekOffset.toLong())
}

private val shortFmt = java.time.format.DateTimeFormatter.ofPattern("dd.MM")
