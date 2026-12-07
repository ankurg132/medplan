package com.example.medplan.data

import android.content.Context

object MedPlanSettings {
    val choices = listOf(15, 30, 60)

    fun windowMinutes(context: Context): Int {
        val stored = prefs(context).getInt(KEY_WINDOW, 30)
        return if (stored in choices) stored else 30
    }

    fun windowMillis(context: Context): Long = windowMinutes(context) * 60_000L

    fun setWindowMinutes(context: Context, minutes: Int) {
        val safe = if (minutes in choices) minutes else 30
        prefs(context).edit().putInt(KEY_WINDOW, safe).apply()
    }

    fun label(minutes: Int): String = when (minutes) {
        60 -> "1 hour"
        else -> "$minutes minutes"
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private const val PREFS = "medplan"
    private const val KEY_WINDOW = "window_minutes"
}
