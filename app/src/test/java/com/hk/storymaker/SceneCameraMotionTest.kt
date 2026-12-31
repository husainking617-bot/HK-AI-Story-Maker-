package com.hk.storymaker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneCameraMotionTest {
    @Test
    fun pushInGraduallyIncreasesZoom() {
        assertTrue(SceneCameraMotion.zoom(0, 7, 8) > SceneCameraMotion.zoom(0, 0, 8))
    }

    @Test
    fun pullOutGraduallyDecreasesZoom() {
        assertTrue(SceneCameraMotion.zoom(1, 7, 8) < SceneCameraMotion.zoom(1, 0, 8))
    }

    @Test
    fun panDirectionsAreOpposite() {
        assertTrue(SceneCameraMotion.horizontalDrift(2, 7, 8) > 0f)
        assertTrue(SceneCameraMotion.horizontalDrift(3, 7, 8) < 0f)
    }

    @Test
    fun cameraMotionIsDeterministicAndClampsPose() {
        assertEquals(SceneCameraMotion.zoom(2, 0, 8), SceneCameraMotion.zoom(2, -5, 8))
        assertEquals(SceneCameraMotion.horizontalDrift(2, 99, 8), SceneCameraMotion.horizontalDrift(2, 7, 8))
    }
}
