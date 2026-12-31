package io.github.raulkivi.sosin.receive

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import io.github.raulkivi.sosin.core.Goertzel
import io.github.raulkivi.sosin.core.MorseAudio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive

/**
 * Measures the strength of the Morse tone in 10 ms blocks of microphone audio. Needs RECORD_AUDIO.
 * [frequency] is read each time listening starts.
 */
class MicrophoneLevelSource(
    private val sampleRate: Int = MorseAudio.SAMPLE_RATE,
    private val frequency: () -> Double = { MorseAudio.TONE_HZ },
) : LevelSource {

    @SuppressLint("MissingPermission") // requested by the UI before listening starts
    override fun levels(): Flow<LevelSample> = flow {
        val toneHz = frequency()
        val blockSize = sampleRate * BLOCK_MS / 1000
        val minBuffer = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION, // least processed source that is always available
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuffer, blockSize * 2 * 8),
        )
        check(record.state == AudioRecord.STATE_INITIALIZED) { "Microphone is not available" }
        val block = ShortArray(blockSize)
        try {
            record.startRecording()
            var blocks = 0L
            while (currentCoroutineContext().isActive) {
                val read = record.read(block, 0, blockSize)
                if (read <= 0) break
                // Timestamps come from the sample count, so they are exact regardless of thread scheduling.
                emit(LevelSample(blocks * BLOCK_MS, Goertzel.amplitude(block, read, sampleRate, toneHz)))
                blocks++
            }
        } finally {
            record.release()
        }
    }.flowOn(Dispatchers.IO)

    private companion object {
        const val BLOCK_MS = 10
    }
}
