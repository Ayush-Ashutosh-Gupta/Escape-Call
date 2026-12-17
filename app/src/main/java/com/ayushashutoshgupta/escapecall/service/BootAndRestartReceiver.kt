package com.ayushashutoshgupta.escapecall.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ayushashutoshgupta.escapecall.data.EscapeCallPreferences

class BootAndRestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return

        val prefs = EscapeCallPreferences.getInstance(context)
        if (prefs.settings.value.isServiceActive) {
            try {
                EscapeCallService.startService(context)
            } catch (e: Exception) {
            }
        }
    }
}
