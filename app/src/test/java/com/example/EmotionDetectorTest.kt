package com.example

import com.example.tts.Emotion
import com.example.tts.EmotionDetector
import org.junit.Assert.assertEquals
import org.junit.Test

class EmotionDetectorTest {
    private fun emotions(text: String): List<Emotion> {
        val t = text.split(' ')
        return EmotionDetector.assign(t, t.map { null }, t.map { false }).distinct()
    }

    @Test fun changesInsideOneParagraph() = assertEquals(
        listOf(Emotion.HAPPY, Emotion.SAD, Emotion.QUESTION),
        emotions("I was happy, but then I cried. Why did it happen?")
    )

    @Test fun hindi() = assertEquals(
        listOf(Emotion.SAD, Emotion.EXCITED), emotions("वह बहुत दुखी था। वाह, क्या बात है!").take(2)
    )

    @Test fun negationIsNotHappy() = assertEquals(Emotion.NORMAL, EmotionDetector.detect("I am not happy"))

    @Test fun tagsWorkMidLine() {
        val (pieces, last) = EmotionDetector.splitTags("one {sad} two {auto} three", null)
        assertEquals(listOf(null, Emotion.SAD, null), pieces.map { it.second })
        assertEquals(null, last)
    }
}
