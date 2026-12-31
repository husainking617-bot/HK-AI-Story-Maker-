package com.hk.storymaker

import android.net.Uri
import android.os.Bundle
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
import java.util.Locale

data class StoryScene(val id: Int, val text: String, val image: Uri? = null)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StoryMakerScreen() }
    }
}

@Composable
fun StoryMakerScreen() {
    var language by remember { mutableStateOf("Hindi") }
    var style by remember { mutableStateOf("Cartoon") }
    var duration by remember { mutableStateOf("2 minutes") }
    var nextId by remember { mutableIntStateOf(2) }
    var scenes by remember { mutableStateOf(listOf(StoryScene(1, ""))) }
    var pickingForId by remember { mutableIntStateOf(1) }
    var voiceReady by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Apni kahani likho, scenes banao aur voice suno.") }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    DisposableEffect(context) {
        val engine = TextToSpeech(context) { result ->
            voiceReady = result == TextToSpeech.SUCCESS
        }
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
        if (available == TextToSpeech.LANG_MISSING_DATA || available == TextToSpeech.LANG_NOT_SUPPORTED) {
            status = "$language voice phone mein available nahi. TTS voice install karein."
        } else {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "hk-story-preview")
            status = "Voice preview chal raha hai."
        }
    }

    MaterialTheme {
        Scaffold { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("H.K AI Story Maker", style = MaterialTheme.typography.headlineMedium)
                Text("Story studio • Scene editor • Voice preview")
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
                Text("Target duration", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("2 minutes", "3 minutes", "5 minutes").forEach { item ->
                        FilterChip(selected = duration == item, onClick = { duration = item }, label = { Text(item) })
                    }
                }
                Divider()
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
                                OutlinedButton(
                                    onClick = { if (scene.text.isNotBlank()) speak(scene.text) },
                                    enabled = scene.text.isNotBlank()
                                ) { Text("Play voice") }
                            }
                            if (scenes.size > 1) {
                                TextButton(onClick = { scenes = scenes.filterNot { it.id == scene.id } }) { Text("Remove scene") }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { scenes = scenes + StoryScene(nextId, ""); nextId += 1 },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("+ Add scene") }
                Button(
                    onClick = {
                        val script = scenes.mapIndexedNotNull { i, s -> s.text.takeIf { it.isNotBlank() }?.let { "Scene ${i + 1}: $it" } }.joinToString("\n\n")
                        if (script.isBlank()) status = "Pehle scenes mein story likho."
                        else speak(script)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = scenes.any { it.text.isNotBlank() }
                ) { Text("Play full story voice") }
                Text(status, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Is version mein scene editing, phone TTS voice preview aur image attach karna available hai. AI image generation aur MP4 video export abhi add nahi hue hain.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
