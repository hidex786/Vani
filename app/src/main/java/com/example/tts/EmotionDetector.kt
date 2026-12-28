package com.example.tts

enum class Emotion(val label: String, val emoji: String, val rate: Float, val pitch: Float, val volume: Float, val colorHex: Long) {
    NORMAL("Normal", "🙂", 1.00f, 1.00f, 0.90f, 0xFF3F51B5),
    HAPPY("Happy", "😊", 1.08f, 1.15f, 1.00f, 0xFFF9A825),
    SAD("Sad", "😢", 0.85f, 0.85f, 0.75f, 0xFF546E7A),
    ANGRY("Angry", "😠", 1.10f, 0.90f, 1.00f, 0xFFD32F2F),
    EXCITED("Excited", "🤩", 1.16f, 1.22f, 1.00f, 0xFFF4511E),
    CALM("Calm", "😌", 0.90f, 0.95f, 0.80f, 0xFF00897B),
    SERIOUS("Serious", "🧐", 0.92f, 0.88f, 0.95f, 0xFF5D4037),
    QUESTION("Curious", "🤔", 0.96f, 1.12f, 0.90f, 0xFF7B1FA2),
    WHISPER("Whisper", "🤫", 0.85f, 0.95f, 0.35f, 0xFF78909C)
}

/**
 * Picks an emotion for every clause, so it can change several times inside one paragraph.
 * A {tag} written anywhere overrides detection until the next tag; {auto} returns to detection.
 * Detection is a word list, not real understanding of the sentence.
 */
object EmotionDetector {
    private val tags = mapOf(
        "normal" to Emotion.NORMAL, "happy" to Emotion.HAPPY, "खुश" to Emotion.HAPPY,
        "sad" to Emotion.SAD, "दुखी" to Emotion.SAD, "angry" to Emotion.ANGRY, "गुस्सा" to Emotion.ANGRY,
        "excited" to Emotion.EXCITED, "उत्साहित" to Emotion.EXCITED, "calm" to Emotion.CALM, "शांत" to Emotion.CALM,
        "serious" to Emotion.SERIOUS, "गंभीर" to Emotion.SERIOUS, "question" to Emotion.QUESTION,
        "जिज्ञासु" to Emotion.QUESTION, "whisper" to Emotion.WHISPER, "धीमे" to Emotion.WHISPER
    )

    private fun words(s: String) = s.split(' ').toSet()

    private val lexicon = listOf(
        Emotion.EXCITED to words("amazing wonderful wow fantastic incredible victory champion celebrate hurray thrilled अद्भुत शानदार वाह जीत विजय उत्सव रोमांचक कमाल"),
        Emotion.HAPPY to words("happy joy glad smile love enjoy beautiful friend delighted खुश खुशी प्रसन्न आनंद हँसी हंसी मुस्कान प्यार सुंदर अच्छा"),
        Emotion.SAD to words("sad cry cried tears death died lost sorry pain alone grief miss दुख दुखी रोया रोने आँसू मृत्यु खो दर्द अकेला शोक उदास"),
        Emotion.ANGRY to words("angry anger furious hate shouted rage unfair enough गुस्सा क्रोध क्रोधित नफ़रत नफरत चिल्लाया अन्याय"),
        Emotion.CALM to words("calm peace peaceful quiet gently slowly relax breathe silent शांत शांति धीरे आराम सुकून"),
        Emotion.SERIOUS to words("danger warning careful important must never serious law duty problem खतरा ख़तरा चेतावनी सावधान महत्वपूर्ण ज़रूरी जरूरी कर्तव्य समस्या गंभीर"),
        Emotion.WHISPER to words("whisper whispered secret secretly फुसफुसाया रहस्य चुपके")
    )

    private val negations = words("not no never don't isn't wasn't नहीं मत न")
    private val tagRegex = Regex("\\{([^\\{\\}\\n]*)\\}")

    class Token(val text: String, val emotion: Emotion)

    /** Splits a line into tagged pieces: the text without tags, and the tag in force (null = automatic). */
    fun splitTags(line: String, active: Emotion?): Pair<List<Pair<String, Emotion?>>, Emotion?> {
        val pieces = mutableListOf<Pair<String, Emotion?>>()
        var current = active
        var from = 0
        for (m in tagRegex.findAll(line)) {
            pieces.add(line.substring(from, m.range.first) to current)
            val name = m.groupValues[1].trim().lowercase()
            if (name == "auto") current = null else tags[name]?.let { current = it }
            from = m.range.last + 1
        }
        pieces.add(line.substring(from) to current)
        return pieces.filter { it.first.isNotBlank() } to current
    }

    fun detect(clause: String): Emotion {
        val list = clause.lowercase().split(Regex("[^\\p{L}\\p{M}']+")).filter { it.isNotEmpty() }
        for ((emotion, set) in lexicon) {
            val hit = list.indexOfFirst { it in set }
            if (hit < 0) continue
            // "not happy" and "खुश नहीं" should not sound happy. Warnings keep their tone.
            if (emotion != Emotion.SERIOUS) {
                val near = list.subList(maxOf(0, hit - 2), minOf(list.size, hit + 2))
                if (near.any { it in negations }) continue
            }
            return emotion
        }
        return when {
            clause.contains('?') -> Emotion.QUESTION
            clause.contains('!') -> Emotion.EXCITED
            else -> Emotion.NORMAL
        }
    }

    private val clauseEnd = Regex(".*[.?!।॥,;:]['\"”’)\\]]*$")
    private val turns = words("but however yet लेकिन परंतु किंतु मगर")

    /** Gives each token an emotion. [forced] holds the tag in force for that token, or null. */
    fun assign(tokens: List<String>, forced: List<Emotion?>, lineEnds: List<Boolean>): List<Emotion> {
        val result = ArrayList<Emotion>(tokens.size)
        var start = 0
        for (i in tokens.indices) {
            val last = i == tokens.lastIndex
            val end = last || lineEnds[i] || clauseEnd.matches(tokens[i]) ||
                tokens[i + 1].lowercase() in turns || forced[i] != forced[i + 1]
            if (!end) continue
            val emotion = forced[i] ?: detect(tokens.subList(start, i + 1).joinToString(" "))
            repeat(i + 1 - start) { result.add(emotion) }
            start = i + 1
        }
        return result
    }
}
