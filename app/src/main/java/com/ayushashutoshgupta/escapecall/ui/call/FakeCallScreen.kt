package com.ayushashutoshgupta.escapecall.ui.call

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ayushashutoshgupta.escapecall.R
import com.ayushashutoshgupta.escapecall.data.EscapeCallSettings
import kotlinx.coroutines.delay
import java.util.Locale

enum class CallScreenState {
    INCOMING,
    CALLING,
    CONNECTED,
    ENDED,
    MISSED
}

private enum class ActiveSheet {
    NONE,
    MESSAGE,
    REMIND
}

private val DeclineRed = Color(0xFFE94235)
private val AnswerGreen = Color(0xFF2BA65A)
private val TextPrimary = Color.White
private val TextSecondary = Color(0xCCFFFFFF)
private val ControlCircle = Color(0x52000000)
private val SheetBackground = Color(0xFF1E2023)

private data class KeypadKey(
    val digit: String,
    val letters: String,
    val tone: Int
)

private val KeypadKeys = listOf(
    KeypadKey("1", "", ToneGenerator.TONE_DTMF_1),
    KeypadKey("2", "ABC", ToneGenerator.TONE_DTMF_2),
    KeypadKey("3", "DEF", ToneGenerator.TONE_DTMF_3),
    KeypadKey("4", "GHI", ToneGenerator.TONE_DTMF_4),
    KeypadKey("5", "JKL", ToneGenerator.TONE_DTMF_5),
    KeypadKey("6", "MNO", ToneGenerator.TONE_DTMF_6),
    KeypadKey("7", "PQRS", ToneGenerator.TONE_DTMF_7),
    KeypadKey("8", "TUV", ToneGenerator.TONE_DTMF_8),
    KeypadKey("9", "WXYZ", ToneGenerator.TONE_DTMF_9),
    KeypadKey("*", "", ToneGenerator.TONE_DTMF_S),
    KeypadKey("0", "+", ToneGenerator.TONE_DTMF_0),
    KeypadKey("#", "", ToneGenerator.TONE_DTMF_P)
)

private val QuickReplies = listOf(
    "Can't talk right now",
    "Call you later",
    "I'll call you back",
    "On my way"
)

private val RemindOptions = listOf(
    "In 15 minutes",
    "In 30 minutes",
    "In 1 hour",
    "Tomorrow, 9:00 AM"
)

@Composable
fun FakeCallScreen(
    settings: EscapeCallSettings,
    onAcceptCall: () -> Unit,
    onDeclineCall: () -> Unit,
    onEndCall: () -> Unit,
    onMissedCall: () -> Unit = onDeclineCall,
    onMinimizeCall: () -> Unit = onEndCall,
    onMuteChanged: (Boolean) -> Unit = {},
    incomingSession: Int = 0
) {
    var callState by remember { mutableStateOf(CallScreenState.INCOMING) }
    val timer = remember { CallTimer() }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeakerOn by remember { mutableStateOf(false) }
    var isOnHold by remember { mutableStateOf(false) }
    var showKeypad by remember { mutableStateOf(false) }
    var dialedDigits by remember { mutableStateOf("") }
    var activeSheet by remember { mutableStateOf(ActiveSheet.NONE) }
    var endingLabel by remember { mutableStateOf("Call ended") }

    // A new incoming session (for example a second call) resets the screen completely.
    LaunchedEffect(incomingSession) {
        callState = CallScreenState.INCOMING
        isMuted = false
        isSpeakerOn = false
        isOnHold = false
        showKeypad = false
        dialedDigits = ""
        activeSheet = ActiveSheet.NONE
        endingLabel = "Call ended"
    }

    // Real phones stop ringing and mark the call missed after about 30 seconds.
    LaunchedEffect(incomingSession, callState) {
        when (callState) {
            CallScreenState.INCOMING -> {
                delay(30_000)
                if (callState == CallScreenState.INCOMING) {
                    activeSheet = ActiveSheet.NONE
                    endingLabel = "Missed call"
                    callState = CallScreenState.MISSED
                    onMissedCall()
                }
            }
            CallScreenState.CALLING -> {
                delay(900)
                if (callState == CallScreenState.CALLING) {
                    callState = CallScreenState.CONNECTED
                }
            }
            else -> Unit
        }
    }

    val haptics = LocalHapticFeedback.current

    Box(modifier = Modifier.fillMaxSize()) {
        CallBackground(settings = settings)

        AnimatedContent(
            targetState = callState,
            transitionSpec = {
                fadeIn(tween(240, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(180, easing = FastOutSlowInEasing))
            },
            label = "call_state"
        ) { state ->
            when (state) {
                CallScreenState.INCOMING -> {
                    IncomingCallView(
                        settings = settings,
                        onAccept = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAcceptCall()
                            callState = CallScreenState.CALLING
                        },
                        onDecline = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            endingLabel = "Call ended"
                            callState = CallScreenState.ENDED
                            onDeclineCall()
                        },
                        onOpenMessages = { activeSheet = ActiveSheet.MESSAGE },
                        onOpenRemind = { activeSheet = ActiveSheet.REMIND }
                    )
                }
                CallScreenState.CALLING, CallScreenState.CONNECTED -> {
                    ConnectedCallView(
                        settings = settings,
                        callState = state,
                        timer = timer,
                        isMuted = isMuted,
                        isSpeakerOn = isSpeakerOn,
                        isOnHold = isOnHold,
                        showKeypad = showKeypad,
                        dialedDigits = dialedDigits,
                        onMinimize = {
                            if (showKeypad) showKeypad = false else onMinimizeCall()
                        },
                        onToggleMute = {
                            val muted = !isMuted
                            isMuted = muted
                            onMuteChanged(muted)
                        },
                        onToggleSpeaker = { isSpeakerOn = !isSpeakerOn },
                        onToggleHold = { isOnHold = !isOnHold },
                        onToggleKeypad = { showKeypad = !showKeypad },
                        onDigitPressed = { if (dialedDigits.length < 32) dialedDigits += it },
                        onBackspace = { dialedDigits = dialedDigits.dropLast(1) },
                        onEndCall = {
                            endingLabel = "Call ended"
                            callState = CallScreenState.ENDED
                            onEndCall()
                        }
                    )
                }
                CallScreenState.ENDED, CallScreenState.MISSED -> {
                    CallEndedView(
                        settings = settings,
                        label = if (state == CallScreenState.MISSED) "Missed call" else endingLabel
                    )
                }
            }
        }

        if (activeSheet != ActiveSheet.NONE) {
            val dismiss = { activeSheet = ActiveSheet.NONE }
            when (activeSheet) {
                ActiveSheet.MESSAGE -> {
                    CallSheet(title = "Reply with a message", onDismiss = dismiss) {
                        QuickReplies.forEach { reply ->
                            SheetOption(text = reply) {
                                activeSheet = ActiveSheet.NONE
                                endingLabel = "Message sent"
                                callState = CallScreenState.ENDED
                                onDeclineCall()
                            }
                        }
                    }
                }
                ActiveSheet.REMIND -> {
                    CallSheet(title = "Remind me", onDismiss = dismiss) {
                        RemindOptions.forEach { option ->
                            SheetOption(text = option) {
                                activeSheet = ActiveSheet.NONE
                                endingLabel = "Reminder set"
                                callState = CallScreenState.ENDED
                                onDeclineCall()
                            }
                        }
                    }
                }
                ActiveSheet.NONE -> Unit
            }
        }
    }
}

@Composable
private fun CallBackground(settings: EscapeCallSettings) {
    // Use a tiny blurred source image drawn scaled up. This gives the soft photo backdrop
    // of a real phone call screen without the cost of a live blur shader on low-end phones.
    val showPhoto = settings.showCallerPhoto
    val context = LocalContext.current
    val backdrop = remember(settings.avatarKey, settings.customAvatarUri, showPhoto) {
        if (!showPhoto) {
            null
        } else {
            val resourceId = avatarResourceFor(settings.avatarKey)
            if (settings.avatarKey == "custom" && !settings.customAvatarUri.isNullOrEmpty()) {
                decodeBackdropFromFile(settings.customAvatarUri)
            } else if (resourceId != 0) {
                decodeBackdropFromResource(context.resources, resourceId)
            } else {
                null
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF141619))
    ) {
        if (showPhoto && backdrop != null) {
            Image(
                bitmap = backdrop,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(1.12f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x99101215),
                                Color(0xB3121418),
                                Color(0xCC0D0E10)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF262A30),
                                Color(0xFF16181B),
                                Color(0xFF0D0E10)
                            )
                        )
                    )
            )
        }
    }
}

@Composable
private fun IncomingCallView(
    settings: EscapeCallSettings,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenRemind: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 64.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CallerAvatar(settings = settings, size = 116.dp)
            Spacer(modifier = Modifier.height(26.dp))
            Text(
                text = callerDisplayName(settings.callerName),
                color = TextPrimary,
                fontSize = 34.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2,
                modifier = Modifier.testTag("incoming_caller_name")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Incoming call",
                color = TextSecondary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                textAlign = TextAlign.Center
            )
            val numberLine = buildList {
                if (settings.callerLocation.isNotBlank()) add(settings.callerLocation.trim())
                if (settings.callerNumber.isNotBlank()) add(settings.callerNumber.trim())
            }.joinToString("  •  ")
            if (numberLine.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = numberLine,
                    color = Color(0xB3FFFFFF),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(44.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top
            ) {
                IncomingQuickAction(
                    icon = Icons.Outlined.Schedule,
                    label = "Remind me",
                    onClick = onOpenRemind
                )
                IncomingQuickAction(
                    icon = Icons.AutoMirrored.Outlined.Message,
                    label = "Message",
                    onClick = onOpenMessages
                )
            }
            Spacer(modifier = Modifier.height(30.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 34.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                RoundCallButton(
                    icon = Icons.Default.CallEnd,
                    label = "Decline",
                    color = DeclineRed,
                    iconSize = 34.dp,
                    testTag = "decline_call_button",
                    onClick = onDecline
                )
                RoundCallButton(
                    icon = Icons.Default.Call,
                    label = "Answer",
                    color = AnswerGreen,
                    iconSize = 34.dp,
                    testTag = "accept_call_button",
                    onClick = onAccept
                )
            }
            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

@Composable
private fun ConnectedCallView(
    settings: EscapeCallSettings,
    callState: CallScreenState,
    timer: CallTimer,
    isMuted: Boolean,
    isSpeakerOn: Boolean,
    isOnHold: Boolean,
    showKeypad: Boolean,
    dialedDigits: String,
    onMinimize: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleHold: () -> Unit,
    onToggleKeypad: () -> Unit,
    onDigitPressed: (String) -> Unit,
    onBackspace: () -> Unit,
    onEndCall: () -> Unit
) {
    val haptics = LocalHapticFeedback.current

    // The timer runs only while the call is connected and not on hold.
    LaunchedEffect(callState, isOnHold) {
        if (callState == CallScreenState.CONNECTED && !isOnHold) {
            while (true) {
                delay(1_000)
                timer.seconds++
            }
        }
    }

    // System back hides the keypad first, like a real phone call screen.
    BackHandler(enabled = showKeypad) { onMinimize() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (showKeypad) {
            inlineKeypad(
                settings = settings,
                callState = callState,
                isOnHold = isOnHold,
                timer = timer,
                dialedDigits = dialedDigits,
                onMinimize = onMinimize,
                onDigitPressed = { digit ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDigitPressed(digit)
                },
                onBackspace = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onBackspace()
                },
                onEndCall = onEndCall
            )
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onMinimize,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Minimize call",
                        tint = TextPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            CallerAvatar(settings = settings, size = 92.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = callerDisplayName(settings.callerName),
                color = TextPrimary,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            Spacer(modifier = Modifier.height(6.dp))
            CallStatusText(
                callState = callState,
                isOnHold = isOnHold,
                timer = timer,
                color = if (isOnHold) Color(0xFFFFC857) else TextSecondary,
                fontSize = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("call_duration_timer")
            )

            Spacer(modifier = Modifier.weight(1f))

            Column(
                modifier = Modifier.width(284.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InCallControl(
                        icon = if (isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        label = "Mute",
                        isActive = isMuted,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleMute()
                        }
                    )
                    InCallControl(
                        icon = Icons.Default.Dialpad,
                        label = "Keypad",
                        isActive = false,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleKeypad()
                        }
                    )
                    InCallControl(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        label = "Speaker",
                        isActive = isSpeakerOn,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleSpeaker()
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InCallControl(
                        icon = Icons.Default.PersonAdd,
                        label = "Add call",
                        isActive = false,
                        onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    )
                    InCallControl(
                        icon = if (isOnHold) Icons.Default.PlayArrow else Icons.Default.Pause,
                        label = "Hold",
                        isActive = isOnHold,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleHold()
                        }
                    )
                    InCallControl(
                        icon = Icons.Default.Videocam,
                        label = "Video",
                        isActive = false,
                        onClick = { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            RoundEndCallButton(onClick = onEndCall)
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun BoxScope.inlineKeypad(
    settings: EscapeCallSettings,
    callState: CallScreenState,
    isOnHold: Boolean,
    timer: CallTimer,
    dialedDigits: String,
    onMinimize: () -> Unit,
    onDigitPressed: (String) -> Unit,
    onBackspace: () -> Unit,
    onEndCall: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val toneGenerator = remember {
        try {
            ToneGenerator(AudioManager.STREAM_DTMF, 80)
        } catch (e: Exception) {
            null
        }
    }
    DisposableEffect(Unit) {
        onDispose { toneGenerator?.release() }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDB0C0D0F))
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onMinimize,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Hide keypad",
                    tint = TextPrimary,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = callerDisplayName(settings.callerName),
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        CallStatusText(
            callState = callState,
            isOnHold = isOnHold,
            timer = timer,
            color = TextSecondary,
            fontSize = 13.sp,
            textAlign = TextAlign.Start
        )
        Spacer(modifier = Modifier.weight(1f))
        Box(
            modifier = Modifier.height(42.dp),
            contentAlignment = Alignment.Center
        ) {
            if (dialedDigits.isNotEmpty()) {
                Text(
                    text = dialedDigits,
                    color = TextPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(
            modifier = Modifier.width(312.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KeypadKeys.chunked(3).forEach { rowKeys ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    rowKeys.forEach { key ->
                        KeypadKeyButton(key = key, onClick = {
                            toneGenerator?.startTone(key.tone, 120)
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDigitPressed(key.digit)
                        })
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .width(312.dp)
                .height(52.dp)
                .padding(top = 4.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (dialedDigits.isNotEmpty()) {
                IconButton(onClick = onBackspace, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                        tint = TextPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        RoundEndCallButton(onClick = onEndCall)
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun KeypadKeyButton(key: KeypadKey, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val background = if (pressed) Color.White.copy(alpha = 0.18f) else Color.Transparent
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(80.dp, 72.dp)
            .clip(CircleShape)
            .background(background)
            .clickable(interactionSource = interactionSource, indication = null) { onClick() }
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = key.digit,
                color = TextPrimary,
                fontSize = 32.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.Normal
            )
            if (key.letters.isNotEmpty()) {
                Text(
                    text = key.letters,
                    color = Color(0xB3FFFFFF),
                    fontSize = 10.sp,
                    letterSpacing = 1.6.sp,
                    lineHeight = 14.sp
                )
            } else if (key.digit == "*" || key.digit == "#") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun IncomingQuickAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(110),
        label = "quick_action_scale"
    )
    val haptics = LocalHapticFeedback.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(Color(0x4D000000))
                .clickable(interactionSource = interactionSource, indication = null) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = TextPrimary,
                modifier = Modifier.size(25.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
private fun InCallControl(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = tween(110),
        label = "in_call_button_scale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(84.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .scale(scale)
                .clip(CircleShape)
                .background(if (isActive) Color.White else ControlCircle)
                .clickable(interactionSource = interactionSource, indication = null) { onClick() }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) Color(0xFF14161A) else TextPrimary,
                modifier = Modifier.size(27.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
private fun RoundCallButton(
    icon: ImageVector,
    label: String,
    color: Color,
    iconSize: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = tween(110),
        label = "round_button_scale"
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(76.dp)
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
                modifier = Modifier.size(iconSize)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
private fun RoundEndCallButton(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = tween(110),
        label = "end_call_scale"
    )
    val haptics = LocalHapticFeedback.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(72.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(DeclineRed)
            .clickable(interactionSource = interactionSource, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .testTag("end_call_button")
    ) {
        Icon(
            imageVector = Icons.Default.CallEnd,
            contentDescription = "End call",
            tint = Color.White,
            modifier = Modifier.size(32.dp)
        )
    }
}

private class CallTimer {
    var seconds by mutableIntStateOf(0)
}

@Composable
private fun CallStatusText(
    callState: CallScreenState,
    isOnHold: Boolean,
    timer: CallTimer,
    color: Color,
    fontSize: TextUnit,
    textAlign: TextAlign,
    modifier: Modifier = Modifier
) {
    val text = when {
        callState == CallScreenState.CALLING -> "Calling..."
        isOnHold -> "On hold"
        else -> String.format(Locale.US, "%02d:%02d", timer.seconds / 60, timer.seconds % 60)
    }
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        textAlign = textAlign,
        modifier = modifier
    )
}

private fun callerDisplayName(name: String): String = name.trim().ifEmpty { "Unknown" }

@Composable
private fun CallerAvatar(
    settings: EscapeCallSettings,
    size: Dp
) {
    val showPhoto = settings.showCallerPhoto
    val resourceId = avatarResourceFor(settings.avatarKey)
    val customBitmap = rememberCustomAvatar(settings.avatarKey, settings.customAvatarUri, showPhoto)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF3B4148))
    ) {
        if (showPhoto && customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = "Caller photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (showPhoto && resourceId != 0) {
            Image(
                painter = painterResource(resourceId),
                contentDescription = "Caller photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = monogramFor(callerDisplayName(settings.callerName)),
                color = TextPrimary,
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun avatarResourceFor(avatarKey: String): Int = when (avatarKey) {
    "mom" -> R.drawable.avatar_mom
    "boss" -> R.drawable.avatar_boss
    else -> 0
}

@Composable
private fun rememberCustomAvatar(
    avatarKey: String,
    customAvatarUri: String?,
    showPhoto: Boolean
): ImageBitmap? {
    return remember(avatarKey, customAvatarUri, showPhoto) {
        if (!showPhoto || avatarKey != "custom" || customAvatarUri.isNullOrEmpty()) {
            null
        } else {
            decodeScaledBitmap(customAvatarUri)
        }
    }
}

private fun decodeScaledBitmap(path: String): ImageBitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val sampleSize = sampleDownsample(bounds.outWidth, bounds.outHeight, 384)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        toScaledBitmap(BitmapFactory.decodeFile(path, options), 384)
    } catch (e: Exception) {
        null
    }
}

private fun decodeBackdropFromFile(path: String): ImageBitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val sampleSize = sampleDownsample(bounds.outWidth, bounds.outHeight, 192)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        toScaledBitmap(BitmapFactory.decodeFile(path, options), 112)
    } catch (e: Exception) {
        null
    }
}

private fun decodeBackdropFromResource(resources: Resources, resourceId: Int): ImageBitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(resources, resourceId, bounds)
        val sampleSize = sampleDownsample(bounds.outWidth, bounds.outHeight, 192)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        toScaledBitmap(BitmapFactory.decodeResource(resources, resourceId, options), 112)
    } catch (e: Exception) {
        null
    }
}

private fun sampleDownsample(width: Int, height: Int, limit: Int): Int {
    var sampleSize = 1
    while (width / sampleSize > limit || height / sampleSize > limit) {
        sampleSize *= 2
    }
    return sampleSize
}

private fun toScaledBitmap(bitmap: Bitmap?, targetMax: Int): ImageBitmap? {
    if (bitmap == null) return null
    val maxSide = maxOf(bitmap.width, bitmap.height)
    if (maxSide <= targetMax) return bitmap.asImageBitmap()
    val ratio = targetMax.toFloat() / maxSide
    val width = maxOf(1, (bitmap.width * ratio).toInt())
    val height = maxOf(1, (bitmap.height * ratio).toInt())
    val scaled = Bitmap.createScaledBitmap(bitmap, width, height, true)
    if (scaled !== bitmap) bitmap.recycle()
    return scaled.asImageBitmap()
}

private fun monogramFor(name: String): String {
    val trimmed = name.trim()
    return if (trimmed.isEmpty()) "?" else trimmed.first().uppercaseChar().toString()
}

@Composable
private fun CallSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    BackHandler(onBack = onDismiss)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onDismiss() })
                }
        )
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(160)) + slideInVertically(tween(220)) { it / 3 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(SheetBackground)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .size(width = 32.dp, height = 4.dp)
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.32f))
                )
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 10.dp)
                )
                content()
            }
        }
    }
}

@Composable
private fun SheetOption(
    text: String,
    onClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 24.dp)
    ) {
        Text(
            text = text,
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
private fun CallEndedView(
    settings: EscapeCallSettings,
    label: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = callerDisplayName(settings.callerName),
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            color = TextSecondary,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )
    }
}
