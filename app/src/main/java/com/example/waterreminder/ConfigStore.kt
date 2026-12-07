package com.example.waterreminder

import android.content.Context

object ConfigStore {
    private const val PREF_NAME = "water_reminder_prefs"

    fun save(context: Context, cfg: WaterConfig, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().apply {
            putInt("intervalMinutes", cfg.intervalMinutes)
            putInt("wakeHour", cfg.wakeHour)
            putInt("wakeMinute", cfg.wakeMinute)
            putInt("sleepHour", cfg.sleepHour)
            putInt("sleepMinute", cfg.sleepMinute)
            putInt("lunchStartHour", cfg.lunchStartHour)
            putInt("lunchStartMinute", cfg.lunchStartMinute)
            putInt("lunchEndHour", cfg.lunchEndHour)
            putInt("lunchEndMinute", cfg.lunchEndMinute)
            putBoolean("skipWeekend", cfg.skipWeekend)
            putBoolean("skipHoliday", cfg.skipHoliday)
            putBoolean("enabled", enabled)
            apply()
        }
    }

    fun load(context: Context): WaterConfig {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return WaterConfig(
            intervalMinutes = sp.getInt("intervalMinutes", 60),
            wakeHour = sp.getInt("wakeHour", 9),
            wakeMinute = sp.getInt("wakeMinute", 0),
            sleepHour = sp.getInt("sleepHour", 22),
            sleepMinute = sp.getInt("sleepMinute", 30),
            lunchStartHour = sp.getInt("lunchStartHour", 12),
            lunchStartMinute = sp.getInt("lunchStartMinute", 30),
            lunchEndHour = sp.getInt("lunchEndHour", 14),
            lunchEndMinute = sp.getInt("lunchEndMinute", 0),
            skipWeekend = sp.getBoolean("skipWeekend", true),
            skipHoliday = sp.getBoolean("skipHoliday", true)
        )
    }

    fun isEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean("enabled", false)
    }
}
