package com.hk.storymaker

import android.content.Context
import android.net.Uri
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Best-effort anonymous image generation through the community Pollinations endpoint.
 * This is not an unlimited or guaranteed service; upstream availability and limits can change.
 */
object FreeAiSceneImageGenerator {
    fun generate(context: Context, sceneText: String, sceneNumber: Int): Uri {
        val prompt = buildString {
            append("Create a high quality cinematic story illustration, wide 16:9 composition, ")
            append("detailed environment, coherent realistic lighting, clear subject, ")
            append("no text, no subtitles. Story scene: ")
            append(sceneText.take(1200))
        }
        val encoded = URLEncoder.encode(prompt, "UTF-8")
        val endpoint = "https://image.pollinations.ai/prompt/$encoded?width=768&height=432"
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 30000
            readTimeout = 120000
            setRequestProperty("Accept", "image/*")
            setRequestProperty("User-Agent", "HK-AI-Story-Maker/1.0")
            instanceFollowRedirects = true
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val detail = connection.errorStream?.bufferedReader()?.use { it.readText() }?.take(300).orEmpty()
                throw IllegalStateException(if (code == 402) "Free image limit: is service par ek image ke baad 45 second wait lag sakta hai. Thodi der baad retry karo. $detail" else "Image service HTTP $code $detail")
            }
            val type = connection.contentType.orEmpty()
            if (!type.startsWith("image/")) {
                val detail = connection.inputStream.bufferedReader().use { it.readText() }.take(300)
                throw IllegalStateException("Service ne image ke bajaye response diya: $detail")
            }
            val folder = File(context.filesDir, "ai_scene_images").apply { mkdirs() }
            val output = File(folder, "scene_${sceneNumber}_${System.currentTimeMillis()}.jpg")
            connection.inputStream.use { input -> output.outputStream().use { input.copyTo(it) } }
            if (!output.exists() || output.length() < 2048L) {
                output.delete()
                throw IllegalStateException("Generated image file incomplete hai.")
            }
            return Uri.fromFile(output)
        } finally {
            connection.disconnect()
        }
    }
}
