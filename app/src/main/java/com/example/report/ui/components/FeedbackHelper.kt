package com.example.report.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

object FeedbackHelper {

    private const val SAMPLE_RATE = 44100

    private data class ToneNote(
        val freqHz: Double,
        val durationMs: Int,
        val pauseAfterMs: Int = 0,
        val volume: Double = 0.36,
        val harmonic: Double = 0.16,
    )

    private fun playSynthesizedSequence(notes: List<ToneNote>) {
        thread(start = true, isDaemon = true, name = "feedback-audio") {
            var track: AudioTrack? = null
            try {
                val totalSamples = notes.sumOf {
                    ((it.durationMs + it.pauseAfterMs) * SAMPLE_RATE) / 1000
                }
                if (totalSamples <= 0) return@thread

                val pcm = ShortArray(totalSamples)
                var cursor = 0
                for (note in notes) {
                    val toneSamples = (note.durationMs * SAMPLE_RATE) / 1000
                    val pauseSamples = (note.pauseAfterMs * SAMPLE_RATE) / 1000
                    val attackSamples = min(toneSamples / 8, (0.012 * SAMPLE_RATE).toInt()).coerceAtLeast(1)
                    val releaseSamples = min(toneSamples / 3, (0.045 * SAMPLE_RATE).toInt()).coerceAtLeast(1)

                    for (i in 0 until toneSamples) {
                        val t = i.toDouble() / SAMPLE_RATE
                        val attackEnv = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
                        val decayEnv = exp(-3.4 * i.toDouble() / toneSamples.coerceAtLeast(1))
                        val releaseEnv = if (i > toneSamples - releaseSamples) {
                            (toneSamples - i).toDouble() / releaseSamples
                        } else 1.0
                        val env = attackEnv * (0.35 + 0.65 * decayEnv) * releaseEnv
                        val fundamental = sin(2.0 * PI * note.freqHz * t)
                        val overtone = sin(2.0 * PI * note.freqHz * 2.0 * t) * note.harmonic
                        val sample = (fundamental + overtone) * note.volume * env
                        pcm[cursor + i] = (sample.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
                    }
                    cursor += toneSamples + pauseSamples
                }

                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                val totalMs = notes.sumOf { it.durationMs + it.pauseAfterMs } + 100
                Thread.sleep(totalMs.toLong())
            } catch (_: Exception) {
                // Ignore audio unavailability on restricted hardware
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun vibratePattern(context: Context, timings: LongArray, amplitudes: IntArray) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator != null && vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(timings, -1)
                }
            }
        } catch (_: Exception) {
            // Ignore vibration failures
        }
    }

    /** Crisp descending two-tone error alert + double-pulse haptic feedback. */
    fun playErrorSoundAndHaptic(context: Context) {
        playSynthesizedSequence(
            listOf(
                ToneNote(freqHz = 493.88, durationMs = 110, pauseAfterMs = 45, volume = 0.34, harmonic = 0.22), // B4
                ToneNote(freqHz = 349.23, durationMs = 185, volume = 0.38, harmonic = 0.18), // F4
            ),
        )
        vibratePattern(
            context,
            timings = longArrayOf(0, 45, 55, 75),
            amplitudes = intArrayOf(0, 190, 0, 235),
        )
    }

    /** Clean ascending confirmation bell chime (D5 -> A5). */
    fun playSuccessChime() {
        playSynthesizedSequence(
            listOf(
                ToneNote(freqHz = 587.33, durationMs = 95, pauseAfterMs = 30, volume = 0.26, harmonic = 0.14), // D5
                ToneNote(freqHz = 880.00, durationMs = 180, volume = 0.30, harmonic = 0.16), // A5
            ),
        )
    }

    /** Soft double-ping warning alert + gentle single haptic tap. */
    fun playWarningChime(context: Context) {
        playSynthesizedSequence(
            listOf(
                ToneNote(freqHz = 659.25, durationMs = 90, pauseAfterMs = 55, volume = 0.28, harmonic = 0.15), // E5
                ToneNote(freqHz = 659.25, durationMs = 120, volume = 0.28, harmonic = 0.15), // E5
            ),
        )
        vibratePattern(
            context,
            timings = longArrayOf(0, 40),
            amplitudes = intArrayOf(0, 140),
        )
    }

    /** Crisp 3-note industrial reminder chime for due-today maintenance alerts. */
    fun playReminderAlert(context: Context) {
        playSynthesizedSequence(
            listOf(
                ToneNote(freqHz = 523.25, durationMs = 95, pauseAfterMs = 35, volume = 0.32, harmonic = 0.18), // C5
                ToneNote(freqHz = 659.25, durationMs = 95, pauseAfterMs = 35, volume = 0.32, harmonic = 0.18), // E5
                ToneNote(freqHz = 783.99, durationMs = 190, volume = 0.34, harmonic = 0.20), // G5
            ),
        )
        vibratePattern(
            context,
            timings = longArrayOf(0, 50, 60, 50, 60, 80),
            amplitudes = intArrayOf(0, 150, 0, 175, 0, 210),
        )
    }
}

/**
 * Adds a tactile scale-down & subtle alpha shading animation while pressed.
 */
fun Modifier.interactivePress(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "press_scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(120),
        label = "press_alpha",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
        this.alpha = alpha
    }
}

/**
 * Triggers a smooth horizontal shake whenever [shakeKey] increments (> 0).
 */
fun Modifier.errorShake(shakeKey: Int): Modifier = composed {
    val offsetX = remember { Animatable(0f) }
    LaunchedEffect(shakeKey) {
        if (shakeKey > 0) {
            val offsets = listOf(-16f, 16f, -12f, 12f, -6f, 6f, 0f)
            offsets.forEach { target ->
                offsetX.animateTo(target, animationSpec = tween(durationMillis = 36))
            }
        }
    }
    this.graphicsLayer {
        translationX = offsetX.value
    }
}
