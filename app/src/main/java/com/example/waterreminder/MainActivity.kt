package com.example.waterreminder

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var tvHeroInterval: TextView
    private lateinit var tvStatusBadge: TextView
    private lateinit var tvNextRemind: TextView
    private lateinit var tvWakeValue: TextView
    private lateinit var tvSleepValue: TextView
    private lateinit var tvLunchValue: TextView
    private lateinit var tvWeekendBadge: TextView
    private lateinit var tvHolidayBadge: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvHeroInterval = findViewById(R.id.tvHeroInterval)
        tvStatusBadge = findViewById(R.id.tvStatusBadge)
        tvNextRemind = findViewById(R.id.tvNextRemind)
        tvWakeValue = findViewById(R.id.tvWakeValue)
        tvSleepValue = findViewById(R.id.tvSleepValue)
        tvLunchValue = findViewById(R.id.tvLunchValue)
        tvWeekendBadge = findViewById(R.id.tvWeekendBadge)
        tvHolidayBadge = findViewById(R.id.tvHolidayBadge)

        findViewById<ImageButton>(R.id.btnTopGuide).setOnClickListener {
            showSetupGuideDialog()
        }

        val openSettingsListener = View.OnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<LinearLayout>(R.id.btnEnterSettings).setOnClickListener(openSettingsListener)
        tvStatusBadge.setOnClickListener(openSettingsListener)
        findViewById<LinearLayout>(R.id.rowWeekend).setOnClickListener(openSettingsListener)
        findViewById<LinearLayout>(R.id.rowHoliday).setOnClickListener(openSettingsListener)
    }

    override fun onResume() {
        super.onResume()
        refreshDashboard()
    }

    private fun showSetupGuideDialog() {
        val message = "为确保熄屏后手表能准时震动提醒，请确认完成以下 4 项手机设置：\n\n" +
            "1. 授权弹窗与定时权限\n" +
            "在“进入设置 -> 保存并开启提醒”时，允许通知权限和“闹钟和提醒”权限。\n\n" +
            "2. 开启通知与横幅\n" +
            "手机设置 -> 通知管理 -> 喝水提醒：打开允许通知、锁屏通知和横幅通知，关闭静默通知。\n\n" +
            "3. 允许后台保活（防划掉后失灵）\n" +
            "手机设置 -> 应用启动管理：将“喝水提醒”和“华为运动健康”均设为允许自启动与允许后台活动，并关闭“管理闲置应用”。\n\n" +
            "4. 连接手表同步震动\n" +
            "打开“华为运动健康” -> 设备 -> WATCH GT 6 Pro -> 消息通知：开启总开关并勾选“喝水提醒”；若希望亮屏时手表也震动，请关闭“使用手机时静默通知”。"

        AlertDialog.Builder(this)
            .setTitle("权限与手表联动使用说明")
            .setMessage(message)
            .setPositiveButton("我知道了", null)
            .show()
    }

    private fun refreshDashboard() {
        val cfg = ConfigStore.load(this)
        val enabled = ConfigStore.isEnabled(this)

        tvHeroInterval.text = cfg.intervalMinutes.toString()
        tvWakeValue.text = String.format(Locale.getDefault(), "%02d:%02d", cfg.wakeHour, cfg.wakeMinute)
        tvSleepValue.text = String.format(Locale.getDefault(), "%02d:%02d", cfg.sleepHour, cfg.sleepMinute)
        tvLunchValue.text = String.format(
            Locale.getDefault(),
            "%02d:%02d - %02d:%02d",
            cfg.lunchStartHour, cfg.lunchStartMinute,
            cfg.lunchEndHour, cfg.lunchEndMinute
        )

        if (enabled) {
            tvStatusBadge.text = "运行中  >"
            tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_green_grad)
            tvStatusBadge.setTextColor(ContextCompat.getColor(this, android.R.color.white))
            val nextMillis = WaterScheduler.findNextTriggerTimeMillis(cfg)
            tvNextRemind.text = if (nextMillis != null) {
                val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
                "下一次提醒：${sdf.format(Date(nextMillis))}"
            } else {
                "下一次提醒：近期无计划"
            }
        } else {
            tvStatusBadge.text = "已暂停  >"
            tvStatusBadge.setBackgroundResource(R.drawable.bg_badge_gray)
            tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.badge_gray_text))
            tvNextRemind.text = "下一次提醒：未开启"
        }

        applyRuleBadge(tvWeekendBadge, cfg.skipWeekend)
        applyRuleBadge(tvHolidayBadge, cfg.skipHoliday)
    }

    private fun applyRuleBadge(view: TextView, active: Boolean) {
        if (active) {
            view.text = "已开启"
            view.setBackgroundResource(R.drawable.bg_badge_green_soft)
            view.setTextColor(ContextCompat.getColor(this, R.color.badge_green_text))
        } else {
            view.text = "已关闭"
            view.setBackgroundResource(R.drawable.bg_badge_gray)
            view.setTextColor(ContextCompat.getColor(this, R.color.badge_gray_text))
        }
    }
}
