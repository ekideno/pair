package com.ekideno.pair.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ekideno.pair.data.prefs.UserPrefs
import com.ekideno.pair.liveupdate.ScheduleNotificationManager

class ScheduleAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ScheduleNotificationManager.ACTION_TOGGLE_VIEW) {
            UserPrefs.toggleNotificationViewMode(context)
        }
        ScheduleSync.sync(context)
    }
}