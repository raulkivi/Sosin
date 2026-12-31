package io.github.raulkivi.sosin.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

object MorseAudio {
    const val SAMPLE_RATE = 44_100
    const val TONE_HZ = 800.0
}

/** Single-frequency tone detector (Goertzel algorithm) for 16-bit PCM. */
object Goertzel {
    /** Amplitude (0..1 of full scale) of [frequency] within the first [count] samples. */
    fun amplitude(samples: ShortArray, count: Int, sampleRate: Int, frequency: Double): Double {
        if (count == 0) return 0.0
        val coefficient = 2 * cos(2 * PI * frequency / sampleRate)
        var previous = 0.0
        var beforePrevious = 0.0
        for (i in 0 until count) {
            val value = samples[i] + coefficient * previous - beforePrevious
            beforePrevious = previous
            previous = value
        }
        val power = previous * previous + beforePrevious * beforePrevious - coefficient * previous * beforePrevious
        return 2 * sqrt(power.coerceAtLeast(0.0)) / count / Short.MAX_VALUE
    }
}

/** Renders a signal schedule as 16-bit mono PCM, with short ramps to avoid clicks. */
class ToneSynthesizer(
    private val sampleRate: Int = MorseAudio.SAMPLE_RATE,
    private val frequency: Double = MorseAudio.TONE_HZ,
    private val amplitude: Double = 0.8,
    private val rampMs: Int = 5,
) {
    fun synthesize(signals: List<Signal>): ShortArray {
        val pcm = ShortArray((signals.sumOf { it.durationMs } * sampleRate / 1000).toInt())
        val ramp = sampleRate * rampMs / 1000
        var elapsedMs = 0L
        for (signal in signals) {
            val start = (elapsedMs * sampleRate / 1000).toInt()
            elapsedMs += signal.durationMs
            val end = (elapsedMs * sampleRate / 1000).toInt()
            if (!signal.on) continue
            for (i in start until end) {
                val envelope = if (ramp == 0) 1.0 else min(1.0, min(i - start, end - 1 - i).toDouble() / ramp)
                pcm[i] = (sin(2 * PI * frequency * i / sampleRate) * amplitude * envelope * Short.MAX_VALUE).toInt().toShort()
            }
        }
        return pcm
    }
}
