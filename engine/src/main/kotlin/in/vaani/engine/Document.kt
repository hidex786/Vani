package `in`.vaani.engine

import java.io.File
import java.io.OutputStream
import java.io.RandomAccessFile
import java.io.Reader

/** One screenful of a stored text. [start] and [length] are bytes in the UTF-8 copy. */
data class Page(val start: Long, val length: Int, val emotion: Emotion, val intensity: Int)

/**
 * Splits a text into pages once, so that any page of a very large file can be read directly.
 * The stored copy has exactly the characters of the source.
 */
object DocumentIndex {
    private val TAG = Regex("\\{([^{}\\n]*)\\}")

    fun build(source: Reader, out: OutputStream): List<Page> {
        val reader = BlockReader(source)
        val pages = ArrayList<Page>()
        var at = 0L
        var emotion = Emotion.NORMAL
        var intensity = 50
        while (true) {
            val block = reader.next() ?: break
            val bytes = block.text.toByteArray(Charsets.UTF_8)
            out.write(bytes)
            pages.add(Page(at, bytes.size, emotion, intensity))
            at += bytes.size
            for (m in TAG.findAll(block.text)) Emotion.parse(m.groupValues[1])?.let { (e, level) ->
                emotion = e
                intensity = level
            }
        }
        return pages
    }

    fun save(pages: List<Page>, file: File) =
        file.writeText(pages.joinToString("\n") { "${it.start} ${it.length} ${it.emotion.name} ${it.intensity}" })

    fun load(file: File): List<Page> = file.readLines().filter { it.isNotBlank() }.map {
        val p = it.split(' ')
        Page(p[0].toLong(), p[1].toInt(), Emotion.valueOf(p[2]), p[3].toInt())
    }

    fun read(file: File, page: Page): String = RandomAccessFile(file, "r").use { f ->
        val bytes = ByteArray(page.length)
        f.seek(page.start)
        f.readFully(bytes)
        String(bytes, Charsets.UTF_8)
    }
}
