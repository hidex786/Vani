package `in`.vaani.engine

import java.io.File
import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentTest {
    @Test fun pagesReadBackExactly() {
        val text = "{sad 70} " + "पानी जीवन है। Water is life. 😀\n".repeat(2000)
        val file = File.createTempFile("doc", ".txt").apply { deleteOnExit() }
        val pages = file.outputStream().use { DocumentIndex.build(StringReader(text), it) }
        assertTrue(pages.size > 5)
        assertEquals(text, pages.joinToString("") { DocumentIndex.read(file, it) })
        assertEquals(Emotion.SAD, pages.last().emotion)
        assertEquals(70, pages.last().intensity)
        val index = File.createTempFile("doc", ".idx").apply { deleteOnExit() }
        DocumentIndex.save(pages, index)
        assertEquals(pages, DocumentIndex.load(index))
    }

    @Test fun quizPromptMatchesTheImportFormat() {
        val prompt = Prompts.quiz("Hindi", "x")
        assertEquals(1, Quiz.parse(prompt.substringAfter("format:\n").substringBefore("\nText:")).questions.size)
    }
}
