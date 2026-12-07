package com.example.waterreminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            if (ConfigStore.isEnabled(context)) {
                val cfg = ConfigStore.load(context)
                WaterScheduler.scheduleNextAlarm(context, cfg)
            }
        }
    }
}
