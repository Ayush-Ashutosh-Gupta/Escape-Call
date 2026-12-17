package com.ayushashutoshgupta.escapecall.ui.call

import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneCallback
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ayushashutoshgupta.escapecall.R
import com.ayushashutoshgupta.escapecall.data.EscapeCallSettings
import com.ayushashutoshgupta.escapecall.model.CallerVoice
import androidx.compose.foundation.isSystemInDarkTheme
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.asImageBitmap

enum class CallScreenState {
    INCOMING,
    CONNECTED,
    ENDED
}

@Composable
fun FakeCallScreen(
    settings: EscapeCallSettings,
    onAcceptCall: () -> Unit,
    onDeclineCall: () -> Unit,
    onEndCall: () -> Unit
) {
    var callState by remember { mutableStateOf(CallScreenState.INCOMING) }
    var callDurationSeconds by remember { mutableIntStateOf(0) }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeakerOn by remember { mutableStateOf(true) }
    var isOnHold by remember { mutableStateOf(false) }
    var showKeypad by remember { mutableStateOf(false) }
    var dialedDigits by remember { mutableStateOf("") }

    val isDark = isSystemInDarkTheme()

    LaunchedEffect(callState) {
        if (callState == CallScreenState.CONNECTED) {
            while (true) {
                delay(1000)
                callDurationSeconds++
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CallBackground(isDark = isDark)

        Crossfade(
            targetState = callState,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            label = "call_state"
        ) { state ->
            when (state) {
                CallScreenState.INCOMING -> {
                    IncomingCallView(
                        settings = settings,
                        isDark = isDark,
                        onAccept = {
                            callState = CallScreenState.CONNECTED
                            onAcceptCall()
                        },
                        onDecline = {
                            callState = CallScreenState.ENDED
                            onDeclineCall()
                        }
                    )
                }
                CallScreenState.CONNECTED -> {
                    ConnectedCallView(
                        settings = settings,
                        isDark = isDark,
                        durationSeconds = callDurationSeconds,
                        isMuted = isMuted,
                        isSpeakerOn = isSpeakerOn,
                        isOnHold = isOnHold,
                        showKeypad = showKeypad,
                        dialedDigits = dialedDigits,
                        onToggleMute = { isMuted = !isMuted },
                        onToggleSpeaker = { isSpeakerOn = !isSpeakerOn },
                        onToggleHold = { isOnHold = !isOnHold },
                        onToggleKeypad = { showKeypad = !showKeypad },
                        onDigitPressed = { dialedDigits += it },
                        onEndCall = {
                            callState = CallScreenState.ENDED
                            onEndCall()
                        }
                    )
                }
                CallScreenState.ENDED -> {
                    CallEndedView(settings = settings, isDark = isDark)
                }
            }
        }
    }
}

@Composable
private fun CallBackground(isDark: Boolean) {
    val baseBrush = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF030612), Color(0xFF0B1224), Color(0xFF02040A)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFDCE6F5), Color(0xFFEEF3FB), Color(0xFFD6E0F2)))
    }
    Box(modifier = Modifier.fillMaxSize().background(baseBrush)) {
        Box(
            modifier = Modifier
                .size(360.dp)
                .offset(x = (-80).dp, y = (-40).dp)
                .blur(70.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            if (isDark) Color(0xFF22D3EE).copy(alpha = 0.22f) else Color(0xFF60A5FA).copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(320.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 60.dp, y = 80.dp)
                .blur(70.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            if (isDark) Color(0xFF10B981).copy(alpha = 0.18f) else Color(0xFF34D399).copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )
    }
}

@Composable
private fun IncomingCallView(
    settings: EscapeCallSettings,
    isDark: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val titleColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    val nameColor = if (isDark) Color.White else Color(0xFF0F172A)
    val subColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF334155)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Incoming call",
                color = titleColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.4.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = settings.callerName,
                color = nameColor,
                fontSize = 38.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("incoming_caller_name")
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${settings.callerLocation}  •  ${settings.callerNumber}",
                color = subColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(280.dp)) {
            Box(
                modifier = Modifier
                    .size(230.dp)
                    .scale(pulseScale)
                    .blur(18.dp)
                    .background(Color(0xFF10B981).copy(alpha = 0.18f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(175.dp)
                    .scale(pulseScale * 0.92f)
                    .blur(12.dp)
                    .background(Color(0xFF10B981).copy(alpha = 0.26f), CircleShape)
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(156.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF))
                    .border(3.dp, Color(0xFF10B981).copy(alpha = 0.85f), CircleShape)
            ) {
                CallerAvatarImage(settings = settings, size = 140)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 34.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                QuickActionChip(
                    icon = Icons.Default.PhoneCallback,
                    label = "Remind me",
                    isDark = isDark,
                    onClick = onDecline
                )
                QuickActionChip(
                    icon = Icons.Default.Message,
                    label = "Message",
                    isDark = isDark,
                    onClick = onDecline
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CallCircleButton(
                    icon = Icons.Default.CallEnd,
                    label = "Decline",
                    color = Color(0xFFEF4444),
                    isDark = isDark,
                    testTag = "decline_call_button",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onDecline()
                    }
                )
                CallCircleButton(
                    icon = Icons.Default.Call,
                    label = "Accept",
                    color = Color(0xFF10B981),
                    isDark = isDark,
                    testTag = "accept_call_button",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAccept()
                    }
                )
            }
        }
    }
}

@Composable
private fun ConnectedCallView(
    settings: EscapeCallSettings,
    isDark: Boolean,
    durationSeconds: Int,
    isMuted: Boolean,
    isSpeakerOn: Boolean,
    isOnHold: Boolean,
    showKeypad: Boolean,
    dialedDigits: String,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onToggleKeypad: () -> Unit,
    onDigitPressed: (String) -> Unit,
    onEndCall: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val toneGenerator = remember { try { ToneGenerator(AudioManager.STREAM_DTMF, 80) } catch (e: Exception) { null } }
    DisposableEffect(Unit) { onDispose { toneGenerator?.release() } }

    val minutes = durationSeconds / 60
    val seconds = durationSeconds % 60
    val formattedDuration = String.format("%02d:%02d", minutes, seconds)

    val titleColor = if (isDark) Color.White else Color(0xFF0F172A)
    val subColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = settings.callerName,
                color = titleColor,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isOnHold) "On hold" else formattedDuration,
                color = if (isOnHold) Color(0xFFF59E0B) else Color(0xFF10B981),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.testTag("call_duration_timer")
            )
            if (settings.simulateVoiceAudio && !isOnHold) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${if (settings.callerVoice == CallerVoice.FEMALE) "Woman" else "Man"} voice connected",
                    color = subColor,
                    fontSize = 12.sp
                )
            }
        }

        if (showKeypad) {
            KeypadView(
                dialedDigits = dialedDigits,
                isDark = isDark,
                onDigitPressed = { digit ->
                    toneGenerator?.startTone(toneForDigit(digit), 120)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed(digit)
                }
            )
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(132.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF))
                    .border(2.dp, Color(0xFF334155), CircleShape)
            ) {
                CallerAvatarImage(settings = settings, size = 132)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 24.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    InCallActionButton(
                        icon = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        label = if (isMuted) "Unmute" else "Mute",
                        isActive = isMuted,
                        isDark = isDark,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleMute()
                        }
                    )
                    InCallActionButton(
                        icon = Icons.Default.Dialpad,
                        label = "Keypad",
                        isActive = showKeypad,
                        isDark = isDark,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleKeypad()
                        }
                    )
                    InCallActionButton(
                        icon = if (isSpeakerOn) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                        label = if (isSpeakerOn) "Speaker" else "Earpiece",
                        isActive = isSpeakerOn,
                        isDark = isDark,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSpeaker()
                        }
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    InCallActionButton(
                        icon = Icons.Default.Add,
                        label = "Add call",
                        isActive = false,
                        isDark = isDark,
                        onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    )
                    InCallActionButton(
                        icon = if (isOnHold) Icons.Default.PlayArrow else Icons.Default.Pause,
                        label = if (isOnHold) "Resume" else "Hold",
                        isActive = isOnHold,
                        isDark = isDark,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleHold()
                        }
                    )
                    InCallActionButton(
                        icon = Icons.Default.Videocam,
                        label = "Video",
                        isActive = false,
                        isDark = isDark,
                        onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(170.dp)
                    .height(58.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFEF4444))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEndCall()
                    }
                    .testTag("end_call_button")
            ) {
                Icon(
                    imageVector = Icons.Default.CallEnd,
                    contentDescription = "End Call",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "End Call",
                color = Color(0xFFEF4444),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun KeypadView(
    dialedDigits: String,
    isDark: Boolean,
    onDigitPressed: (String) -> Unit
) {
    val keyColor = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val textColor = if (isDark) Color.White else Color(0xFF0F172A)

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = dialedDigits.ifEmpty { "Enter number..." },
            color = textColor,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        val keypadKeys = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("*", "0", "#")
        )

        for (row in keypadKeys) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                for (key in row) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(keyColor)
                            .clickable { onDigitPressed(key) }
                    ) {
                        Text(
                            text = key,
                            color = textColor,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InCallActionButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(120),
        label = "btn_scale"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(if (isActive) Color.White else (if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)))
                .clickable(interactionSource = interactionSource, indication = null) { onClick() }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) Color.Black else (if (isDark) Color.White else Color(0xFF0F172A)),
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = if (isActive) (if (isDark) Color.White else Color(0xFF0F172A)) else (if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CallCircleButton(
    icon: ImageVector,
    label: String,
    color: Color,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = tween(120),
        label = "circle_scale"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(80.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(color)
                .clickable(interactionSource = interactionSource, indication = null) { onClick() }
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            color = color,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun QuickActionChip(
    icon: ImageVector,
    label: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val bg = if (isDark) Color(0xFF1E293B).copy(alpha = 0.8f) else Color(0xFFFFFFFF).copy(alpha = 0.85f)
    val fg = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable { onClick() }) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp).clip(CircleShape).background(bg)) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, color = fg, fontSize = 12.sp)
    }
}

@Composable
fun CallerAvatarImage(
    settings: EscapeCallSettings,
    size: Int
) {
    if (settings.avatarKey == "custom" && !settings.customAvatarUri.isNullOrEmpty()) {
        val bitmap = androidx.compose.runtime.remember(settings.customAvatarUri) {
            try {
                BitmapFactory.decodeFile(settings.customAvatarUri)
            } catch (e: Exception) {
                null
            }
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Custom Caller Avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            return
        }
    }

    when (settings.avatarKey) {
        "mom" -> {
            Image(
                painter = painterResource(id = R.drawable.avatar_mom),
                contentDescription = "Caller Avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        "boss" -> {
            Image(
                painter = painterResource(id = R.drawable.avatar_boss),
                contentDescription = "Caller Avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        else -> {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = "Caller Avatar",
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size((size * 0.6).dp)
            )
        }
    }
}

@Composable
private fun CallEndedView(settings: EscapeCallSettings, isDark: Boolean) {
    val titleColor = if (isDark) Color.White else Color(0xFF0F172A)
    val subColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(Color(0xFFEF4444).copy(alpha = 0.15f))
        ) {
            Icon(
                imageVector = Icons.Default.CallEnd,
                contentDescription = "Call Ended",
                tint = Color(0xFFEF4444),
                modifier = Modifier.size(42.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(text = "Call Ended", color = titleColor, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = settings.callerName, color = subColor, fontSize = 16.sp)
    }
}

private fun toneForDigit(digit: String): Int = when (digit) {
    "0" -> ToneGenerator.TONE_DTMF_0
    "1" -> ToneGenerator.TONE_DTMF_1
    "2" -> ToneGenerator.TONE_DTMF_2
    "3" -> ToneGenerator.TONE_DTMF_3
    "4" -> ToneGenerator.TONE_DTMF_4
    "5" -> ToneGenerator.TONE_DTMF_5
    "6" -> ToneGenerator.TONE_DTMF_6
    "7" -> ToneGenerator.TONE_DTMF_7
    "8" -> ToneGenerator.TONE_DTMF_8
    "9" -> ToneGenerator.TONE_DTMF_9
    "*" -> ToneGenerator.TONE_DTMF_S
    "#" -> ToneGenerator.TONE_DTMF_P
    else -> ToneGenerator.TONE_DTMF_1
}
