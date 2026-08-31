package com.ekideno.pair.receiver

import android.content.Context
import com.ekideno.pair.data.lesson.LessonRepository
import com.ekideno.pair.data.prefs.UserPrefs
import com.ekideno.pair.domain.LessonSnapshot
import com.ekideno.pair.domain.ScheduleManager
import com.ekideno.pair.liveupdate.ScheduleNotificationManager
import com.ekideno.pair.ui.vibrateLessonEnd
import com.ekideno.pair.ui.vibrateLessonStart
import com.ekideno.pair.widget.PairWidgetUpdater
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

        PairWidgetUpdater.refresh(context)

        vibrateOnLessonTransitions(context, dayLessons, snapshot)

        if (!UserPrefs.liveUpdatesEnabled(context)) {
            ScheduleNotificationManager.cancel(context)
            ScheduleAlarmScheduler.sync(context)
            return
        }

        val permission = ScheduleNotificationManager.hasPermission(context)
        if (permission) {
            ScheduleNotificationManager.show(context, dayLessons, snapshot)
        } else {
            ScheduleNotificationManager.cancel(context)
        }

        ScheduleAlarmScheduler.sync(context)
    }

    /**
     * Vibrates when a lesson starts or ends. The id of the last running lesson is
     * persisted so per-minute alarms do not retrigger. The very first observed lesson
     * (no stored id yet) does not vibrate, to avoid buzzing on a fresh launch.
     */
    private fun vibrateOnLessonTransitions(
        context: Context,
        dayLessons: List<com.ekideno.pair.data.model.Lesson>,
        snapshot: LessonSnapshot
    ) {
        if (!UserPrefs.hapticsEnabled(context)) return

        val currentId = snapshot.currentLesson?.id ?: -1L
        val lastId = UserPrefs.lastLessonId(context)

        when {
            currentId >= 0 -> {
                if (lastId >= 0 && lastId != currentId) {
                    vibrateLessonEnd(context)
                }
                if (lastId != currentId) {
                    vibrateLessonStart(context)
                }
                UserPrefs.setLastLessonId(context, currentId)
            }

            lastId >= 0 -> {
                val stored = dayLessons.firstOrNull { it.id == lastId }
                if (stored == null) {
                    UserPrefs.setLastLessonId(context, -1L)
                } else if (!LocalTime.now().isBefore(stored.endTime)) {
                    vibrateLessonEnd(context)
                    UserPrefs.setLastLessonId(context, -1L)
                }
            }
        }
    }
}