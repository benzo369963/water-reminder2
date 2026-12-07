package com.example.waterreminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class WaterConfig(
    val intervalMinutes: Int = 60,
    val wakeHour: Int = 9, val wakeMinute: Int = 0,
    val sleepHour: Int = 22, val sleepMinute: Int = 30,
    val lunchStartHour: Int = 12, val lunchStartMinute: Int = 30,
    val lunchEndHour: Int = 14, val lunchEndMinute: Int = 0,
    val skipWeekend: Boolean = true,
    val skipHoliday: Boolean = true
)

object WaterScheduler {
    private val holidays = setOf(
        "2027-01-01", "2027-01-02", "2027-01-03",
        "2027-02-05", "2027-02-06", "2027-02-07", "2027-02-08", "2027-02-09",
        "2027-02-10", "2027-02-11", "2027-02-12", "2027-02-13",
        "2027-04-03", "2027-04-04", "2027-04-05",
        "2027-05-01", "2027-05-02", "2027-05-03", "2027-05-04", "2027-05-05",
        "2027-06-09",
        "2027-09-15",
        "2027-10-01", "2027-10-02", "2027-10-03", "2027-10-04", "2027-10-05",
        "2027-10-06", "2027-10-07"
    )

    private val workdays = setOf(
        "2027-01-31",
        "2027-02-14",
        "2027-05-08",
        "2027-09-26",
        "2027-10-09"
    )

    private fun shouldRemindOnDate(cal: Calendar, cfg: WaterConfig): Boolean {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dateStr = dateFormat.format(cal.time)
        if (cfg.skipHoliday) {
            if (workdays.contains(dateStr)) return true
            if (holidays.contains(dateStr)) return false
        }
        if (cfg.skipWeekend) {
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) return false
        }
        return true
    }

    private fun isBlockedTime(minutesOfDay: Int, cfg: WaterConfig): Boolean {
        val wake = cfg.wakeHour * 60 + cfg.wakeMinute
        val sleep = cfg.sleepHour * 60 + cfg.sleepMinute
        val lunchStart = cfg.lunchStartHour * 60 + cfg.lunchStartMinute
        val lunchEnd = cfg.lunchEndHour * 60 + cfg.lunchEndMinute
        return (minutesOfDay < wake || minutesOfDay >= sleep) ||
               (minutesOfDay in lunchStart until lunchEnd)
    }

    fun findNextTriggerTimeMillis(cfg: WaterConfig): Long? {
        val now = System.currentTimeMillis()
        for (dayOffset in 0..14) {
            val dayCal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (!shouldRemindOnDate(dayCal, cfg)) continue

            val startMin = cfg.wakeHour * 60 + cfg.wakeMinute
            val endMin = cfg.sleepHour * 60 + cfg.sleepMinute

            var m = startMin
            while (m < endMin) {
                if (!isBlockedTime(m, cfg)) {
                    dayCal.set(Calendar.HOUR_OF_DAY, m / 60)
                    dayCal.set(Calendar.MINUTE, m % 60)
                    if (dayCal.timeInMillis > now + 5_000) {
                        return dayCal.timeInMillis
                    }
                }
                m += cfg.intervalMinutes
            }
        }
        return null
    }

    fun scheduleNextAlarm(context: Context, cfg: WaterConfig) {
        val triggerAt = findNextTriggerTimeMillis(cfg) ?: return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WaterAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 1001, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val clockInfo = AlarmManager.AlarmClockInfo(triggerAt, showIntent)
        alarmManager.setAlarmClock(clockInfo, pendingIntent)
    }
}
