package com.ekideno.pair.liveupdate

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ekideno.pair.MainActivity
import com.ekideno.pair.R
import com.ekideno.pair.data.model.Lesson

object ScheduleNotificationManager {

    const val CHANNEL_ID = "pair_live_updates"
    const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Расписание Live Updates",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Текущая пара и прогресс"
        }
        manager.createNotificationChannel(channel)
    }

    fun hasPermission(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun showCurrentLesson(
        context: Context,
        lesson: Lesson,
        progress: Float,
        minutesRemaining: Long,
        nextLesson: Lesson?
    ) {
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val percent = (progress * 100).toInt().coerceIn(0, 100)
        val progressUnits = percent

        val endTimeMillis = lessonEndMillis(lesson)

        val notification: Notification
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            val progressStyle = Notification.ProgressStyle()
                .setStyledByProgress(true)
                .setProgress(progressUnits)
                .setProgressTrackerIcon(
                    android.graphics.drawable.Icon.createWithResource(context, R.drawable.ic_notification_tracker)
                )
            val extras = android.os.Bundle().apply {
                putBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING, true)
            }
            notification = Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(lesson.subject)
                .setContentText(text(lesson, minutesRemaining, nextLesson))
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setStyle(progressStyle)
                .setShowWhen(true)
                .setWhen(endTimeMillis)
                .setShortCriticalText("${minutesRemaining} мин")
                .setExtras(extras)
                .build()
        } else {
            notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(lesson.subject)
                .setContentText(text(lesson, minutesRemaining, nextLesson))
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setProgress(100, percent, false)
                .setShowWhen(true)
                .setWhen(endTimeMillis)
                .build()
        }

        manager(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        manager(context).cancel(NOTIFICATION_ID)
    }

    private fun text(lesson: Lesson, minutesRemaining: Long, nextLesson: Lesson?): String {
        val room = lesson.room?.let { "Ауд. $it" }
        val base = listOfNotNull(
            room,
            "Осталось ${minutesRemaining} мин"
        ).joinToString(" · ")
        return if (nextLesson != null && base.isNotEmpty()) {
            "$base\nДалее: ${nextLesson.subject}"
        } else {
            base
        }
    }

    private fun manager(context: Context): NotificationManager =
        context.getSystemService(NotificationManager::class.java)

    private fun lessonEndMillis(lesson: Lesson): Long {
        val today = java.time.LocalDate.now()
        return java.time.LocalDateTime.of(today, lesson.endTime)
            .atZone(java.time.ZoneId.systemDefault())
            .toInstant().toEpochMilli()
    }
}
