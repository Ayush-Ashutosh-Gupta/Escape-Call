package com.ayushashutoshgupta.escapecall.model

import androidx.annotation.DrawableRes
import com.ayushashutoshgupta.escapecall.R

enum class TriggerMode(val title: String, val subtitle: String) {
    VOLUME_HOLD("Hold Volume Down (3-5s)", "Hold down the volume down button for 3 seconds"),
    VOLUME_TRIPLE("3 Rapid Volume Down Taps", "Click volume down button 3 times in quick succession"),
    VOLUME_ANY("Any Volume Down Gesture", "Either hold for 3s or tap 3 times quickly")
}

enum class RingtoneStyle(val title: String, val description: String) {
    CLASSIC_BELL("Classic Phone", "Standard telephone dual-tone ring"),
    MARIMBA_DIGITAL("Digital Marimba", "Melodic marimba ringtone sequence"),
    MODERN_CHIME("Modern Chime", "Contemporary elegant dual chime"),
    RETRO_PHONE("Retro Bell", "Old-fashioned mechanical ring"),
    SILENT("Silent / Vibrate Only", "No audio, tactile vibration only")
}

enum class VibrationPattern(val title: String, val timings: LongArray) {
    PULSE("Pulse", longArrayOf(0, 500, 300, 500, 300, 500, 1000)),
    CONTINUOUS("Continuous", longArrayOf(0, 1000, 400, 1000, 400)),
    HEARTBEAT("Heartbeat", longArrayOf(0, 200, 150, 200, 800)),
    SOS("SOS Pattern", longArrayOf(0, 150, 100, 150, 100, 150, 400, 400, 200, 400, 200, 400, 400, 150, 100, 150, 100, 150, 1000)),
    OFF("Off", longArrayOf(0, 0))
}

enum class CallerVoice(val title: String, val description: String, val gender: String) {
    FEMALE("Woman's Voice", "Says 'Hi, hello... hello? Can you hear me?' in a female voice", "Female"),
    MALE("Man's Voice", "Says 'Hi, hello... hello? Can you hear me?' in a male voice", "Male")
}

data class CallerPreset(
    val id: String,
    val name: String,
    val number: String,
    val location: String,
    val avatarKey: String,
    @DrawableRes val drawableRes: Int? = null
)

val DEFAULT_CALLER_PRESETS = listOf(
    CallerPreset("mom", "Mom", "+1 (555) 349-8201", "Mobile", "mom", R.drawable.avatar_mom),
    CallerPreset("boss", "Boss (Work)", "+1 (555) 890-4122", "Office", "boss", R.drawable.avatar_boss),
    CallerPreset("doctor", "Dr. Harrison", "+1 (555) 712-9034", "Medical Clinic", "doctor", null),
    CallerPreset("police", "County Dispatch", "+1 (555) 911-0044", "Urgent", "police", null),
    CallerPreset("landlord", "Apartment Manager", "+1 (555) 431-7788", "Mobile", "landlord", null),
    CallerPreset("delivery", "Courier Delivery", "+1 (555) 602-1144", "Delivery Partner", "delivery", null)
)
