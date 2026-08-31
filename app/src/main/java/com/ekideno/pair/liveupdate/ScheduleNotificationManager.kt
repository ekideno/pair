package com.ekideno.pair.liveupdate

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ekideno.pair.MainActivity
import com.ekideno.pair.R
import com.ekideno.pair.ScheduleApplication
import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.data.prefs.AppearancePrefs
import com.ekideno.pair.data.prefs.NotificationViewMode
import com.ekideno.pair.data.prefs.SegmentsStyle
import com.ekideno.pair.data.prefs.UserPrefs
import com.ekideno.pair.domain.DayTimeline
import com.ekideno.pair.domain.LessonSnapshot
import com.ekideno.pair.domain.LessonState
import com.ekideno.pair.domain.ScheduleManager
import com.ekideno.pair.domain.TimelineSegment
import com.ekideno.pair.domain.TimelineSegmentKind
import com.ekideno.pair.receiver.ScheduleAlarmReceiver
import com.ekideno.pair.ui.theme.ThemeColorCache
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object ScheduleNotificationManager {

    const val CHANNEL_ID = "pair_live_updates"
    private const val REMINDER_CHANNEL_ID = "pair_reminders"
    const val NOTIFICATION_ID = 1001
    private const val REMINDER_NOTIFICATION_ID = 1002
    const val ACTION_TOGGLE_VIEW = "com.ekideno.pair.action.TOGGLE_NOTIFICATION_VIEW"
    const val ACTION_REMIND = "com.ekideno.pair.action.REMIND"

    private const val REQUEST_TOGGLE = 7001

    private val clockFmt = DateTimeFormatter.ofPattern("HH:mm")

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Расписание Live Updates",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Текущая пара, перерывы и прогресс дня"
        }
        manager.createNotificationChannel(channel)

        val reminderChannel = NotificationChannel(
            REMINDER_CHANNEL_ID,
            "Напоминания о парах",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Уведомление за 5 минут до начала пары"
        }
        manager.createNotificationChannel(reminderChannel)
    }

    fun hasPermission(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /**
     * Routes the post based on the current schedule state and the user-selected
     * notification view mode (current pair / whole day).
     */
    fun show(context: Context, dayLessons: List<Lesson>, snapshot: LessonSnapshot) {
        val mode = UserPrefs.notificationViewMode(context)
        val now = LocalTime.now()

        val currentLesson = snapshot.currentLesson
        when {
            snapshot.state == LessonState.CURRENT_LESSON && currentLesson != null -> {
                if (mode == NotificationViewMode.DAY) {
                    showDay(context, dayLessons, now)
                } else {
                    showCurrentLesson(
                        context,
                        lesson = currentLesson,
                        progress = snapshot.progress,
                        minutesRemaining = snapshot.minutesRemaining
                    )
                }
            }
            snapshot.inBreak -> {
                if (mode == NotificationViewMode.DAY) {
                    showDay(context, dayLessons, now)
                } else if (UserPrefs.showBreaks(context)) {
                    showBreak(context, snapshot)
                } else {
                    cancel(context)
                }
            }
            else -> cancel(context)
        }
    }

    private fun showCurrentLesson(
        context: Context,
        lesson: Lesson,
        progress: Float,
        minutesRemaining: Long
    ) {
        val trendActionLabel = if (UserPrefs.notificationViewMode(context) == NotificationViewMode.CURRENT) {
            "Весь день"
        } else {
            "Текущая пара"
        }
        val room = lesson.room?.let { "Ауд. $it" }
        val text = listOfNotNull(
            room,
            "Осталось ${minutesRemaining} мин"
        ).joinToString(" · ")

        val notification = buildNotification(
            context = context,
            title = lesson.subject,
            text = text,
            percent = (progress * 100).toInt().coerceIn(0, 100),
            indeterminate = false,
            endMillis = localMillis(lesson.endTime),
            criticalText = "${minutesRemaining} мин",
            actionLabel = trendActionLabel
        )
        manager(context).notify(NOTIFICATION_ID, notification)
    }

    private fun showBreak(context: Context, snapshot: LessonSnapshot) {
        val trendActionLabel = if (UserPrefs.notificationViewMode(context) == NotificationViewMode.CURRENT) {
            "Весь день"
        } else {
            "Текущая пара"
        }
        val start = snapshot.nextLesson?.startTime ?: return
        val text = "Перерыв · Осталось ${snapshot.minutesUntilNext} мин до начала пары"

        val notification = buildNotification(
            context = context,
            title = "Перерыв",
            text = text,
            percent = (snapshot.breakProgress * 100).toInt().coerceIn(0, 100),
            indeterminate = false,
            endMillis = localMillis(start),
            criticalText = "до пары ${snapshot.minutesUntilNext} мин",
            actionLabel = trendActionLabel
        )
        manager(context).notify(NOTIFICATION_ID, notification)
    }

    private fun showDay(context: Context, dayLessons: List<Lesson>, now: LocalTime) {
        val actionLabel = if (UserPrefs.notificationViewMode(context) == NotificationViewMode.DAY) {
            "Текущая пара"
        } else {
            "Весь день"
        }
        val timeline = ScheduleManager.buildDayTimeline(dayLessons, now)
        val current = timeline.currentSegment() ?: return
        val summary = when (current.kind) {
            TimelineSegmentKind.LESSON -> {
                val room = current.lesson?.room?.let { "· ауд. $it" }.orEmpty()
                "${current.lesson?.subject.orEmpty()}$room · до ${clockFmt.format(current.end)}"
            }
            TimelineSegmentKind.BREAK -> "Перерыв · до ${clockFmt.format(current.end)}"
        }

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            dayLiveNotification(context, timeline, summary, actionLabel, themePrimaryArgb(context))
        } else {
            val bar = dayBar(timeline)
            dayNotification(
                context = context,
                text = bar,
                bigText = "$bar\n$summary",
                endMillis = localMillis(timeline.end),
                actionLabel = actionLabel
            )
        }
        manager(context).notify(NOTIFICATION_ID, notification)
    }

    /**
     * Live-update day view (API 36+): a [Notification.ProgressStyle] bar made
     * of equal lesson segments in the theme accent color. Every pair takes an
     * identical share of the bar regardless of its real duration, so N lessons
     * render exactly N equal sections (e.g. 5 pairs → five 20% segments).
     * Breaks are not drawn at all. With [Notification.ProgressStyle.setStyledByProgress]
     * the passed part renders at full height and the upcoming part is faded/thinner.
     * Depending on [SegmentsStyle] the lesson blocks are either separated by plain
     * gaps (GAPS) or by small square markers drawn as progress points (POINTS).
     */
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun dayLiveNotification(
        context: Context,
        timeline: DayTimeline,
        summary: String,
        actionLabel: String,
        lessonColor: Int
    ): Notification {
        val lessons = timeline.segments.filter { segment ->
            segment.kind == TimelineSegmentKind.LESSON && minutesBetween(segment.start, segment.end) > 0
        }
        if (lessons.isEmpty()) {
            return dayNotification(
                context = context,
                text = summary,
                bigText = summary,
                endMillis = localMillis(timeline.end),
                actionLabel = actionLabel
            )
        }

        val unit = 100
        val segments = lessons.map { Notification.ProgressStyle.Segment(unit).setColor(lessonColor) }
        val max = lessons.size * unit
        val now = lessonPosition(timeline, timeline.now, unit, lessons).coerceIn(0, max)

        val style = Notification.ProgressStyle()
            .setStyledByProgress(true)
            .setProgress(now)
            .setProgressTrackerIcon(
                Icon.createWithResource(context, R.drawable.ic_notification_tracker)
            )
            .setProgressSegments(segments)
        if (UserPrefs.segmentsStyle(context) == SegmentsStyle.POINTS && lessons.size > 1) {
            val points = (1 until lessons.size).map { i ->
                Notification.ProgressStyle.Point(i * unit).setColor(lessonColor)
            }
            style.setProgressPoints(points)
        }

        val extras = Bundle().apply {
            putBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING, true)
        }
        return Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Сегодня")
            .setContentText(summary)
            .setContentIntent(contentIntent(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setStyle(style)
            .setWhen(localMillis(timeline.end))
            .setShowWhen(false)
            .setExtras(extras)
            .setShortCriticalText("Сейчас ${clockFmt.format(timeline.now)}")
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_notification),
                    actionLabel,
                    toggleIntent(context)
                ).build()
            )
            .build()
    }

    private fun minutesBetween(from: LocalTime, to: LocalTime): Int =
        Duration.between(from, to).toMinutes().coerceAtLeast(0).toInt()

    /**
     * Maps a clock time onto the normalized lesson scale (the same units the day
     * segments use): inside a lesson it advances through that block, during a
     * break it sits at the start of the next lesson.
     */
    private fun lessonPosition(
        timeline: DayTimeline,
        t: LocalTime,
        unit: Int,
        lessons: List<TimelineSegment>
    ): Int {
        var index = 0
        for (segment in lessons) {
            val len = minutesBetween(segment.start, segment.end)
            when {
                t.isBefore(segment.start) -> return (index * unit).coerceAtLeast(0)
                t.isBefore(segment.end) -> {
                    val within = (unit * minutesBetween(segment.start, t) / len).coerceIn(0, unit)
                    return (index * unit + within).coerceAtLeast(0)
                }
                else -> index++
            }
        }
        return (index * unit).coerceAtLeast(0)
    }

    /**
     * Current theme primary — the exact color [androidx.compose.material3.MaterialTheme]
     * renders, cached by [ThemeColorCache] on every composition. When the in-memory
     * cache is empty (e.g. process freshly started by an alarm) the persisted color
     * is restored from disk, so the notification keeps the real theme color —
     * including the dynamic wallpaper palette — instead of silently falling back
     * to the accent seed alone.
     */
    private fun themePrimaryArgb(context: Context): Int {
        ThemeColorCache.current().takeIf { it != 0 }?.let { return it }
        ThemeColorCache.persisted(context).takeIf { it != 0 }?.let { return it }
        val prefs = (context.applicationContext as? ScheduleApplication)
            ?.appearanceSettings
            ?.let { settings ->
                runCatching { runBlocking { settings.settings.first() } }.getOrNull()
            }
            ?: AppearancePrefs()
        val uiMode = android.content.res.Resources.getSystem().configuration.uiMode
        val dark = prefs.themeMode.resolveDark(
            (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        )
        return if (dark) prefs.accentColor.darkArgb else prefs.accentColor.seedArgb
    }

    /**
     * Whole-day bar as a single run of block characters: solid █ = lesson,
     * shaded ░ = break. Works inside the plain notification text everywhere,
     * no custom views needed.
     */
    private fun dayBar(timeline: DayTimeline): String {
        val totalMs = Duration.between(timeline.start, timeline.end).toMillis()
        if (totalMs <= 0) return ""
        val cells = 32
        val cellMs = totalMs.toDouble() / cells
        val sb = StringBuilder(cells)
        for (i in 0 until cells) {
            val midMs = (cellMs * i + cellMs / 2).toLong()
            val mid = timeline.start.plusNanos(midMs * 1_000_000L)
            val isLesson = timeline.segments
                .firstOrNull { !mid.isBefore(it.start) && mid.isBefore(it.end) }
                ?.kind == TimelineSegmentKind.LESSON
            sb.append(if (isLesson) "\u2588" else "\u2591")
        }
        return sb.toString()
    }

    /**
     * The whole-day view is posted as a regular expandable notification on all
     * API levels (the promoted live-update pill cannot show a bar with breaks).
     */
    private fun dayNotification(
        context: Context,
        text: String,
        bigText: String,
        endMillis: Long,
        actionLabel: String
    ): Notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle("Сегодня")
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
        .setContentIntent(contentIntent(context))
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setWhen(endMillis)
        .setShowWhen(false)
        .addAction(R.drawable.ic_notification, actionLabel, toggleIntent(context))
        .build()

    fun cancel(context: Context) {
        manager(context).cancel(NOTIFICATION_ID)
    }

    fun showReminder(context: Context, lesson: Lesson) {
        val room = lesson.room?.let { " · Ауд. $it" }.orEmpty()
        val text = "${clockFmt.format(lesson.startTime)}–${clockFmt.format(lesson.endTime)}$room"

        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            Notification.Builder(context, REMINDER_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Пара через 5 минут: ${lesson.subject}")
                .setContentText(text)
                .setContentIntent(contentIntent(context))
                .setAutoCancel(true)
                .setWhen(localMillis(lesson.startTime))
                .setShowWhen(false)
                .setShortCriticalText("Через 5 мин")
                .build()
        } else {
            NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Пара через 5 минут: ${lesson.subject}")
                .setContentText(text)
                .setContentIntent(contentIntent(context))
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setWhen(localMillis(lesson.startTime))
                .setShowWhen(false)
                .build()
        }
        manager(context).notify(REMINDER_NOTIFICATION_ID, notification)
    }

    /**
     * Renders the whole-day timeline for the notification expanded view:
     * lesson blocks are candles, breaks are little squares, and a dark
     * capsule marks the current moment. Returns null when the day is empty.
     */
    private fun buildNotification(
        context: Context,
        title: String,
        text: String,
        percent: Int,
        indeterminate: Boolean,
        endMillis: Long,
        criticalText: String?,
        actionLabel: String
    ): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            val accent = themePrimaryArgb(context)
            val themedSegment = Notification.ProgressStyle.Segment(100).setColor(accent)
            val progressStyle = if (indeterminate) {
                Notification.ProgressStyle()
                    .setStyledByProgress(true)
                    .setProgressIndeterminate(true)
                    .setProgressSegments(listOf(themedSegment))
            } else {
                Notification.ProgressStyle()
                    .setStyledByProgress(true)
                    .setProgress(percent.coerceIn(0, 100))
                    .setProgressTrackerIcon(
                        Icon.createWithResource(context, R.drawable.ic_notification_tracker)
                    )
                    .setProgressSegments(listOf(themedSegment))
            }
            val extras = Bundle().apply {
                putBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING, true)
            }
            val builder = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(contentIntent(context))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setStyle(progressStyle)
                .setWhen(endMillis)
                .setShowWhen(false)
                .setExtras(extras)
            if (criticalText != null) builder.setShortCriticalText(criticalText)
            builder.addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_notification),
                    actionLabel,
                    toggleIntent(context)
                ).build()
            )
            return builder.build()
        } else {
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(contentIntent(context))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setProgress(100, if (indeterminate) 0 else percent.coerceIn(0, 100), indeterminate)
                .setWhen(endMillis)
                .setShowWhen(false)
                .addAction(R.drawable.ic_notification, actionLabel, toggleIntent(context))
            return builder.build()
        }
    }

    private fun contentIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun toggleIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_TOGGLE,
            Intent(context, ScheduleAlarmReceiver::class.java).apply {
                action = ACTION_TOGGLE_VIEW
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun manager(context: Context): NotificationManager =
        context.getSystemService(NotificationManager::class.java)

    private fun localMillis(time: LocalTime): Long =
        java.time.LocalDateTime.of(java.time.LocalDate.now(), time)
            .atZone(ZoneId.systemDefault())
            .toInstant().toEpochMilli()
}