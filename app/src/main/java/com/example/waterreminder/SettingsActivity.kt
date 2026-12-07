package com.example.waterreminder

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.Locale

class SettingsActivity : AppCompatActivity() {

    private lateinit var cfg: WaterConfig
    private lateinit var tvIntervalNumber: TextView
    private lateinit var btnPreset30: TextView
    private lateinit var btnPreset45: TextView
    private lateinit var btnPreset60: TextView
    private lateinit var btnPreset90: TextView
    private lateinit var tvWakeTime: TextView
    private lateinit var tvSleepTime: TextView
    private lateinit var tvLunchRange: TextView
    private lateinit var switchWeekend: MaterialSwitch
    private lateinit var switchHoliday: MaterialSwitch

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            checkExactAlarmAndSchedule()
        } else {
            Toast.makeText(this, "请授予通知权限，否则手表无法收到提醒", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        tvIntervalNumber = findViewById(R.id.tvIntervalNumber)
        btnPreset30 = findViewById(R.id.btnPreset30)
        btnPreset45 = findViewById(R.id.btnPreset45)
        btnPreset60 = findViewById(R.id.btnPreset60)
        btnPreset90 = findViewById(R.id.btnPreset90)
        tvWakeTime = findViewById(R.id.tvWakeTime)
        tvSleepTime = findViewById(R.id.tvSleepTime)
        tvLunchRange = findViewById(R.id.tvLunchRange)
        switchWeekend = findViewById(R.id.switchWeekend)
        switchHoliday = findViewById(R.id.switchHoliday)

        cfg = ConfigStore.load(this)
        refreshAllUi()

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<TextView>(R.id.btnMinus).setOnClickListener {
            val next = (cfg.intervalMinutes - 5).coerceAtLeast(5)
            cfg = cfg.copy(intervalMinutes = next)
            refreshIntervalUi()
        }
        findViewById<TextView>(R.id.btnPlus).setOnClickListener {
            val next = (cfg.intervalMinutes + 5).coerceAtMost(240)
            cfg = cfg.copy(intervalMinutes = next)
            refreshIntervalUi()
        }

        btnPreset30.setOnClickListener { setPresetInterval(30) }
        btnPreset45.setOnClickListener { setPresetInterval(45) }
        btnPreset60.setOnClickListener { setPresetInterval(60) }
        btnPreset90.setOnClickListener { setPresetInterval(90) }

        findViewById<LinearLayout>(R.id.cardWake).setOnClickListener {
            pickTime("选择起床时间", cfg.wakeHour, cfg.wakeMinute) { h, m ->
                cfg = cfg.copy(wakeHour = h, wakeMinute = m)
                refreshTimeTexts()
            }
        }
        findViewById<LinearLayout>(R.id.cardSleep).setOnClickListener {
            pickTime("选择睡觉时间", cfg.sleepHour, cfg.sleepMinute) { h, m ->
                cfg = cfg.copy(sleepHour = h, sleepMinute = m)
                refreshTimeTexts()
            }
        }
        findViewById<LinearLayout>(R.id.cardLunch).setOnClickListener {
            pickTime("选择午休开始时间", cfg.lunchStartHour, cfg.lunchStartMinute) { sh, sm ->
                cfg = cfg.copy(lunchStartHour = sh, lunchStartMinute = sm)
                refreshTimeTexts()
                pickTime("选择午休结束时间", cfg.lunchEndHour, cfg.lunchEndMinute) { eh, em ->
                    cfg = cfg.copy(lunchEndHour = eh, lunchEndMinute = em)
                    refreshTimeTexts()
                }
            }
        }

        findViewById<LinearLayout>(R.id.btnSaveStart).setOnClickListener {
            cfg = cfg.copy(
                skipWeekend = switchWeekend.isChecked,
                skipHoliday = switchHoliday.isChecked
            )
            ensurePermissionsAndSchedule()
        }

        findViewById<LinearLayout>(R.id.btnTestNotify).setOnClickListener {
            sendTestNotification()
        }

        findViewById<LinearLayout>(R.id.btnStop).setOnClickListener {
            cancelWaterAlarm()
            ConfigStore.save(this, cfg, enabled = false)
            Toast.makeText(this, "已暂停全部提醒", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun setPresetInterval(minutes: Int) {
        cfg = cfg.copy(intervalMinutes = minutes)
        refreshIntervalUi()
    }

    private fun refreshAllUi() {
        refreshIntervalUi()
        refreshTimeTexts()
        switchWeekend.isChecked = cfg.skipWeekend
        switchHoliday.isChecked = cfg.skipHoliday
    }

    private fun refreshIntervalUi() {
        tvIntervalNumber.text = cfg.intervalMinutes.toString()
        val presets = listOf(
            30 to btnPreset30,
            45 to btnPreset45,
            60 to btnPreset60,
            90 to btnPreset90
        )
        for ((value, btn) in presets) {
            if (cfg.intervalMinutes == value) {
                btn.setBackgroundResource(R.drawable.bg_btn_gradient)
                btn.setTextColor(ContextCompat.getColor(this, android.R.color.white))
            } else {
                btn.setBackgroundResource(R.drawable.bg_chip_unselected)
                btn.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
            }
        }
    }

    private fun refreshTimeTexts() {
        tvWakeTime.text = String.format(Locale.getDefault(), "%02d:%02d", cfg.wakeHour, cfg.wakeMinute)
        tvSleepTime.text = String.format(Locale.getDefault(), "%02d:%02d", cfg.sleepHour, cfg.sleepMinute)
        tvLunchRange.text = String.format(
            Locale.getDefault(),
            "午休 %02d:%02d - %02d:%02d",
            cfg.lunchStartHour, cfg.lunchStartMinute,
            cfg.lunchEndHour, cfg.lunchEndMinute
        )
    }

    private fun pickTime(title: String, initHour: Int, initMinute: Int, onPicked: (Int, Int) -> Unit) {
        val dialog = TimePickerDialog(this, { _, h, m -> onPicked(h, m) }, initHour, initMinute, true)
        dialog.setTitle(title)
        dialog.show()
    }

    private fun sendTestNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "water_reminder_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "喝水提醒",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 150, 300)
            }
            nm.createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_water_drop)
            .setContentTitle("该喝水啦（测试）")
            .setContentText("看到这条消息并震动，说明手表联动已打通")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .build()
        nm.notify(9999, notification)
        Toast.makeText(this, "已发送测试通知", Toast.LENGTH_SHORT).show()
    }

    private fun ensurePermissionsAndSchedule() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        checkExactAlarmAndSchedule()
    }

    private fun checkExactAlarmAndSchedule() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "请开启“闹钟和提醒”权限以保证准时提醒", Toast.LENGTH_LONG).show()
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
            return
        }

        ConfigStore.save(this, cfg, enabled = true)
        WaterScheduler.scheduleNextAlarm(this, cfg)
        Toast.makeText(this, "设置已保存并开启提醒", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun cancelWaterAlarm() {
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(this, WaterAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            this, 1001, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pi)
    }
}
