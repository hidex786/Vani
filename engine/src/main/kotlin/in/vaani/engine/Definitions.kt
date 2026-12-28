package `in`.vaani.engine

data class SymbolRule(val name: String, val nameHi: String, val pause: String, val speak: Boolean)

/** Loaded from the editable files in resources/lang. */
object Definitions {
    private fun load(name: String): Map<*, *> {
        val stream = Definitions::class.java.getResourceAsStream("/lang/$name")
            ?: error("Missing language file $name")
        return Json(stream.bufferedReader(Charsets.UTF_8).use { it.readText() }).parse() as Map<*, *>
    }

    private val hi by lazy { load("hi.json") }
    private val en by lazy { load("en.json") }

    private fun strings(m: Any?): Map<String, String> =
        (m as Map<*, *>).entries.associate { it.key as String to it.value as String }

    val symbols: Map<String, SymbolRule> by lazy {
        (hi["symbols"] as Map<*, *>).plus(en["symbols"] as Map<*, *>).entries.associate { (k, v) ->
            val m = v as Map<*, *>
            val name = m["name"] as String
            k as String to SymbolRule(name, m["name_hi"] as String? ?: name, m["pause"] as String, m["speak"] as Boolean)
        }
    }
    val abbreviations: Map<String, String> by lazy { strings(hi["abbreviations"]) + strings(en["abbreviations"]) }
    val exceptions: Map<String, String> by lazy { strings(en["exceptions"]) }
    /** Names of vowel signs and marks, from the "chars" table in hi.json. */
    val marks: Map<String, String> by lazy {
        (hi["chars"] as Map<*, *>).entries.filter { (it.value as Map<*, *>)["kind"] in setOf("matra", "mark") }
            .associate { it.key as String to (it.value as Map<*, *>)["name"] as String }
    }
    val hinglish: Map<String, String> by lazy { strings(load("hinglish.json")) }
}
