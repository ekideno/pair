package com.ekideno.pair.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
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

/**
 * Material 3 presentation of the «Сегодня» tab. Reuses the same
 * [ScheduleManager] snapshot and UI state as the classic [TodayScreen]; only the
 * visual hierarchy differs: a large headline date, surface-container cards for
 * the current/next lesson, and a clean list with M3 typography.
 */
@Composable
fun M3TodayScreen(
    viewModel: ScheduleViewModel,
    onOpenLesson: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val today = state.today
    val dayLessons = ScheduleManager.lessonsForDay(state.lessons, today)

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
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (dayLessons.isEmpty()) {
                item { M3EmptyState(text = "На сегодня занятий нет") }
            } else {
                when (state.snapshot.state) {
                    LessonState.CURRENT_LESSON -> {
                        state.snapshot.currentLesson?.let { lesson ->
                            item { M3CurrentLessonCard(lesson, state.snapshot, onOpenLesson) }
                        }
                        state.snapshot.nextLesson?.let { next ->
                            item { M3NextLessonCard(next, onOpenLesson = onOpenLesson) }
                        }
                    }
                    else -> {
                        if (state.snapshot.inBreak) {
                            state.snapshot.nextLesson?.let { next ->
                                item { M3BreakCard(next, state.snapshot, onOpenLesson) }
                                item { M3NextLessonCard(next, upcoming = true, onOpenLesson = onOpenLesson) }
                            }
                        } else {
                            state.snapshot.nextLesson?.let { next ->
                                item { M3NextLessonCard(next, upcoming = true, onOpenLesson = onOpenLesson) }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Сегодня",
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                items(dayLessons, key = { it.id }) { lesson ->
                    val current = isCurrent(state.snapshot, lesson)
                    M3LessonRow(
                        lesson = lesson,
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
private fun M3EmptyState(text: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun M3CurrentLessonCard(lesson: Lesson, snapshot: LessonSnapshot, onOpenLesson: (Long) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenLesson(lesson.id) },
        shape = RoundedCornerShape(24.dp),
        border = amoledCardBorder(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Сейчас",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = lesson.subject,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            val meta = listOfNotNull(
                lesson.room?.let { "Ауд. $it" },
                lesson.teacher
            ).joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                )
            }
            Spacer(Modifier.height(16.dp))
            LessonTimeRange(lesson.startTime, lesson.endTime)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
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
private fun M3BreakCard(lesson: Lesson, snapshot: LessonSnapshot, onOpenLesson: (Long) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenLesson(lesson.id) },
        shape = RoundedCornerShape(24.dp),
        border = amoledCardBorder(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Перерыв",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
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
private fun M3NextLessonCard(lesson: Lesson, upcoming: Boolean = false, onOpenLesson: (Long) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenLesson(lesson.id) },
        shape = RoundedCornerShape(20.dp),
        border = amoledCardBorder(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        )
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = if (upcoming) "Следующая" else "Далее",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = lesson.subject,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            val meta = listOfNotNull(
                "${timeFmt.format(lesson.startTime)} – ${timeFmt.format(lesson.endTime)}",
                lesson.room?.let { "Ауд. $it" },
                lesson.teacher
            ).joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Material 3 lesson row: number + subject on the left, time range and meta below,
 * a vertical accent bar marking the timeline. Replaces the classic timeline column
 * with a cleaner M3 layout while keeping the same tap/long-press contract.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun M3LessonRow(
    lesson: Lesson,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    showPulse: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: () -> Unit = {}
) {
    val onTap = rememberHaptic(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
    val rowModifier = if (onClick != null) {
        modifier.fillMaxWidth().combinedClickable(
            onClick = { onTap(); onClick() },
            onLongClick = onLongClick
        )
    } else {
        modifier.fillMaxWidth()
    }

    Row(
        modifier = rowModifier.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(48.dp)
                .background(
                    color = if (dimmed) MaterialTheme.colorScheme.outlineVariant
                    else MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(2.dp)
                )
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp)
        ) {
            val prefix = PairSlotPrefix(lesson)
            Text(
                text = prefix?.let { "$it · ${lesson.subject}" } ?: lesson.subject,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (dimmed) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface
            )
            val meta = listOfNotNull(
                "${timeFmt.format(lesson.startTime)} – ${timeFmt.format(lesson.endTime)}",
                lesson.type.label,
                lesson.room?.let { "Ауд. $it" },
                lesson.teacher
            ).joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (showPulse) {
            M3PulsingDot()
        }
    }
}

@Composable
private fun PairSlotPrefix(lesson: Lesson): String? =
    com.ekideno.pair.domain.PairSlots.slotFor(lesson.startTime, lesson.endTime)?.let { "Пара $it" }

@Composable
private fun M3PulsingDot() {
    val transition = rememberInfiniteTransition(label = "m3pulse")
    val scale by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "m3pulseScale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "m3pulseAlpha"
    )
    Box(
        modifier = Modifier
            .padding(start = 12.dp)
            .size(12.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
    )
}