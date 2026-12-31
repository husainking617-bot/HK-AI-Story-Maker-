package com.hk.storymaker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryScenePlannerTest {
    @Test
    fun blankStoryProducesNoScenes() {
        assertTrue(StoryScenePlanner.split("  \n  ").isEmpty())
    }

    @Test
    fun keepsSentencesInSameParagraphTogether() {
        assertEquals(
            listOf("पहला दृश्य। दूसरा दृश्य!"),
            StoryScenePlanner.split("पहला दृश्य। दूसरा दृश्य!")
        )
    }

    @Test
    fun separatesParagraphsIntoScenes() {
        assertEquals(
            listOf("पहला दृश्य। दूसरा दृश्य!", "तीसरा दृश्य؟"),
            StoryScenePlanner.split("पहला दृश्य। दूसरा दृश्य!\n\nतीसरा दृश्य؟")
        )
    }

    @Test
    fun longUnbrokenTextNeverExceedsSceneLimit() {
        val scenes = StoryScenePlanner.split("अ".repeat(501))
        assertEquals(3, scenes.size)
        assertTrue(scenes.all { it.length <= 220 })
        assertEquals(501, scenes.sumOf { it.length })
    }

    @Test
    fun longSentenceSplitsAtSafeWordBoundaries() {
        val story = (1..80).joinToString(" ") { "lafz$it" }
        val scenes = StoryScenePlanner.split(story)
        assertTrue(scenes.size > 1)
        assertTrue(scenes.all { it.length <= 220 })
        assertEquals(story, scenes.joinToString(" "))
    }

    @Test
    fun explicitTransitionCueStartsNewSceneInsideParagraph() {
        assertEquals(
            listOf("वह घर से निकला।", "कुछ देर बाद वह स्टेशन पहुँचा।", "Meanwhile, the train arrived."),
            StoryScenePlanner.split(
                "वह घर से निकला। कुछ देर बाद वह स्टेशन पहुँचा। Meanwhile, the train arrived."
            )
        )
    }

    @Test
    fun recognizesMoreEnglishHindiAndUrduSceneTransitions() {
        assertEquals(
            listOf("वह घर में बैठा था।", "अचानक दरवाज़े पर दस्तक हुई।", "اچانک بارش شروع ہوگئی."),
            StoryScenePlanner.split("वह घर में बैठा था। अचानक दरवाज़े पर दस्तक हुई۔ اچانک بارش شروع ہوگئی.")
        )
    }

    @Test
    fun transitionCueDoesNotSplitAtBeginningOfParagraph() {
        assertEquals(
            listOf("कुछ देर बाद वह लौटा।"),
            StoryScenePlanner.split("कुछ देर बाद वह लौटा।")
        )
    }
}
