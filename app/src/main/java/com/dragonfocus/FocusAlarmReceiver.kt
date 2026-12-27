package com.dragonfocus

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class FocusAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // AccessibilityService evaluates the current schedule on each window event.
        // This receiver intentionally avoids launching UI from the background.
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        // Schedule preferences are persisted. The accessibility service will resume
        // observing when Android rebinds it after reboot; user must re-enable it if needed.
    }
}
