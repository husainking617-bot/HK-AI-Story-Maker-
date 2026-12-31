package com.hk.storymaker

import org.junit.Assert.assertTrue
import org.junit.Test

class SceneMotionPromptBuilderTest {
    @Test
    fun runningSceneGetsRunningMotionAndIdentityConstraints() {
        val prompt = SceneMotionPromptBuilder.build("The boy is running toward the gate.", 0)
        assertTrue(prompt.contains("runs forward"))
        assertTrue(prompt.contains("Preserve the exact identity"))
        assertTrue(prompt.contains("Scene narration for context"))
    }

    @Test
    fun readingSceneGetsPageMovement() {
        val prompt = SceneMotionPromptBuilder.build("She is reading a book quietly.", 1)
        assertTrue(prompt.contains("moves the eyes across the page"))
        assertTrue(prompt.contains("camera pan from left to right"))
    }

    @Test
    fun unknownSceneGetsSubtleMotionInsteadOfInventedAction() {
        val prompt = SceneMotionPromptBuilder.build("A quiet village at sunrise.", 2)
        assertTrue(prompt.contains("subtle natural breathing"))
        assertTrue(prompt.contains("do not add people, objects"))
    }

    @Test
    fun directorInstructionIsIncludedAsVisualGuidance() {
        val prompt = SceneMotionPromptBuilder.build(
            "The boy is running toward the gate.",
            0,
            "Scene 1 mein raat aur baarish ka mahaul rakho"
        )
        assertTrue(prompt.contains("Director visual instruction"))
        assertTrue(prompt.contains("raat aur baarish"))
        assertTrue(prompt.contains("keeping the narrated action unchanged"))
    }
}
