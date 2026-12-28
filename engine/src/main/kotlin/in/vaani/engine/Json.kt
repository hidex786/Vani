package `in`.vaani.engine

/** Minimal JSON reader, so the engine needs no third-party or Android classes. */
internal class Json(private val s: String) {
    private var i = 0

    fun parse(): Any? = value().also { ws(); require(i == s.length) { "Trailing text at $i" } }

    private fun ws() { while (i < s.length && s[i].isWhitespace()) i++ }
    private fun eat(c: Char) { ws(); require(i < s.length && s[i] == c) { "Expected $c at $i" }; i++ }
    private fun peek(c: Char): Boolean { ws(); return i < s.length && s[i] == c }

    private fun value(): Any? {
        ws()
        return when {
            peek('{') -> obj()
            peek('[') -> arr()
            peek('"') -> str()
            s.startsWith("true", i) -> { i += 4; true }
            s.startsWith("false", i) -> { i += 5; false }
            s.startsWith("null", i) -> { i += 4; null }
            else -> {
                val start = i
                while (i < s.length && (s[i].isDigit() || s[i] in "-+.eE")) i++
                s.substring(start, i).toDouble()
            }
        }
    }

    private fun obj(): Map<String, Any?> {
        eat('{'); val m = LinkedHashMap<String, Any?>()
        while (!peek('}')) { val k = str(); eat(':'); m[k] = value(); if (!peek('}')) eat(',') }
        eat('}'); return m
    }

    private fun arr(): List<Any?> {
        eat('['); val l = ArrayList<Any?>()
        while (!peek(']')) { l.add(value()); if (!peek(']')) eat(',') }
        eat(']'); return l
    }

    private fun str(): String {
        eat('"'); val b = StringBuilder()
        while (s[i] != '"') {
            if (s[i] == '\\') {
                i++
                when (s[i]) {
                    'n' -> b.append('\n'); 't' -> b.append('\t'); 'r' -> b.append('\r')
                    'u' -> { b.append(s.substring(i + 1, i + 5).toInt(16).toChar()); i += 4 }
                    else -> b.append(s[i])
                }
            } else b.append(s[i])
            i++
        }
        i++; return b.toString()
    }
}
