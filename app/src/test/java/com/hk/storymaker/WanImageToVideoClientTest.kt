package com.hk.storymaker

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class WanImageToVideoClientTest {
    @Test
    fun findsVideoUrlInsideNestedGradioVideoObject() {
        val result = JSONArray().put(
            JSONObject().put(
                "video",
                JSONObject().put("url", "https://cdn.example.test/generated.mp4")
            )
        )
        assertEquals(
            "https://cdn.example.test/generated.mp4",
            WanImageToVideoClient.findVideoUrl(result)
        )
    }

    @Test
    fun findsDirectVideoUrlInResultArray() {
        val result = JSONArray().put(
            JSONObject().put("url", "https://cdn.example.test/scene.mp4")
        )
        assertEquals(
            "https://cdn.example.test/scene.mp4",
            WanImageToVideoClient.findVideoUrl(result)
        )
    }
}
