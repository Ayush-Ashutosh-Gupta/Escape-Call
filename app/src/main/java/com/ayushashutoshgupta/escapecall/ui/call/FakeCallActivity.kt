package com.ayushashutoshgupta.escapecall.ui.call

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.ayushashutoshgupta.escapecall.audio.RingtoneAudioPlayer
import com.ayushashutoshgupta.escapecall.audio.VibrationManagerHelper
import com.ayushashutoshgupta.escapecall.data.EscapeCallPreferences
import com.ayushashutoshgupta.escapecall.service.EscapeCallService
import com.ayushashutoshgupta.escapecall.ui.theme.MyApplicationTheme

class FakeCallActivity : ComponentActivity() {

    private lateinit var ringtonePlayer: RingtoneAudioPlayer
    private lateinit var vibrationHelper: VibrationManagerHelper
    private lateinit var preferences: EscapeCallPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        configureWindowForLockscreen()

        preferences = EscapeCallPreferences.getInstance(this)
        ringtonePlayer = RingtoneAudioPlayer(this)
        vibrationHelper = VibrationManagerHelper(this)

        val currentSettings = preferences.settings.value

        // Cancel incoming call notification if active
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        notificationManager?.cancel(EscapeCallService.CALL_NOTIFICATION_ID)

        // Start ringing and vibration immediately
        ringtonePlayer.startRingtone(currentSettings.ringtoneStyle)
        vibrationHelper.startVibration(currentSettings.vibrationPattern)

        setContent {
            val settings by preferences.settings.collectAsState()

            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF090D16)
                ) {
                    FakeCallScreen(
                        settings = settings,
                        onAcceptCall = {
                            // Stop ringtone and vibration, start looped caller voice (Man / Woman)
                            ringtonePlayer.stop()
                            vibrationHelper.stop()
                            if (settings.simulateVoiceAudio) {
                                ringtonePlayer.startSimulatedVoice(settings.callerVoice)
                            }
                        },
                        onDeclineCall = {
                            stopAllMedia()
                            window.decorView.postDelayed({ finish() }, 400)
                        },
                        onEndCall = {
                            stopAllMedia()
                            window.decorView.postDelayed({ finish() }, 400)
                        }
                    )
                }
            }
        }
    }

    private fun configureWindowForLockscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            keyguardManager?.requestDismissKeyguard(this, null)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.hide(android.view.WindowInsets.Type.statusBars() or android.view.WindowInsets.Type.navigationBars())
            window.insetsController?.systemBarsBehavior = android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )
    }

    private fun stopAllMedia() {
        ringtonePlayer.stop()
        vibrationHelper.stop()
    }

    override fun onStop() {
        super.onStop()
        stopAllMedia()
    }

    override fun onDestroy() {
        super.onDestroy()
        ringtonePlayer.release()
        vibrationHelper.stop()
    }
}
