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
    }

    fun cancelAll(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        var code = REQUEST_BASE
        while (code < REQUEST_BASE + 64) {
            alarmManager.cancel(buildPendingIntent(context, code))
            code++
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
}
