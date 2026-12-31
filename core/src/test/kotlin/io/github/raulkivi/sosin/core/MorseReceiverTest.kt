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
}
