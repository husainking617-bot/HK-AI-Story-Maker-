package com.hk.storymaker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneCaptionFormatterTest {
    @Test
    fun wrapsAtWordBoundaries() {
        assertEquals(
            "A brave young hero\nwalked into the forest",
            SceneCaptionFormatter.format("A brave young hero walked into the forest", 22, 3)
        )
    }

    @Test
    fun emptyCaptionStaysEmpty() {
        assertEquals("", SceneCaptionFormatter.format("   "))
    }

    @Test
    fun longCaptionIsLimitedAndMarked() {
        val formatted = SceneCaptionFormatter.format(
            "one two three four five six seven eight nine ten eleven twelve thirteen fourteen",
            12,
            2
        )
        val lines = formatted.lines()
        assertEquals(2, lines.size)
        assertTrue(lines.last().endsWith("…"))
        assertTrue(lines.all { it.length <= 12 })
    }

    @Test
    fun longWordsAreSplitWithoutExceedingLineWidth() {
        val formatted = SceneCaptionFormatter.format("extraordinaryword", 6, 4)
        assertEquals(listOf("extrao", "rdinar", "yword"), formatted.lines())
    }
}
