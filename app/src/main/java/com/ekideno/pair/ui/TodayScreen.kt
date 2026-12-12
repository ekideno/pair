package com.ekideno.pair.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.domain.LessonSnapshot
import com.ekideno.pair.domain.LessonState
import com.ekideno.pair.domain.ScheduleManager
import com.ekideno.pair.ui.theme.amoledCardBorder
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun TodayScreen(
    viewModel: ScheduleViewModel,
    onOpenLesson: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val today = state.today
    val dayLessons = ScheduleManager.lessonsForDay(state.lessons, today)
    val allFinished = dayLessons.isNotEmpty() && state.snapshot.state == LessonState.NEXT_LESSON

    val tomorrow = today.plusDays(1)
    val tomorrowLessons = ScheduleManager.lessonsForDay(state.lessons, tomorrow)

    val dateHeader = buildString {
        append(today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault()).replaceFirstChar { it.uppercase() })
        append(", ")
        append(today.dayOfMonth)
        append(" ")
        append(today.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).lowercase(Locale.getDefault()))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = dateHeader,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            if (dayLessons.isEmpty()) {
                item {
                    Text(
                        text = "На сегодня занятий нет",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (allFinished) {
                item { FinishedCard() }
                if (tomorrowLessons.isNotEmpty()) {
                    val tomorrowDate = buildString {
                        append(tomorrow.dayOfMonth)
                        append(" ")
                        append(tomorrow.month.getDisplayName(TextStyle.FULL, Locale.getDefault()).lowercase(Locale.getDefault()))
                    }
                    item {
                        Text(
                            text = "Завтра, $tomorrowDate",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    items(tomorrowLessons, key = { it.id }) { lesson ->
                        LessonRow(
                            lesson = lesson,
                            accent = MaterialTheme.colorScheme.onSurfaceVariant,
                            dimmed = true,
                            showPulse = false,
                            onClick = { onOpenLesson(lesson.id) }
                        )
                    }
                }
            } else {
                when (state.snapshot.state) {
                    LessonState.CURRENT_LESSON -> {
                        state.snapshot.currentLesson?.let { lesson ->
                            item { CurrentLessonCard(lesson, state.snapshot, onOpenLesson) }
                        }
                        state.snapshot.nextLesson?.let { next ->
                            item { NextLessonCard(next, onClick = onOpenLesson) }
                        }
                    }
                    else -> {
                        if (state.snapshot.inBreak) {
                            state.snapshot.nextLesson?.let { next ->
                                item { BreakCard(next, state.snapshot, onOpenLesson) }
                                item { NextLessonCard(next, upcoming = true, onClick = onOpenLesson) }
                            }
                        } else {
                            state.snapshot.nextLesson?.let { next ->
                                item { NextLessonCard(next, upcoming = true, onClick = onOpenLesson) }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Сегодня",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                items(dayLessons, key = { it.id }) { lesson ->
                    val current = isCurrent(state.snapshot, lesson)
                    LessonRow(
                        lesson = lesson,
                        accent = if (current) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        dimmed = !current,
                        showPulse = current,
                        onClick = { onOpenLesson(lesson.id) }
                    )
                }
            }
        }
    }
}

private fun isCurrent(s: LessonSnapshot, lesson: Lesson): Boolean =
    s.state == LessonState.CURRENT_LESSON && s.currentLesson?.id == lesson.id

@Composable
private fun CurrentLessonCard(lesson: Lesson, snapshot: LessonSnapshot, onClick: (Long) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onClick(lesson.id) },
        shape = RoundedCornerShape(16.dp),
        border = amoledCardBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Сейчас",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = lesson.subject,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            val meta = listOfNotNull(
                lesson.room?.let { "Ауд. $it" },
                lesson.teacher
            ).joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(12.dp))
            LessonTimeRange(lesson.startTime, lesson.endTime)
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                LessonProgressBar(
                    progress = snapshot.progress,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "${(snapshot.progress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Осталось ${snapshot.minutesRemaining} мин",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BreakCard(lesson: Lesson, snapshot: LessonSnapshot, onClick: (Long) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onClick(lesson.id) },
        shape = RoundedCornerShape(16.dp),
        border = amoledCardBorder()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Перерыв",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(12.dp))
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                LessonProgressBar(
                    progress = snapshot.breakProgress,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "${(snapshot.breakProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Осталось ${snapshot.minutesUntilNext} мин до пары в ${timeFmt.format(lesson.startTime)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NextLessonCard(lesson: Lesson, upcoming: Boolean = false, onClick: ((Long) -> Unit)? = null) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .then(if (onClick != null) Modifier.clickable { onClick(lesson.id) } else Modifier),
        shape = RoundedCornerShape(16.dp),
        border = amoledCardBorder(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (upcoming) "Следующая" else "Далее",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = lesson.subject,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            val meta = listOfNotNull(
                "${timeFmt.format(lesson.startTime)} – ${timeFmt.format(lesson.endTime)}",
                lesson.room?.let { "Ауд. $it" },
                lesson.teacher
            ).joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FinishedCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        border = amoledCardBorder(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Все пары на сегодня закончились",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
