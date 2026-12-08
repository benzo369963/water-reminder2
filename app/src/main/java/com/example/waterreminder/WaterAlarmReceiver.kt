package com.example.waterreminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class WaterAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!ConfigStore.isEnabled(context)) return

        NotificationHelper.showWaterNotification(context, isTest = false)

        val savedConfig = ConfigStore.load(context)
        WaterScheduler.scheduleNextAlarm(context, savedConfig)
    }
}
