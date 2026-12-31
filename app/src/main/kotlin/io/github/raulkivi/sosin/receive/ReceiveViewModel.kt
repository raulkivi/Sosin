package io.github.raulkivi.sosin.receive

import androidx.lifecycle.ViewModel
import io.github.raulkivi.sosin.core.LocationText
import io.github.raulkivi.sosin.core.GeoPosition
import androidx.lifecycle.viewModelScope
import io.github.raulkivi.sosin.core.DecibelLevelScale
import io.github.raulkivi.sosin.core.EdgeDetector
import io.github.raulkivi.sosin.core.LevelScale
import io.github.raulkivi.sosin.core.LinearLevelScale
import io.github.raulkivi.sosin.core.MorseCodec
import io.github.raulkivi.sosin.core.MorseReceiver
import io.github.raulkivi.sosin.core.MorseTiming
import io.github.raulkivi.sosin.core.Reception
import io.github.raulkivi.sosin.history.Direction
import io.github.raulkivi.sosin.history.MessageRecorder
import io.github.raulkivi.sosin.settings.MorseSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ReceiveSource { MICROPHONE, CAMERA }

data class ReceiveUiState(
    val source: ReceiveSource = ReceiveSource.MICROPHONE,
    val listening: Boolean = false,
    val morse: String = "",
    val text: String = "",
    val signalOn: Boolean = false,
    /** Tone frequency the microphone is currently locked onto; null when not listening by microphone. */
    val detectedToneHz: Int? = null,
) {
    /** The position written in the received text, if there is one. */
    val position: GeoPosition? get() = LocationText.find(text)
}

/** Where the signal meter stands: the current level and the on/off threshold, each 0..1 along the bar. */
data class SignalMeter(val level: Float = 0f, val threshold: Float = 0f)

/**
 * Decodes incoming Morse. Microphone levels are pulled from [microphone] while listening;
 * camera levels are pushed in through [onCameraLevel] by the camera preview.
 */
class ReceiveViewModel(
    private val codec: MorseCodec,
    private val microphone: LevelSource,
    private val settings: StateFlow<MorseSettings>,
    private val history: MessageRecorder,
) : ViewModel() {
    private val _state = MutableStateFlow(ReceiveUiState())
    val state: StateFlow<ReceiveUiState> = _state.asStateFlow()

    // Kept apart from [state] because it changes many times a second.
    private val _meter = MutableStateFlow(SignalMeter())
    val meter: StateFlow<SignalMeter> = _meter.asStateFlow()
    private var meterShownAtMs: Long? = null

    private val lock = Any()
    private var receiver = newReceiver(ReceiveSource.MICROPHONE)
    private var job: Job? = null

    /** The text of the current session that is already in the history, and its entry. */
    private var savedText = ""
    private var savedEntryId: Long? = null

    fun selectSource(source: ReceiveSource) {
        if (source == _state.value.source) return
        stop()
        startNewSession()
        synchronized(lock) { receiver = newReceiver(source) }
        _state.value = ReceiveUiState(source = source)
        resetMeter()
    }

    fun start() {
        if (_state.value.listening) return
        _state.update { it.copy(listening = true) }
        if (_state.value.source == ReceiveSource.MICROPHONE) {
            job = viewModelScope.launch {
                // A microphone that cannot be opened simply ends listening.
                microphone.levels().catch { stop() }.collect(::accept)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
        _state.update { it.copy(listening = false, signalOn = false, detectedToneHz = null) }
        resetMeter()
        saveToHistory()
    }

    fun clear() {
        saveToHistory()
        startNewSession()
        synchronized(lock) { receiver.reset() }
        _state.update { it.copy(morse = "", text = "", signalOn = false) }
        resetMeter()
    }

    /** Called from the camera analysis thread. */
    fun onCameraLevel(sample: LevelSample) {
        val current = _state.value
        if (current.listening && current.source == ReceiveSource.CAMERA) accept(sample)
    }

    private fun accept(sample: LevelSample) {
        val reception = synchronized(lock) {
            receiver.accept(sample.timestampMs, sample.level)
            // The configured speed only breaks ties when every mark has the same length.
            receiver.snapshot(sample.timestampMs, MorseTiming.fromWpm(settings.value.wpm).unitMs)
        }
        _state.update {
            if (it.listening) {
                it.copy(
                    morse = reception.morse,
                    text = reception.text,
                    signalOn = reception.signalOn,
                    detectedToneHz = sample.frequencyHz,
                )
            } else {
                it
            }
        }
        if (_state.value.listening) showOnMeter(sample.timestampMs, reception)
    }

    /** Publishes level and threshold for the meter, at most every [METER_INTERVAL_MS]. */
    private fun showOnMeter(timestampMs: Long, reception: Reception) {
        synchronized(lock) {
            val shownAt = meterShownAtMs
            if (shownAt != null && timestampMs - shownAt in 0 until METER_INTERVAL_MS) return
            meterShownAtMs = timestampMs
            val scale = meterScale(_state.value.source)
            _meter.value = SignalMeter(scale.fraction(reception.level).toFloat(), scale.fraction(reception.threshold).toFloat())
        }
    }

    private fun resetMeter() {
        synchronized(lock) {
            meterShownAtMs = null
            _meter.value = SignalMeter()
        }
    }

    private fun meterScale(source: ReceiveSource): LevelScale = when (source) {
        // Tone amplitudes are tiny fractions of full scale; decibels spread them over the bar.
        ReceiveSource.MICROPHONE -> MICROPHONE_SCALE
        ReceiveSource.CAMERA -> LinearLevelScale
    }

    /** Saves the received text once; if the session continued, its earlier entry is replaced. */
    private fun saveToHistory() {
        val text = _state.value.text.trim()
        if (text.isEmpty() || text == savedText) return
        savedEntryId = history.record(Direction.RECEIVED, text, replaces = savedEntryId)
        savedText = text
    }

    private fun startNewSession() {
        savedText = ""
        savedEntryId = null
    }

    private fun newReceiver(source: ReceiveSource) = MorseReceiver(
        codec,
        when (source) {
            // A beep stands far above the narrow-band noise floor.
            ReceiveSource.MICROPHONE -> EdgeDetector(minContrastRatio = 3.0, minAbsoluteRange = 0.01)
            // The tracked spot only reports a light that changed by 0.1; less than that is sensor noise.
            ReceiveSource.CAMERA -> EdgeDetector(minContrastRatio = 1.2, minAbsoluteRange = 0.08)
        },
    )

    private companion object {
        const val METER_INTERVAL_MS = 30L
        val MICROPHONE_SCALE = DecibelLevelScale(floorDb = -70.0)
    }
}
