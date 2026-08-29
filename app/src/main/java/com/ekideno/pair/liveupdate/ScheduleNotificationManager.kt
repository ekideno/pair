package com.ekideno.pair.liveupdate

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ekideno.pair.MainActivity
import com.ekideno.pair.R
import com.ekideno.pair.data.model.Lesson
import com.ekideno.pair.data.prefs.NotificationViewMode
import com.ekideno.pair.data.prefs.UserPrefs
import com.ekideno.pair.domain.DayTimeline
import com.ekideno.pair.domain.LessonSnapshot
import com.ekideno.pair.domain.LessonState
import com.ekideno.pair.domain.ScheduleManager
import com.ekideno.pair.domain.TimelineSegmentKind
import com.ekideno.pair.receiver.ScheduleAlarmReceiver
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object ScheduleNotificationManager {

    const val CHANNEL_ID = "pair_live_updates"
    const val NOTIFICATION_ID = 1001
    const val ACTION_TOGGLE_VIEW = "com.ekideno.pair.action.TOGGLE_NOTIFICATION_VIEW"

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
            indeterminate = true,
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
        data class CurrentSummary(val title: String, val text: String)
        val summary = when (current.kind) {
            TimelineSegmentKind.LESSON -> {
                CurrentSummary(
                    title = "Сегодня",
                    text = listOfNotNull(
                        current.lesson?.subject,
                        current.lesson?.room?.let { "Ауд. $it" },
                        "До конца ${clockFmt.format(current.end)}"
                    ).joinToString(" · ")
                )
            }
            TimelineSegmentKind.BREAK -> CurrentSummary(
                title = "Сегодня",
                text = "Перерыв · Следующая пара в ${clockFmt.format(current.end)}"
            )
        }

        val notification = buildNotification(
            context = context,
            title = summary.title,
            text = summary.text,
            percent = (timeline.progress() * 100).toInt().coerceIn(0, 100),
            indeterminate = false,
            endMillis = localMillis(timeline.end),
            criticalText = "Сейчас ${clockFmt.format(now)}",
            actionLabel = actionLabel,
            contentViews = dayRemoteViews(context, dayLessons, now)
        )
        manager(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        manager(context).cancel(NOTIFICATION_ID)
    }

    /**
     * Renders the whole-day timeline for the notification expanded view:
     * lesson blocks are candles, breaks are little squares, and a dark
     * capsule marks the current moment. Returns null when the day is empty.
     */
    private fun dayRemoteViews(
        context: Context,
        dayLessons: List<Lesson>,
        now: LocalTime
    ): android.widget.RemoteViews? {
        val timeline = ScheduleManager.buildDayTimeline(dayLessons, now)
        if (timeline.segments.isEmpty()) return null
        val bitmap = renderDayBitmap(context, timeline)
        return android.widget.RemoteViews(context.packageName, R.layout.notification_day).apply {
            setImageViewBitmap(R.id.day_timeline, bitmap)
        }
    }

    private fun renderDayBitmap(context: Context, timeline: DayTimeline): Bitmap {
        val density = context.resources.displayMetrics.density
        val widthPx = (300f * density).toInt()
        val trackHeight = (22f * density).toInt()
        val padTop = (14f * density).toInt()
        val padBottom = (14f * density).toInt()
        val margin = (10f * density).toInt()
        val heightPx = padTop + trackHeight + padBottom

        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1F000000 }
        val lessonFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF6750A4.toInt() }
        val breakFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE6E0E9.toInt() }
        val nowMark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1D1B20.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2f * density
        }

        val left = margin.toFloat()
        val right = (widthPx - margin).toFloat()
        val top = padTop.toFloat()
        val bottom = (padTop + trackHeight).toFloat()

        val durationMs = Duration.between(timeline.start, timeline.end).toMillis().toFloat()
        if (durationMs <= 0f) return bmp
        val spanLeft = left + trackHeight * 0.9f
        val spanRight = right - trackHeight * 0.9f

        fun fracOf(t: LocalTime): Float {
            val ms = Duration.between(timeline.start, t).toMillis().toFloat()
            return (ms / durationMs).coerceIn(0f, 1f)
        }
        fun xAt(t: LocalTime): Float =
            spanLeft + (spanRight - spanLeft) * fracOf(t)

        canvas.drawRoundRect(RectF(left, top, right, bottom), trackHeight / 2f, trackHeight / 2f, track)

        val inset = 3f * density
        for (segment in timeline.segments) {
            val x1 = xAt(segment.start)
            val x2 = xAt(segment.end)
            when (segment.kind) {
                TimelineSegmentKind.LESSON -> {
                    val minWidth = inset * 2f
                    if (x2 - x1 >= minWidth) {
                        canvas.drawRoundRect(
                            RectF(x1, top + inset, x2, bottom - inset),
                            trackHeight * 0.35f,
                            trackHeight * 0.35f,
                            lessonFill
                        )
                    }
                }
                TimelineSegmentKind.BREAK -> {
                    val size = (8f * density).coerceAtMost((x2 - x1).coerceAtLeast(0f))
                    val cx = (x1 + x2) / 2f
                    val cy = (top + bottom) / 2f
                    canvas.drawRoundRect(
                        RectF(cx - size / 2f, cy - size / 2f, cx + size / 2f, cy + size / 2f),
                        size * 0.2f,
                        size * 0.2f,
                        breakFill
                    )
                }
            }
        }

        val nx = xAt(timeline.now)
        canvas.drawRoundRect(
            RectF(nx - 2f * density, top, nx + 2f * density, bottom),
            2f * density,
            2f * density,
            nowMark
        )
        return bmp
    }

    private fun buildNotification(
        context: Context,
        title: String,
        text: String,
        percent: Int,
        indeterminate: Boolean,
        endMillis: Long,
        criticalText: String?,
        actionLabel: String,
        contentViews: android.widget.RemoteViews? = null
    ): Notification {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val toggleIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_TOGGLE,
            Intent(context, ScheduleAlarmReceiver::class.java).apply {
                action = ACTION_TOGGLE_VIEW
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            if (contentViews != null) {
                // Whole-day bar (with break squares): the promoted live-update pill
                // is not expandable, so this view is posted as a regular ongoing
                // notification whose expanded state shows the drawn timeline.
                val builder = Notification.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setContentIntent(contentIntent)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setStyle(Notification.DecoratedCustomViewStyle())
                    .setCustomContentView(contentViews)
                    .setCustomBigContentView(contentViews)
                    .setWhen(endMillis)
                    .setShowWhen(false)
                if (criticalText != null) builder.setShortCriticalText(criticalText)
                builder.addAction(
                    Notification.Action.Builder(
                        Icon.createWithResource(context, R.drawable.ic_notification),
                        actionLabel,
                        toggleIntent
                    ).build()
                )
                return builder.build()
            }
            val progressStyle = if (indeterminate) {
                Notification.ProgressStyle()
                    .setStyledByProgress(true)
                    .setProgressIndeterminate(true)
            } else {
                Notification.ProgressStyle()
                    .setStyledByProgress(true)
                    .setProgress(percent.coerceIn(0, 100))
                    .setProgressTrackerIcon(
                        Icon.createWithResource(context, R.drawable.ic_notification_tracker)
                    )
            }
            val extras = Bundle().apply {
                putBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING, true)
            }
            val builder = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(contentIntent)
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
                    toggleIntent
                ).build()
            )
            return builder.build()
        } else {
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setProgress(100, if (indeterminate) 0 else percent.coerceIn(0, 100), indeterminate)
                .setWhen(endMillis)
                .setShowWhen(false)
                .addAction(R.drawable.ic_notification, actionLabel, toggleIntent)
            if (contentViews != null) {
                builder
                    .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                    .setCustomContentView(contentViews)
                    .setCustomBigContentView(contentViews)
            }
            return builder.build()
        }
    }

    private fun manager(context: Context): NotificationManager =
        context.getSystemService(NotificationManager::class.java)

    private fun localMillis(time: LocalTime): Long =
        java.time.LocalDateTime.of(java.time.LocalDate.now(), time)
            .atZone(ZoneId.systemDefault())
            .toInstant().toEpochMilli()
}