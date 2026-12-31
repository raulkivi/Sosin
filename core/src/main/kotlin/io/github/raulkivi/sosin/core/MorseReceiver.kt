package io.github.raulkivi.sosin.core

/** What has been received so far. */
data class Reception(val morse: String, val text: String, val signalOn: Boolean)

/** Receiving pipeline: measured levels -> on/off signals -> written Morse -> text. */
class MorseReceiver(
    private val codec: MorseCodec,
    private val detector: EdgeDetector = EdgeDetector(),
    private val decoder: SignalDecoder = SignalDecoder(),
) {
    fun accept(timestampMs: Long, level: Double) = detector.accept(timestampMs, level)

    fun snapshot(nowMs: Long, fallbackUnitMs: Long? = null): Reception {
        val morse = decoder.decode(detector.signals(nowMs), fallbackUnitMs)
        return Reception(morse, codec.decode(morse), detector.isOn)
    }

    fun reset() = detector.reset()
}
