package com.example

import android.app.Application
import com.example.data.EscapeCallPreferences
import com.example.service.EscapeCallService

class EscapeCallApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs = EscapeCallPreferences.getInstance(this)
        if (prefs.settings.value.isServiceActive) {
            try {
                EscapeCallService.startService(this)
            } catch (e: Exception) {
                // Background start restriction handling if any
            }
        }
    }
}
