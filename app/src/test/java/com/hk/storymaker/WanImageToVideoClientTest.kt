package com.hk.storymaker

import org.junit.Assert.assertEquals
import org.junit.Test

class WanImageToVideoClientTest {
    @Test
    fun findsVideoUrlInsideNestedGradioVideoObject() {
        val result = listOf(mapOf("video" to mapOf("url" to "https://cdn.example.test/generated.mp4")))
        assertEquals("https://cdn.example.test/generated.mp4", WanImageToVideoClient.locateVideo(result))
    }

    @Test
    fun findsDirectVideoUrlInResultArray() {
        val result = listOf(mapOf("url" to "https://cdn.example.test/scene.mp4"))
        assertEquals("https://cdn.example.test/scene.mp4", WanImageToVideoClient.locateVideo(result))
    }

    @Test
    fun findsVideoPathInsideNestedResult() {
        val result = mapOf("data" to listOf(mapOf("video" to mapOf("path" to "/tmp/wan-output.mp4"))))
        assertEquals("https://zerogpu-aoti-wan2-2-fp8da-aoti-faster.hf.space/gradio_api/file=%2Ftmp%2Fwan-output.mp4", WanImageToVideoClient.locateVideo(result))
    }
}
