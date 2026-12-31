package com.hk.storymaker

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

/** Best-effort REST client for the public Wan 2.2 Gradio image-to-video Space. */
internal object WanImageToVideoClient {
    private const val HOST = "https://zerogpu-aoti-wan2-2-fp8da-aoti-faster.hf.space"
    private const val NEGATIVE = "blurry, low quality, flicker, distorted face, deformed hands, extra limbs, duplicate person, text, watermark, scene cut"

    fun generate(context: Context, imageUri: Uri, motionPrompt: String, durationSeconds: Double = 3.5, steps: Int = 4): File {
        val uploadedPath = uploadImage(context, imageUri)
        val data = JSONArray().apply {
            put(JSONObject().put("path", uploadedPath).put("meta", JSONObject().put("_type", "gradio.FileData")))
            put(motionPrompt)
            put(NEGATIVE)
            put(durationSeconds.coerceIn(0.5, 5.0))
            put(1.0)
            put(1.0)
            put(steps.coerceIn(1, 8))
            put(42)
            put(true)
        }
        val eventId = postJson("$HOST/gradio_api/call/generate_video", JSONObject().put("data", data))
            .optString("event_id").ifBlank { throw IllegalStateException("Wan server ne event ID nahi diya.") }
        val result = readQueuedResult(eventId)
        val videoUrl = findVideoUrl(result)
            ?: throw IllegalStateException("Wan result mein video download path nahi mila.")
        val dir = File(context.filesDir, "wan_video_clips").apply { mkdirs() }
        val output = File(dir, "scene_${System.currentTimeMillis()}_${UUID.randomUUID()}.mp4")
        try {
            download(videoUrl, output)
            if (!output.exists() || output.length() < 4096L || !hasMp4Signature(output)) {
                throw IllegalStateException("Wan response valid MP4 video nahi hai ya file incomplete hai.")
            }
            return output
        } catch (error: Exception) {
            output.delete()
            throw error
        }
    }

    private fun uploadImage(context: Context, uri: Uri): String {
        val boundary = "----HKWan${UUID.randomUUID().toString().replace("-", "")}"
        val connection = (URL("$HOST/gradio_api/upload").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 30_000; readTimeout = 120_000
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        try {
            connection.outputStream.use { out ->
                out.write("--$boundary\r\n".toByteArray())
                out.write("Content-Disposition: form-data; name=\"files\"; filename=\"scene.jpg\"\r\n".toByteArray())
                out.write("Content-Type: application/octet-stream\r\n\r\n".toByteArray())
                context.contentResolver.openInputStream(uri)?.use { it.copyTo(out) }
                    ?: throw IllegalStateException("Selected scene image open nahi hui.")
                out.write("\r\n--$boundary--\r\n".toByteArray())
            }
            val paths = JSONArray(readResponse(connection))
            return paths.optString(0).takeIf { it.isNotBlank() } ?: throw IllegalStateException("Wan upload path nahi mila.")
        } finally { connection.disconnect() }
    }

    private fun postJson(url: String, body: JSONObject): JSONObject {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"; doOutput = true; connectTimeout = 30_000; readTimeout = 120_000
            setRequestProperty("Content-Type", "application/json")
        }
        try {
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            return JSONObject(readResponse(c))
        } finally { c.disconnect() }
    }

    private fun readQueuedResult(eventId: String): JSONArray {
        val c = (URL("$HOST/gradio_api/call/generate_video/$eventId").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"; connectTimeout = 30_000; readTimeout = 10 * 60_000
            setRequestProperty("Accept", "text/event-stream")
        }
        try {
            val body = readResponse(c)
            var completed: JSONArray? = null
            for (line in body.lineSequence().filter { it.startsWith("data:") }) {
                val payload = line.removePrefix("data:").trim()
                if (payload.startsWith("[")) completed = JSONArray(payload)
                if (payload.startsWith("{")) {
                    val event = JSONObject(payload)
                    if (event.optString("msg") == "process_failed") {
                        throw IllegalStateException(event.optString("message", "Wan video generation fail ho gayi."))
                    }
                    val output = event.optJSONObject("output")?.optJSONArray("data")
                    if (output != null) completed = output
                }
            }
            return completed ?: throw IllegalStateException("Wan queue se completed video response nahi mila.")
        } finally { c.disconnect() }
    }

    internal fun findVideoUrl(result: JSONArray): String? = locateVideo(result)

    /** Reject HTML error pages or other payloads mistakenly returned as an MP4 download. */
    internal fun hasMp4Signature(file: File): Boolean {
        if (!file.isFile || file.length() < 12L) return false
        return try {
            RandomAccessFile(file, "r").use { input ->
                input.seek(4L)
                val signature = ByteArray(4)
                input.readFully(signature)
                signature.contentEquals(byteArrayOf(102.toByte(), 116.toByte(), 121.toByte(), 112.toByte()))
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun encodePath(path: String): String = URLEncoder.encode(path, "UTF-8").replace("+", "%20")

    internal fun locateVideo(value: Any?): String? {
        when (value) {
            is JSONObject -> {
                val directUrl = value.optString("url").takeIf { it.startsWith("http://") || it.startsWith("https://") }
                if (directUrl != null) return directUrl
                val directPath = value.optString("path").takeIf { it.isNotBlank() && it != "null" }
                if (directPath != null) return if (directPath.startsWith("http://") || directPath.startsWith("https://")) directPath else "$HOST/gradio_api/file=${encodePath(directPath)}"
                val keys = value.keys()
                while (keys.hasNext()) {
                    val nested = locateVideo(value.opt(keys.next()))
                    if (nested != null) return nested
                }
            }
            is JSONArray -> for (i in 0 until value.length()) {
                val nested = locateVideo(value.opt(i))
                if (nested != null) return nested
            }
            is Map<*, *> -> {
                val directUrl = value["url"] as? String
                if (directUrl != null && (directUrl.startsWith("http://") || directUrl.startsWith("https://"))) return directUrl
                val directPath = value["path"] as? String
                if (!directPath.isNullOrBlank()) return if (directPath.startsWith("http://") || directPath.startsWith("https://")) directPath else "$HOST/gradio_api/file=${encodePath(directPath)}"
                for (nestedValue in value.values) {
                    val nested = locateVideo(nestedValue)
                    if (nested != null) return nested
                }
            }
            is Iterable<*> -> for (item in value) {
                val nested = locateVideo(item)
                if (nested != null) return nested
            }
            is String -> if (value.startsWith("http://") || value.startsWith("https://")) return value
        }
        return null
    }

    private fun download(url: String, file: File) {
        val c = (URL(url).openConnection() as HttpURLConnection).apply { connectTimeout = 30_000; readTimeout = 180_000 }
        try { c.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } } }
        finally { c.disconnect() }
    }

    private fun readResponse(c: HttpURLConnection): String {
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val body = stream?.use { BufferedReader(InputStreamReader(it)).readText() }.orEmpty()
        if (code !in 200..299) throw IllegalStateException("Wan server HTTP $code: ${body.take(350)}")
        return body
    }
}
