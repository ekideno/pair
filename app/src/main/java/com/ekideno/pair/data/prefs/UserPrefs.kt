package com.ekideno.pair.data.prefs

import android.content.Context
import android.content.SharedPreferences

enum class NotificationViewMode { CURRENT, DAY }

enum class SegmentsStyle { GAPS, POINTS }

enum class LessonTimeMode { TIME, PAIR }

object UserPrefs {

    private const val PREFS_NAME = "pair_prefs"
    private const val KEY_NOTIFICATION_VIEW = "notification_view"
    private const val KEY_SEGMENTS_STYLE = "segments_style"
    private const val KEY_LIVE_UPDATES_ENABLED = "live_updates_enabled"
    private const val KEY_SHOW_BREAKS = "show_breaks"
    private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
    private const val KEY_LAST_LESSON_ID = "last_lesson_id"
    private const val KEY_REMINDERS_ENABLED = "reminders_enabled"
    private const val KEY_TIME_MODE = "time_mode"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun notificationViewMode(context: Context): NotificationViewMode {
        val name = prefs(context).getString(KEY_NOTIFICATION_VIEW, NotificationViewMode.CURRENT.name)
        return NotificationViewMode.entries.firstOrNull { it.name == name } ?: NotificationViewMode.CURRENT
    }

    fun setNotificationViewMode(context: Context, mode: NotificationViewMode) {
        prefs(context).edit().putString(KEY_NOTIFICATION_VIEW, mode.name).apply()
    }

    fun toggleNotificationViewMode(context: Context): NotificationViewMode {
        val next = if (notificationViewMode(context) == NotificationViewMode.CURRENT) {
            NotificationViewMode.DAY
        } else {
            NotificationViewMode.CURRENT
        }
        setNotificationViewMode(context, next)
        return next
    }

    fun segmentsStyle(context: Context): SegmentsStyle {
        val name = prefs(context).getString(KEY_SEGMENTS_STYLE, SegmentsStyle.GAPS.name)
        return SegmentsStyle.entries.firstOrNull { it.name == name } ?: SegmentsStyle.GAPS
    }

    fun setSegmentsStyle(context: Context, style: SegmentsStyle) {
        prefs(context).edit().putString(KEY_SEGMENTS_STYLE, style.name).apply()
    }

    fun liveUpdatesEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_LIVE_UPDATES_ENABLED, true)

    fun setLiveUpdatesEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_LIVE_UPDATES_ENABLED, enabled).apply()
    }

    fun showBreaks(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_BREAKS, true)

    fun setShowBreaks(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_BREAKS, enabled).apply()
    }

    fun hapticsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HAPTICS_ENABLED, true)

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_HAPTICS_ENABLED, enabled).apply()
    }

    fun lastLessonId(context: Context): Long =
        prefs(context).getLong(KEY_LAST_LESSON_ID, -1L)

    fun setLastLessonId(context: Context, lessonId: Long) {
        prefs(context).edit().putLong(KEY_LAST_LESSON_ID, lessonId).apply()
    }

    fun remindersEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_REMINDERS_ENABLED, true)

    fun setRemindersEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_REMINDERS_ENABLED, enabled).apply()
    }

    fun timeMode(context: Context): LessonTimeMode {
        val name = prefs(context).getString(KEY_TIME_MODE, LessonTimeMode.TIME.name)
        return LessonTimeMode.entries.firstOrNull { it.name == name } ?: LessonTimeMode.TIME
    }

    fun setTimeMode(context: Context, mode: LessonTimeMode) {
        prefs(context).edit().putString(KEY_TIME_MODE, mode.name).apply()
    }
}