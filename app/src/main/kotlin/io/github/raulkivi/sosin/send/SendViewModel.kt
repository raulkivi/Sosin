package io.github.raulkivi.sosin.send

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.raulkivi.sosin.core.MorseCodec
import io.github.raulkivi.sosin.core.MorseTiming
import io.github.raulkivi.sosin.core.SignalScheduler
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
    val wpm: Int = DEFAULT_WPM,
    val sending: Boolean = false,
    val error: String? = null,
) {
    val canSend get() = !sending && morse.isNotEmpty() && channels.isNotEmpty()

    companion object {
        const val DEFAULT_WPM = 10
        val WPM_RANGE = 5..20
    }
}

class SendViewModel(
    private val codec: MorseCodec,
    private val transmitters: Map<Channel, MorseTransmitter>,
) : ViewModel() {
    private val _state = MutableStateFlow(SendUiState())
    val state: StateFlow<SendUiState> = _state.asStateFlow()
    private var job: Job? = null

    fun onTextChange(text: String) = _state.update {
        it.copy(text = text, morse = codec.encode(text), unsupported = codec.unsupported(text))
    }

    fun onWpmChange(wpm: Int) = _state.update { it.copy(wpm = wpm.coerceIn(SendUiState.WPM_RANGE)) }

    fun toggleChannel(channel: Channel) = _state.update {
        it.copy(channels = if (channel in it.channels) it.channels - channel else it.channels + channel)
    }

    fun send() {
        val current = _state.value
        if (!current.canSend) return
        val signals = SignalScheduler(MorseTiming.fromWpm(current.wpm)).schedule(current.morse)
        val active = current.channels.mapNotNull(transmitters::get)
        _state.update { it.copy(sending = true, error = null) }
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
