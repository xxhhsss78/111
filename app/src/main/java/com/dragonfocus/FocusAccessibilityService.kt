package com.dragonfocus

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class FocusAccessibilityService : AccessibilityService() {
    private var windowManager: WindowManager? = null
    private var blocker: View? = null
    private var lastPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        // The accessibility overlay can generate events attributed to this app.
        // Do not remove the blocker in response to its own overlay event.
        if (pkg == packageName) {
            if (blocker == null) lastPackage = pkg
            return
        }
        if (pkg == lastPackage && blocker != null) return
        lastPackage = pkg

        val shouldBlock = FocusPrefs.isFocusNow(this) &&
            FocusPrefs.packages(this).contains(pkg)
        if (shouldBlock) showBlocker() else removeBlocker()
    }

    private fun showBlocker() {
        if (blocker != null) return
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 48, 32, 48)
            setBackgroundColor(Color.rgb(255, 244, 250))
        }
        root.addView(TextView(this).apply {
            text = "🐉 龙娘的专注结界"
            textSize = 26f
            setTextColor(Color.rgb(91, 48, 93))
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "先休息一下眼睛吧。你设定的专注时间还没结束。\n完成手头的目标后，再回来找我也不迟。"
            textSize = 17f
            setTextColor(Color.rgb(91, 48, 93))
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        })
        root.addView(Button(this).apply {
            text = "回到龙娘专注屋"
            setOnClickListener {
                removeBlocker()
                val launch = packageManager.getLaunchIntentForPackage(packageName)
                launch?.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                if (launch != null) startActivity(launch)
            }
        })
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        try {
            windowManager?.addView(root, params)
            blocker = root
        } catch (_: Exception) {
            blocker = null
        }
    }

    private fun removeBlocker() {
        val view = blocker ?: return
        try { windowManager?.removeView(view) } catch (_: Exception) {}
        blocker = null
    }

    override fun onInterrupt() { removeBlocker() }

    override fun onDestroy() {
        removeBlocker()
        super.onDestroy()
    }
}
