package com.dragonfocus

import android.content.Context
import java.util.Calendar

object FocusPrefs {
    private const val PREF = "dragon_focus_settings"
    private const val KEY_PACKAGES = "blocked_packages"
    private const val KEY_START = "start_minute"
    private const val KEY_END = "end_minute"
    private const val KEY_ENABLED = "schedule_enabled"

    private fun prefs(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun packages(c: Context): Set<String> =
        prefs(c).getStringSet(KEY_PACKAGES, emptySet())?.toSet() ?: emptySet()

    fun setPackages(c: Context, value: Set<String>) {
        prefs(c).edit().putStringSet(KEY_PACKAGES, value.toSet()).apply()
    }

    fun startMinute(c: Context) = prefs(c).getInt(KEY_START, 22 * 60)
    fun endMinute(c: Context) = prefs(c).getInt(KEY_END, 7 * 60)
    fun enabled(c: Context) = prefs(c).getBoolean(KEY_ENABLED, false)

    fun saveSchedule(c: Context, start: Int, end: Int, enabled: Boolean) {
        prefs(c).edit()
            .putInt(KEY_START, start)
            .putInt(KEY_END, end)
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun isFocusNow(c: Context): Boolean {
        if (!enabled(c)) return false
        val now = Calendar.getInstance()
        val minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val start = startMinute(c)
        val end = endMinute(c)
        return if (start == end) true
        else if (start < end) minute in start until end
        else minute >= start || minute < end
    }
}
