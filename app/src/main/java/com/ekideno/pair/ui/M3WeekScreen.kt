package com.ekideno.pair.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.domain.ScheduleManager
import com.ekideno.pair.domain.WeekHelper
import com.ekideno.pair.ui.theme.amoledOutline
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Material 3 presentation of the «Неделя» tab. Reuses the same schedule
 * computations and [ScheduleViewModel] as the classic [WeekScreen]; only the
 * day-chip, header, and week-navigation visuals are restyled for M3.
 */
@Composable
fun M3WeekScreen(
    viewModel: ScheduleViewModel,
    onOpenLesson: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val weekOffset by viewModel.weekOffset.collectAsState()

    val monday = startOfWeek(LocalDate.now(), weekOffset)
    val days = (0..4).map { monday.plusDays(it.toLong()) }
    val today = LocalDate.now()
    val onHaptic = rememberHapticConfirm()

    val weekDays = days.map { day -> ScheduleManager.lessonsForDay(state.lessons, day) }

    var focusedDay by remember { mutableStateOf<LocalDate?>(null) }

    // Label follows the displayed week (monday), not today, so paging to the
    // previous/next week flips upper/lower together with the lessons shown.
    val upper = WeekHelper.isUpperWeek(monday)

    Column(modifier = Modifier.fillMaxSize()) {
        // Day chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            days.forEach { day ->
                M3DayChip(
                    day = day,
                    isToday = day == today,
                    focused = day == focusedDay,
                    onClick = {
                        onHaptic()
                        focusedDay = if (focusedDay == day) null else day
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Week range + week navigation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                onHaptic()
                viewModel.setWeekOffset(weekOffset - 1)
            }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Предыдущая неделя")
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = {
                            onHaptic()
                            focusedDay = null
                            if (weekOffset != 0) viewModel.setWeekOffset(0)
                        }
                    ),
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
            IconButton(onClick = {
                onHaptic()
                viewModel.setWeekOffset(weekOffset + 1)
            }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Следующая неделя")
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AnimatedContent(
                targetState = focusedDay,
                label = "m3weekContent"
            ) { focused ->
                if (focused == null) {
                    M3FullWeekList(
                        days = days,
                        weekDays = weekDays,
                        today = today,
                        onOpenLesson = onOpenLesson
                    )
                } else {
                    val dayIndex = days.indexOf(focused)
                    M3SingleDayList(
                        day = focused,
                        lessons = weekDays.getOrElse(dayIndex) { emptyList() },
                        today = today,
                        onOpenLesson = onOpenLesson
                    )
                }
            }
        }
    }
}

@Composable
private fun M3FullWeekList(
    days: List<LocalDate>,
    weekDays: List<List<Lesson>>,
    today: LocalDate,
    onOpenLesson: (Long) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
        weekDays.forEachIndexed { index, dayLessons ->
            item(key = "day-$index") {
                M3DayHeader(day = days[index], isToday = days[index] == today)
            }
            if (dayLessons.isEmpty()) {
                item(key = "empty-$index") {
                    Text(
                        text = "Занятий нет",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(dayLessons, key = { "lesson-${it.id}" }) { lesson ->
                    M3LessonRow(
                        lesson = lesson,
                        onClick = { onOpenLesson(lesson.id) }
                    )
                }
            }
            item(key = "divider-$index") {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}

@Composable
private fun M3SingleDayList(
    day: LocalDate,
    lessons: List<Lesson>,
    today: LocalDate,
    onOpenLesson: (Long) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
        item(key = "day") {
            M3DayHeader(day = day, isToday = day == today)
        }
        if (lessons.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = "Занятий нет",
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(lessons, key = { "lesson-${it.id}" }) { lesson ->
                M3LessonRow(
                    lesson = lesson,
                    onClick = { onOpenLesson(lesson.id) }
                )
            }
        }
    }
}

@Composable
private fun M3DayHeader(day: LocalDate, isToday: Boolean) {
    val datePart = buildString {
        append(day.dayOfMonth)
        append(" ")
        append(day.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).lowercase(Locale.getDefault()))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = day.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
                    .replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isToday) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = datePart,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (isToday) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "Сегодня",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun M3DayChip(
    day: LocalDate,
    isToday: Boolean,
    focused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container by animateColorAsState(
        targetValue = when {
            focused -> MaterialTheme.colorScheme.primary
            isToday -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        label = "m3DayChipContainer"
    )
    val content by animateColorAsState(
        targetValue = when {
            focused -> MaterialTheme.colorScheme.onPrimary
            isToday -> MaterialTheme.colorScheme.onSecondaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "m3DayChipContent"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .then(if (!focused) Modifier.amoledOutline(RoundedCornerShape(16.dp)) else Modifier)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()).uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = content.copy(alpha = 0.8f)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = day.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = content
        )
    }
}

private fun startOfWeek(date: LocalDate, weekOffset: Int): LocalDate {
    val offset = java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
    val thisMonday = date.with(offset)
    return thisMonday.plusWeeks(weekOffset.toLong())
}

private val shortFmt = java.time.format.DateTimeFormatter.ofPattern("dd.MM")