package com.ekideno.pair.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ekideno.pair.data.lesson.LessonRepository
import com.ekideno.pair.data.prefs.UserPrefs
import com.ekideno.pair.liveupdate.ScheduleNotificationManager
import kotlinx.coroutines.runBlocking

class ScheduleAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ScheduleNotificationManager.ACTION_TOGGLE_VIEW -> {
                UserPrefs.toggleNotificationViewMode(context)
            }
            ScheduleNotificationManager.ACTION_REMIND -> {
                if (!UserPrefs.remindersEnabled(context)) return
                val lessonId = intent.getLongExtra("lesson_id", -1L)
                if (lessonId >= 0) {
                    val lesson = runBlocking { LessonRepository.getById(lessonId) }
                    if (lesson != null) {
                        ScheduleNotificationManager.showReminder(context, lesson)
                    }
                }
                return
            }
        }
        ScheduleSync.sync(context)
    }
}