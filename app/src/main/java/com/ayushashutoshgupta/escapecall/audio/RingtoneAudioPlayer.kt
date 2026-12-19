package com.ayushashutoshgupta.escapecall.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.ayushashutoshgupta.escapecall.model.CallerVoice
import com.ayushashutoshgupta.escapecall.model.RingtoneStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class RingtoneAudioPlayer(private val context: Context) : TextToSpeech.OnInitListener {
    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    @Volatile private var muted = false

    init {
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                isTtsReady = true
            }
        }
    }

    fun startRingtone(style: RingtoneStyle) {
        stop()
        if (style == RingtoneStyle.SILENT) return

        playbackJob = scope.launch {
            try {
                when (style) {
                    RingtoneStyle.CLASSIC_BELL -> loopClassicBell()
                    RingtoneStyle.MARIMBA_DIGITAL -> loopMarimba()
                    RingtoneStyle.MODERN_CHIME -> loopModernChime()
                    RingtoneStyle.RETRO_PHONE -> loopRetroPhone()
                    RingtoneStyle.SILENT -> {}
                }
            } catch (e: Exception) {
            }
        }
    }

    fun playPreview(style: RingtoneStyle, onComplete: () -> Unit = {}) {
        stop()
        if (style == RingtoneStyle.SILENT) {
            onComplete()
            return
        }

        playbackJob = scope.launch {
            try {
                when (style) {
                    RingtoneStyle.CLASSIC_BELL -> playSingleBurst(generateDualTone(440.0, 480.0, 1.6))
                    RingtoneStyle.MARIMBA_DIGITAL -> playMarimbaSequenceOnce()
                    RingtoneStyle.MODERN_CHIME -> playChimeSequenceOnce()
                    RingtoneStyle.RETRO_PHONE -> playSingleBurst(generateRetroBell(1.5))
                    RingtoneStyle.SILENT -> {}
                }
            } catch (e: Exception) {
            } finally {
                onComplete()
            }
        }
    }

    fun setMuted(value: Boolean) {
        muted = value
        if (value) {
            try {
                tts?.stop()
            } catch (e: Exception) {
            }
        }
        try {
            audioTrack?.setVolume(if (value) 0f else 1f)
        } catch (e: Exception) {
        }
    }

    private val CALL_DIALOGUE_PHRASES = listOf(
        "Hi!",
        "Hello?",
        "Hello? Can you hear me?",
        "Hello? Are you there?",
        "Hey! Hello?",
        "I can barely hear you... hello?",
        "Hello? Are you still on the line?",
        "Hello?"
    )

    private fun configureTtsVoice(voice: CallerVoice) {
        val currentTts = tts ?: return
        var matchedVoiceFound = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            try {
                val voices = currentTts.voices
                if (!voices.isNullOrEmpty()) {
                    val englishVoices = voices.filter { v ->
                        v.locale.language.equals("en", ignoreCase = true)
                    }
                    val candidates = if (englishVoices.isNotEmpty()) englishVoices else voices.toList()
                    val matched = candidates.firstOrNull { v ->
                        val name = v.name.lowercase()
                        if (voice == CallerVoice.FEMALE) {
                            name.contains("female") || name.contains("fem") ||
                                name.endsWith("-f") || name.contains("_f_") ||
                                name.contains("samantha") || name.contains("zira") ||
                                name.contains("karen") || name.contains("tessa") ||
                                name.contains("fiona") || name.contains("veena")
                        } else {
                            name.contains("male") || name.contains("masculine") ||
                                name.endsWith("-m") || name.contains("_m_") ||
                                name.contains("david") || name.contains("alex") ||
                                name.contains("daniel") || name.contains("tom") ||
                                name.contains("george") || name.contains("rishi")
                        }
                    } ?: candidates.firstOrNull { v ->
                        val name = v.name.lowercase()
                        if (voice == CallerVoice.FEMALE) {
                            !(name.contains("male") || name.contains("masculine") || name.endsWith("-m"))
                        } else {
                            !(name.contains("female") || name.contains("fem") || name.endsWith("-f"))
                        }
                    }
                    if (matched != null) {
                        currentTts.voice = matched
                        matchedVoiceFound = true
                    }
                }
            } catch (e: Exception) {
                // Fall back to locale-based voice selection below.
            }
        }

        if (!matchedVoiceFound) {
            currentTts.setLanguage(Locale.US)
        }

        if (voice == CallerVoice.FEMALE) {
            currentTts.setPitch(1.05f)
            currentTts.setSpeechRate(0.95f)
        } else {
            currentTts.setPitch(0.90f)
            currentTts.setSpeechRate(0.90f)
        }
    }

    fun startSimulatedVoice(callerVoice: CallerVoice = CallerVoice.FEMALE, onStateChanged: ((Boolean) -> Unit)? = null) {
        stop()
        playbackJob = scope.launch {
            onStateChanged?.invoke(true)
            var phraseIndex = 0
            try {
                while (isActive) {
                    val phrase = CALL_DIALOGUE_PHRASES[phraseIndex % CALL_DIALOGUE_PHRASES.size]
                    phraseIndex++

                    if (isTtsReady && tts != null) {
                        configureTtsVoice(callerVoice)
                        val params = Bundle().apply {
                            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_VOICE_CALL)
                            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, if (muted) 0f else 1.0f)
                        }
                        tts?.speak(phrase, TextToSpeech.QUEUE_FLUSH, params, "call_phrase_$phraseIndex")
                    } else {
                        // Formant simulation fallback if TTS engine is loading
                        playSynthesizedVoiceBurst(if (callerVoice == CallerVoice.FEMALE) 220.0 else 130.0)
                    }

                    // Natural conversational pauses between phrases (like trying to hear someone on the other end)
                    val pauseMs = when (phraseIndex % 4) {
                        1 -> 1400L
                        2 -> 1800L
                        3 -> 2400L
                        else -> 2000L
                    }
                    delay(pauseMs)
                }
            } catch (e: Exception) {
            }
        }
    }

    fun playVoicePreview(callerVoice: CallerVoice, onComplete: () -> Unit = {}) {
        stop()
        playbackJob = scope.launch {
            try {
                if (isTtsReady && tts != null) {
                    configureTtsVoice(callerVoice)
                    val params = Bundle().apply {
                        putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                    }
                    tts?.speak("Hi! Hello? Can you hear me?", TextToSpeech.QUEUE_FLUSH, params, "preview_phrase")
                    delay(2500L)
                } else {
                    playSynthesizedVoiceBurst(if (callerVoice == CallerVoice.FEMALE) 220.0 else 130.0)
                    delay(1200L)
                }
            } catch (e: Exception) {
            } finally {
                onComplete()
            }
        }
    }

    private fun playSynthesizedVoiceBurst(fundamentalFreq: Double) {
        val sampleRate = 16000
        val samplesCount = (sampleRate * 0.9).toInt()
        val pcmData = ShortArray(samplesCount)

        for (i in 0 until samplesCount) {
            val t = i.toDouble() / sampleRate
            val s1 = sin(2.0 * PI * fundamentalFreq * t)
            val s2 = 0.6 * sin(2.0 * PI * (fundamentalFreq * 2.3) * t)
            val s3 = 0.3 * sin(2.0 * PI * (fundamentalFreq * 3.8) * t)
            val envelope = sin(PI * (i.toDouble() / samplesCount))
            val sample = ((s1 + s2 + s3) * envelope * 4500.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcmData[i] = sample.toShort()
        }

        playAudioChunk(pcmData, sampleRate)
    }

    private suspend fun loopClassicBell() {
        val audioData = generateDualTone(440.0, 480.0, 1.8)
        while (playbackJob?.isActive == true) {
            playAudioChunk(audioData)
            delay(2200)
        }
    }

    private suspend fun loopMarimba() {
        while (playbackJob?.isActive == true) {
            playMarimbaSequenceOnce()
            delay(1800)
        }
    }

    private suspend fun loopModernChime() {
        while (playbackJob?.isActive == true) {
            playChimeSequenceOnce()
            delay(2000)
        }
    }

    private suspend fun loopRetroPhone() {
        val audioData = generateRetroBell(1.4)
        while (playbackJob?.isActive == true) {
            playAudioChunk(audioData)
            delay(1500)
        }
    }

    private fun playSingleBurst(pcmData: ShortArray) {
        val sampleRate = 22050
        val minBufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBufferSize.coerceAtLeast(pcmData.size * 2))
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack = track
        track.write(pcmData, 0, pcmData.size)
        track.play()
    }

    private suspend fun playMarimbaSequenceOnce() {
        val sampleRate = 22050
        val notes = listOf(523.25, 659.25, 783.99, 1046.50, 783.99, 659.25) // C5, E5, G5, C6, G5, E5
        for (freq in notes) {
            if (playbackJob?.isActive != true) break
            val noteData = generateDecayTone(freq, 0.22, sampleRate)
            playAudioChunk(noteData)
            delay(180)
        }
    }

    private suspend fun playChimeSequenceOnce() {
        val sampleRate = 22050
        val notes = listOf(587.33, 880.00) // D5, A5
        for (freq in notes) {
            if (playbackJob?.isActive != true) break
            val noteData = generateDecayTone(freq, 0.6, sampleRate)
            playAudioChunk(noteData)
            delay(350)
        }
    }

    private fun playAudioChunk(pcmData: ShortArray, sampleRate: Int = 22050) {
        try {
            val minBufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBufferSize.coerceAtLeast(pcmData.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack = track
            track.write(pcmData, 0, pcmData.size)
            if (muted) track.setVolume(0f)
            track.play()
        } catch (e: Exception) {
        }
    }

    private fun generateDualTone(f1: Double, f2: Double, durationSec: Double, sampleRate: Int = 22050): ShortArray {
        val numSamples = (durationSec * sampleRate).toInt()
        val data = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val v = (sin(2.0 * PI * f1 * t) + sin(2.0 * PI * f2 * t)) * 0.5
            data[i] = (v * 16000).toInt().toShort()
        }
        return data
    }

    private fun generateDecayTone(freq: Double, durationSec: Double, sampleRate: Int = 22050): ShortArray {
        val numSamples = (durationSec * sampleRate).toInt()
        val data = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val envelope = exp(-7.0 * t / durationSec)
            val v = sin(2.0 * PI * freq * t) * envelope
            data[i] = (v * 20000).toInt().toShort()
        }
        return data
    }

    private fun generateRetroBell(durationSec: Double, sampleRate: Int = 22050): ShortArray {
        val numSamples = (durationSec * sampleRate).toInt()
        val data = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val mod = (sin(2.0 * PI * 20.0 * t) + 1.0) * 0.5
            val v = (sin(2.0 * PI * 750.0 * t) * 0.6 + sin(2.0 * PI * 850.0 * t) * 0.4) * mod
            data[i] = (v * 18000).toInt().toShort()
        }
        return data
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        try {
            tts?.stop()
        } catch (e: Exception) {
            // safe
        }
        try {
            audioTrack?.let {
                if (it.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
        } finally {
            audioTrack = null
        }
    }

    fun release() {
        stop()
        try {
            tts?.shutdown()
        } catch (e: Exception) {
            // safe
        } finally {
            tts = null
            isTtsReady = false
        }
    }
}
