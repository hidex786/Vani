package `in`.vaani.engine

import java.io.File
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpecTest {
    private val engine = TextEngine()
    private fun spoken(s: String, e: TextEngine = engine) = e.process(s).joinToString(" ") { it.text }

    private val table = "(table horizontal)\nName; Marks; Rank\nAsha; 92; 1st\nRavi; 85; 2nd\n(end table)"

    @Test fun allHindiNumbersToHundred() {
        val expected = ("शून्य एक दो तीन चार पाँच छह सात आठ नौ दस ग्यारह बारह तेरह चौदह पंद्रह सोलह सत्रह अठारह उन्नीस बीस " +
            "इक्कीस बाईस तेईस चौबीस पच्चीस छब्बीस सत्ताईस अट्ठाईस उनतीस तीस इकतीस बत्तीस तैंतीस चौंतीस पैंतीस छत्तीस सैंतीस अड़तीस उनतालीस चालीस " +
            "इकतालीस बयालीस तैंतालीस चौवालीस पैंतालीस छियालीस सैंतालीस अड़तालीस उनचास पचास इक्यावन बावन तिरेपन चौवन पचपन छप्पन सत्तावन अट्ठावन उनसठ साठ " +
            "इकसठ बासठ तिरेसठ चौंसठ पैंसठ छियासठ सड़सठ अड़सठ उनहत्तर सत्तर इकहत्तर बहत्तर तिहत्तर चौहत्तर पचहत्तर छिहत्तर सतहत्तर अठहत्तर उन्यासी अस्सी " +
            "इक्यासी बयासी तिरासी चौरासी पचासी छियासी सत्तासी अट्ठासी नवासी नब्बे इक्यानवे बानवे तिरानवे चौरानवे पंचानवे छियानवे सत्तानवे अट्ठानवे निन्यानवे").split(" ") + "एक सौ"
        assertEquals(101, expected.size)
        for (n in 0..100) assertEquals("$n", expected[n], Numbers.cardinal(n.toLong(), Lang.HI))
    }

    @Test fun briefExamples() {
        assertEquals("three point zero five", spoken("3.05"))
        assertEquals("तीन दशमलव शून्य पाँच", spoken("३.०५"))
        assertEquals("twelve point five percent", spoken("12.5%"))
        assertEquals("बारह दशमलव पाँच प्रतिशत है", spoken("12.5% है"))
        assertEquals("first second third", spoken("1st 2nd 3rd"))
    }

    @Test fun hindiAgreement() {
        assertEquals("पहली कक्षा", spoken("1st कक्षा"))
        assertEquals("पहले दिन", spoken("1ले दिन"))
        assertEquals("पाँचवीं बार", spoken("५वीं बार"))
        assertEquals("दूसरा पाठ", spoken("2रा पाठ"))
    }

    @Test fun emotionIntensity() {
        val s = engine.process("{happy 70%} Yes. {डर ३०} No. {proud} Done. {love 500} x")
        assertEquals(listOf(Emotion.HAPPY, Emotion.FEAR, Emotion.PROUD, Emotion.LOVE), s.map { it.emotion })
        assertEquals(listOf(70, 30, 50, 100), s.map { it.intensity })
        assertEquals("Yes No Done x", s.joinToString(" ") { it.text })
        assertEquals(1.0f, Emotion.HAPPY.scaled(Emotion.HAPPY.rate, 0), 0.001f)
    }

    @Test fun everyBriefTagIsKnown() {
        val tags = "normal happy खुश sad दुखी angry गुस्सा fear डर surprised आश्चर्य excited उत्साहित calm शांत " +
            "serious गंभीर proud गर्व love स्नेह encouraging प्रोत्साहन curious जिज्ञासु whisper धीमे"
        for (t in tags.split(" ")) assertTrue(t, Emotion.fromTag(t) != null)
    }

    @Test fun tableRowsAndColumns() {
        val h = engine.process(table)
        assertEquals("Name Marks Rank Name Asha Marks ninety-two Rank first Name Ravi Marks eighty-five Rank second",
            h.joinToString(" ") { it.text })
        val v = spoken(table.replace("horizontal", "vertical"))
        assertEquals("Name Name Asha Name Ravi Marks Marks ninety-two Marks eighty-five Rank Rank first Rank second", v)
        val asha = h.first { it.text == "Asha" }
        assertEquals(CellRef(0, 1, 0), asha.cell)
        assertEquals("Asha", table.substring(asha.words[0].start, asha.words[0].end))
        assertEquals(listOf("Ravi", "85", "2nd"), Table.findAll(table).single().rows[2])
    }

    @Test fun teacherStyle() {
        val text = (1..12).joinToString(" ") { "Water is wet." }
        fun extra(o: EngineOptions) = TextEngine(o).process(text).flatMap { it.words }.count { it.start < 0 }
        assertEquals(0, extra(EngineOptions()))
        assertTrue(extra(EngineOptions(teacherStyle = TeacherStyle.LOW)) in 1..2)
        assertTrue(extra(EngineOptions(teacherStyle = TeacherStyle.MEDIUM)) >= 3)
        assertEquals(0, extra(EngineOptions(teacherStyle = TeacherStyle.MEDIUM, exactReading = true)))
        val inTable = TextEngine(EngineOptions(teacherStyle = TeacherStyle.MEDIUM)).process(table)
        assertEquals(spoken(table), inTable.joinToString(" ") { it.text })
    }

    @Test fun loneMarksAreNamed() {
        assertEquals("आ की मात्रा", spoken("ा"))
        assertEquals("हलंत", spoken("्"))
    }

    private val quiz = "Read this.\n(quiz)\nQ: Capital of India?\nA) Mumbai\nB) Delhi\nC) Pune\nD) Agra\n" +
        "Answer: B\nExplanation: Delhi is the capital.\n(end quiz)\nBye."

    @Test fun quizParsesAndNeverLeaks() {
        val q = Quiz.parse(quiz).questions.single()
        assertEquals(1, q.answer)
        assertEquals(4, q.options.size)
        assertEquals("Read this Bye", spoken(quiz))
        val shown = Quiz.mask(quiz)
        assertEquals(quiz.length, shown.length)
        assertTrue("Answer" !in shown && "capital." !in shown)
        assertTrue("Delhi" in shown)
    }

    @Test fun quizSetsAndBadQuestions() {
        val many = (1..13).joinToString("\n") { "Q: n$it\nA) a\nB) b\nAnswer: A" } + "\nQ: broken\nA) a\nB) b"
        val parsed = Quiz.parse(many)
        assertEquals(listOf(6, 6, 1), Quiz.sets(parsed.questions).map { it.size })
        assertEquals(listOf("broken"), parsed.errors)
    }

    private fun blocks(text: String, size: Int = 4000, from: Int = 0): List<BlockReader.Block> {
        val reader = BlockReader(StringReader(text), from, size)
        return generateSequence { reader.next() }.toList()
    }

    @Test fun blocksRebuildTheTextAndKeepTables() {
        val text = "Line one. ".repeat(30) + "\n\n" + table + "\n\n" + "शब्द ".repeat(200)
        for (size in listOf(40, 101, 4000)) {
            val b = blocks(text, size)
            assertEquals(text, b.joinToString("") { it.text })
            assertTrue(b.any { table in it.text })
            for (x in b) assertEquals(x.text, text.substring(x.offset, x.offset + x.text.length))
        }
        assertEquals(text.substring(100), blocks(text, 50, 100).joinToString("") { it.text })
    }

    @Test fun tenMegabyteFile() {
        val file = File.createTempFile("big", ".txt")
        file.deleteOnExit()
        val paragraph = "{calm} पानी जीवन है। Water boils at 100°C, and freezes at 0.\n\n"
        file.bufferedWriter().use { w -> repeat(10_000_000 / paragraph.toByteArray().size + 1) { w.write(paragraph) } }
        assertTrue(file.length() >= 10_000_000)
        var chars = 0
        var segments = 0
        var state = TextEngine.State()
        file.bufferedReader().use { r ->
            val reader = BlockReader(r)
            while (true) {
                val block = reader.next() ?: break
                assertTrue(block.text.length <= 4000)
                val result = engine.process(block.text, state, block.offset)
                state = result.state
                segments += result.segments.size
                chars += block.text.length
            }
        }
        assertEquals(file.readText().length, chars)
        assertTrue(segments > 100_000)
    }

    @Test fun oneHugeLineStaysInSmallBlocks() {
        val b = blocks("word ".repeat(100_000))
        assertTrue(b.all { it.text.length <= 4000 })
    }

    @Test fun emotionCarriesAcrossBlocks() {
        val first = engine.process("{sad 80} one.", TextEngine.State())
        val second = engine.process("two.", first.state, 100)
        assertEquals(Emotion.SAD, second.segments[0].emotion)
        assertEquals(80, second.segments[0].intensity)
        assertEquals(100, second.segments[0].words[0].start)
        assertNull(second.segments[0].cell)
    }
}
