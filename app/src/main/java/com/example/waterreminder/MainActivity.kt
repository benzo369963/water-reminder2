package com.example.waterreminder

import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.TextView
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

        findViewById<TextView>(R.id.btnTopGuide).setOnClickListener {
            showSetupGuideDialog()
        }

        val openSettingsListener = View.OnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<LinearLayout>(R.id.btnEnterSettings).setOnClickListener(openSettingsListener)
        tvStatusBadge.setOnClickListener(openSettingsListener)
    }

    override fun onResume() {
        super.onResume()
        refreshDashboard()
    }

    private fun showSetupGuideDialog() {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(R.layout.dialog_guide)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.90).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.findViewById<TextView>(R.id.btnCloseGuide).setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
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
