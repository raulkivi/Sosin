package io.github.raulkivi.sosin.send

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.raulkivi.sosin.core.MorseCodec
import io.github.raulkivi.sosin.core.MorseTiming
import io.github.raulkivi.sosin.core.SignalScheduler
import io.github.raulkivi.sosin.history.Direction
import io.github.raulkivi.sosin.history.MessageRecorder
import io.github.raulkivi.sosin.settings.MorseSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SendUiState(
    val text: String = "",
    val morse: String = "",
    val unsupported: Set<Char> = emptySet(),
    val channels: Set<Channel> = setOf(Channel.TORCH, Channel.SOUND),
    val sending: Boolean = false,
    val error: String? = null,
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
) : ViewModel() {
    private val _state = MutableStateFlow(SendUiState())
    val state: StateFlow<SendUiState> = _state.asStateFlow()
    private var job: Job? = null

    fun onTextChange(text: String) {
        val limited = text.take(SendUiState.MAX_MESSAGE_LENGTH)
        _state.update { it.copy(text = limited, morse = codec.encode(limited), unsupported = codec.unsupported(limited)) }
    }

    fun toggleChannel(channel: Channel) = _state.update {
        it.copy(channels = if (channel in it.channels) it.channels - channel else it.channels + channel)
    }

    fun send() {
        val current = _state.value
        if (!current.canSend) return
        val signals = SignalScheduler(MorseTiming.fromWpm(settings.value.wpm)).schedule(current.morse)
        val active = current.channels.mapNotNull(transmitters::get)
        _state.update { it.copy(sending = true, error = null) }
        history.record(Direction.SENT, current.text)
        job = viewModelScope.launch {
            try {
                coroutineScope { active.forEach { launch { it.transmit(signals) } } }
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
    }
}
