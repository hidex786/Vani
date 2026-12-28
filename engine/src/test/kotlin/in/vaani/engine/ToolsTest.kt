package `in`.vaani.engine

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolsTest {
    @Test fun grammarSuggestsWithoutChanging() {
        val text = "मैं घर गया. i ate a apple ."
        val found = Grammar.check(text)
        assertTrue(found.any { it.replacement == "।" })
        assertTrue(found.any { it.replacement == "I" })
        assertEquals("a apple", Grammar.apply("an apple", found.first { it.replacement == "an" }.copy(start = 0, end = 2, replacement = "a")))
    }

    @Test fun dictationScore() {
        assertEquals(100, Dictation.score("Ram went home.", "ram went home"))
        assertEquals(66, Dictation.score("राम घर गया", "राम गया"))
    }

    @Test fun visemes() = assertEquals(listOf(Mouth.CLOSED, Mouth.OPEN), Visemes.of("मा"))

    @Test fun joinsWavWithSilence() {
        fun wav(samples: Int): File {
            val b = java.nio.ByteBuffer.allocate(44 + samples * 2).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            b.put("RIFF".toByteArray()).putInt(36 + samples * 2).put("WAVEfmt ".toByteArray()).putInt(16)
            b.putShort(1).putShort(1).putInt(1000).putInt(2000).putShort(2).putShort(16)
            b.put("data".toByteArray()).putInt(samples * 2)
            return File.createTempFile("piece", ".wav").apply { writeBytes(b.array()) }
        }
        val out = File.createTempFile("out", ".wav")
        Wav.join(listOf(Wav.Piece(wav(10), 100), Wav.Piece(wav(5), 0)), out)
        assertEquals(44L + (10 + 100 + 5) * 2, out.length())
    }
}
