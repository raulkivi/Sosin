package io.github.raulkivi.sosin.send

import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import io.github.raulkivi.sosin.core.MorseAudio
import io.github.raulkivi.sosin.core.Signal
import io.github.raulkivi.sosin.core.ToneSynthesizer
import kotlinx.coroutines.delay

/** Flashes the camera LED. */
class TorchTransmitter(private val cameraManager: CameraManager) : MorseTransmitter {
    override suspend fun transmit(signals: List<Signal>) {
        val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
            val characteristics = cameraManager.getCameraCharacteristics(id)
            characteristics.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                characteristics.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: throw IllegalStateException("This device has no flashlight")
        try {
            // Wait until absolute deadlines so that scheduling delays do not accumulate.
            var deadline = SystemClock.elapsedRealtime()
            for (signal in signals) {
                cameraManager.setTorchMode(cameraId, signal.on)
                deadline += signal.durationMs
                delay((deadline - SystemClock.elapsedRealtime()).coerceAtLeast(0))
            }
        } finally {
            runCatching { cameraManager.setTorchMode(cameraId, false) }
        }
    }
}

/** Plays beeps through the speaker at the pitch [toneHz] returns when a transmission starts. */
class ToneTransmitter(private val toneHz: () -> Double = { MorseAudio.TONE_HZ }) : MorseTransmitter {
    override suspend fun transmit(signals: List<Signal>) {
        val pcm = ToneSynthesizer(frequency = toneHz()).synthesize(signals)
        if (pcm.isEmpty()) return
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(MorseAudio.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            delay(signals.sumOf { it.durationMs } + 100)
        } finally {
            track.release()
        }
    }
}

/** Buzzes the vibration motor. */
class VibrationTransmitter(private val vibrator: Vibrator) : MorseTransmitter {
    override suspend fun transmit(signals: List<Signal>) {
        if (signals.isEmpty()) return
        val timings = LongArray(signals.size) { signals[it].durationMs }
        val amplitudes = IntArray(signals.size) { if (signals[it].on) 255 else 0 }
        try {
            vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            delay(timings.sum())
        } finally {
            vibrator.cancel()
        }
    }
}
