package com.hk.storymaker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneDirectorInstructionTest {
    @Test
    fun blankInstructionLeavesSceneUnchanged() {
        assertEquals(
            "A boy enters the room.",
            SceneDirectorInstruction.visualText("A boy enters the room.", "  ", 1)
        )
    }

    @Test
    fun sceneNumberTargetsOnlyRequestedScene() {
        val scene = "A boy walks down the road."
        assertEquals(
            scene,
            SceneDirectorInstruction.visualText(scene, "Scene 2: raat aur baarish", 1)
        )
        val targeted = SceneDirectorInstruction.visualText(scene, "Scene 2: raat aur baarish", 2)
        assertTrue(targeted.startsWith(scene))
        assertTrue(targeted.contains("raat night dark"))
        assertTrue(targeted.contains("baarish rain"))
    }

    @Test
    fun instructionWithoutSceneNumberAppliesToCurrentScene() {
        val result = SceneDirectorInstruction.visualText("A family sits together.", "Make it a hospital scene", 3)
        assertTrue(result.contains("hospital"))
    }

    @Test
    fun unrelatedInstructionDoesNotChangeSceneText() {
        val scene = "A person is waiting."
        assertEquals(scene, SceneDirectorInstruction.visualText(scene, "Use a cinematic camera", 1))
    }
}
