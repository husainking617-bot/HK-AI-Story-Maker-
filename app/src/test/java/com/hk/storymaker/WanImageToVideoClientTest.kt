package com.hk.storymaker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Test

class WanImageToVideoClientTest {
    @Test
    fun acceptsMp4FileWithFtypHeader() {
        val file = File.createTempFile("wan-valid-", ".mp4")
        try {
            file.writeBytes(byteArrayOf(0, 0, 0, 16, 102, 116, 121, 112, 105, 115, 111, 109, 0, 0, 0, 0))
            assertTrue(WanImageToVideoClient.hasMp4Signature(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun rejectsHtmlOrInvalidDownload() {
        val file = File.createTempFile("wan-invalid-", ".mp4")
        try {
            file.writeText("<html>rate limit</html>")
            assertFalse(WanImageToVideoClient.hasMp4Signature(file))
        } finally {
            file.delete()
        }
    }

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
