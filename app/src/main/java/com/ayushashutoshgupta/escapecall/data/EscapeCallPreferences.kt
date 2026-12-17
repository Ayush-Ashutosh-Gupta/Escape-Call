package com.ayushashutoshgupta.escapecall.data

import android.content.Context
import android.content.SharedPreferences
import com.ayushashutoshgupta.escapecall.model.CallerVoice
import com.ayushashutoshgupta.escapecall.model.RingtoneStyle
import com.ayushashutoshgupta.escapecall.model.TriggerMode
import com.ayushashutoshgupta.escapecall.model.VibrationPattern
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EscapeCallSettings(
    val isServiceActive: Boolean = true,
    val callerName: String = "Mom",
    val callerNumber: String = "+1 (555) 349-8201",
    val callerLocation: String = "Mobile",
    val avatarKey: String = "mom",
    val customAvatarUri: String? = null,
    val triggerMode: TriggerMode = TriggerMode.VOLUME_ANY,
    val requireSecondShake: Boolean = false,
    val shakeSensitivity: Float = 15.0f, // m/s^2 acceleration threshold
    val ringtoneStyle: RingtoneStyle = RingtoneStyle.CLASSIC_BELL,
    val vibrationPattern: VibrationPattern = VibrationPattern.PULSE,
    val delaySeconds: Int = 0,
    val simulateVoiceAudio: Boolean = true,
    val callerVoice: CallerVoice = CallerVoice.FEMALE,
    val showCallerPhoto: Boolean = true
)

class EscapeCallPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("escape_call_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<EscapeCallSettings> = _settings.asStateFlow()

    private fun loadSettings(): EscapeCallSettings {
        val triggerModeStr = prefs.getString("trigger_mode", TriggerMode.VOLUME_ANY.name) ?: TriggerMode.VOLUME_ANY.name
        val ringtoneStr = prefs.getString("ringtone_style", RingtoneStyle.CLASSIC_BELL.name) ?: RingtoneStyle.CLASSIC_BELL.name
        val vibrationStr = prefs.getString("vibration_pattern", VibrationPattern.PULSE.name) ?: VibrationPattern.PULSE.name
        val callerVoiceStr = prefs.getString("caller_voice", CallerVoice.FEMALE.name) ?: CallerVoice.FEMALE.name

        return EscapeCallSettings(
            isServiceActive = prefs.getBoolean("service_active", true),
            callerName = prefs.getString("caller_name", "Mom") ?: "Mom",
            callerNumber = prefs.getString("caller_number", "+1 (555) 349-8201") ?: "+1 (555) 349-8201",
            callerLocation = prefs.getString("caller_location", "Mobile") ?: "Mobile",
            avatarKey = prefs.getString("avatar_key", "mom") ?: "mom",
            customAvatarUri = prefs.getString("custom_avatar_uri", null),
            triggerMode = try { TriggerMode.valueOf(triggerModeStr) } catch (e: Exception) { TriggerMode.VOLUME_ANY },
            requireSecondShake = prefs.getBoolean("require_second_shake", false),
            shakeSensitivity = prefs.getFloat("shake_sensitivity", 15.0f),
            ringtoneStyle = try { RingtoneStyle.valueOf(ringtoneStr) } catch (e: Exception) { RingtoneStyle.CLASSIC_BELL },
            vibrationPattern = try { VibrationPattern.valueOf(vibrationStr) } catch (e: Exception) { VibrationPattern.PULSE },
            delaySeconds = prefs.getInt("delay_seconds", 0),
            simulateVoiceAudio = prefs.getBoolean("simulate_voice", true),
            callerVoice = try { CallerVoice.valueOf(callerVoiceStr) } catch (e: Exception) { CallerVoice.FEMALE },
            showCallerPhoto = prefs.getBoolean("show_caller_photo", true)
        )
    }

    fun updateSettings(transform: (EscapeCallSettings) -> EscapeCallSettings) {
        val updated = transform(_settings.value)
        prefs.edit().apply {
            putBoolean("service_active", updated.isServiceActive)
            putString("caller_name", updated.callerName)
            putString("caller_number", updated.callerNumber)
            putString("caller_location", updated.callerLocation)
            putString("avatar_key", updated.avatarKey)
            putString("custom_avatar_uri", updated.customAvatarUri)
            putString("trigger_mode", updated.triggerMode.name)
            putBoolean("require_second_shake", updated.requireSecondShake)
            putFloat("shake_sensitivity", updated.shakeSensitivity)
            putString("ringtone_style", updated.ringtoneStyle.name)
            putString("vibration_pattern", updated.vibrationPattern.name)
            putInt("delay_seconds", updated.delaySeconds)
            putBoolean("simulate_voice", updated.simulateVoiceAudio)
            putString("caller_voice", updated.callerVoice.name)
            putBoolean("show_caller_photo", updated.showCallerPhoto)
            apply()
        }
        _settings.value = updated
    }

    companion object {
        @Volatile
        private var INSTANCE: EscapeCallPreferences? = null

        fun getInstance(context: Context): EscapeCallPreferences {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: EscapeCallPreferences(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}
