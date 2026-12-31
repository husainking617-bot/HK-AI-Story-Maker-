package com.hk.storymaker

import android.content.ContentValues
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File
import java.util.Locale

data class StoryScene(val id: Int, val text: String, val image: Uri? = null)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StoryMakerScreen() }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun StoryMakerScreen() {
    var language by remember { mutableStateOf("Hindi") }
    var style by remember { mutableStateOf("Cartoon") }
    var duration by remember { mutableStateOf("2 minutes") }
    var voiceGender by remember { mutableStateOf("Male") }
    var nextId by remember { mutableIntStateOf(2) }
    var scenes by remember { mutableStateOf(listOf(StoryScene(1, ""))) }
    var pickingForId by remember { mutableIntStateOf(1) }
    var voiceReady by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Apni kahani likho, scenes banao aur voice suno.") }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { result -> voiceReady = result == TextToSpeech.SUCCESS }
        tts = engine
        onDispose { engine.stop(); engine.shutdown(); tts = null }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scenes = scenes.map { if (it.id == pickingForId) it.copy(image = uri) else it }
            status = "Scene image attach ho gayi."
        }
    }

    fun speak(text: String) {
        val engine = tts
        if (engine == null || !voiceReady) {
            status = "Phone ki Text-to-Speech service abhi ready nahi hai."
            return
        }
        val locale = when (language) {
            "Hindi" -> Locale("hi", "IN")
            "Urdu" -> Locale("ur", "PK")
            else -> Locale.US
        }
        val available = engine.setLanguage(locale)
        // Android TTS engines do not expose a universal gender field. Use a named installed voice when its name identifies the requested gender; otherwise adjust pitch as a fallback.
        val matchingVoice = engine.voices?.firstOrNull { voice ->
            val n = voice.name.lowercase(Locale.ROOT)
            if (voice.locale.language != locale.language) return@firstOrNull false
            if (voiceGender == "Male") n.contains("male") && !n.contains("female") else if (voiceGender == "Female") n.contains("female") else false
        }
        if (matchingVoice != null) engine.voice = matchingVoice
        engine.setPitch(if (matchingVoice != null || voiceGender == "Default") 1.0f else if (voiceGender == "Male") 0.82f else 1.18f)
        if (available == TextToSpeech.LANG_MISSING_DATA || available == TextToSpeech.LANG_NOT_SUPPORTED) {
            status = "$language voice phone mein available nahi. TTS voice install karein."
        } else {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "hk-story-preview")
            status = "Voice preview chal raha hai."
        }
    }

    fun speakFullStory() {
        val engine = tts
        if (engine == null || !voiceReady) {
            status = "Phone ki Text-to-Speech service abhi ready nahi hai."
            return
        }
        val storyParts = scenes.map { it.text.trim() }.filter { it.isNotBlank() }
        if (storyParts.isEmpty()) {
            status = "Pehle scenes mein story likho."
            return
        }
        val locale = when (language) {
            "Hindi" -> Locale("hi", "IN")
            "Urdu" -> Locale("ur", "PK")
            else -> Locale.US
        }
        val available = engine.setLanguage(locale)
        val matchingVoice = engine.voices?.firstOrNull { voice ->
            val n = voice.name.lowercase(Locale.ROOT)
            if (voice.locale.language != locale.language) return@firstOrNull false
            if (voiceGender == "Male") n.contains("male") && !n.contains("female") else if (voiceGender == "Female") n.contains("female") else false
        }
        if (matchingVoice != null) engine.voice = matchingVoice
        engine.setPitch(if (matchingVoice != null || voiceGender == "Default") 1.0f else if (voiceGender == "Male") 0.82f else 1.18f)
        if (available == TextToSpeech.LANG_MISSING_DATA || available == TextToSpeech.LANG_NOT_SUPPORTED) {
            status = "$language voice phone mein available nahi. TTS voice install karein."
            return
        }
        engine.stop()
        storyParts.forEachIndexed { index, part ->
            engine.speak(
                part,
                if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                null,
                "hk-full-story-$index"
            )
        }
        status = "Puri story ke ${storyParts.size} scenes ek ke baad ek chal rahe hain."
    }

    fun exportStory() {
        val chosen = scenes.filter { it.text.isNotBlank() }
        if (chosen.isEmpty()) { status = "Pehle story scenes likho."; return }
        if (chosen.any { it.image == null }) {
            status = "MP4 banane se pehle har scene mein ek image attach karo."
            return
        }
        if (exporting) return
        exporting = true
        status = "Ek hi MP4 video export ho raha hai. App ko band na karein."
        val totalMs = when (duration) {
            "3 minutes" -> 180_000L
            "5 minutes" -> 300_000L
            else -> 120_000L
        }
        val eachMs = totalMs / chosen.size
        val items = chosen.map { scene ->
            val mediaItem = MediaItem.Builder()
                .setUri(scene.image!!)
                .setImageDurationMs(eachMs)
                .build()
            EditedMediaItem.Builder(mediaItem).setFrameRate(30).build()
        }
        val sequence = EditedMediaItemSequence(items)
        val composition = Composition.Builder(sequence).build()
        val output = File(context.cacheDir, "hk_story_${System.currentTimeMillis()}.mp4")
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    try {
                        val values = ContentValues().apply {
                            put(MediaStore.Video.Media.DISPLAY_NAME, "HK_Story_${System.currentTimeMillis()}.mp4")
                            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/HK Story Maker")
                            put(MediaStore.Video.Media.IS_PENDING, 1)
                        }
                        val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                            ?: throw IllegalStateException("Gallery mein file save nahi ho saki.")
                        context.contentResolver.openOutputStream(uri)?.use { sink ->
                            output.inputStream().use { source -> source.copyTo(sink) }
                        } ?: throw IllegalStateException("Video file write nahi hui.")
                        values.clear()
                        values.put(MediaStore.Video.Media.IS_PENDING, 0)
                        context.contentResolver.update(uri, values, null, null)
                        output.delete()
                        exporting = false
                        status = "MP4 ready! Gallery > Movies > HK Story Maker mein mil jayegi. (Images slideshow; voice/music abhi export mein nahi.)"
                    } catch (e: Exception) {
                        exporting = false
                        status = "Video bana, lekin Gallery save error: ${e.message}"
                    }
                }

                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    exporting = false
                    status = "Export error: ${exportException.message ?: "unknown error"}"
                    output.delete()
                }
            })
            .build()
        try {
            transformer.start(composition, output.absolutePath)
        } catch (e: Exception) {
            exporting = false
            status = "Export start nahi hua: ${e.message}"
            output.delete()
        }
    }

    MaterialTheme {
        Scaffold { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("H.K AI Story Maker", style = MaterialTheme.typography.headlineMedium)
                Text("Story studio • Auto scenes • Voice selection • MP4 export")
                Text("Language", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Hindi", "Urdu", "English").forEach { item ->
                        FilterChip(selected = language == item, onClick = { language = item }, label = { Text(item) })
                    }
                }
                Text("Visual style", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Cartoon", "Realistic 3D").forEach { item ->
                        FilterChip(selected = style == item, onClick = { style = item }, label = { Text(item) })
                    }
                }
                Text("Voice", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Male", "Female", "Default").forEach { item ->
                        FilterChip(selected = voiceGender == item, onClick = { voiceGender = item }, label = { Text(item) })
                    }
                }
                Text("Target duration", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("2 minutes", "3 minutes", "5 minutes").forEach { item ->
                        FilterChip(selected = duration == item, onClick = { duration = item }, label = { Text(item) })
                    }
                }
                HorizontalDivider()
                Text("Scenes (${scenes.size})", style = MaterialTheme.typography.titleLarge)
                scenes.forEachIndexed { index, scene ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Scene ${index + 1}", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = scene.text,
                                onValueChange = { value -> scenes = scenes.map { if (it.id == scene.id) it.copy(text = value) else it } },
                                label = { Text("Is scene mein kya hoga?") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3
                            )
                            Text(if (scene.image == null) "Image: abhi nahi lagi" else "Image attached")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { pickingForId = scene.id; imagePicker.launch("image/*") }) { Text("Add image") }
                                OutlinedButton(onClick = { if (scene.text.isNotBlank()) speak(scene.text) }, enabled = scene.text.isNotBlank()) { Text("Play voice") }
                            }
                            if (scenes.size > 1) {
                                TextButton(onClick = { scenes = scenes.filterNot { it.id == scene.id } }) { Text("Remove scene") }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        val source = scenes.firstOrNull()?.text.orEmpty().trim()
                        val parts = source.split(Regex("(?<=[.!?।])\\s+")).map { it.trim() }.filter { it.isNotBlank() }
                        if (parts.size < 2) status = "Auto scenes ke liye pehle Scene 1 mein 2 ya zyada jumle likho."
                        else {
                            scenes = parts.mapIndexed { index, part -> StoryScene(index + 1, part) }
                            nextId = parts.size + 1
                            status = "${parts.size} scenes automatically ban gaye. Har scene mein image add karo."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exporting
                ) { Text("Auto split into scenes") }
                OutlinedButton(
                    onClick = { scenes = scenes + StoryScene(nextId, ""); nextId += 1 },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !exporting
                ) { Text("+ Add scene") }
                Button(
                    onClick = { speakFullStory() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = scenes.any { it.text.isNotBlank() } && !exporting
                ) { Text("Play full story voice") }
                Button(onClick = { exportStory() }, modifier = Modifier.fillMaxWidth(), enabled = !exporting) {
                    Text(if (exporting) "Exporting..." else "Create one MP4 video")
                }
                Text(status, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Voice preview: selected Male/Female tone (actual gender voice depends on installed Android TTS voices). Auto split story into scenes. MP4 export is a single continuous image slideshow; AI image generation and voice/music embedded in exported MP4 are not included yet.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
