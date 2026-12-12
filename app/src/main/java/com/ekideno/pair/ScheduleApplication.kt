package com.ekideno.pair

import android.app.Application
import com.ekideno.pair.data.lesson.LessonFileRepository
import com.ekideno.pair.data.lesson.LessonRepository
import com.ekideno.pair.data.prefs.AppearanceSettings
import com.ekideno.pair.liveupdate.ScheduleNotificationManager
import com.ekideno.pair.receiver.ScheduleAlarmScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ScheduleApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val appearanceSettings: AppearanceSettings by lazy { AppearanceSettings(this) }

    override fun onCreate() {
        super.onCreate()
        LessonRepository.init(this)
        LessonFileRepository.init(this)
        ScheduleNotificationManager.ensureChannel(this)
        appScope.launch {
            ScheduleAlarmScheduler.sync(this@ScheduleApplication)
        }
    }
}
