package io.github.raulkivi.sosin.core

/**
 * What has been received so far, with the latest measured [level] and the on/off [threshold]
 * it was compared with (both in the unit of the levels that were fed in).
 */
data class Reception(
    val morse: String,
    val text: String,
    val signalOn: Boolean,
    val level: Double = 0.0,
    val threshold: Double = 0.0,
)

/** Receiving pipeline: measured levels -> on/off signals -> written Morse -> text. */
class MorseReceiver(
    private val codec: MorseCodec,
    private val detector: EdgeDetector = EdgeDetector(),
    private val decoder: SignalDecoder = SignalDecoder(),
) {
    fun accept(timestampMs: Long, level: Double) = detector.accept(timestampMs, level)

    fun snapshot(nowMs: Long, fallbackUnitMs: Long? = null): Reception {
        val morse = decoder.decode(detector.signals(nowMs), fallbackUnitMs)
        return Reception(morse, codec.decode(morse), detector.isOn, detector.level, detector.threshold)
    }

    fun reset() = detector.reset()
}
