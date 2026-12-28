package `in`.vaani.engine

import java.io.Reader

data class Question(val prompt: String, val options: List<String>, val answer: Int, val explanation: String)

/** Reads the (quiz) ... (end quiz) import format. Questions without a valid answer are reported, not guessed. */
object Quiz {
    const val SET_SIZE = 6

    data class Parsed(val questions: List<Question>, val errors: List<String>)

    private val START = Regex("^\\s*\\(\\s*quiz\\s*\\)\\s*$", RegexOption.IGNORE_CASE)
    private val END = Regex("^\\s*\\(\\s*end quiz\\s*\\)\\s*$", RegexOption.IGNORE_CASE)
    private val Q = Regex("^\\s*(?:Q|प्रश्न)\\s*\\d*\\s*[:.)]\\s*(.*)$", RegexOption.IGNORE_CASE)
    private val OPTION = Regex("^\\s*([A-Da-d])\\s*[).]\\s*(.*)$")
    private val ANSWER = Regex("^\\s*(?:Answer|उत्तर)\\s*[:\\-]\\s*\\(?([A-Da-d])\\b.*$", RegexOption.IGNORE_CASE)
    private val ANY_ANSWER = Regex("^\\s*(?:Answer|उत्तर)\\s*[:\\-].*$", RegexOption.IGNORE_CASE)
    private val EXPLANATION = Regex("^\\s*(?:Explanation|व्याख्या)\\s*[:\\-]\\s*(.*)$", RegexOption.IGNORE_CASE)

    fun parse(text: String): Parsed {
        val questions = ArrayList<Question>()
        val errors = ArrayList<String>()
        var prompt: String? = null
        var options = ArrayList<String>()
        var answer = -1
        var explanation = ""
        val tagged = text.lineSequence().any { START.matches(it) }
        var inside = !tagged

        fun finish() {
            val p = prompt ?: return
            if (options.size >= 2 && answer in options.indices) questions.add(Question(p, options, answer, explanation))
            else errors.add(p)
            prompt = null
            options = ArrayList()
            answer = -1
            explanation = ""
        }

        for (line in text.lineSequence()) {
            if (START.matches(line)) { finish(); inside = true; continue }
            if (END.matches(line)) { finish(); inside = !tagged; continue }
            if (!inside || line.isBlank()) continue
            val q = Q.matchEntire(line)
            val o = OPTION.matchEntire(line)
            val a = ANSWER.matchEntire(line)
            val e = EXPLANATION.matchEntire(line)
            when {
                q != null -> { finish(); prompt = q.groupValues[1].trim() }
                prompt == null -> {}
                a != null -> answer = a.groupValues[1].uppercase()[0] - 'A'
                e != null -> explanation = e.groupValues[1].trim()
                o != null && o.groupValues[1].uppercase()[0] - 'A' == options.size -> options.add(o.groupValues[2].trim())
                explanation.isNotEmpty() -> explanation += " " + line.trim()
                options.isEmpty() -> prompt += " " + line.trim()
            }
        }
        finish()
        return Parsed(questions, errors)
    }

    fun sets(questions: List<Question>): List<List<Question>> = questions.chunked(SET_SIZE)

    /**
     * A copy for display in which answers and explanations inside quiz blocks are replaced by dots.
     * It has the same length as [text], so word positions still line up. [inside] says whether
     * [text] starts within a quiz block.
     */
    fun mask(text: String, inside: Boolean = false): String {
        var quiz = inside
        var hiding = false
        return text.split('\n').joinToString("\n") { line ->
            when {
                START.matches(line) -> { quiz = true; hiding = false; line }
                END.matches(line) -> { quiz = false; hiding = false; line }
                !quiz -> line
                else -> {
                    if (ANY_ANSWER.matches(line) || EXPLANATION.matches(line)) hiding = true
                    else if (Q.matches(line)) hiding = false
                    if (hiding) "•".repeat(line.length) else line
                }
            }
        }
    }
}

data class Table(val start: Int, val vertical: Boolean, val rows: List<List<String>>) {
    companion object {
        private val START = Regex("\\(\\s*table\\s+(horizontal|vertical)\\s*\\)", RegexOption.IGNORE_CASE)
        private val END = Regex("\\(\\s*end table\\s*\\)", RegexOption.IGNORE_CASE)
        private val TAG = Regex("\\{[^{}\\n]*\\}")

        /** Tables for showing as grids. [Table.start] matches [CellRef.table]. */
        fun findAll(text: String, offset: Int = 0): List<Table> {
            val out = ArrayList<Table>()
            var at = 0
            var start = -1
            var vertical = false
            var rows = ArrayList<List<String>>()
            fun close() {
                if (start >= 0 && rows.isNotEmpty()) out.add(Table(offset + start, vertical, rows))
                start = -1
                rows = ArrayList()
            }
            for (line in text.split('\n')) {
                val bare = TAG.replace(line, " ").trim()
                val tag = START.matchEntire(bare)
                when {
                    tag != null -> { close(); start = at; vertical = tag.groupValues[1].equals("vertical", true) }
                    END.matches(bare) -> close()
                    start >= 0 && bare.isNotEmpty() -> rows.add(line.split(';').map { TAG.replace(it, "").trim() })
                }
                at += line.length + 1
            }
            close()
            return out
        }
    }
}

/**
 * Cuts a text of any length into blocks that can be processed one at a time, without loading
 * the whole of it. Joining the blocks gives back the text exactly.
 */
class BlockReader(private val source: Reader, startOffset: Int = 0, private val size: Int = 4000) {
    data class Block(val offset: Int, val text: String)

    private val pending = StringBuilder()
    private val buffer = CharArray(8192)
    private var finished = false
    private var offset = startOffset

    init {
        var left = startOffset.toLong()
        while (left > 0) {
            val n = source.read(buffer, 0, minOf(left, buffer.size.toLong()).toInt())
            if (n < 0) { finished = true; break }
            left -= n
        }
    }

    private fun fill(wanted: Int) {
        while (!finished && pending.length < wanted) {
            val n = source.read(buffer)
            if (n < 0) finished = true else pending.appendRange(buffer, 0, n)
        }
    }

    fun next(): Block? {
        fill(size + 1)
        if (pending.isEmpty()) return null
        var cut = if (finished && pending.length <= size) pending.length else boundary(minOf(size, pending.length))
        cut = keepBlocksWhole(cut)
        val block = Block(offset, pending.substring(0, cut))
        pending.delete(0, cut)
        offset += cut
        return block
    }

    /** The best place to cut at or before [limit]: paragraph, line, sentence, word. */
    private fun boundary(limit: Int): Int {
        val head = pending.substring(0, limit)
        var at = head.lastIndexOf("\n\n")
        // Prefer a paragraph that ends a sentence, so a heading is not cut from its text.
        while (at > limit / 4) {
            if (head.substring(0, at).trimEnd().lastOrNull()?.let { it in "।॥.?!" } == true) return at + 2
            at = head.lastIndexOf("\n\n", at - 1)
        }
        val line = head.lastIndexOf('\n')
        if (line > limit / 4) return line + 1
        for (i in limit - 2 downTo limit / 4) if (head[i] in "।॥.?!" && head[i + 1] == ' ') return i + 2
        val space = head.lastIndexOf(' ')
        if (space > 0) return space + 1
        return if (limit > 1 && head[limit - 1].isHighSurrogate()) limit - 1 else limit
    }

    /** Moves the cut so that a table or quiz is not split, unless it is enormous. */
    private fun keepBlocksWhole(cut: Int): Int {
        val open = OPEN.findAll(pending.substring(0, cut)).lastOrNull() ?: return cut
        val kind = open.groupValues[1].lowercase()
        val close = Regex("\\(\\s*end $kind\\s*\\)", RegexOption.IGNORE_CASE)
        if (close.containsMatchIn(pending.substring(open.range.last, cut))) return cut
        if (open.range.first > 0) return open.range.first
        var wanted = cut
        while (true) {
            val end = close.find(pending)
            if (end != null) {
                val newline = pending.indexOf("\n", end.range.last)
                return if (newline < 0) end.range.last + 1 else newline + 1
            }
            if (finished || pending.length >= MAX_BLOCK) return pending.length
            wanted += size
            fill(wanted)
        }
    }

    private companion object {
        const val MAX_BLOCK = 100_000
        val OPEN = Regex("(?m)^[ \\t]*\\(\\s*(table|quiz)\\b[^)\\n]*\\)")
    }
}
