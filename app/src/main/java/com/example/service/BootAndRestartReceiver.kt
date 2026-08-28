package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.EscapeCallPreferences

class BootAndRestartReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        Log.d("BootAndRestartReceiver", "Received broadcast: ${intent?.action}")

        val prefs = EscapeCallPreferences.getInstance(context)
        if (prefs.settings.value.isServiceActive) {
            try {
                EscapeCallService.startService(context)
            } catch (e: Exception) {
                Log.e("BootAndRestartReceiver", "Error restarting EscapeCallService: ${e.message}")
            }
        }
    }
}
