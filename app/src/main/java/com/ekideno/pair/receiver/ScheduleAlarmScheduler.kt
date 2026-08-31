package com.ekideno.pair.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.ekideno.pair.data.lesson.LessonRepository
import com.ekideno.pair.domain.ScheduleManager
import kotlinx.coroutines.runBlocking
import java.time.LocalDateTime

object ScheduleAlarmScheduler {

    private const val REQUEST_BASE = 5000
    private const val REMIND_BASE = 6000
    private const val REMIND_WINDOW_MINUTES = 5L

    fun sync(context: Context) {
        val now = LocalDateTime.now()
        var lessons: List<com.ekideno.pair.data.model.Lesson>
        try {
            lessons = runBlocking { LessonRepository.getAll() }
        } catch (_: Exception) {
            return
        }

        val transitions = ScheduleManager.nextTransitions(lessons, now).toMutableList()

        // Per-minute refresh while a lesson or a break is active, so the Live
        // Update's remaining time counts down instead of freezing at the posted value.
        val dayLessons = ScheduleManager.lessonsForDay(lessons, now.toLocalDate())
        val snapshot = ScheduleManager.snapshot(dayLessons, now.toLocalTime())
        if (snapshot.state == com.ekideno.pair.domain.LessonState.CURRENT_LESSON || snapshot.inBreak) {
            transitions.add(now.plusMinutes(1))
        }

        // Cancel all previously scheduled alarms for our range
        cancelAll(context)

        val alarmManager = context.getSystemService(AlarmManager::class.java)
        var code = REQUEST_BASE
        for (transition in transitions) {
            val triggerAt = transition.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val pending = buildPendingIntent(context, code)
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pending
                )
            } catch (e: SecurityException) {
                alarmManager.set(AlarmManager.RTC, triggerAt, pending)
            }
            code++
        }

        // Schedule 5-minute-before reminders for upcoming lessons
        if (com.ekideno.pair.data.prefs.UserPrefs.remindersEnabled(context)) {
            var remindCode = REMIND_BASE
            for (lesson in dayLessons) {
                if (lesson.isMultiDay) continue
                val lessonStart = LocalDateTime.of(now.toLocalDate(), lesson.startTime)
                val remindAt = lessonStart.minusMinutes(REMIND_WINDOW_MINUTES)
                if (remindAt.isAfter(now)) {
                    val triggerAt = remindAt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val pending = buildRemindPendingIntent(context, remindCode, lesson.id)
                    try {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            triggerAt,
                            pending
                        )
                    } catch (_: SecurityException) {
                        alarmManager.set(AlarmManager.RTC, triggerAt, pending)
                    }
                    remindCode++
                }
            }
        }
    }

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        var code = REQUEST_BASE
        while (code < REQUEST_BASE + 64) {
            alarmManager.cancel(buildPendingIntent(context, code))
            code++
        }
        var remindCode = REMIND_BASE
        while (remindCode < REMIND_BASE + 64) {
            alarmManager.cancel(buildRemindPendingIntent(context, remindCode, 0L))
            remindCode++
        }
    }

    private fun buildPendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(context, ScheduleAlarmReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildRemindPendingIntent(context: Context, requestCode: Int, lessonId: Long): PendingIntent {
        val intent = Intent(context, ScheduleAlarmReceiver::class.java).apply {
            action = com.ekideno.pair.liveupdate.ScheduleNotificationManager.ACTION_REMIND
            putExtra("lesson_id", lessonId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
