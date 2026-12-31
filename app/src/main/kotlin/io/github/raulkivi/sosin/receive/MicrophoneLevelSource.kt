package io.github.raulkivi.sosin.receive

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import io.github.raulkivi.sosin.core.MorseAudio
import io.github.raulkivi.sosin.core.ToneAnalyzer
import io.github.raulkivi.sosin.settings.MorseSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlin.math.roundToInt

/**
 * Measures the strength of the Morse tone in 10 ms blocks of microphone audio. Needs RECORD_AUDIO.
 * All [candidates] are measured and the one carrying a signal is followed, starting with
 * [frequency], which is read each time listening starts.
 */
class MicrophoneLevelSource(
    private val sampleRate: Int = MorseAudio.SAMPLE_RATE,
    private val frequency: () -> Double = { MorseAudio.TONE_HZ },
    private val candidates: List<Int> = MorseSettings.TONE_FREQUENCIES,
) : LevelSource {

    @SuppressLint("MissingPermission") // requested by the UI before listening starts
    override fun levels(): Flow<LevelSample> = flow {
        val analyzer = ToneAnalyzer(sampleRate, candidates.map(Int::toDouble), frequency())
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
                analyzer.analyze(block, read)?.let {
                    emit(LevelSample(blocks * BLOCK_MS, it.level, it.frequency.roundToInt()))
                }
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
