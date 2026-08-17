package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Tactical Sound Engine: Generates pure PCM audio waveforms & military telemetry sound effects
 * without requiring external MP3/WAV assets.
 */
class TacticalSoundEngine(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
) {
    private val sampleRate = 44100

    private val _isSoundEnabled = MutableStateFlow(true)
    val isSoundEnabled: StateFlow<Boolean> = _isSoundEnabled.asStateFlow()

    private val _isSonarActive = MutableStateFlow(false)
    val isSonarActive: StateFlow<Boolean> = _isSonarActive.asStateFlow()

    private var sonarJob: Job? = null
    private var proximityDistance: Float = 450f // mm

    fun toggleSound(enabled: Boolean? = null) {
        val newState = enabled ?: !_isSoundEnabled.value
        _isSoundEnabled.value = newState
        if (!newState) {
            stopSonarPing()
        }
    }

    /**
     * Play short high-frequency tactical UI actuation click (15ms)
     */
    fun playTacticalClick() {
        if (!_isSoundEnabled.value) return
        scope.launch {
            playTone(frequencyStart = 1400f, frequencyEnd = 900f, durationMs = 18, volume = 0.25f)
        }
    }

    /**
     * Play crisp target lock double-pulse tone
     */
    fun playTargetLock() {
        if (!_isSoundEnabled.value) return
        scope.launch {
            playTone(frequencyStart = 880f, frequencyEnd = 880f, durationMs = 45, volume = 0.35f)
            delay(35)
            playTone(frequencyStart = 1320f, frequencyEnd = 1320f, durationMs = 60, volume = 0.45f)
        }
    }

    /**
     * Play radar chirp on POI designation
     */
    fun playPoiDesignated() {
        if (!_isSoundEnabled.value) return
        scope.launch {
            playTone(frequencyStart = 600f, frequencyEnd = 1600f, durationMs = 50, volume = 0.4f)
            delay(20)
            playTone(frequencyStart = 1800f, frequencyEnd = 1800f, durationMs = 40, volume = 0.45f)
        }
    }

    /**
     * Play scanner laser pulse sweep
     */
    fun playScanPulse() {
        if (!_isSoundEnabled.value) return
        scope.launch {
            playTone(frequencyStart = 350f, frequencyEnd = 1200f, durationMs = 70, volume = 0.3f)
        }
    }

    /**
     * Play geometric anomaly / out-of-tolerance warning tone
     */
    fun playAnomalyWarning() {
        if (!_isSoundEnabled.value) return
        scope.launch {
            playTone(frequencyStart = 1200f, frequencyEnd = 1200f, durationMs = 60, volume = 0.4f)
            delay(30)
            playTone(frequencyStart = 750f, frequencyEnd = 750f, durationMs = 80, volume = 0.4f)
        }
    }

    /**
     * Play tactical success chime (major triad)
     */
    fun playSuccessChime() {
        if (!_isSoundEnabled.value) return
        scope.launch {
            playTone(frequencyStart = 523.25f, frequencyEnd = 523.25f, durationMs = 45, volume = 0.3f) // C5
            delay(35)
            playTone(frequencyStart = 659.25f, frequencyEnd = 659.25f, durationMs = 45, volume = 0.35f) // E5
            delay(35)
            playTone(frequencyStart = 783.99f, frequencyEnd = 783.99f, durationMs = 90, volume = 0.4f) // G5
        }
    }

    /**
     * Start acoustic Sonar Proximity Ping loop. Rate and pitch vary with standoff distance.
     */
    fun startSonarPing(initialDistanceMm: Float = 420f) {
        if (!_isSoundEnabled.value || _isSonarActive.value) return
        _isSonarActive.value = true
        proximityDistance = initialDistanceMm

        sonarJob?.cancel()
        sonarJob = scope.launch {
            while (isActive && _isSonarActive.value && _isSoundEnabled.value) {
                val clampedDist = proximityDistance.coerceIn(150f, 1000f)
                val normalized = (clampedDist - 150f) / 850f // 0.0 (closest) to 1.0 (furthest)

                // Pitch increases as we get closer (800Hz close, 440Hz far)
                val pitch = 850f - (normalized * 410f)
                // Ping interval gets faster as we get closer (120ms close, 900ms far)
                val intervalMs = (150L + (normalized * 650L)).toLong()

                playSonarAcousticPing(freq = pitch, durationMs = 55, decay = 0.08f)
                delay(intervalMs)
            }
        }
    }

    fun updateSonarDistance(distanceMm: Float) {
        proximityDistance = distanceMm
    }

    fun stopSonarPing() {
        _isSonarActive.value = false
        sonarJob?.cancel()
        sonarJob = null
    }

    private fun playSonarAcousticPing(freq: Float, durationMs: Int, decay: Float) {
        playTone(frequencyStart = freq, frequencyEnd = freq * 0.95f, durationMs = durationMs, volume = 0.3f, decayFactor = decay)
    }

    /**
     * Synthesize PCM 16-bit Mono Sine wave with envelope and play via AudioTrack
     */
    private fun playTone(
        frequencyStart: Float,
        frequencyEnd: Float,
        durationMs: Int,
        volume: Float,
        decayFactor: Float = 0.15f
    ) {
        try {
            val numSamples = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(1)
            val buffer = ShortArray(numSamples)

            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val progress = i.toFloat() / numSamples
                val currentFreq = frequencyStart + (frequencyEnd - frequencyStart) * progress

                // Envelope: quick attack, exponential/linear decay
                val attackSamples = (numSamples * 0.1f).toInt().coerceAtLeast(1)
                val envelope = if (i < attackSamples) {
                    i.toFloat() / attackSamples
                } else {
                    exp(-((i - attackSamples).toFloat() / (numSamples - attackSamples)) / decayFactor.coerceAtLeast(0.01f))
                }

                val sample = sin(2.0 * PI * currentFreq * t) * envelope * volume * Short.MAX_VALUE
                buffer[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }

            val byteBuffer = ByteBuffer.allocate(buffer.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (s in buffer) {
                byteBuffer.putShort(s)
            }
            val audioBytes = byteBuffer.array()

            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val format = AudioFormat.Builder()
                .setSampleRate(sampleRate)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(audioBytes.size)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(audioBytes, 0, audioBytes.size)
            track.play()

            // Release after completion
            scope.launch {
                delay(durationMs + 60L)
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {}
            }
        } catch (_: Exception) {
            // AudioTrack allocation fallback
        }
    }
}
