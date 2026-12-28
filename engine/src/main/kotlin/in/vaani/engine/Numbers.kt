package `in`.vaani.engine

/** Numbers to words, using the Indian system (thousand, lakh, crore). */
object Numbers {
    private val enOnes = ("zero one two three four five six seven eight nine ten eleven twelve thirteen " +
        "fourteen fifteen sixteen seventeen eighteen nineteen").split(" ")
    private val enTens = "x x twenty thirty forty fifty sixty seventy eighty ninety".split(" ")
    private val hiWords = ("शून्य एक दो तीन चार पाँच छह सात आठ नौ दस ग्यारह बारह तेरह चौदह पंद्रह सोलह सत्रह अठारह उन्नीस " +
        "बीस इक्कीस बाईस तेईस चौबीस पच्चीस छब्बीस सत्ताईस अट्ठाईस उनतीस तीस इकतीस बत्तीस तैंतीस चौंतीस पैंतीस छत्तीस सैंतीस अड़तीस उनतालीस " +
        "चालीस इकतालीस बयालीस तैंतालीस चौवालीस पैंतालीस छियालीस सैंतालीस अड़तालीस उनचास पचास इक्यावन बावन तिरेपन चौवन पचपन छप्पन सत्तावन अट्ठावन उनसठ " +
        "साठ इकसठ बासठ तिरेसठ चौंसठ पैंसठ छियासठ सड़सठ अड़सठ उनहत्तर सत्तर इकहत्तर बहत्तर तिहत्तर चौहत्तर पचहत्तर छिहत्तर सतहत्तर अठहत्तर उन्यासी " +
        "अस्सी इक्यासी बयासी तिरासी चौरासी पचासी छियासी सत्तासी अट्ठासी नवासी नब्बे इक्यानवे बानवे तिरानवे चौरानवे पंचानवे छियानवे सत्तानवे अट्ठानवे निन्यानवे").split(" ")

    private fun below100(n: Int, l: Lang) = when {
        l == Lang.HI -> hiWords[n]
        n < 20 -> enOnes[n]
        n % 10 == 0 -> enTens[n / 10]
        else -> enTens[n / 10] + "-" + enOnes[n % 10]
    }

    fun cardinal(n: Long, l: Lang): String {
        if (n < 0) return (if (l == Lang.HI) "माइनस " else "minus ") + cardinal(-n, l)
        if (n < 100) return below100(n.toInt(), l)
        val units = listOf(
            10_000_000L to ("crore" to "करोड़"), 100_000L to ("lakh" to "लाख"),
            1_000L to ("thousand" to "हज़ार"), 100L to ("hundred" to "सौ"),
        )
        val (size, name) = units.first { n >= it.first }
        val head = cardinal(n / size, l) + " " + if (l == Lang.HI) name.second else name.first
        val rest = n % size
        return if (rest == 0L) head else head + " " + cardinal(rest, l)
    }

    /** Hindi ordinals agree with the noun: पहला (कमरा), पहली (बार), पहले (दिन). */
    enum class Form { MASCULINE, FEMININE, OBLIQUE }

    fun ordinal(n: Long, l: Lang, form: Form = Form.MASCULINE): String {
        if (l == Lang.HI) {
            fun pick(m: String, f: String, o: String) = when (form) {
                Form.MASCULINE -> m
                Form.FEMININE -> f
                Form.OBLIQUE -> o
            }
            return when (n) {
                1L -> pick("पहला", "पहली", "पहले")
                2L -> pick("दूसरा", "दूसरी", "दूसरे")
                3L -> pick("तीसरा", "तीसरी", "तीसरे")
                4L -> pick("चौथा", "चौथी", "चौथे")
                6L -> pick("छठा", "छठी", "छठे")
                else -> cardinal(n, l) + pick("वाँ", "वीं", "वें")
            }
        }
        val c = cardinal(n, l)
        val cut = maxOf(c.lastIndexOf(' '), c.lastIndexOf('-')) + 1
        val last = c.substring(cut)
        val o = mapOf("one" to "first", "two" to "second", "three" to "third", "five" to "fifth",
            "eight" to "eighth", "nine" to "ninth", "twelve" to "twelfth")[last]
            ?: if (last.endsWith("y")) last.dropLast(1) + "ieth" else last + "th"
        return c.substring(0, cut) + o
    }

    fun year(y: Int, l: Lang): String {
        val high = y / 100
        val low = y % 100
        if (l == Lang.HI) {
            if (y in 1100..1999) return cardinal(high.toLong(), l) + " सौ" + if (low == 0) "" else " " + hiWords[low]
            return cardinal(y.toLong(), l)
        }
        if (y in 2000..2009 || y < 1100 || y > 2099) return cardinal(y.toLong(), l)
        val first = below100(high, l)
        return when {
            low == 0 -> "$first hundred"
            low < 10 -> "$first oh ${enOnes[low]}"
            else -> "$first ${below100(low, l)}"
        }
    }

    fun digits(s: String, l: Lang): String = s.filter { it.isDigit() }.map { below100(it - '0', l) }.joinToString(" ")

    fun decimal(s: String, l: Lang): String {
        val parts = s.split('.')
        val whole = parts[0].toLongOrNull()?.let { cardinal(it, l) } ?: digits(parts[0], l)
        return if (parts.size == 1) whole
        else whole + (if (l == Lang.HI) " दशमलव " else " point ") + digits(parts[1], l)
    }

    fun roman(s: String): Int? {
        val u = s.uppercase()
        if (u.isEmpty() || !Regex("M{0,3}(CM|CD|D?C{0,3})(XC|XL|L?X{0,3})(IX|IV|V?I{0,3})").matches(u)) return null
        val v = mapOf('I' to 1, 'V' to 5, 'X' to 10, 'L' to 50, 'C' to 100, 'D' to 500, 'M' to 1000)
        return u.indices.sumOf { i ->
            val c = v.getValue(u[i])
            if (i + 1 < u.length && c < v.getValue(u[i + 1])) -c else c
        }
    }
}
