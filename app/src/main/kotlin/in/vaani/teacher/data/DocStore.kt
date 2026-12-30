package `in`.vaani.teacher.data

import android.content.Context
import `in`.vaani.engine.DocumentIndex
import `in`.vaani.engine.Page
import `in`.vaani.engine.Quiz
import java.io.File
import java.io.InputStream
import java.io.PushbackInputStream
import java.io.Reader

/** Private UTF-8 copies of texts. The files the user opened are only ever read. */
class DocStore(context: Context) {
    private val dir = File(context.filesDir, "docs").apply { mkdirs() }

    private fun text(id: Long) = File(dir, "$id.txt")
    private fun index(id: Long) = File(dir, "$id.idx")

    /** Streams [source] to storage and returns its pages. Memory use does not grow with its size. */
    fun write(id: Long, source: Reader): List<Page> {
        val pages = text(id).outputStream().buffered().use { DocumentIndex.build(source, it) }
        DocumentIndex.save(pages, index(id))
        return pages
    }

    /** UTF-8 by default; UTF-16 files are recognised by their byte-order mark. */
    fun reader(input: InputStream): Reader {
        val stream = PushbackInputStream(input, 3)
        val head = ByteArray(3)
        var n = 0
        while (n < 3) {
            val read = stream.read(head, n, 3 - n)
            if (read < 0) break
            n += read
        }
        val b = head.map { it.toInt() and 255 }
        val (charset, skip) = when {
            n >= 3 && b[0] == 0xEF && b[1] == 0xBB && b[2] == 0xBF -> Charsets.UTF_8 to 3
            n >= 2 && b[0] == 0xFF && b[1] == 0xFE -> Charsets.UTF_16LE to 2
            n >= 2 && b[0] == 0xFE && b[1] == 0xFF -> Charsets.UTF_16BE to 2
            else -> Charsets.UTF_8 to 0
        }
        if (n > skip) stream.unread(head, skip, n - skip)
        return stream.reader(charset)
    }

    fun pages(id: Long): List<Page> = if (index(id).exists()) DocumentIndex.load(index(id)) else emptyList()

    fun read(id: Long, page: Page): String = DocumentIndex.read(text(id), page)

    /** The whole text. Only call this for small documents. */
    fun all(id: Long): String = text(id).readText()

    /** Only the pages holding quiz blocks, so large files are not loaded whole. */
    fun quizText(id: Long): String = buildString {
        for (page in pages(id)) {
            val t = read(id, page)
            if (Quiz.parse(t).let { it.questions.isNotEmpty() || it.errors.isNotEmpty() }) append(t).append('\n')
        }
    }

    fun delete(id: Long) {
        text(id).delete()
        index(id).delete()
    }
}
