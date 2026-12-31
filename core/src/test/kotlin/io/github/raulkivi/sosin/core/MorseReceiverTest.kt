package io.github.raulkivi.sosin.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import kotlin.random.Random

class MorseReceiverTest {
    private val codec = MorseCodec(Alphabets.internationalWithEstonian)

    @Test
    fun `starts empty`() {
        val snapshot = MorseReceiver(codec).snapshot(0)
        assertEquals(Reception("", "", false), snapshot)
    }

    @Test
    fun `decodes levels sampled from a transmitted message`() {
        val receiver = MorseReceiver(codec)
        val signals = SignalScheduler(MorseTiming.fromWpm(15)).schedule(codec.encode("Tere Õhtust"))
        var t = 0L
        fun feed(level: Double, durationMs: Long) {
            val end = t + durationMs
            while (t < end) { receiver.accept(t, level); t += 33 } // camera-like 30 fps
        }
        feed(0.1, 1000)
        signals.forEach { feed(if (it.on) 0.9 else 0.1, it.durationMs) }
        feed(0.1, 1500)
        val snapshot = receiver.snapshot(t)
        assertEquals("TERE ÖHTUST", snapshot.text)
        assertFalse(snapshot.signalOn)
    }

    @Test
    fun `decodes synthesized audio with background noise end to end`() {
        val rate = 44100
        val block = 441
        val text = "SOS 73 SOSIN"
        val signals = listOf(Signal(false, 700)) +
            SignalScheduler(MorseTiming.fromWpm(18)).schedule(codec.encode(text)) + Signal(false, 900)
        val pcm = ToneSynthesizer(rate, 800.0, amplitude = 0.3).synthesize(signals)
        val random = Random(42)
        for (i in pcm.indices) pcm[i] = (pcm[i] + random.nextInt(-600, 600)).toShort()

        val receiver = MorseReceiver(codec, EdgeDetector(minContrastRatio = 3.0, minAbsoluteRange = 0.02))
        var blocks = 0L
        var offset = 0
        while (offset + block <= pcm.size) {
            val level = Goertzel.amplitude(pcm.copyOfRange(offset, offset + block), block, rate, 800.0)
            receiver.accept(blocks * 10, level)
            offset += block
            blocks++
        }
        assertEquals(text, receiver.snapshot(blocks * 10).text)
    }

    @Test
    fun `reset clears everything received`() {
        val receiver = MorseReceiver(codec)
        var t = 0L
        listOf(0.0 to 30, 1.0 to 10, 0.0 to 30).forEach { (level, n) ->
            repeat(n) { receiver.accept(t, level); t += 10 }
        }
        assertEquals("E", receiver.snapshot(t).text)
        receiver.reset()
        assertEquals("", receiver.snapshot(t).text)
    }

    @Test
    fun `snapshot carries the current level and threshold of the detector`() {
        val receiver = MorseReceiver(codec)
        var t = 0L
        listOf(0.2 to 30, 0.8 to 10, 0.4 to 1).forEach { (level, n) ->
            repeat(n) { receiver.accept(t, level); t += 10 }
        }
        val snapshot = receiver.snapshot(t)
        assertEquals(0.4, snapshot.level, 1e-9)
        assertEquals(0.5, snapshot.threshold, 1e-9)
    }

    /** Runs PCM through the tone analyzer and the receiver the way the microphone source does. */
    private fun receive(pcm: ShortArray, analyzer: ToneAnalyzer, rate: Int = 44100, block: Int = 441): Reception {
        val receiver = MorseReceiver(codec, EdgeDetector(minContrastRatio = 3.0, minAbsoluteRange = 0.01))
        var blocks = 0L
        var offset = 0
        while (offset + block <= pcm.size) {
            analyzer.analyze(pcm.copyOfRange(offset, offset + block), block)?.let { receiver.accept(blocks * 10, it.level) }
            offset += block
            blocks++
        }
        return receiver.snapshot(blocks * 10)
    }

    private val supportedTones = (400..1200 step 100).map { it.toDouble() }

    @Test
    fun `decodes a noisy message sent at another frequency than the configured one`() {
        val text = "TERE SOSIN 73"
        val signals = listOf(Signal(false, 700)) +
            SignalScheduler(MorseTiming.fromWpm(20)).schedule(codec.encode(text)) + Signal(false, 900)
        val pcm = ToneSynthesizer(44100, 500.0, amplitude = 0.1).synthesize(signals)
        val random = Random(7)
        for (i in pcm.indices) pcm[i] = (pcm[i] + random.nextInt(-1500, 1500)).toShort()

        val analyzer = ToneAnalyzer(44100, supportedTones, initialFrequency = 800.0)
        assertEquals(text, receive(pcm, analyzer).text)
        assertEquals(500.0, analyzer.frequency, 0.0)
    }

    @Test
    fun `stays on the message when another tone sounds in a gap`() {
        val timing = MorseTiming.fromWpm(15)
        val first = SignalScheduler(timing).schedule(codec.encode("SOS"))
        val second = SignalScheduler(timing).schedule(codec.encode("TERE"))
        val gap = Signal(false, timing.wordGapMs)
        val message = ToneSynthesizer(44100, 1100.0, amplitude = 0.2)
            .synthesize(listOf(Signal(false, 500)) + first + gap + second + Signal(false, 900))
        // A louder 600 Hz tone that fills most of the word gap.
        val interference = ToneSynthesizer(44100, 600.0, amplitude = 0.5).synthesize(
            listOf(Signal(false, 500 + first.sumOf { it.durationMs } + 80), Signal(true, timing.wordGapMs - 160)),
        )
        val random = Random(3)
        val pcm = ShortArray(message.size) {
            (message[it] + interference.getOrElse(it) { 0 } + random.nextInt(-600, 600)).toShort()
        }

        val analyzer = ToneAnalyzer(44100, supportedTones, initialFrequency = 800.0)
        assertEquals("SOS TERE", receive(pcm, analyzer).text)
        assertEquals(1100.0, analyzer.frequency, 0.0)
    }
}
