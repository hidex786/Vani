package `in`.vaani.engine

/** Turns raw text into speakable segments. The input string is only read, never changed. */
class TextEngine(private val options: EngineOptions = EngineOptions()) {

    private val pron = (Definitions.exceptions + options.pronunciations).mapKeys { it.key.lowercase() }
    private val hinglish = (Definitions.hinglish + options.hinglish).mapKeys { it.key.lowercase() }
    private val p = options.pauses

    private class Line(val start: Int, val text: String) {
        val bare: String = TAG.replace(text, " ").trim()
        val blank = bare.isEmpty()
        val marker: Boolean = MARKER.containsMatchIn(bare)
    }

    /** What carries over from one block of a long text to the next. */
    data class State(
        val emotion: Emotion = Emotion.NORMAL,
        val intensity: Int = 50,
        val sentence: Int = 0,
        val sinceFiller: Int = 0,
        val fillers: Int = 0,
    )

    data class Result(val segments: List<Segment>, val state: State)

    fun process(source: String): List<Segment> = process(source, State()).segments

    /** [offset] is where [source] starts in the whole text; word positions are shifted by it. */
    fun process(source: String, state: State, offset: Int = 0): Result {
        // Same length as the source, so every offset still points into the original.
        val text = buildString(source.length) {
            for (c in source) append(if (c in '०'..'९') '0' + (c - '०') else c)
        }
        var at = 0
        val lines = text.split('\n').map { Line(at, it).also { _ -> at += it.length + 1 } }
        val fallback = if (source.any { it in '०'..'९' }) Lang.HI else Lang.EN
        val run = Run(majority(text, fallback), lines, state)
        var segments: List<Segment> = run.run()
        if (offset != 0) segments = segments.map { s ->
            s.copy(
                words = s.words.map { if (it.start < 0) it else it.copy(start = it.start + offset, end = it.end + offset) },
                cell = s.cell?.let { it.copy(table = it.table + offset) },
            )
        }
        return Result(segments, run.state())
    }

    private inner class Run(val docLang: Lang, val lines: List<Line>, initial: State) {
        val out = ArrayList<Segment>()
        val words = ArrayList<Word>()
        var emotion = initial.emotion
        var intensity = initial.intensity
        var heading = false
        var sentence = initial.sentence
        var lang = docLang
        var cell: CellRef? = null
        var sinceFiller = initial.sinceFiller
        var fillers = initial.fillers
        /** True while the next segment may start with a teacher-style word. */
        var linkable = false

        fun state() = State(emotion, intensity, sentence, sinceFiller, fillers)

        fun run(): List<Segment> {
            var n = -1
            while (++n < lines.size) {
                val line = lines[n]
                if (QUIZ_START.matches(line.bare)) {
                    // Quiz blocks are never read here: that would give the answers away.
                    flush(0)
                    val stop = (n + 1 until lines.size).firstOrNull { QUIZ_END.matches(lines[it].bare) }
                    n = stop ?: (lines.size - 1)
                    linkable = false
                    continue
                }
                val tableTag = TABLE_START.matchEntire(line.bare)
                if (tableTag != null) {
                    flush(0)
                    n = table(n, tableTag.groupValues[1].equals("vertical", ignoreCase = true))
                    linkable = false
                    continue
                }
                if (line.blank) {
                    linkable = false
                    tags(line.text)
                    flush(0)
                    if (out.lastOrNull()?.heading != true) raise(p.paragraph)
                    continue
                }
                heading = isHeading(n)
                lineContent(line)
                val next = lines.getOrNull(n + 1)
                val softWrap = !heading && !line.marker && next != null && !next.blank &&
                    !next.marker && !next.bare.startsWith("#") && line.bare.last() !in "।॥.?!:"
                if (softWrap) continue
                flush(0)
                raise(
                    when {
                        heading -> p.heading
                        next == null || next.blank -> p.paragraph
                        else -> p.stop
                    }
                )
                sentence++
                if (heading || line.marker) linkable = false
                heading = false
            }
            return out
        }

        /** Reads the table that starts at line [from] and returns its last line. */
        private fun table(from: Int, vertical: Boolean): Int {
            tags(lines[from].text)
            var last = from
            val rows = ArrayList<List<Pair<Int, String>>>()
            for (k in from + 1 until lines.size) {
                val line = lines[k]
                if (TABLE_END.matches(line.bare)) { last = k; break }
                last = k
                if (line.blank) continue
                var at = line.start
                rows.add(line.text.split(';').map { part -> (at to part).also { at += part.length + 1 } })
            }
            val header = rows.firstOrNull() ?: return last
            val id = lines[from].start

            fun read(row: Int, column: Int) {
                val (at, value) = rows[row].getOrNull(column) ?: return
                cell = CellRef(id, row, column)
                val name = header.getOrNull(column)
                if (row > 0 && name != null) {
                    // The header is announced, not highlighted: the current cell is the value.
                    val before = words.size
                    lineTokens(name.second, name.first)
                    for (i in before until words.size) words[i] = words[i].copy(start = -1, end = -1)
                    flush(p.bracket)
                }
                lineTokens(value, at)
                flush(p.comma)
            }

            if (vertical) {
                for (column in header.indices) {
                    for (row in rows.indices) read(row, column)
                    raise(p.stop)
                }
            } else {
                for (row in rows.indices) {
                    for (column in rows[row].indices) read(row, column)
                    raise(p.stop)
                }
            }
            raise(p.paragraph)
            cell = null
            sentence++
            return last
        }

        private fun lineTokens(s: String, base: Int) {
            lang = majority(TAG.replace(s, " "), docLang)
            var i = 0
            while (i < s.length) i = if (s[i].isWhitespace()) i + 1 else token(s, i, base)
        }

        private fun isHeading(n: Int): Boolean {
            val line = lines[n]
            val bare = line.bare
            if (bare.startsWith("#")) return true
            if (bare.last() in "।॥.?!,;:" || bare.split(Regex("\\s+")).size > 6) return false
            if (bare.none { it.isLetter() }) return false
            val before = lines.getOrNull(n - 1)
            val after = lines.drop(n + 1).firstOrNull { !it.blank } ?: return false
            if (NUMBERED.containsMatchIn(bare)) {
                return before?.marker != true && lines.getOrNull(n + 1)?.marker != true
            }
            return !line.marker && (before == null || before.blank) && after.bare.length > bare.length
        }

        private fun tags(s: String) {
            for (m in TAG.findAll(s)) Emotion.parse(m.groupValues[1])?.let { (e, level) ->
                emotion = e
                intensity = level
            }
        }

        private fun flush(pause: Int, intonation: Intonation = Intonation.FLAT) {
            if (words.isEmpty()) {
                if (pause > 0) raise(pause)
                return
            }
            val gesture = when {
                heading -> Gesture.POINT
                out.lastOrNull()?.emotion != emotion -> emotion.gesture
                intonation == Intonation.QUESTION -> Gesture.THINK
                else -> Gesture.NONE
            }
            teacherWord()
            out.add(Segment(words.toList(), pause, emotion, intonation, heading, sentence, intensity, gesture, cell))
            // Only a finished sentence may be followed by a linking word.
            linkable = intonation == Intonation.STATEMENT && !heading && cell == null
            words.clear()
        }

        private fun teacherWord() {
            val style = options.teacherStyle
            if (style == TeacherStyle.OFF || options.exactReading || !linkable || heading || cell != null) return
            if (++sinceFiller < (if (style == TeacherStyle.LOW) 5 else 3)) return
            if (words.first().spoken.lowercase() in NO_FILLER) return
            val l = words.first().lang
            val choices = if (l == Lang.HI) listOf("और", "तो", "अच्छा") else listOf("And", "So", "Okay")
            words.add(0, Word(choices[fillers++ % choices.size], l))
            sinceFiller = 0
        }

        private fun raise(pause: Int) {
            val last = out.lastOrNull() ?: return
            if (pause > last.pauseMs) out[out.lastIndex] = last.copy(pauseMs = pause)
        }

        private fun say(spoken: String, start: Int = -1, end: Int = -1, l: Lang = lang) {
            for (w in spoken.split(' ')) if (w.isNotEmpty()) words.add(Word(w, l, start, end))
        }

        private fun t(en: String, hi: String) = if (lang == Lang.HI) hi else en

        private fun sentenceLang(s: String, from: Int): Lang {
            val end = SENTENCE_END.find(s, from)?.range?.first ?: s.length
            return majority(TAG.replace(s.substring(from, end), " "), docLang)
        }

        private fun lineContent(line: Line) {
            val s = line.text
            val base = line.start
            var i = 0
            // Emotion tags that open the line apply to its announcements too.
            while (true) {
                val m = LEADING_TAG.matchAt(s, i) ?: break
                tags(m.value)
                i = m.range.last + 1
            }
            lang = sentenceLang(s, i)
            if (heading) {
                flush(p.stop)
                say(t("Heading", "शीर्षक"))
                flush(p.comma)
            }
            while (i < s.length && (s[i] == '#' || s[i].isWhitespace())) i++
            MARKER.matchAt(s, i)?.let { m ->
                marker(m.groups[1]!!.value, base + i)
                flush(p.comma)
                i = m.range.last + 1
            }
            var fresh = false
            while (i < s.length) {
                if (s[i].isWhitespace()) { i++; continue }
                if (fresh) { lang = sentenceLang(s, i); fresh = false }
                val before = sentence
                i = token(s, i, base)
                fresh = sentence != before
            }
        }

        private fun marker(raw: String, at: Int) {
            val end = at + raw.length
            val symbol = mapOf(
                "★" to ("star" to "तारा"), "☆" to ("star" to "तारा"),
                "●" to ("circle" to "गोला"), "○" to ("circle" to "गोला"), "•" to ("circle" to "गोला"),
                "■" to ("square" to "वर्ग"), "□" to ("square" to "वर्ग"),
                "▲" to ("triangle" to "त्रिभुज"), "△" to ("triangle" to "त्रिभुज"),
                "◆" to ("diamond" to "डायमंड"), "◇" to ("diamond" to "डायमंड"),
                "-" to ("dash" to "डैश"), "*" to ("star" to "तारा"),
            )[raw]
            val roman = if (raw.all { it in "ivxIVX" }) Numbers.roman(raw) else null
            val number = raw.toLongOrNull()
            say(
                when {
                    symbol != null -> t(symbol.first, symbol.second)
                    number != null -> Numbers.cardinal(number, lang)
                    roman != null -> Numbers.cardinal(roman.toLong(), lang)
                    else -> raw
                }, at, end
            )
        }

        /** Handles one token at [i] and returns the index after it. */
        private fun token(s: String, i: Int, base: Int): Int {
            fun at(r: Regex) = r.matchAt(s, i)
            fun done(m: MatchResult, spoken: String, l: Lang = lang): Int {
                say(spoken, base + i, base + m.range.last + 1, l)
                return m.range.last + 1
            }

            at(TAG)?.let { m ->
                val next = Emotion.parse(m.groupValues[1])
                if (next != null && (next.first != emotion || next.second != intensity)) {
                    flush(p.comma)
                    emotion = next.first
                    intensity = next.second
                }
                return m.range.last + 1
            }
            for ((abbr, full) in Definitions.abbreviations) {
                // "No." is an abbreviation only before a number; otherwise it is the word "no".
                val numberOnly = abbr == "No." && s.drop(i + abbr.length).trimStart().firstOrNull()?.isDigit() != true
                if (!numberOnly && s.startsWith(abbr, i) && (i == 0 || !s[i - 1].isLetter())) {
                    say(full, base + i, base + i + abbr.length, if (abbr[0] in 'ऀ'..'ॿ') Lang.HI else Lang.EN)
                    return i + abbr.length
                }
            }
            pron.entries.firstOrNull { (k, _) ->
                s.regionMatches(i, k, 0, k.length, ignoreCase = true) &&
                    (i == 0 || !isWordChar(s[i - 1])) && (i + k.length >= s.length || !isWordChar(s[i + k.length]))
            }?.let { (k, v) ->
                say(v, base + i, base + i + k.length, majority(v, lang))
                return i + k.length
            }
            at(DATE)?.let { m ->
                val (d, mo, y) = m.destructured
                if (d.toInt() in 1..31 && mo.toInt() in 1..12) {
                    val day = if (lang == Lang.HI) Numbers.cardinal(d.toLong(), lang) else Numbers.ordinal(d.toLong(), lang)
                    val month = (if (lang == Lang.HI) HI_MONTHS else EN_MONTHS)[mo.toInt() - 1]
                    return done(m, "$day $month ${Numbers.year(y.toInt(), lang)}")
                }
            }
            at(TIME)?.let { m ->
                val h = m.groupValues[1].toLong()
                val min = m.groupValues[2].toLong()
                val hw = Numbers.cardinal(h, lang)
                val mw = Numbers.cardinal(min, lang)
                val spoken = if (lang == Lang.HI) {
                    if (min == 0L) "$hw बजे" else "$hw बजकर $mw मिनट"
                } else when {
                    min == 0L -> "$hw o'clock"
                    min < 10 -> "$hw oh $mw"
                    else -> "$hw $mw"
                }
                return done(m, spoken)
            }
            at(PHONE)?.let { m ->
                val plus = if (m.value.startsWith("+")) t("plus ", "प्लस ") else ""
                return done(m, plus + Numbers.digits(m.value, lang))
            }
            at(MONEY)?.let { m ->
                val (whole, paise, scale) = m.destructured
                val n = whole.replace(",", "")
                var spoken = if (scale.isNotEmpty()) {
                    Numbers.decimal(if (paise.isEmpty()) n else "$n.$paise", lang) + " " +
                        (if (scale in listOf("crore", "करोड़")) t("crore", "करोड़") else t("lakh", "लाख"))
                } else Numbers.decimal(n, lang)
                spoken += " " + if (n == "1" && paise.isEmpty() && scale.isEmpty()) t("rupee", "रुपया") else t("rupees", "रुपये")
                if (scale.isEmpty() && paise.isNotEmpty()) {
                    val v = paise.padEnd(2, '0').toLong()
                    if (v > 0) spoken += " " + Numbers.cardinal(v, lang) + " " + t("paise", "पैसे")
                }
                return done(m, spoken)
            }
            at(HINDI_ORDINAL)?.let { m ->
                val (n, suffix) = m.destructured
                val form = when (suffix) {
                    "ली", "री", "थी", "ठी", "वीं" -> Numbers.Form.FEMININE
                    "ले", "रे", "थे", "ठे", "वें" -> Numbers.Form.OBLIQUE
                    else -> Numbers.Form.MASCULINE
                }
                return done(m, Numbers.ordinal(n.toLong(), Lang.HI, form), Lang.HI)
            }
            at(ORDINAL)?.let { m ->
                val next = HINDI.find(s, m.range.last + 1)?.takeIf { s.substring(m.range.last + 1, it.range.first).isBlank() }?.value
                val form = if (next in FEMININE_NOUNS) Numbers.Form.FEMININE else Numbers.Form.MASCULINE
                return done(m, Numbers.ordinal(m.groupValues[1].toLong(), lang, form))
            }
            at(FRACTION)?.let { m ->
                val a = m.groupValues[1].toLong()
                val b = m.groupValues[2].toLong()
                if (b > 0) {
                    val spoken = if (lang == Lang.HI) when {
                        a == 1L && b == 2L -> "आधा"
                        else -> Numbers.cardinal(a, lang) + " बटा " + Numbers.cardinal(b, lang)
                    } else {
                        val part = when (b) { 2L -> "half"; 4L -> "quarter"; else -> Numbers.ordinal(b, lang) }
                        val plural = if (a == 1L) part else if (part == "half") "halves" else part + "s"
                        if (b > 20) Numbers.cardinal(a, lang) + " by " + Numbers.cardinal(b, lang)
                        else Numbers.cardinal(a, lang) + " " + plural
                    }
                    return done(m, spoken)
                }
            }
            at(NUMBER)?.let { m -> return number(s, i, base, m) }
            if (s[i] in "-−" && i + 1 < s.length && s[i + 1].isDigit() && (i == 0 || s[i - 1] in " (=+")) {
                say(t("minus", "माइनस"), base + i, base + i + 1)
                return i + 1
            }
            if (i == 0 || !s[i - 1].isLetter()) at(INITIAL)?.let { m -> return done(m, m.value.dropLast(1), Lang.EN) }
            at(ACRONYM)?.let { m -> return done(m, m.value.replace(".", " "), Lang.EN) }
            // A vowel sign or mark on its own, as in an alphabet lesson, is read by its name.
            at(HINDI)?.let { m -> return done(m, Definitions.marks[m.value] ?: m.value, Lang.HI) }
            at(LATIN)?.let { m ->
                val w = m.value
                if (ROMAN_CONTEXT.containsMatchIn(s.substring(0, i)) && w == w.uppercase()) {
                    Numbers.roman(w)?.let { return done(m, Numbers.cardinal(it.toLong(), lang)) }
                }
                hinglish[w.lowercase()]?.let { return done(m, it, Lang.HI) }
                // Words that are also English are converted only inside a Hindi sentence.
                if (lang == Lang.HI) AMBIGUOUS[w.lowercase()]?.let { return done(m, it, Lang.HI) }
                return done(m, w, Lang.EN)
            }
            return symbol(s, i, base)
        }

        private fun number(s: String, i: Int, base: Int, m: MatchResult): Int {
            val raw = m.value.replace(",", "")
            var end = m.range.last + 1
            val unit = UNIT.matchAt(s, end)
            val range = RANGE.matchAt(s, end)
            val math = MATH.containsMatchIn(s)
            val prev = s.substring(0, i).trimEnd()
            val inRange = prev.isNotEmpty() && prev.last() in "-–" && prev.dropLast(1).trimEnd().lastOrNull()?.isDigit() == true
            val isYear = raw == m.value && raw.length == 4 && raw.all { it.isDigit() } && raw.toInt() in 1500..2099 &&
                unit == null && (range == null || range.groupValues[1].length == 4 || inRange)
            val spoken = when {
                raw.length > 9 && '.' !in raw -> Numbers.digits(raw, lang)
                raw.length > 1 && raw[0] == '0' && '.' !in raw -> Numbers.digits(raw, lang)
                isYear -> Numbers.year(raw.toInt(), lang)
                else -> Numbers.decimal(raw, lang)
            }
            say(spoken, base + i, base + end)
            if (unit != null) {
                val (en, hi) = UNITS.getValue(unit.groupValues[1])
                say(t(en, hi), base + end, base + unit.range.last + 1)
                end = unit.range.last + 1
            }
            val link = RANGE.matchAt(s, end)
            if (link != null) {
                val dash = link.value.indexOfFirst { it in "-–−" }
                say(if (math) t("minus", "माइनस") else t("to", "से"), base + end + dash, base + end + dash + 1)
                return end + link.value.length - link.groupValues[1].length
            }
            return end
        }

        private fun symbol(s: String, i: Int, base: Int): Int {
            val key = if (s.startsWith(":-", i)) ":-" else if (s.startsWith("...", i)) "…" else s[i].toString()
            val length = if (s.startsWith("...", i)) 3 else key.length
            var end = i + length
            val rule = Definitions.symbols[key] ?: return end
            // A hyphen with a space on both sides is being used as a dash.
            val spacedHyphen = key == "-" && i > 0 && s[i - 1] == ' ' && end < s.length && s[end] == ' '
            val kind = if (spacedHyphen) "dash" else rule.pause
            val name = t(rule.name, rule.nameHi)
            if (key in BRACKETS) {
                val open = key == "(" || key == "["
                if (!open && options.announceBrackets) say(name, base + i, base + end)
                flush(p.bracket)
                if (open && options.announceBrackets) say(name, base + i, base + end)
                return end
            }
            if (rule.speak) say(name, base + i, base + end)
            val pause = when (kind) {
                "comma" -> p.comma
                "semicolon" -> p.semicolon
                "stop" -> p.stop
                "dash" -> p.dash
                else -> 0
            }
            if (pause == 0) return end
            val terminal = kind == "stop"
            var mark = key
            while (terminal && end < s.length && s[end] in ".?!।॥\"'”’") { mark += s[end]; end++ }
            val intonation = when {
                !terminal -> Intonation.FLAT
                '?' in mark -> Intonation.QUESTION
                '!' in mark -> Intonation.EXCLAMATION
                else -> Intonation.STATEMENT
            }
            flush(pause, intonation)
            if (terminal) sentence++
            return end
        }
    }

    companion object {
        private val QUIZ_START = Regex("\\(\\s*quiz\\s*\\)", RegexOption.IGNORE_CASE)
        private val QUIZ_END = Regex("\\(\\s*end quiz\\s*\\)", RegexOption.IGNORE_CASE)
        private val TABLE_START = Regex("\\(\\s*table\\s+(horizontal|vertical)\\s*\\)", RegexOption.IGNORE_CASE)
        private val TABLE_END = Regex("\\(\\s*end table\\s*\\)", RegexOption.IGNORE_CASE)
        private val HINDI_ORDINAL = Regex("(\\d{1,4})(ला|ली|ले|रा|री|रे|था|थी|थे|ठा|ठी|ठे|वाँ|वां|वीं|वें)(?![\\u0900-\\u0963])")
        private val FEMININE_NOUNS = setOf("कक्षा", "बार", "मंज़िल", "श्रेणी", "पंक्ति", "तारीख", "शताब्दी")
        private val NO_FILLER = setOf("and", "so", "okay", "but", "also", "और", "तो", "अच्छा", "लेकिन", "पर", "फिर")
        private val TAG = Regex("\\{([^\\{\\}\\n]*)\\}")
        private val LEADING_TAG = Regex("\\s*\\{[^\\{\\}\\n]*\\}")
        private val MARKER = Regex("^\\s*(\\d{1,3}(?=[.)](?:\\s|$))|[ivx]{1,6}(?=[.)]\\s)|[IVX]{1,6}(?=[.)]\\s)|[a-z](?=[.)]\\s)|[A-Z](?=\\))|[क-ह](?=\\))|[★☆●○•■□▲△◆◇]|[-*](?=\\s))[.)]?\\s*")
        private val NUMBERED = Regex("^\\d+(\\.\\d+)*[.)]?\\s+\\p{L}")
        private val SENTENCE_END = Regex("[।॥?!]|\\.(?=\\s|$)")
        private val DATE = Regex("(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4})(?!\\d)")
        private val TIME = Regex("([01]?\\d|2[0-3]):([0-5]\\d)(?!\\d)")
        private val PHONE = Regex("(\\+91[ -]?)?[6-9]\\d{4}[ -]?\\d{5}(?!\\d)")
        private val MONEY = Regex("₹\\s?(\\d+(?:,\\d+)*)(?:\\.(\\d+))?(?:\\s?(lakh|crore|लाख|करोड़))?")
        private val ORDINAL = Regex("(\\d{1,9})(?:st|nd|rd|th)(?![A-Za-z])")
        private val FRACTION = Regex("(\\d{1,4})/(\\d{1,4})(?![\\d/])")
        private val NUMBER = Regex("\\d+(?:,\\d{2,3})*(?:\\.\\d+)?")
        private val MATH = Regex("\\d\\s*[=+×÷]|=\\s*\\d")
        private val INITIAL = Regex("[A-HJ-Z]\\.(?=\\s*[A-Z])")
        private val RANGE = Regex("\\s?[-–−]\\s?(\\d+)")
        private val ACRONYM = Regex("(?:[A-Za-z]\\.){2,}")
        private val HINDI = Regex("[\\u0900-\\u0963\\u0971-\\u097F\\u200C\\u200D]+")
        private val LATIN = Regex("[A-Za-z]+(?:['’][A-Za-z]+)*")
        private val ROMAN_CONTEXT = Regex("(Chapter|Class|Part|Unit|Section|War|अध्याय|कक्षा|भाग)\\s+$")
        private val AMBIGUOUS = mapOf(
            "main" to "मैं", "me" to "में", "mein" to "में", "to" to "तो", "ja" to "जा", "se" to "से",
            "ko" to "को", "ka" to "का", "ki" to "की", "ke" to "के", "ho" to "हो", "is" to "इस",
        )
        private val BRACKETS = setOf("(", ")", "[", "]")
        private val UNITS = mapOf(
            "km/h" to ("kilometres per hour" to "किलोमीटर प्रति घंटा"),
            "km" to ("kilometres" to "किलोमीटर"), "cm" to ("centimetres" to "सेंटीमीटर"),
            "mm" to ("millimetres" to "मिलीमीटर"), "kg" to ("kilograms" to "किलोग्राम"),
            "mg" to ("milligrams" to "मिलीग्राम"), "ml" to ("millilitres" to "मिलीलीटर"),
            "°C" to ("degrees Celsius" to "डिग्री सेल्सियस"), "%" to ("percent" to "प्रतिशत"),
            "m" to ("metres" to "मीटर"), "g" to ("grams" to "ग्राम"), "L" to ("litres" to "लीटर"),
        )
        private val UNIT = Regex("\\s?(km/h|km|cm|mm|kg|mg|ml|°C|%|m(?![A-Za-z])|g(?![A-Za-z])|L(?![A-Za-z]))(?![A-Za-z])")
        private val EN_MONTHS = "January February March April May June July August September October November December".split(" ")
        private val HI_MONTHS = "जनवरी फ़रवरी मार्च अप्रैल मई जून जुलाई अगस्त सितंबर अक्तूबर नवंबर दिसंबर".split(" ")

        private fun isWordChar(c: Char) = c.isLetterOrDigit() || c in 'ऀ'..'ॣ'
    }

    private fun majority(s: String, fallback: Lang): Lang {
        var hi = 0
        var en = 0
        var first: Lang? = null
        for (m in Regex("[\\u0900-\\u0963]+|(?<![0-9A-Za-z])[A-Za-z]+").findAll(s)) {
            val l = if (m.value[0] in 'ऀ'..'ॿ' || m.value.lowercase() in hinglish) Lang.HI else Lang.EN
            if (first == null) first = l
            if (l == Lang.HI) hi++ else en++
        }
        return if (hi > en) Lang.HI else if (en > hi) Lang.EN else first ?: fallback
    }
}
