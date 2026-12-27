package com.dragonfocus

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Local companion-growth data. Rewards are user-claimed after a completed focus session. */
object GrowthPrefs {
    private const val PREF = "dragon_growth"
    private fun p(c: Context) = c.getSharedPreferences(PREF, Context.MODE_PRIVATE)
    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    data class State(val xp: Int, val totalClaims: Int, val streak: Int, val lastDay: String, val todayClaims: Int) {
        val level: Int get() = xp / 100 + 1
        val levelXp: Int get() = xp % 100
        val title: String get() = when (level) { in 1..2 -> "初次相遇"; in 3..5 -> "熟悉的伙伴"; in 6..9 -> "默契搭档"; else -> "命定羁绊" }
    }

    fun state(c: Context): State {
        val s = p(c); val day = today()
        return State(s.getInt("xp", 0), s.getInt("claims", 0), s.getInt("streak", 0),
            s.getString("last_day", "") ?: "", if ((s.getString("claim_day", "") ?: "") == day) s.getInt("today_claims", 0) else 0)
    }

    /** Returns false if the user already claimed today's focus reward. */
    fun claim(c: Context): Boolean {
        val s = p(c); val day = today()
        if ((s.getString("claim_day", "") ?: "") == day) return false
        val last = s.getString("last_day", "") ?: ""
        val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(System.currentTimeMillis() - 86400000L))
        val streak = when (last) { day -> s.getInt("streak", 0); yesterday -> s.getInt("streak", 0) + 1; else -> 1 }
        s.edit().putInt("xp", s.getInt("xp", 0) + 20).putInt("claims", s.getInt("claims", 0) + 1)
            .putInt("streak", streak).putString("last_day", day).putString("claim_day", day)
            .putInt("today_claims", 1).apply()
        return true
    }
}
