package com.example.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.EscapeCallPreferences
import com.example.model.TriggerMode
import com.example.ui.call.FakeCallActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class EscapeCallService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private lateinit var preferences: EscapeCallPreferences
    private var cpuWakeLock: PowerManager.WakeLock? = null
    private lateinit var audioManager: AudioManager

    // Volume Down button detection state
    private var lastVolumeDownTime = 0L
    private var volumeHoldStartTime = 0L
    private val volumeDownTaps = mutableListOf<Long>()
    private var previousVolume = -1

    // Delay trigger handler
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingCallRunnable: Runnable? = null

    // Volume and Screen State BroadcastReceiver
    private val hardwareEventReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action
            if (action == "android.media.VOLUME_CHANGED_ACTION") {
                val streamType = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
                val currentVol = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1)
                val prevVol = intent.getIntExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", -1)

                // Volume down detected (volume decreased, or volume down pressed at minimum volume)
                if (currentVol <= prevVol || currentVol == 0) {
                    processVolumeDownEvent()
                }
            }
        }
    }

    // ContentObserver as companion for volume change detection
    private var volumeObserver: ContentObserver? = null

    override fun onCreate() {
        super.onCreate()
        preferences = EscapeCallPreferences.getInstance(this)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        previousVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

        acquireCpuWakeLock()
        createNotificationChannels()
        startForeground(NOTIFICATION_ID, buildForegroundNotification())

        // Register Hardware Volume event receiver
        val filter = IntentFilter().apply {
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(hardwareEventReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(hardwareEventReceiver, filter)
        }

        // Register volume content observer
        try {
            volumeObserver = object : ContentObserver(mainHandler) {
                override fun onChange(selfChange: Boolean) {
                    super.onChange(selfChange)
                    val curr = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                    if (curr <= previousVolume || curr == 0) {
                        processVolumeDownEvent()
                    }
                    previousVolume = curr
                }
            }
            contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                volumeObserver!!
            )
        } catch (e: Exception) {
            Log.w("EscapeCallService", "Volume observer registration note: ${e.message}")
        }

        serviceScope.launch {
            preferences.settings.collect { settings ->
                if (!settings.isServiceActive) {
                    stopSelf()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        acquireCpuWakeLock()

        when (intent?.action) {
            ACTION_TRIGGER_NOW -> {
                val delay = intent.getIntExtra(EXTRA_DELAY_SECONDS, 0)
                executeFakeCall(delay)
            }
            ACTION_STOP_SERVICE -> {
                preferences.updateSettings { it.copy(isServiceActive = false) }
                stopSelf()
            }
        }
        return START_STICKY
    }

    fun processVolumeDownEvent() {
        val settings = preferences.settings.value
        if (!settings.isServiceActive) return

        val now = SystemClock.elapsedRealtime()

        // 1. Triple Tap Detection (3 clicks within 2.5 seconds)
        if (settings.triggerMode == TriggerMode.VOLUME_TRIPLE || settings.triggerMode == TriggerMode.VOLUME_ANY) {
            volumeDownTaps.removeAll { now - it > 2500L }
            volumeDownTaps.add(now)

            if (volumeDownTaps.size >= 3) {
                volumeDownTaps.clear()
                Log.d("EscapeCallService", "3 Rapid Volume Down taps detected! Launching escape call.")
                provideTactilePocketFeedback()
                executeFakeCall(settings.delaySeconds)
                return
            }
        }

        // 2. Volume Down Hold Detection (Holding down for 3 seconds)
        if (settings.triggerMode == TriggerMode.VOLUME_HOLD || settings.triggerMode == TriggerMode.VOLUME_ANY) {
            if (now - lastVolumeDownTime < 1100L) {
                val holdDuration = now - volumeHoldStartTime
                if (holdDuration >= 2800L) {
                    volumeHoldStartTime = 0L
                    lastVolumeDownTime = 0L
                    Log.d("EscapeCallService", "Volume Down button held for 3s! Launching escape call.")
                    provideTactilePocketFeedback()
                    executeFakeCall(settings.delaySeconds)
                    return
                }
            } else {
                volumeHoldStartTime = now
            }
            lastVolumeDownTime = now
        }
    }

    private fun acquireCpuWakeLock() {
        if (cpuWakeLock == null || cpuWakeLock?.isHeld == false) {
            try {
                val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
                cpuWakeLock = powerManager?.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "EscapeCall:PersistentWakeLock"
                )?.apply {
                    setReferenceCounted(false)
                    acquire()
                }
            } catch (e: Exception) {
                Log.e("EscapeCallService", "Error acquiring partial wake lock: ${e.message}")
            }
        }
    }

    private fun provideTactilePocketFeedback() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val timings = longArrayOf(0, 100, 100, 100)
                    val amplitudes = intArrayOf(0, 200, 0, 200)
                    vibrator.vibrate(android.os.VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 100, 100, 100), -1)
                }
            }
        } catch (e: Exception) {
            Log.w("EscapeCallService", "Tactile feedback error: ${e.message}")
        }
    }

    private fun executeFakeCall(delaySeconds: Int) {
        pendingCallRunnable?.let { mainHandler.removeCallbacks(it) }

        if (delaySeconds <= 0) {
            launchFakeCallActivity()
        } else {
            val runnable = Runnable {
                launchFakeCallActivity()
            }
            pendingCallRunnable = runnable
            mainHandler.postDelayed(runnable, delaySeconds * 1000L)
        }
    }

    private fun launchFakeCallActivity() {
        try {
            // Wake up screen if turned off
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            @Suppress("DEPRECATION")
            val screenWakeLock = powerManager?.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE,
                "EscapeCall:ScreenWakeLock"
            )
            screenWakeLock?.acquire(5000)

            val callIntent = Intent(this, FakeCallActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }

            val fullScreenPendingIntent = PendingIntent.getActivity(
                this,
                CALL_NOTIFICATION_ID,
                callIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val settings = preferences.settings.value

            // Build full-screen intent notification
            val incomingCallNotification = NotificationCompat.Builder(this, CHANNEL_CALL_ID)
                .setSmallIcon(R.drawable.escape_call_icon)
                .setContentTitle(settings.callerName)
                .setContentText("Incoming Escape Call...")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setFullScreenIntent(fullScreenPendingIntent, true)
                .setContentIntent(fullScreenPendingIntent)
                .setAutoCancel(true)
                .setOngoing(true)
                .build()

            val notificationManager = NotificationManagerCompat.from(this)
            try {
                notificationManager.notify(CALL_NOTIFICATION_ID, incomingCallNotification)
            } catch (e: SecurityException) {
                Log.w("EscapeCallService", "Permission issue for notification: ${e.message}")
            }

            try {
                fullScreenPendingIntent.send()
            } catch (e: Exception) {
                Log.d("EscapeCallService", "PendingIntent direct send note: ${e.message}")
            }

            // Direct start activity (guaranteed when SYSTEM_ALERT_WINDOW is granted)
            try {
                startActivity(callIntent)
            } catch (e: Exception) {
                Log.w("EscapeCallService", "Direct startActivity note: ${e.message}")
            }
        } catch (e: Exception) {
            Log.e("EscapeCallService", "Failed to launch FakeCallActivity: ${e.message}")
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            // 1. Persistent background listener channel
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.service_notification_channel),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.service_notification_desc)
                setShowBadge(false)
            }
            manager?.createNotificationChannel(serviceChannel)

            // 2. High-priority full screen incoming call channel
            val callChannel = NotificationChannel(
                CHANNEL_CALL_ID,
                getString(R.string.incoming_call_channel),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen alert for incoming escape calls"
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager?.createNotificationChannel(callChannel)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java)
        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val triggerNowIntent = Intent(this, EscapeCallService::class.java).apply {
            action = ACTION_TRIGGER_NOW
            putExtra(EXTRA_DELAY_SECONDS, 0)
        }
        val triggerNowPendingIntent = PendingIntent.getService(
            this,
            1,
            triggerNowIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentText("Volume button trigger active (Hold 3s or 3 taps)")
            .setSmallIcon(R.drawable.escape_call_icon)
            .setContentIntent(openAppPendingIntent)
            .setOngoing(true)
            .addAction(R.drawable.escape_call_icon, "Trigger Call Now", triggerNowPendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        pendingCallRunnable?.let { mainHandler.removeCallbacks(it) }
        try {
            unregisterReceiver(hardwareEventReceiver)
        } catch (e: Exception) {
            // Receiver safety
        }
        try {
            volumeObserver?.let { contentResolver.unregisterContentObserver(it) }
        } catch (e: Exception) {
            // Observer safety
        }
        try {
            if (cpuWakeLock?.isHeld == true) {
                cpuWakeLock?.release()
            }
        } catch (e: Exception) {
            // Wake lock release safety
        }
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "escape_call_service_channel"
        const val CHANNEL_CALL_ID = "escape_call_incoming_channel"
        const val NOTIFICATION_ID = 9012
        const val CALL_NOTIFICATION_ID = 9013
        const val ACTION_TRIGGER_NOW = "com.example.escapecall.ACTION_TRIGGER_NOW"
        const val ACTION_STOP_SERVICE = "com.example.escapecall.ACTION_STOP_SERVICE"
        const val EXTRA_DELAY_SECONDS = "extra_delay_seconds"

        private var activeServiceInstance: EscapeCallService? = null

        fun onVolumeDownKeyPressed() {
            activeServiceInstance?.processVolumeDownEvent()
        }

        fun startService(context: Context) {
            val intent = Intent(context, EscapeCallService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, EscapeCallService::class.java)
            context.stopService(intent)
        }

        fun triggerCall(context: Context, delaySeconds: Int = 0) {
            val intent = Intent(context, EscapeCallService::class.java).apply {
                action = ACTION_TRIGGER_NOW
                putExtra(EXTRA_DELAY_SECONDS, delaySeconds)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}


