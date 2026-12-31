package com.hk.storymaker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { StoryMakerScreen() }
    }
}

@Composable
fun StoryMakerScreen() {
    var story by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("Hindi") }
    var style by remember { mutableStateOf("Cartoon") }
    var duration by remember { mutableStateOf("2 minutes") }
    MaterialTheme {
        Scaffold { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("H.K AI Story Maker", style = MaterialTheme.typography.headlineMedium)
                Text("Apni kahani ko video mein badalne ka workspace")
                OutlinedTextField(story, { story = it }, label = { Text("Story ya video prompt") }, modifier = Modifier.fillMaxWidth(), minLines = 5)
                Text("Language")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Hindi", "Urdu", "English").forEach { item ->
                        FilterChip(selected = language == item, onClick = { language = item }, label = { Text(item) })
                    }
                }
                Text("Visual style")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Cartoon", "Realistic 3D").forEach { item ->
                        FilterChip(selected = style == item, onClick = { style = item }, label = { Text(item) })
                    }
                }
                Text("Video duration")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("2 minutes", "3 minutes", "5 minutes").forEach { item ->
                        FilterChip(selected = duration == item, onClick = { duration = item }, label = { Text(item) })
                    }
                }
                Button(onClick = { }, modifier = Modifier.fillMaxWidth(), enabled = story.isNotBlank()) {
                    Text("Create video — generation setup next")
                }
                Text("Starter screen only: AI scene generation, voice, music and MP4 export are not connected yet.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
