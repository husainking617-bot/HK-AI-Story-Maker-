package com.hk.storymaker

/** Deterministic, gentle camera paths used by the offline scene renderer. */
internal object SceneCameraMotion {
    fun zoom(sceneIndex: Int, pose: Int, poseCount: Int): Float {
        val progress = if (poseCount <= 1) 0.5f else pose.coerceIn(0, poseCount - 1) / (poseCount - 1f)
        return when (Math.floorMod(sceneIndex, 4)) {
            0 -> 1.025f + progress * 0.035f // push in
            1 -> 1.060f - progress * 0.035f // pull out
            else -> 1.045f
        }
    }

    fun horizontalDrift(sceneIndex: Int, pose: Int, poseCount: Int): Float {
        val progress = if (poseCount <= 1) 0.5f else pose.coerceIn(0, poseCount - 1) / (poseCount - 1f)
        val panAmount = (pose - (poseCount - 1) / 2f) * 5.5f
        return when (Math.floorMod(sceneIndex, 4)) {
            0 -> panAmount * 0.35f
            1 -> -panAmount * 0.35f
            2 -> (progress - 0.5f) * 34f // pan right
            else -> (0.5f - progress) * 34f // pan left
        }
    }
}
