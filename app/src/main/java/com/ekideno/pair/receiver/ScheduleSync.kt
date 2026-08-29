package com.ekideno.pair.receiver

import android.content.Context
import com.ekideno.pair.data.lesson.LessonRepository
import com.ekideno.pair.domain.ScheduleManager
import com.ekideno.pair.liveupdate.ScheduleNotificationManager
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import java.time.LocalTime

object ScheduleSync {

    /**
     * Recomputes current lesson state, updates the Live Update and reschedules alarms.
     * Call from AlarmReceiver, BootReceiver and whenever the schedule changes.
     */
    fun sync(context: Context) {
        val now = LocalTime.now()
        val today = LocalDate.now()
        var lessons: List<com.ekideno.pair.data.model.Lesson> = emptyList()
        try {
            lessons = runBlocking { LessonRepository.getAll() }
        } catch (_: Exception) {
            return
        }

        val dayLessons = ScheduleManager.lessonsForDay(lessons, today)
        val snapshot = ScheduleManager.snapshot(dayLessons, now)

        val permission = ScheduleNotificationManager.hasPermission(context)
        if (!permission) return

        when {
            snapshot.state == com.ekideno.pair.domain.LessonState.CURRENT_LESSON &&
                snapshot.currentLesson != null -> {
                ScheduleNotificationManager.showCurrentLesson(
                    context = context,
                    lesson = snapshot.currentLesson,
                    progress = snapshot.progress,
                    minutesRemaining = snapshot.minutesRemaining,
                    nextLesson = snapshot.nextLesson
                )
            }
            else -> {
                ScheduleNotificationManager.cancel(context)
            }
        }

        ScheduleAlarmScheduler.sync(context)
    }
}
