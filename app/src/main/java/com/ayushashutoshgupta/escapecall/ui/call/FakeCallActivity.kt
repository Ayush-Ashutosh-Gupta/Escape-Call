package com.ayushashutoshgupta.escapecall.ui.call

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.ayushashutoshgupta.escapecall.MainActivity
import com.ayushashutoshgupta.escapecall.R
import com.ayushashutoshgupta.escapecall.audio.RingtoneAudioPlayer
import com.ayushashutoshgupta.escapecall.audio.VibrationManagerHelper
import com.ayushashutoshgupta.escapecall.data.EscapeCallPreferences
import com.ayushashutoshgupta.escapecall.service.EscapeCallService
import com.ayushashutoshgupta.escapecall.ui.theme.MyApplicationTheme

class FakeCallActivity : ComponentActivity() {

    private lateinit var ringtonePlayer: RingtoneAudioPlayer
    private lateinit var vibrationHelper: VibrationManagerHelper
    private lateinit var preferences: EscapeCallPreferences

    private val mainHandler = Handler(Looper.getMainLooper())
    private val incomingSession = mutableIntStateOf(0)
    private var pendingFinish: Runnable? = null
    private var pendingVoice: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        configureWindowForLockscreen()

        preferences = EscapeCallPreferences.getInstance(this)
        ringtonePlayer = RingtoneAudioPlayer(this)
        vibrationHelper = VibrationManagerHelper(this)

        // Cancel incoming call notification if active
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        notificationManager?.cancel(EscapeCallService.CALL_NOTIFICATION_ID)

        // Start ringing and vibration immediately
        startIncomingMedia()

        setContent {
            val settings by preferences.settings.collectAsState()

            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF141619)
                ) {
                    FakeCallScreen(
                        settings = settings,
                        onAcceptCall = {
                            // Stop ringtone and vibration, then start caller voice once connected.
                            stopPendingVoice()
                            stopAllMedia()
                            if (settings.simulateVoiceAudio) {
                                val voiceRunnable = Runnable {
                                    pendingVoice = null
                                    if (!isFinishing && !isDestroyed) {
                                        ringtonePlayer.startSimulatedVoice(settings.callerVoice)
                                    }
                                }
                                pendingVoice = voiceRunnable
                                mainHandler.postDelayed(voiceRunnable, 900)
                            }
                        },
                        onDeclineCall = {
                            stopAllMedia()
                            scheduleFinish(650)
                        },
                        onEndCall = {
                            stopAllMedia()
                            scheduleFinish(650)
                        },
                        onMissedCall = {
                            stopAllMedia()
                            postMissedCallNotification(settings.callerName)
                            scheduleFinish(1500)
                        },
                        onMinimizeCall = {
                            stopPendingCallbacks()
                            stopAllMedia()
                            finish()
                        },
                        onMuteChanged = { muted -> ringtonePlayer.setMuted(muted) },
                        incomingSession = incomingSession.intValue
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        stopPendingCallbacks()
        stopAllMedia()
        startIncomingMedia()
        incomingSession.intValue += 1
    }

    private fun startIncomingMedia() {
        val currentSettings = preferences.settings.value
        ringtonePlayer.startRingtone(currentSettings.ringtoneStyle)
        vibrationHelper.startVibration(currentSettings.vibrationPattern)
    }

    private fun configureWindowForLockscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        )
    }

    private fun scheduleFinish(delayMs: Long) {
        stopPendingCallbacks()
        val runnable = Runnable {
            pendingFinish = null
            if (!isFinishing && !isDestroyed) finish()
        }
        pendingFinish = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun stopPendingVoice() {
        pendingVoice?.let { mainHandler.removeCallbacks(it) }
        pendingVoice = null
    }

    private fun stopPendingCallbacks() {
        pendingFinish?.let { mainHandler.removeCallbacks(it) }
        pendingFinish = null
        stopPendingVoice()
    }

    private fun postMissedCallNotification(callerName: String) {
        try {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (manager?.getNotificationChannel(EscapeCallService.CHANNEL_CALL_ID) == null) {
                    manager?.createNotificationChannel(
                        NotificationChannel(
                            EscapeCallService.CHANNEL_CALL_ID,
                            getString(R.string.incoming_call_channel),
                            NotificationManager.IMPORTANCE_HIGH
                        )
                    )
                }
            }
            val openAppIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentIntent = PendingIntent.getActivity(
                this,
                EscapeCallService.CALL_NOTIFICATION_ID,
                openAppIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val notification = NotificationCompat.Builder(this, EscapeCallService.CHANNEL_CALL_ID)
                .setSmallIcon(R.drawable.escape_call_icon)
                .setContentTitle(callerName.ifBlank { "Unknown" })
                .setContentText("Missed call")
                .setCategory(NotificationCompat.CATEGORY_MISSED_CALL)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(this).notify(EscapeCallService.CALL_NOTIFICATION_ID, notification)
        } catch (e: Exception) {
        }
    }

    private fun stopAllMedia() {
        ringtonePlayer.stop()
        ringtonePlayer.setMuted(false)
        vibrationHelper.stop()
    }

    override fun onStop() {
        super.onStop()
        stopPendingVoice()
        stopAllMedia()
    }

    override fun onDestroy() {
        stopPendingCallbacks()
        super.onDestroy()
        ringtonePlayer.release()
        vibrationHelper.stop()
    }
}
