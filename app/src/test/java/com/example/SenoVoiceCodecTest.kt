package com.example

import com.example.engine.SenoVoiceEngine
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SenoVoiceCodecTest {

    @Test
    fun `mu-law encode decode preserves signal polarity and low distortion`() {
        val samples = shortArrayOf(0, 120, -120, 1024, -1024, 8000, -8000, 24000, -24000)
        for (original in samples) {
            val encoded = SenoVoiceEngine.linearToMuLaw(original)
            val decoded = SenoVoiceEngine.muLawToLinear(encoded)
            val diff = abs(original - decoded)
            val tolerance = maxOf(140, (abs(original.toInt()) * 0.12).toInt())
            assertTrue(
                "Mu-law roundtrip error too high for $original -> $decoded (diff=$diff)",
                diff <= tolerance
            )
            if (original > 200) assertTrue(decoded > 0)
            if (original < -200) assertTrue(decoded < 0)
        }
    }

    @Test
    fun `nextSequence generates strictly increasing monotonic sequence numbers`() {
        val engine = SenoVoiceEngine(localUid = "u1", onLocalVoiceFrame = { _, _, _ -> })
        val s1 = engine.nextSequence()
        val s2 = engine.nextSequence()
        val s3 = engine.nextSequence()
        assertTrue(s1 > 0L)
        assertTrue(s2 > s1)
        assertTrue(s3 > s2)
        engine.release()
    }
}
