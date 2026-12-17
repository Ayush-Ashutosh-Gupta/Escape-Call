package com.ayushashutoshgupta.escapecall

import android.app.Application
import com.ayushashutoshgupta.escapecall.data.EscapeCallPreferences
import com.ayushashutoshgupta.escapecall.service.EscapeCallService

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
