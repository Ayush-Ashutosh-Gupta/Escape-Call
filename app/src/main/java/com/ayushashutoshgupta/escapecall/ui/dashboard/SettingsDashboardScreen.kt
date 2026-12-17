package com.ayushashutoshgupta.escapecall.ui.dashboard

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.ayushashutoshgupta.escapecall.R
import com.ayushashutoshgupta.escapecall.audio.RingtoneAudioPlayer
import com.ayushashutoshgupta.escapecall.audio.VibrationManagerHelper
import com.ayushashutoshgupta.escapecall.data.EscapeCallPreferences
import com.ayushashutoshgupta.escapecall.data.EscapeCallSettings
import com.ayushashutoshgupta.escapecall.model.CallerVoice
import com.ayushashutoshgupta.escapecall.model.DEFAULT_CALLER_PRESETS
import com.ayushashutoshgupta.escapecall.model.RingtoneStyle
import com.ayushashutoshgupta.escapecall.model.TriggerMode
import com.ayushashutoshgupta.escapecall.model.VibrationPattern
import com.ayushashutoshgupta.escapecall.service.EscapeCallService
import com.ayushashutoshgupta.escapecall.ui.theme.AccentRed
import com.ayushashutoshgupta.escapecall.ui.theme.AccentRedContainer
import com.ayushashutoshgupta.escapecall.ui.theme.IndigoContainer
import com.ayushashutoshgupta.escapecall.ui.theme.IndigoDark
import com.ayushashutoshgupta.escapecall.ui.theme.IndigoPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDashboardScreen(
    preferences: EscapeCallPreferences,
    onLaunchTestCall: (Int) -> Unit
) {
    val context = LocalContext.current
    val settings by preferences.settings.collectAsState()
    val scope = rememberCoroutineScope()

    val ringtonePlayer = remember { RingtoneAudioPlayer(context) }
    val vibrationHelper = remember { VibrationManagerHelper(context) }
    var isPreviewingAudio by remember { mutableStateOf(false) }
    var isPreviewingVoice by remember { mutableStateOf(false) }

    // Countdown state for scheduled trigger
    var activeCountdown by remember { mutableIntStateOf(0) }

    // Permission launcher for Android 13+
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    // Direct Screen Takeover / Overlay permission
    var hasOverlayPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(context)
            } else true
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { sourceUri ->
            try {
                val destinationFile = File(context.filesDir, "custom_caller_avatar.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    destinationFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                preferences.updateSettings {
                    it.copy(
                        avatarKey = "custom",
                        customAvatarUri = destinationFile.absolutePath
                    )
                }
            } catch (e: Exception) {
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            ringtonePlayer.release()
            vibrationHelper.stop()
        }
    }

    var contentVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { contentVisible = true }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        AnimatedVisibility(
            visible = contentVisible,
            enter = fadeIn(animationSpec = tween(320)) + slideInVertically(initialOffsetY = { 24 })
        ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                CleanMinimalismHeader(
                    isServiceActive = settings.isServiceActive,
                    onToggleService = { active ->
                        preferences.updateSettings { it.copy(isServiceActive = active) }
                        if (active) {
                            EscapeCallService.startService(context)
                        } else {
                            EscapeCallService.stopService(context)
                        }
                    }
                )
            }

            // Direct Full-Screen Takeover Permission Alert Card
            if (!hasOverlayPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                item {
                    OverlayPermissionAlertCard(onGrantPermission = {
                        try {
                            val intent = Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        } catch (e: Exception) {
                        }
                    })
                }
            }

            // Notification permission banner if needed
            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                item {
                    PermissionAlertCard(onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    })
                }
            }

            // Active Service Status Card
            item {
                ActiveServiceCard(
                    isServiceActive = settings.isServiceActive,
                    onToggleService = { active ->
                        preferences.updateSettings { it.copy(isServiceActive = active) }
                        if (active) {
                            EscapeCallService.startService(context)
                        } else {
                            EscapeCallService.stopService(context)
                        }
                    }
                )
            }

            // Volume Down Trigger Mode Selector Card
            item {
                VolumeTriggerSelectionCard(
                    currentMode = settings.triggerMode,
                    onSelectMode = { mode ->
                        preferences.updateSettings { it.copy(triggerMode = mode) }
                    }
                )
            }

            // Fake Caller Profile Card
            item {
                CallerProfileCard(
                    settings = settings,
                    onUpdateName = { name -> preferences.updateSettings { it.copy(callerName = name) } },
                    onUpdateNumber = { number -> preferences.updateSettings { it.copy(callerNumber = number) } },
                    onUpdateLocation = { loc -> preferences.updateSettings { it.copy(callerLocation = loc) } },
                    onSelectPreset = { preset ->
                        preferences.updateSettings {
                            it.copy(
                                callerName = preset.name,
                                callerNumber = preset.number,
                                callerLocation = preset.location,
                                avatarKey = preset.avatarKey
                            )
                        }
                    },
                    onSelectAvatar = { key -> preferences.updateSettings { it.copy(avatarKey = key) } },
                    onPickCustomPhoto = { photoPickerLauncher.launch("image/*") }
                )
            }

            // Quick Escape Launcher
            item {
                QuickLaunchCard(
                    activeCountdown = activeCountdown,
                    onTriggerInstant = {
                        onLaunchTestCall(0)
                    },
                    onTriggerWithDelay = { seconds ->
                        scope.launch {
                            activeCountdown = seconds
                            while (activeCountdown > 0) {
                                delay(1000)
                                activeCountdown--
                            }
                            onLaunchTestCall(0)
                        }
                    }
                )
            }

            // Ringtone & Vibration Configuration
            item {
                AudioVibrationCard(
                    currentRingtone = settings.ringtoneStyle,
                    currentVibration = settings.vibrationPattern,
                    isPreviewingAudio = isPreviewingAudio,
                    onSelectRingtone = { style ->
                        preferences.updateSettings { it.copy(ringtoneStyle = style) }
                    },
                    onPreviewRingtone = { style ->
                        if (isPreviewingAudio) {
                            ringtonePlayer.stop()
                            isPreviewingAudio = false
                        } else {
                            if (isPreviewingVoice) {
                                ringtonePlayer.stop()
                                isPreviewingVoice = false
                            }
                            isPreviewingAudio = true
                            ringtonePlayer.playPreview(style) {
                                isPreviewingAudio = false
                            }
                        }
                    },
                    onSelectVibration = { pattern ->
                        preferences.updateSettings { it.copy(vibrationPattern = pattern) }
                        vibrationHelper.startVibration(pattern)
                        scope.launch {
                            delay(2500)
                            vibrationHelper.stop()
                        }
                    }
                )
            }

            // Caller Voice (Man vs Woman Voice)
            item {
                CallerVoiceCard(
                    settings = settings,
                    isPreviewingVoice = isPreviewingVoice,
                    onSelectVoice = { voice ->
                        preferences.updateSettings { it.copy(callerVoice = voice) }
                    },
                    onPreviewVoice = { voice ->
                        if (isPreviewingVoice) {
                            ringtonePlayer.stop()
                            isPreviewingVoice = false
                        } else {
                            if (isPreviewingAudio) {
                                ringtonePlayer.stop()
                                isPreviewingAudio = false
                            }
                            isPreviewingVoice = true
                            ringtonePlayer.playVoicePreview(voice) {
                                isPreviewingVoice = false
                            }
                        }
                    },
                    onToggleVoice = { enabled ->
                        preferences.updateSettings { it.copy(simulateVoiceAudio = enabled) }
                    }
                )
            }

            // Additional Options (Trigger Delay)
            item {
                AdvancedOptionsCard(
                    settings = settings,
                    onUpdateDelay = { delaySec -> preferences.updateSettings { it.copy(delaySeconds = delaySec) } }
                )
            }

            // Tips & Information Card
            item {
                DiscreetUsageTipsCard()
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
        }
    }
}

@Composable
private fun CleanMinimalismHeader(
    isServiceActive: Boolean,
    onToggleService: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SYSTEM UTILITIES",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.sp,
                color = IndigoPrimary
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(IndigoContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = IndigoPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "EscapeCall",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            letterSpacing = (-0.5).sp
        )
    }
}

@Composable
private fun ActiveServiceCard(
    isServiceActive: Boolean,
    onToggleService: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Active Service",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isServiceActive) "Listening in background for gestures" else "Triggers currently paused",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Switch(
                checked = isServiceActive,
                onCheckedChange = onToggleService,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = IndigoPrimary,
                    uncheckedThumbColor = Color(0xFF74777F),
                    uncheckedTrackColor = Color(0xFFC4C6D0)
                ),
                modifier = Modifier.testTag("service_toggle_switch")
            )
        }
    }
}

@Composable
private fun QuickLaunchCard(
    activeCountdown: Int,
    onTriggerInstant: () -> Unit,
    onTriggerWithDelay: (Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "Incoming Preview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Check your caller screen design & simulate escape",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (activeCountdown > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(AccentRedContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${activeCountdown}s",
                            color = AccentRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTriggerInstant,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = IndigoPrimary,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("test_call_now_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Trigger Now",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                }

                OutlinedButton(
                    onClick = { onTriggerWithDelay(5) },
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = IndigoPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("delay_5s_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AvTimer,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Escape in 5s",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun VolumeTriggerSelectionCard(
    currentMode: TriggerMode,
    onSelectMode: (TriggerMode) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.VolumeDown,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Stealth Volume Down Triggers",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Discreetly start an escape call with your volume key",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2 Primary Trigger Options
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CleanTriggerOptionTile(
                    title = "Hold Vol Down\n(3–5 Seconds)",
                    icon = Icons.Default.Timer,
                    isSelected = currentMode == TriggerMode.VOLUME_HOLD,
                    onClick = { onSelectMode(TriggerMode.VOLUME_HOLD) },
                    modifier = Modifier.weight(1f),
                    testTag = "trigger_option_volume_hold"
                )

                CleanTriggerOptionTile(
                    title = "3 Rapid Taps\n(Vol Down)",
                    icon = Icons.Default.TouchApp,
                    isSelected = currentMode == TriggerMode.VOLUME_TRIPLE,
                    onClick = { onSelectMode(TriggerMode.VOLUME_TRIPLE) },
                    modifier = Modifier.weight(1f),
                    testTag = "trigger_option_volume_triple"
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Option: Either gesture (Any)
            val isAnySelected = currentMode == TriggerMode.VOLUME_ANY
            val anyBgColor by animateColorAsState(
                targetValue = if (isAnySelected) IndigoContainer else MaterialTheme.colorScheme.surface,
                label = "anyBg"
            )
            val anyBorderColor by animateColorAsState(
                targetValue = if (isAnySelected) IndigoPrimary else Color.Transparent,
                label = "anyBorder"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(anyBgColor)
                    .border(if (isAnySelected) 2.dp else 0.dp, anyBorderColor, RoundedCornerShape(16.dp))
                    .clickable { onSelectMode(TriggerMode.VOLUME_ANY) }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("trigger_option_volume_any")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (isAnySelected) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Enable Both (3s Hold OR 3 Rapid Taps)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isAnySelected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (isAnySelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Active",
                            tint = IndigoPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Information Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(IndigoContainer.copy(alpha = 0.5f))
                    .padding(12.dp)
            ) {
                Text(
                    text = when (currentMode) {
                        TriggerMode.VOLUME_HOLD -> "💡 Hold Volume Down: Keep your finger pressing Volume Down for 3-5 seconds while screen is on. The fake call takes over immediately!"
                        TriggerMode.VOLUME_TRIPLE -> "⚡ 3 Rapid Clicks: Click Volume Down 3 times in quick succession. Zero false alarms!"
                        TriggerMode.VOLUME_ANY -> "✨ Full Flexibility: Either hold Volume Down for 3s OR tap it 3 times rapidly to initiate your escape call instantly."
                    },
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = IndigoDark
                )
            }
        }
    }
}

@Composable
private fun CleanTriggerOptionTile(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) IndigoContainer else MaterialTheme.colorScheme.surfaceVariant,
        label = "tileBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) IndigoPrimary else Color.Transparent,
        label = "tileBorder"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(if (isSelected) 2.dp else 0.dp, borderColor, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(vertical = 18.dp, horizontal = 12.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CallerProfileCard(
    settings: EscapeCallSettings,
    onUpdateName: (String) -> Unit,
    onUpdateNumber: (String) -> Unit,
    onUpdateLocation: (String) -> Unit,
    onSelectPreset: (com.ayushashutoshgupta.escapecall.model.CallerPreset) -> Unit,
    onSelectAvatar: (String) -> Unit,
    onPickCustomPhoto: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Fake Caller Identity",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Customize who appears to be calling you on the screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DEFAULT_CALLER_PRESETS.forEach { preset ->
                    val isSelected = settings.callerName == preset.name
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.name, fontSize = 12.sp) },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IndigoContainer,
                            selectedLabelColor = IndigoDark
                        ),
                        shape = RoundedCornerShape(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Caller Name Field
            OutlinedTextField(
                value = settings.callerName,
                onValueChange = onUpdateName,
                label = { Text("Caller Name") },
                placeholder = { Text("e.g. Boss, Mom, Doctor") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("caller_name_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndigoPrimary,
                    focusedLabelColor = IndigoPrimary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Phone Number Field
            OutlinedTextField(
                value = settings.callerNumber,
                onValueChange = onUpdateNumber,
                label = { Text("Phone Number") },
                placeholder = { Text("e.g. +1 (555) 349-8201") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("caller_number_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndigoPrimary,
                    focusedLabelColor = IndigoPrimary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Location Field
            OutlinedTextField(
                value = settings.callerLocation,
                onValueChange = onUpdateLocation,
                label = { Text("Label / Location") },
                placeholder = { Text("e.g. Mobile, Work, Office") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = IndigoPrimary,
                    focusedLabelColor = IndigoPrimary,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Avatar Choices
            Text(
                text = "Avatar Photo:",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarChoiceItem(
                    title = "Mom",
                    drawableRes = R.drawable.avatar_mom,
                    isSelected = settings.avatarKey == "mom",
                    onClick = { onSelectAvatar("mom") }
                )
                AvatarChoiceItem(
                    title = "Boss",
                    drawableRes = R.drawable.avatar_boss,
                    isSelected = settings.avatarKey == "boss",
                    onClick = { onSelectAvatar("boss") }
                )
                AvatarChoiceItem(
                    title = "Generic",
                    drawableRes = null,
                    isSelected = settings.avatarKey == "generic",
                    onClick = { onSelectAvatar("generic") }
                )

                // Custom Avatar Item
                CustomAvatarChoiceItem(
                    customAvatarUri = settings.customAvatarUri,
                    isSelected = settings.avatarKey == "custom",
                    onClick = {
                        if (settings.customAvatarUri == null) {
                            onPickCustomPhoto()
                        } else {
                            onSelectAvatar("custom")
                        }
                    },
                    onPickNewPhoto = onPickCustomPhoto
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onPickCustomPhoto,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.AddAPhoto,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (settings.customAvatarUri != null) "Change Custom Avatar Photo" else "Select Custom Avatar Photo",
                    color = IndigoPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun CustomAvatarChoiceItem(
    customAvatarUri: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
    onPickNewPhoto: () -> Unit
) {
    val bitmap = remember(customAvatarUri) {
        if (!customAvatarUri.isNullOrEmpty()) {
            try {
                BitmapFactory.decodeFile(customAvatarUri)
            } catch (e: Exception) {
                null
            }
        } else null
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    if (isSelected) 2.5.dp else 1.dp,
                    if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.outline,
                    CircleShape
                )
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Custom Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = "Pick Custom Photo",
                    tint = if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Custom",
            fontSize = 11.sp,
            color = if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun AvatarChoiceItem(
    title: String,
    drawableRes: Int?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    if (isSelected) 2.5.dp else 1.dp,
                    if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.outline,
                    CircleShape
                )
        ) {
            if (drawableRes != null) {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = title,
                    tint = if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = title,
            fontSize = 11.sp,
            color = if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AudioVibrationCard(
    currentRingtone: RingtoneStyle,
    currentVibration: VibrationPattern,
    isPreviewingAudio: Boolean,
    onSelectRingtone: (RingtoneStyle) -> Unit,
    onPreviewRingtone: (RingtoneStyle) -> Unit,
    onSelectVibration: (VibrationPattern) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Ringtone & Vibration Style",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Choose audio synthesizer and tactile haptic patterns.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Ringtone Selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ringtone Melody:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Preview Button
                OutlinedButton(
                    onClick = { onPreviewRingtone(currentRingtone) },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isPreviewingAudio) AccentRed else IndigoPrimary
                    ),
                    modifier = Modifier.testTag("preview_ringtone_button")
                ) {
                    Icon(
                        imageVector = if (isPreviewingAudio) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isPreviewingAudio) "Stop" else "Preview",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RingtoneStyle.values().forEach { style ->
                    val isSelected = currentRingtone == style
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectRingtone(style) },
                        label = { Text(style.title, fontSize = 12.sp) },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IndigoContainer,
                            selectedLabelColor = IndigoDark
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            Spacer(modifier = Modifier.height(14.dp))

            // Vibration Pattern Selection
            Text(
                text = "Vibration Rhythm:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VibrationPattern.values().forEach { pattern ->
                    val isSelected = currentVibration == pattern
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectVibration(pattern) },
                        label = { Text(pattern.title, fontSize = 12.sp) },
                        shape = RoundedCornerShape(20.dp),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Vibration,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IndigoContainer,
                            selectedLabelColor = IndigoDark
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdvancedOptionsCard(
    settings: EscapeCallSettings,
    onUpdateDelay: (Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Escape Timing & Delay",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Set countdown buffer before fake call starts ringing.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Trigger Delay Selection
            val delays = listOf(0 to "Instant", 3 to "3s", 5 to "5s", 10 to "10s", 30 to "30s")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                delays.forEach { (seconds, label) ->
                    val isSelected = settings.delaySeconds == seconds
                    FilterChip(
                        selected = isSelected,
                        onClick = { onUpdateDelay(seconds) },
                        label = { Text(label, fontSize = 12.sp) },
                        shape = RoundedCornerShape(20.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = IndigoContainer,
                            selectedLabelColor = IndigoDark
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun CallerVoiceCard(
    settings: EscapeCallSettings,
    isPreviewingVoice: Boolean,
    onSelectVoice: (CallerVoice) -> Unit,
    onPreviewVoice: (CallerVoice) -> Unit,
    onToggleVoice: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.RecordVoiceOver,
                        contentDescription = null,
                        tint = IndigoPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "In-Call Voice Dialogue",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Looped speech when you pick up the call",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Switch(
                    checked = settings.simulateVoiceAudio,
                    onCheckedChange = onToggleVoice,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = IndigoPrimary
                    ),
                    modifier = Modifier.testTag("simulate_voice_toggle_switch")
                )
            }

            if (settings.simulateVoiceAudio) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Select Caller Persona (Man / Woman):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "When answered, speaks: 'Hi.. hello? Can you hear me? Hello?' on loop like a real caller.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Voice selection cards (Woman vs Man)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Woman Voice Option
                    val isFemaleSelected = settings.callerVoice == CallerVoice.FEMALE
                    VoiceOptionCard(
                        title = "Woman's Voice",
                        subtitle = "Natural female pitch",
                        isSelected = isFemaleSelected,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectVoice(CallerVoice.FEMALE) },
                        testTag = "voice_female_option"
                    )

                    // Man Voice Option
                    val isMaleSelected = settings.callerVoice == CallerVoice.MALE
                    VoiceOptionCard(
                        title = "Man's Voice",
                        subtitle = "Deep male resonance",
                        isSelected = isMaleSelected,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectVoice(CallerVoice.MALE) },
                        testTag = "voice_male_option"
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Preview Voice Speech Button
                OutlinedButton(
                    onClick = { onPreviewVoice(settings.callerVoice) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isPreviewingVoice) AccentRed else IndigoPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("preview_voice_sample_button")
                ) {
                    Icon(
                        imageVector = if (isPreviewingVoice) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPreviewingVoice) "Stop Voice Sample" else "Preview ${if (settings.callerVoice == CallerVoice.FEMALE) "Woman's" else "Man's"} Voice (\"Hi.. hello?\")",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceOptionCard(
    title: String,
    subtitle: String,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    testTag: String = "",
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) IndigoContainer else MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp),
        border = if (isSelected) androidx.compose.foundation.BorderStroke(2.dp, IndigoPrimary) else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) IndigoDark else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isSelected) "✓ Active" else "Tap to Select",
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) IndigoPrimary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DiscreetUsageTipsCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Discreet Escape Tips",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "• Volume Down Gestures: Hold Volume Down for 3-5s or tap it 3 times rapidly while using your phone or sitting in a meeting.\n" +
                       "• Direct Screen Takeover: The incoming call immediately takes over full screen without requiring you to pull down or tap a notification.\n" +
                       "• In-Call Male Voice: When picked up, realistic masculine voice chatter speaks on loop ('Hello? Hi... can you hear me?'), giving you the perfect excuse to step away gracefully.\n" +
                       "• Complete Customization: Set custom caller name, number, ringtone, and avatars to match your situation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun OverlayPermissionAlertCard(onGrantPermission: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = IndigoContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = null,
                    tint = IndigoPrimary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Instant Full-Screen Call Takeover",
                        color = IndigoDark,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Allow 'Display over other apps' so the call pops up immediately over any app instead of showing a notification banner.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
            }

            Button(
                onClick = onGrantPermission,
                colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text("Enable", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun PermissionAlertCard(onRequestPermission: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AccentRedContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = AccentRed,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Notification permission is needed for background listener",
                    color = AccentRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text("Enable", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}
