package io.github.raulkivi.sosin.send

import io.github.raulkivi.sosin.core.Signal

/** The ways a message can leave the phone. */
enum class Channel { TORCH, SOUND, VIBRATION }

/** Plays an on/off schedule on one physical channel; returns when done, stops when cancelled. */
fun interface MorseTransmitter {
    suspend fun transmit(signals: List<Signal>)
}
