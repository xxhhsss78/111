package com.dragonfocus

import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private var start = 22 * 60
    private var end = 7 * 60
    private var scheduleOn = false
    private lateinit var startText: TextView
    private lateinit var endText: TextView
    private lateinit var statusText: TextView
    private lateinit var selectedText: TextView
    private lateinit var growthText: TextView
    private lateinit var xpText: TextView
    private lateinit var streakText: TextView
    private lateinit var growthProgress: ProgressBar

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        super.onCreate(savedInstanceState)
        start = FocusPrefs.startMinute(this); end = FocusPrefs.endMinute(this); scheduleOn = FocusPrefs.enabled(this)
        buildUi(); refresh()
    }

    private fun buildUi() {
        val outer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 22, 20, 20); setBackgroundColor(0xFFFFF7FB.toInt()) }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, 0, 24) }
        fun text(value: String, size: Float, color: Int = 0xFF49334F.toInt()) = TextView(this).apply { text = value; textSize = size; setTextColor(color); setPadding(0, 6, 0, 6) }
        fun button(label: String, action: () -> Unit) = Button(this).apply { text = label; isAllCaps = false; setOnClickListener { action() } }
        fun section(label: String) { content.addView(text(label, 19f)) }

        content.addView(text("🐉 龙娘专注屋", 28f))
        content.addView(text("和龙娘一起成长的每一天", 14f, 0xFF8A718C.toInt()))

        // Companion growth dashboard
        val hero = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18, 16, 18, 16); setBackgroundColor(0xFFF0E6F5.toInt()) }
        hero.addView(text("🐲 银白龙娘 · 陪伴中", 21f))
        growthText = text("羁绊 Lv.1 · 初次相遇", 17f); hero.addView(growthText)
        xpText = text("羁绊经验 0 / 100", 14f); hero.addView(xpText)
        growthProgress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100; progress = 0 }
        hero.addView(growthProgress, LinearLayout.LayoutParams(-1, 12))
        streakText = text("连续专注打卡：0 天 · 累计奖励：0 次", 13f); hero.addView(streakText)
        hero.addView(text("主人，今天也一起努力一点点吧。完成专注后，记得回来领取羁绊奖励哦。💕", 14f))
        hero.addView(button("完成专注后领取 +20 羁绊经验") { claimReward() })
        content.addView(hero)

        content.addView(button("💗 龙娘陪伴聊天（AI 文字）") { startActivity(Intent(this, ChatActivity::class.java)) })
        section("⏱ 专注计划")
        statusText = text("", 15f); content.addView(statusText)
        startText = text("", 16f); endText = text("", 16f)
        content.addView(button("设置专注开始时间") { pickTime(true) }); content.addView(startText)
        content.addView(button("设置专注结束时间") { pickTime(false) }); content.addView(endText)
        content.addView(button("选择需要拦截的应用") { chooseApps() })
        selectedText = text("", 14f); content.addView(selectedText)
        content.addView(button("保存并开启专注计划") { scheduleOn = true; FocusPrefs.saveSchedule(this, start, end, true); refresh() })
        content.addView(button("暂停专注计划") { scheduleOn = false; FocusPrefs.saveSchedule(this, start, end, false); refresh() })
        section("🛡 权限与服务")
        content.addView(button("打开无障碍设置（启用拦截服务）") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        content.addView(button("权限与后台运行说明") {
            AlertDialog.Builder(this).setTitle("龙娘的小提醒")
                .setMessage("请允许本应用通知，并在 iQOO 系统设置中允许后台运行/自启动（若系统提供这些选项）。无障碍服务只检测前台应用包名，不读取屏幕文字。")
                .setPositiveButton("知道啦", null).show()
        })
        content.addView(text("说明：羁绊奖励由主人在完成专注后手动领取；当前版本不会伪称自动测量真实专注质量。应用也不是设备管理器，用户仍可在系统设置中关闭无障碍服务或卸载应用。", 12f, 0xFF806B82.toInt()))
        scroll.addView(content); outer.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f)); setContentView(outer)
    }

    private fun claimReward() {
        if (GrowthPrefs.claim(this)) {
            refresh()
            AlertDialog.Builder(this).setTitle("🐉 羁绊增加啦！")
                .setMessage("主人辛苦了！龙娘收到了这份努力，羁绊经验 +20。下次专注完成后再来领取吧。💕")
                .setPositiveButton("好耶", null).show()
        } else AlertDialog.Builder(this).setTitle("今天已经领取过啦")
            .setMessage("每天完成一次专注打卡就能获得羁绊奖励。明天龙娘还会在这里等主人。")
            .setPositiveButton("知道啦", null).show()
    }

    private fun pickTime(isStart: Boolean) {
        val value = if (isStart) start else end
        TimePickerDialog(this, { _, hour, minute ->
            val mins = hour * 60 + minute
            if (isStart) start = mins else end = mins
            FocusPrefs.saveSchedule(this, start, end, scheduleOn); refresh()
        }, value / 60, value % 60, true).show()
    }

    private fun chooseApps() {
        val pm = packageManager
        val apps = pm.getInstalledApplications(0).filter { it.packageName != packageName && pm.getLaunchIntentForPackage(it.packageName) != null }
            .sortedBy { pm.getApplicationLabel(it).toString().lowercase() }
        val chosen = FocusPrefs.packages(this).toMutableSet()
        val checks = apps.map { app -> CheckBox(this).apply { text = pm.getApplicationLabel(app).toString(); isChecked = chosen.contains(app.packageName); tag = app.packageName; setPadding(18, 12, 18, 12) } }
        val container = ScrollView(this); val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        checks.forEach { list.addView(it) }; container.addView(list)
        AlertDialog.Builder(this).setTitle("选择要拦截的应用").setView(container)
            .setPositiveButton("保存") { _, _ -> FocusPrefs.setPackages(this, checks.filter { it.isChecked }.mapNotNull { it.tag as? String }.toSet()); refresh() }
            .setNegativeButton("取消", null).show()
    }

    private fun fmt(minutes: Int) = "%02d:%02d".format(minutes / 60, minutes % 60)
    private fun refresh() {
        startText.text = "开始：${fmt(start)}"; endText.text = "结束：${fmt(end)}"
        statusText.text = if (scheduleOn) "计划已开启 · ${if (FocusPrefs.isFocusNow(this)) "当前处于专注时段" else "等待专注时段"}" else "计划已暂停"
        selectedText.text = "已选择 ${FocusPrefs.packages(this).size} 个应用"
        val s = GrowthPrefs.state(this)
        growthText.text = "羁绊 Lv.${s.level} · ${s.title}"
        xpText.text = "羁绊经验 ${s.levelXp} / 100（累计 ${s.xp}）"
        growthProgress.progress = s.levelXp
        streakText.text = "连续专注打卡：${s.streak} 天 · 累计奖励：${s.totalClaims} 次 · 今日 ${s.todayClaims}/1"
    }
}
