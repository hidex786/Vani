package `in`.vaani.engine

import java.io.File
import java.io.RandomAccessFile

/** A suggestion only: nothing changes unless the user accepts it. */
data class Suggestion(val start: Int, val end: Int, val replacement: String, val reason: String)

/** A few safe, offline rules. This is not a full grammar checker. */
object Grammar {
    private val rules: List<Triple<Regex, (MatchResult) -> String, String>> = listOf(
        Triple(Regex("(?<=\\S)  +(?=\\S)"), { _ -> " " }, "Extra space / अतिरिक्त खाली स्थान"),
        Triple(Regex(" +(?=[,;:?!।])"), { _ -> "" }, "No space before punctuation / चिह्न से पहले स्थान नहीं"),
        Triple(Regex("(?<=[\\u0900-\\u0963])\\s?\\|"), { _ -> "।" }, "Use the danda । for पूर्ण विराम"),
        Triple(Regex("(?<=[\\u0900-\\u0963])\\.(?=\\s|$)"), { _ -> "।" }, "Hindi sentences end with ।"),
        Triple(Regex("(?<![\\p{L}\\p{M}])([\\p{L}\\p{M}]{2,}) \\1(?![\\p{L}\\p{M}])"), { m -> m.groupValues[1] }, "Repeated word / दोहराया गया शब्द"),
        Triple(Regex("\\bi\\b(?![.)])"), { _ -> "I" }, "Capital I"),
        Triple(Regex("\\b([Aa])(?= (?:apple|egg|idea|orange|umbrella|elephant|hour|honest)\\b)"), { m -> m.groupValues[1] + "n" }, "Use 'an' before a vowel sound"),
        Triple(Regex("(?<=[.?!] )[a-z]"), { m -> m.value.uppercase() }, "Capital letter to start a sentence"),
    )

    fun check(text: String): List<Suggestion> = rules.flatMap { (regex, fix, reason) ->
        regex.findAll(text).map { Suggestion(it.range.first, it.range.last + 1, fix(it), reason) }.toList()
    }.sortedBy { it.start }

    /** Returns a corrected copy; [text] itself is untouched. */
    fun apply(text: String, s: Suggestion): String = text.substring(0, s.start) + s.replacement + text.substring(s.end)
}

object Dictation {
    private fun words(s: String) = s.lowercase().split(Regex("[^\\p{L}\\p{M}\\p{N}]+")).filter { it.isNotEmpty() }

    /** Percentage of expected words typed in the right order (longest common subsequence). */
    fun score(expected: String, typed: String): Int {
        val a = words(expected)
        val b = words(typed)
        if (a.isEmpty()) return 0
        val d = Array(a.size + 1) { IntArray(b.size + 1) }
        for (i in a.indices) for (j in b.indices) {
            d[i + 1][j + 1] = if (a[i] == b[j]) d[i][j] + 1 else maxOf(d[i][j + 1], d[i + 1][j])
        }
        return d[a.size][b.size] * 100 / maxOf(a.size, b.size)
    }
}

enum class Mouth { CLOSED, SMALL, OPEN, ROUND, WIDE }

/** Approximate mouth shapes from spelling; Android TTS does not report phonemes. */
object Visemes {
    fun of(word: String): List<Mouth> = word.lowercase().mapNotNull {
        when (it) {
            in "अआाa" -> Mouth.OPEN
            in "उऊओऔुूोौouw" -> Mouth.ROUND
            in "इईएऐिीेैei" -> Mouth.WIDE
            in "पफबभमmbp" -> Mouth.CLOSED
            in '\u0915'..'\u0939', in 'a'..'z' -> Mouth.SMALL
            else -> null
        }
    }
}

/** Joins the WAV pieces made by TextToSpeech, with real silence between them. */
object Wav {
    class Piece(val file: File, val pauseAfterMs: Int)

    private class Format(val channels: Int, val rate: Int, val bits: Int)

    private fun le(b: ByteArray, at: Int, n: Int) = (0 until n).sumOf { (b[at + it].toInt() and 255) shl (8 * it) }

    private fun read(file: File): Pair<Format, ByteArray> {
        val b = file.readBytes()
        require(b.size > 12 && String(b, 0, 4) == "RIFF" && String(b, 8, 4) == "WAVE") { "Not a WAV file: ${file.name}" }
        var at = 12
        var format: Format? = null
        while (at + 8 <= b.size) {
            val id = String(b, at, 4)
            val size = le(b, at + 4, 4)
            val body = at + 8
            if (id == "fmt ") {
                require(le(b, body, 2) == 1) { "Only PCM audio can be joined" }
                format = Format(le(b, body + 2, 2), le(b, body + 4, 4), le(b, body + 14, 2))
            }
            if (id == "data") {
                val end = if (size < 0 || size > b.size - body) b.size else body + size
                return requireNotNull(format) to b.copyOfRange(body, end)
            }
            at = body + size + (size and 1)
        }
        error("No audio data in ${file.name}")
    }

    fun join(pieces: List<Piece>, out: File) {
        require(pieces.isNotEmpty()) { "Nothing to export" }
        val first = read(pieces[0].file).first
        RandomAccessFile(out, "rw").use { f ->
            f.setLength(0)
            f.write(ByteArray(44))
            var total = 0
            for (p in pieces) {
                val (format, data) = read(p.file)
                // English and Hindi voices can differ in sample rate, so convert to the first one's.
                val pcm = convert(data, format, first)
                val silence = ByteArray((first.rate.toLong() * p.pauseAfterMs / 1000).toInt() * first.channels * 2)
                f.write(pcm)
                f.write(silence)
                total += pcm.size + silence.size
            }
            f.seek(0)
            f.write(header(total, first))
        }
    }

    /** Nearest-sample conversion of 16-bit PCM. */
    private fun convert(data: ByteArray, from: Format, to: Format): ByteArray {
        require(from.bits == 16 && to.bits == 16) { "Only 16-bit audio is supported" }
        if (from.rate == to.rate && from.channels == to.channels) return data
        val inFrames = data.size / (2 * from.channels)
        val outFrames = (inFrames.toLong() * to.rate / from.rate).toInt()
        val out = ByteArray(outFrames * 2 * to.channels)
        for (i in 0 until outFrames) {
            val src = (i.toLong() * from.rate / to.rate).toInt().coerceAtMost(inFrames - 1)
            for (c in 0 until to.channels) {
                val s = (src * from.channels + minOf(c, from.channels - 1)) * 2
                val d = (i * to.channels + c) * 2
                out[d] = data[s]
                out[d + 1] = data[s + 1]
            }
        }
        return out
    }

    private fun header(dataSize: Int, f: Format): ByteArray {
        val h = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        h.put("RIFF".toByteArray()).putInt(36 + dataSize).put("WAVEfmt ".toByteArray())
        h.putInt(16).putShort(1).putShort(f.channels.toShort()).putInt(f.rate)
        h.putInt(f.rate * f.channels * 2).putShort((f.channels * 2).toShort()).putShort(16)
        h.put("data".toByteArray()).putInt(dataSize)
        return h.array()
    }
}
