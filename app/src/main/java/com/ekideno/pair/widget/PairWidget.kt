@file:OptIn(ExperimentalGlanceApi::class)

package com.ekideno.pair.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ExperimentalGlanceApi
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProviders
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.ekideno.pair.MainActivity
import com.ekideno.pair.ScheduleApplication
import com.ekideno.pair.data.lesson.LessonRepository
import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.data.prefs.AppearancePrefs
import com.ekideno.pair.domain.ScheduleManager
import com.ekideno.pair.domain.WeekHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalTime

private enum class WidgetKind { SMALL, LARGE }

/** Маленький виджет 2×1: текущая или ближайшая пара. */
class PairWidgetSmall : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideWidget(context, id, WidgetKind.SMALL)
    }
}

/** Большой виджет 3×2: таймлайн дня, который сам следует за текущей парой. */
class PairWidgetLarge : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideWidget(context, id, WidgetKind.LARGE)
    }
}

private suspend fun GlanceAppWidget.provideWidget(context: Context, id: GlanceId, kind: WidgetKind) {
    LessonRepository.init(context)
    val appearance = resolveAppearance(context)
    val useDynamic = PairWidgetTheme.useDynamicColors(appearance)
    val palette = if (useDynamic) {
        null
    } else {
        PairWidgetTheme.palette(appearance, PairWidgetTheme.resolveDark(appearance, context))
    }
    val state = buildState(context)

    provideContent {
        if (useDynamic) {
            GlanceTheme {
                WidgetRoot(state, palette = null, kind = kind)
            }
        } else {
            GlanceTheme(colors = palette!!.providers) {
                WidgetRoot(state, palette = palette, kind = kind)
            }
        }
    }
}

private suspend fun resolveAppearance(context: Context): AppearancePrefs {
    val settings = (context.applicationContext as? ScheduleApplication)
        ?.appearanceSettings
        ?: return AppearancePrefs()
    return runCatching { settings.settings.first() }.getOrDefault(AppearancePrefs())
}

private suspend fun buildState(context: Context): PairWidgetState {
    val now = LocalTime.now()
    val lessons = withContext(Dispatchers.IO) {
        runCatching { LessonRepository.getAll() }.getOrDefault(emptyList())
    }
    val dayLessons = ScheduleManager.lessonsForDay(lessons, LocalDate.now())
    val snapshot = ScheduleManager.snapshot(dayLessons, now)
    return PairWidgetState.from(snapshot, dayLessons, now)
}

@Composable
private fun WidgetRoot(
    state: PairWidgetState,
    palette: PairWidgetPalette?,
    kind: WidgetKind
) {
    val onMain = actionStartActivity(intent = mainIntent(LocalContext.current))
    when (kind) {
        WidgetKind.SMALL -> SmallWidget(state, palette, onMain)
        WidgetKind.LARGE -> LargeWidget(state, palette, onMain)
    }
}

// ---------------------------------------------------------------- Card

@Composable
private fun cardColor(palette: PairWidgetPalette?): ColorProvider =
    palette?.surfaceContainer ?: GlanceTheme.colors.surfaceVariant

/** Track of the progress bar: a neutral onSurface@35% (like the notification bar),
 *  clearly visible against the card and distinct from the primary fill. */
@Composable
private fun trackColor(palette: PairWidgetPalette?): ColorProvider =
    palette?.progressTrack ?: GlanceTheme.colors.onSurfaceVariant

// ---------------------------------------------------------------- Small (2×1)

@Composable
private fun SmallWidget(
    state: PairWidgetState,
    palette: PairWidgetPalette?,
    onMain: Action
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .background(cardColor(palette))
                .cornerRadius(14.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .semantics { contentDescription = "Виджет Pair. Открыть приложение" }
                .clickable(onMain)
        ) {
            val colors = GlanceTheme.colors
            when (state.mode) {
                WidgetMode.CURRENT -> state.currentLesson?.let { lesson ->
                    SmallHeaderLine(colors, "Сейчас · ${range(lesson)}")
                    Spacer(GlanceModifier.height(2.dp))
                    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                        Text(
                            text = lesson.subject,
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.onSurface),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Spacer(GlanceModifier.width(8.dp))
                        state.remainingMinutes?.let {
                            Text(
                                text = "$it мин",
                                style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.primary),
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(GlanceModifier.height(4.dp))
                    ProgressBar(state.progress ?: 0f, colors, palette, height = 7.dp)
                }
                WidgetMode.BREAK -> state.nextLesson?.let { lesson ->
                    SmallHeaderLine(colors, "Перерыв · до ${PairWidgetState.formatTime(lesson.startTime)}")
                    Spacer(GlanceModifier.height(2.dp))
                    SmallTitle(colors, lesson.subject)
                }
                WidgetMode.NEXT -> state.nextLesson?.let { lesson ->
                    SmallHeaderLine(colors, "Следующая · ${range(lesson)}")
                    Spacer(GlanceModifier.height(2.dp))
                    SmallTitle(colors, lesson.subject)
                }
                WidgetMode.FINISHED -> SmallFinished(colors)
            }
        }
    }
}

@Composable
private fun SmallHeaderLine(colors: ColorProviders, text: String) {
    Text(
        text = text,
        style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, color = colors.primary),
        maxLines = 1,
        modifier = GlanceModifier.fillMaxWidth()
    )
}

@Composable
private fun SmallTitle(colors: ColorProviders, subject: String) {
    Text(
        text = subject,
        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.onSurface),
        maxLines = 1,
        modifier = GlanceModifier.fillMaxWidth()
    )
}

@Composable
private fun SmallFinished(colors: ColorProviders) {
    Text(
        text = "На сегодня пар нет",
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.onSurface),
        maxLines = 1,
        modifier = GlanceModifier.fillMaxWidth()
    )
}

// ---------------------------------------------------------------- Large (3×2 timeline)

@Composable
private fun LargeWidget(
    state: PairWidgetState,
    palette: PairWidgetPalette?,
    onMain: Action
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(8.dp)
            .background(cardColor(palette))
            .cornerRadius(14.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .semantics { contentDescription = "Виджет Pair. Расписание на день. Открыть приложение" }
            .clickable(onMain)
    ) {
        val colors = GlanceTheme.colors

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = "Сегодня",
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
            )
            Spacer(GlanceModifier.defaultWeight())
            Text(
                text = if (WeekHelper.isUpperWeek(LocalDate.now())) "Верхняя неделя" else "Нижняя неделя",
                style = TextStyle(fontSize = 9.sp, color = colors.onSurfaceVariant),
                maxLines = 1
            )
        }
        Spacer(GlanceModifier.height(3.dp))

        if (state.dayLessons.isEmpty()) {
            Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                SmallFinished(colors)
            }
        } else {
            val lessons = state.dayLessons
            val currentIndex = lessons.indexOfFirst { it.id == state.currentLesson?.id }
            val start = when {
                currentIndex <= 0 -> 0
                else -> currentIndex - 1
            }
            // The timeline window follows the current pair: already passed pairs
            // (except one for context) fall out of view as the day progresses.
            val window = lessons.drop(start)
            val visible = window.take(MAX_TIMELINE_ROWS)
            val cutUpcoming = window.size - visible.size

            visible.forEach { lesson ->
                TimelineRow(
                    lesson = lesson,
                    status = state.lessonStatus(lesson),
                    remainingMinutes = if (state.currentLesson?.id == lesson.id) state.remainingMinutes else null,
                    colors = colors,
                    isLast = lesson == visible.last()
                )
            }
            if (cutUpcoming > 0) {
                Spacer(GlanceModifier.height(2.dp))
                Text(
                    text = "Ещё $cutUpcoming пар впереди",
                    style = TextStyle(fontSize = 9.sp, color = colors.onSurfaceVariant),
                    maxLines = 1,
                    modifier = GlanceModifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TimelineRow(
    lesson: Lesson,
    status: WidgetLessonStatus,
    remainingMinutes: Long?,
    colors: ColorProviders,
    isLast: Boolean
) {
    val current = status == WidgetLessonStatus.CURRENT
    val lineColor = colors.outline

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(24.dp),
        verticalAlignment = Alignment.Vertical.CenterVertically
    ) {
        // Marker: vertical connector with the dot in the middle (all rows aligned).
        Column(
            modifier = GlanceModifier
                .height(24.dp)
                .width(12.dp),
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
        ) {
            if (!isLast) {
                Box(modifier = GlanceModifier.width(2.dp).height(7.dp).background(lineColor)) {}
                Spacer(GlanceModifier.height(2.dp))
            }
            Box(
                modifier = GlanceModifier
                    .width(6.dp)
                    .height(6.dp)
                    .background(if (current) colors.primary else lineColor)
                    .cornerRadius(3.dp)
            ) {}
            if (!isLast) {
                Spacer(GlanceModifier.height(2.dp))
                Box(modifier = GlanceModifier.width(2.dp).height(7.dp).background(lineColor)) {}
            } else {
                Spacer(GlanceModifier.height(9.dp))
            }
        }
        Spacer(GlanceModifier.width(6.dp))
        Text(
            text = PairWidgetState.formatTime(lesson.startTime),
            style = TextStyle(fontSize = 10.sp, color = if (current) colors.primary else colors.onSurfaceVariant),
            modifier = GlanceModifier.width(34.dp)
        )
        Spacer(GlanceModifier.width(4.dp))
        Text(
            text = lesson.subject,
            style = TextStyle(
                fontSize = 12.sp,
                fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                color = if (current) colors.onSurface else colors.onSurfaceVariant
            ),
            maxLines = 1,
            modifier = GlanceModifier.defaultWeight()
        )
        if (status != WidgetLessonStatus.PASSED) {
            val room = lesson.room?.let { "Ауд. $it" }
            val meta = when {
                current -> listOfNotNull(room, remainingMinutes?.let { "$it мин" }).joinToString(" · ")
                else -> room ?: lesson.teacher
            }
            if (meta != null) {
                Spacer(GlanceModifier.width(6.dp))
                Text(
                    text = meta,
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = if (current) FontWeight.Bold else FontWeight.Normal,
                        color = if (current) colors.primary else colors.onSurfaceVariant
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Shared

private fun range(lesson: Lesson): String =
    "${PairWidgetState.formatTime(lesson.startTime)} — ${PairWidgetState.formatTime(lesson.endTime)}"

@Composable
private fun ProgressBar(
    progress: Float,
    colors: ColorProviders,
    palette: PairWidgetPalette?,
    height: androidx.compose.ui.unit.Dp,
    modifier: GlanceModifier = GlanceModifier
) {
    LinearProgressIndicator(
        progress = progress.coerceIn(0f, 1f),
        color = palette?.progressFill ?: colors.primary,
        backgroundColor = trackColor(palette),
        modifier = modifier.fillMaxWidth().height(height)
    )
}

private fun mainIntent(context: Context): Intent = Intent(context, MainActivity::class.java).apply {
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
}

private const val MAX_TIMELINE_ROWS = 3