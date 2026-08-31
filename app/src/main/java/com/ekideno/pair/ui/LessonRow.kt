package com.ekideno.pair.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.domain.PairSlots
import java.time.format.DateTimeFormatter

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LessonRow(
    lesson: Lesson,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    statusPrefix: String? = null,
    dimmed: Boolean = false,
    showPulse: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: () -> Unit = {}
) {
    val dimAlpha = if (dimmed) 0.42f else 1f
    val onTap = rememberHaptic(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
    val rowModifier = if (onClick != null) {
        modifier.fillMaxWidth().combinedClickable(
            onClick = { onTap(); onClick() },
            onLongClick = onLongClick
        )
    } else {
        modifier.fillMaxWidth()
    }
    val pairNumber = PairSlots.slotFor(lesson.startTime, lesson.endTime)
    Row(
        modifier = rowModifier
            .alpha(dimAlpha)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TimelineColumn(lesson, pairNumber, accent)
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            if (lesson.type.label.isNotBlank()) {
                Text(
                    text = lesson.type.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier
                        .background(accent.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .padding(bottom = 4.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                statusPrefix?.let {
                    Text(
                        text = it,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = lesson.subject,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (dimmed) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
            }
            val meta = listOfNotNull(
                lesson.room?.let { "Ауд. $it" },
                lesson.teacher
            ).joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (showPulse) {
            PulsingDot()
        }
    }
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (dimmed) 0.25f else 0.4f)
    )
}

@Composable
private fun TimelineColumn(lesson: Lesson, pairNumber: Int?, accent: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = timeFmt.format(lesson.startTime),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            pairNumber?.let {
                Text(
                    text = it.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .width(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(32.dp)
                    .background(accent, RoundedCornerShape(3.dp))
            )
        }
        Text(
            text = timeFmt.format(lesson.endTime),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/**
 * Animated Material 3 accent shape: a continuously pulsing dot that draws the eye
 * to the currently running lesson.
 */
@Composable
private fun PulsingDot() {
    val transition = rememberInfiniteTransition(label = "pulse")
    val scale by transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val alpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    Box(
        modifier = Modifier
            .padding(start = 12.dp)
            .size(12.dp)
            .graphicsLayer {
                this.scaleX = scale
                this.scaleY = scale
                this.alpha = alpha
            }
            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
    )
}