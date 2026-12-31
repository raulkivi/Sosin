package io.github.raulkivi.sosin.send

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.withTimeoutOrNull
import io.github.raulkivi.sosin.location.LocationSource
import io.github.raulkivi.sosin.core.LocationText
import io.github.raulkivi.sosin.core.MorseCodec
import io.github.raulkivi.sosin.core.MorseTiming
import io.github.raulkivi.sosin.core.SignalScheduler
import io.github.raulkivi.sosin.history.Direction
import io.github.raulkivi.sosin.history.MessageRecorder
import io.github.raulkivi.sosin.settings.MorseSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Why the location could not be added to the message. */
enum class LocationProblem { UNAVAILABLE, NO_ROOM }

data class SendUiState(
    val text: String = "",
    val morse: String = "",
    val unsupported: Set<Char> = emptySet(),
    val channels: Set<Channel> = setOf(Channel.TORCH, Channel.SOUND),
    val sending: Boolean = false,
    val error: String? = null,
    /** The position is being found. */
    val locating: Boolean = false,
    val locationProblem: LocationProblem? = null,
) {
    val canSend get() = !sending && morse.isNotEmpty() && channels.isNotEmpty()

    companion object {
        /** Longer messages are cut: the whole message is rendered to audio in memory before it is played. */
        const val MAX_MESSAGE_LENGTH = 250
    }
}

class SendViewModel(
    private val codec: MorseCodec,
    private val transmitters: Map<Channel, MorseTransmitter>,
    private val settings: StateFlow<MorseSettings>,
    private val history: MessageRecorder,
    private val location: LocationSource,
) : ViewModel() {
    private val _state = MutableStateFlow(SendUiState())
    val state: StateFlow<SendUiState> = _state.asStateFlow()
    private var job: Job? = null
    private var locationJob: Job? = null

    fun onTextChange(text: String) {
        val limited = text.take(SendUiState.MAX_MESSAGE_LENGTH)
        _state.update {
            it.copy(text = limited, morse = codec.encode(limited), unsupported = codec.unsupported(limited), locationProblem = null)
        }
    }

    /** Finds the current position and adds it to the end of the message. */
    fun addLocation() {
        if (_state.value.locating || _state.value.sending) return
        _state.update { it.copy(locating = true, locationProblem = null) }
        locationJob = viewModelScope.launch {
            try {
                val position = try {
                    withTimeoutOrNull(LOCATION_TIMEOUT_MS) { location.current() }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                if (position == null) {
                    _state.update { it.copy(locationProblem = LocationProblem.UNAVAILABLE) }
                } else {
                    append(LocationText.format(position))
                }
            } finally {
                _state.update { it.copy(locating = false) }
            }
        }
    }

    private fun append(addition: String) {
        val written = _state.value.text.trimEnd()
        val combined = if (written.isEmpty()) addition else "$written $addition"
        if (combined.length > SendUiState.MAX_MESSAGE_LENGTH) {
            _state.update { it.copy(locationProblem = LocationProblem.NO_ROOM) }
        } else {
            onTextChange(combined)
        }
    }

    fun toggleChannel(channel: Channel) = _state.update {
        it.copy(channels = if (channel in it.channels) it.channels - channel else it.channels + channel)
    }

    fun send() {
        val current = _state.value
        if (!current.canSend) return
        transmit(current.text, current.morse, current.channels, repeat = false)
    }

    /**
     * Sends SOS at once, whatever is in the message field, and repeats it until [stop].
     * With no channel chosen it goes out by flashlight and sound, so that it is never silent and dark.
     */
    fun sendSos() {
        val current = _state.value
        if (current.sending) return
        transmit(SOS, codec.encode(SOS), current.channels.ifEmpty { SOS_FALLBACK_CHANNELS }, repeat = true)
    }

    private fun transmit(text: String, morse: String, channels: Set<Channel>, repeat: Boolean) {
        val signals = SignalScheduler(MorseTiming.fromWpm(settings.value.wpm)).schedule(morse)
        val active = channels.mapNotNull(transmitters::get)
        _state.update { it.copy(sending = true, error = null) }
        history.record(Direction.SENT, text)
        job = viewModelScope.launch {
            try {
                do {
                    coroutineScope { active.forEach { launch { it.transmit(signals) } } }
                    if (repeat) delay(SOS_PAUSE_MS)
                } while (repeat)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(error = e.message ?: e.javaClass.simpleName) }
            } finally {
                _state.update { it.copy(sending = false) }
            }
        }
    }

    fun stop() {
        job?.cancel()
        locationJob?.cancel()
    }

    companion object {
        /** A first satellite fix can take a while; after this the user is told to try again. */
        const val LOCATION_TIMEOUT_MS = 30_000L

        const val SOS = "SOS"

        /** Silence and darkness between two rounds of SOS, so that a receiver can tell them apart. */
        const val SOS_PAUSE_MS = 2_000L
        private val SOS_FALLBACK_CHANNELS = setOf(Channel.TORCH, Channel.SOUND)
    }
}
