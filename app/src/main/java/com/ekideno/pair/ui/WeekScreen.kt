package com.ekideno.pair.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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

@Composable
fun WeekScreen(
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

    // null = full week; otherwise only that day is shown.
    var focusedDay by remember { mutableStateOf<LocalDate?>(null) }

    // Any user-initiated drag on the list restores the full week.
    val restoreOnDrag = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.Drag && available.y != 0f) {
                    focusedDay = null
                }
                return Offset.Zero
            }
        }
    }

    // Label follows the displayed week (monday), not today, so paging to the
    // previous/next week flips upper/lower together with the lessons shown.
    val upper = WeekHelper.isUpperWeek(monday)

    // Horizontal swipe switches the focused day (alternative to tapping the chips).
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 56.dp.toPx() }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    fun switchDay(direction: Int) {
        val base = days.indexOf(focusedDay).let { if (it in 0..days.lastIndex) it else days.indexOf(today) }
        val target = (base + direction).coerceIn(0, days.lastIndex)
        if (target != base) {
            onHaptic()
            focusedDay = days[target]
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .nestedScroll(restoreOnDrag)
        ) {
            AnimatedContent(
                targetState = focusedDay,
                label = "weekContent"
            ) { focused ->
                if (focused == null) {
                    FullWeekList(
                        days = days,
                        weekDays = weekDays,
                        today = today,
                        onOpenLesson = onOpenLesson
                    )
                } else {
                    val dayIndex = days.indexOf(focused)
                    SingleDayList(
                        day = focused,
                        lessons = weekDays.getOrElse(dayIndex) { emptyList() },
                        today = today,
                        onOpenLesson = onOpenLesson
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .pointerInput(days) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccum += dragAmount
                            when {
                                dragAccum > swipeThresholdPx -> {
                                    switchDay(1)
                                    dragAccum = 0f
                                }
                                dragAccum < -swipeThresholdPx -> {
                                    switchDay(-1)
                                    dragAccum = 0f
                                }
                            }
                        },
                        onDragEnd = { dragAccum = 0f },
                        onDragCancel = { dragAccum = 0f }
                    )
                },
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            days.forEach { day ->
                DayButton(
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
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
    }
}

@Composable
private fun FullWeekList(
    days: List<LocalDate>,
    weekDays: List<List<Lesson>>,
    today: LocalDate,
    onOpenLesson: (Long) -> Unit
) {
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = 8.dp)
    ) {
        weekDays.forEachIndexed { index, dayLessons ->
            item(key = "day-$index") {
                DayHeader(day = days[index], isToday = days[index] == today)
            }
            if (dayLessons.isEmpty()) {
                item(key = "empty-$index") {
                    Text(
                        text = "Занятий нет",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(dayLessons, key = { "lesson-${it.id}" }) { lesson ->
                    LessonRow(
                        lesson = lesson,
                        onClick = { onOpenLesson(lesson.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SingleDayList(
    day: LocalDate,
    lessons: List<Lesson>,
    today: LocalDate,
    onOpenLesson: (Long) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(bottom = 8.dp)) {
        item(key = "day") {
            DayHeader(day = day, isToday = day == today)
        }
        if (lessons.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = "Занятий нет",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(lessons, key = { "lesson-${it.id}" }) { lesson ->
                LessonRow(
                    lesson = lesson,
                    onClick = { onOpenLesson(lesson.id) }
                )
            }
        }
    }
}

@Composable
private fun DayHeader(day: LocalDate, isToday: Boolean) {
    val datePart = buildString {
        append(day.dayOfMonth)
        append(" ")
        append(day.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).lowercase(Locale.getDefault()))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
                style = MaterialTheme.typography.bodySmall,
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
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun DayButton(
    day: LocalDate,
    isToday: Boolean,
    focused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val container by animateColorAsState(
        targetValue = when {
            focused -> MaterialTheme.colorScheme.primary
            isToday -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
        },
        label = "dayButtonContainer"
    )
    val accent by animateColorAsState(
        targetValue = when {
            focused -> MaterialTheme.colorScheme.onPrimary
            isToday -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "dayButtonAccent"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .then(if (!focused) Modifier.amoledOutline(RoundedCornerShape(14.dp)) else Modifier)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color = if (focused || isToday) accent.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = day.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                color = accent
            )
        }
    }
}

private fun startOfWeek(date: LocalDate, weekOffset: Int): LocalDate {
    val offset = java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
    val thisMonday = date.with(offset)
    return thisMonday.plusWeeks(weekOffset.toLong())
}

private val shortFmt = java.time.format.DateTimeFormatter.ofPattern("dd.MM")