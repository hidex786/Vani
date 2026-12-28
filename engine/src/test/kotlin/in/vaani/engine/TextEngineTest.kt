package `in`.vaani.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextEngineTest {
    private val engine = TextEngine()
    private fun segs(s: String) = engine.process(s)
    private fun spoken(s: String) = segs(s).joinToString(" ") { it.text }

    @Test fun commaAndStopPauses() {
        val s = segs("Ram came, and left. Why?")
        assertEquals(listOf(250, 600, 1000), s.map { it.pauseMs })
        assertEquals(Intonation.QUESTION, s.last().intonation)
    }

    @Test fun semicolonColonDash() =
        assertEquals(listOf(400, 400, 350, 1000), segs("one; two: three — four").map { it.pauseMs })

    @Test fun hindiDanda() = assertEquals(listOf(600, 1000), segs("राम आया। वह गया।").map { it.pauseMs })

    @Test fun customPauses() = assertEquals(
        99, TextEngine(EngineOptions(PauseSettings(comma = 99))).process("a, b").first().pauseMs)

    @Test fun headingAnnounced() {
        val s = segs("# Water\n\nWater is wet.")
        assertEquals("Heading", s[0].text)
        assertEquals(900, s[1].pauseMs)
        assertTrue(spoken("जल\n\nजल ही जीवन है और सब इसे बचाएँ।").startsWith("शीर्षक जल"))
    }

    @Test fun listsAreNotHeadings() =
        assertEquals("one Apples two Mangoes", spoken("1. Apples\n2. Mangoes"))

    @Test fun markers() {
        assertEquals("star पढ़ो".replace("star", "तारा"), spoken("★ पढ़ो"))
        assertEquals("two Sit down.".replace(".", ""), spoken("ii. Sit down."))
        assertEquals("क राम", spoken("क) राम"))
    }

    @Test fun rangeMinusHyphen() {
        assertEquals("five to ten", spoken("5-10"))
        assertEquals("पाँच से दस तक", spoken("५-१० तक"))
        assertEquals("ten minus five equals five", spoken("10 - 5 = 5"))
        assertEquals("minus five", spoken("-5"))
        assertEquals("well known", spoken("well-known"))
    }

    @Test fun bracketsAndCurly() {
        assertEquals("Water H two O is wet", spoken("Water (H 2 O) is wet"))
        assertTrue("open bracket" in TextEngine(EngineOptions(announceBrackets = true)).process("a (b)").joinToString(" ") { it.text })
        assertEquals("Hello", spoken("{unknown} Hello"))
    }

    @Test fun emotionLastsUntilNextTag() {
        val s = segs("{खुश} a. b. {sad} c.")
        assertEquals(listOf(Emotion.HAPPY, Emotion.HAPPY, Emotion.SAD), s.map { it.emotion })
    }

    @Test fun numbers() {
        assertEquals("पच्चीस", spoken("२५"))
        assertEquals("one crore twenty-three lakh forty-five thousand six hundred seventy-eight", spoken("1,23,45,678"))
        assertEquals("first", spoken("1st"))
        assertEquals("दूसरा स्थान", spoken("2nd स्थान"))
        assertEquals("three point one four", spoken("3.14"))
        assertEquals("three quarters", spoken("3/4"))
        assertEquals("fifty percent", spoken("50%"))
        assertEquals("five kilometres", spoken("5 km"))
    }

    @Test fun years() {
        assertEquals("nineteen forty-seven", spoken("1947"))
        assertEquals("twenty twenty-six", spoken("2026"))
        assertEquals("सन् उन्नीस सौ सैंतालीस", spoken("सन् 1947"))
        assertEquals("सन् दो हज़ार छब्बीस", spoken("सन् 2026"))
    }

    @Test fun dateTimeMoneyPhone() {
        assertEquals("fifteenth August nineteen forty-seven", spoken("15/08/1947"))
        assertEquals("ten thirty", spoken("10:30"))
        assertEquals("two hundred fifty rupees", spoken("₹250"))
        assertEquals("nine eight seven six five four three two one zero", spoken("9876543210"))
    }

    @Test fun romanAndAbbreviation() {
        assertEquals("Class ten", spoken("Class X"))
        assertEquals("Doctor Rao and I", spoken("Dr. Rao and I"))
    }

    @Test fun mixedLanguagePerWord() {
        val w = segs("मुझे science पसंद है").single().words
        assertEquals(listOf(Lang.HI, Lang.EN, Lang.HI, Lang.HI), w.map { it.lang })
    }

    @Test fun hinglishAndUserDictionary() {
        assertEquals("नमस्ते", spoken("namaste"))
        val e = TextEngine(EngineOptions(pronunciations = mapOf("GIF" to "jiff")))
        assertEquals("a jiff", e.process("a GIF").single().text)
    }

    @Test fun offsetsPointIntoOriginal() {
        val src = "  {calm} वर्ष २०२६ में, we met."
        val words = segs(src).flatMap { it.words }
        assertEquals("२०२६", words.first { it.spoken == "दो" }.let { src.substring(it.start, it.end) })
        assertEquals("met", words.last().let { src.substring(it.start, it.end) })
    }

    @Test fun emptyAndOddInput() {
        assertTrue(segs("").isEmpty())
        assertTrue(segs("\n\n{happy}\n ... ").isEmpty())
        segs("(((]]] }{ ₹ % / - 99999999999999999999 32/13/2020 1.2.3")
    }

    @Test fun initialsDoNotPause() = assertEquals("A P J Kalam", segs("A. P. J. Kalam").single().text)

    @Test fun plusElsewhereKeepsRange() = assertEquals("plus five to ten", spoken("+ 5-10"))

    @Test fun ambiguousHinglishOnlyInHindi() {
        assertEquals("मैं घर जा रहा हूँ", spoken("main ghar ja raha hoon"))
        assertEquals("the main road", spoken("the main road"))
    }
}
