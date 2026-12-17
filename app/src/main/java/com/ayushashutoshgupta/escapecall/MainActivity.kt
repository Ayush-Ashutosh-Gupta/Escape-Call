package com.ayushashutoshgupta.escapecall

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.ayushashutoshgupta.escapecall.data.EscapeCallPreferences
import com.ayushashutoshgupta.escapecall.service.EscapeCallService
import com.ayushashutoshgupta.escapecall.ui.call.FakeCallActivity
import com.ayushashutoshgupta.escapecall.ui.dashboard.SettingsDashboardScreen
import com.ayushashutoshgupta.escapecall.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private lateinit var preferences: EscapeCallPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        preferences = EscapeCallPreferences.getInstance(this)

        // Ensure service is running if active in settings
        if (preferences.settings.value.isServiceActive) {
            EscapeCallService.startService(this)
        }

        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SettingsDashboardScreen(
                        preferences = preferences,
                        onLaunchTestCall = { delaySeconds ->
                            if (delaySeconds <= 0) {
                                val intent = Intent(this@MainActivity, FakeCallActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                }
                                startActivity(intent)
                            } else {
                                EscapeCallService.triggerCall(this@MainActivity, delaySeconds)
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            EscapeCallService.onVolumeDownKeyPressed()
        }
        return super.onKeyDown(keyCode, event)
    }
}
