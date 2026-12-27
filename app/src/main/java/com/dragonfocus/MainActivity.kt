package com.dragonfocus

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Calendar

class MainActivity : Activity() {
    private var start = 22 * 60
    private var end = 7 * 60
    private var scheduleOn = false
    private lateinit var startText: TextView
    private lateinit var endText: TextView
    private lateinit var statusText: TextView
    private lateinit var selectedText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        start = FocusPrefs.startMinute(this)
        end = FocusPrefs.endMinute(this)
        scheduleOn = FocusPrefs.enabled(this)
        buildUi()
        refresh()
    }

    private fun buildUi() {
        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(0xFFFFF7FB.toInt())
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 20)
        }
        fun text(value: String, size: Float, color: Int = 0xFF49334F.toInt()) =
            TextView(this).apply {
                text = value; textSize = size; setTextColor(color)
                setPadding(0, 8, 0, 8)
            }
        fun button(label: String, action: () -> Unit) =
            Button(this).apply { text = label; setOnClickListener { action() } }

        content.addView(text("🐉 龙娘专注屋", 28f))
        content.addView(text("温柔陪伴 · 认真专注 · 不打扰重要时刻", 14f))
        statusText = text("", 16f)
        content.addView(statusText)

        startText = text("", 17f)
        endText = text("", 17f)
        content.addView(button("设置专注开始时间") { pickTime(true) })
        content.addView(startText)
        content.addView(button("设置专注结束时间") { pickTime(false) })
        content.addView(endText)
        content.addView(button("选择需要拦截的应用") { chooseApps() })
        selectedText = text("", 14f)
        content.addView(selectedText)
        content.addView(button("🐉 和龙娘聊天（AI 陪伴）") {
            startActivity(Intent(this, ChatActivity::class.java))
        })

        content.addView(button("保存并开启专注计划") {
            scheduleOn = true
            FocusPrefs.saveSchedule(this, start, end, true)
            refresh()
        })
        content.addView(button("暂停专注计划") {
            scheduleOn = false
            FocusPrefs.saveSchedule(this, start, end, false)
            refresh()
        })
        content.addView(button("打开无障碍设置（启用拦截服务）") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        })
        content.addView(button("检查应用权限说明") {
            AlertDialog.Builder(this)
                .setTitle("龙娘的小提醒")
                .setMessage("请允许本应用通知，并在 iQOO 系统设置中允许后台运行/自启动（若系统提供这些选项）。无障碍服务只检测前台应用包名，不读取屏幕文字。")
                .setPositiveButton("知道啦", null).show()
        })
        content.addView(text("注意：本应用不是设备管理器或家长控制软件。用户仍可在系统设置中关闭无障碍服务、强行停止或卸载应用。", 12f, 0xFF806B82.toInt()))
        scroll.addView(content)
        outer.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(outer)
    }

    private fun pickTime(isStart: Boolean) {
        val value = if (isStart) start else end
        TimePickerDialog(this, { _, hour, minute ->
            val mins = hour * 60 + minute
            if (isStart) start = mins else end = mins
            FocusPrefs.saveSchedule(this, start, end, scheduleOn)
            refresh()
        }, value / 60, value % 60, true).show()
    }

    private fun chooseApps() {
        val pm = packageManager
        val apps = pm.getInstalledApplications(0)
            .filter { it.packageName != packageName && pm.getLaunchIntentForPackage(it.packageName) != null }
            .sortedBy { pm.getApplicationLabel(it).toString().lowercase() }
        val chosen = FocusPrefs.packages(this).toMutableSet()
        val checks = apps.map { app ->
            CheckBox(this).apply {
                text = pm.getApplicationLabel(app).toString()
                isChecked = chosen.contains(app.packageName)
                tag = app.packageName
                setPadding(18, 12, 18, 12)
            }
        }
        val container = ScrollView(this)
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        checks.forEach { list.addView(it) }
        container.addView(list)
        AlertDialog.Builder(this)
            .setTitle("选择要拦截的应用")
            .setView(container)
            .setPositiveButton("保存") { _, _ ->
                val newSet = checks.filter { it.isChecked }.mapNotNull { it.tag as? String }.toSet()
                FocusPrefs.setPackages(this, newSet)
                refresh()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun fmt(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

    private fun refresh() {
        startText.text = "开始：${fmt(start)}"
        endText.text = "结束：${fmt(end)}"
        statusText.text = if (scheduleOn) "计划已开启 · ${if (FocusPrefs.isFocusNow(this)) "当前处于专注时段" else "等待专注时段"}"
                          else "计划已暂停"
        val count = FocusPrefs.packages(this).size
        selectedText.text = "已选择 $count 个应用"
    }
}
