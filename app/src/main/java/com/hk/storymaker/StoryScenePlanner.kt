package com.hk.storymaker

/**
 * Converts a complete user story into one narration unit per scene.
 * This is deterministic offline text segmentation, not semantic AI understanding.
 */
internal object StoryScenePlanner {
    private const val MAX_SCENE_CHARS = 220

    fun split(story: String): List<String> {
        val normalized = story
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .trim()
        if (normalized.isBlank()) return emptyList()

        val sentencePattern = Regex("(?<=[.!?।؟])\\s+|\\n+")
        val raw = normalized.split(sentencePattern)
            .map { it.trim().trim(' ', '\t', '"', '“', '”', '‘', '’') }
            .filter { it.isNotBlank() }

        val scenes = mutableListOf<String>()
        for (sentence in raw) {
            if (sentence.length <= MAX_SCENE_CHARS) {
                scenes.add(sentence)
                continue
            }

            // Prefer clause boundaries, then fall back to word boundaries so
            // even a very long sentence without commas becomes safe scene units.
            val clauses = sentence.split(Regex("(?<=[,;،؛])\\s+"))
            var current = StringBuilder()
            for (clause in clauses) {
                val words = clause.split(Regex("\\s+")).filter { it.isNotBlank() }
                for (word in words) {
                    val extra = if (current.isEmpty()) word.length else word.length + 1
                    if (current.isNotEmpty() && current.length + extra > MAX_SCENE_CHARS) {
                        scenes.add(current.toString().trim())
                        current = StringBuilder()
                    }
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(word)
                }
                if (current.isNotEmpty() && current.length < MAX_SCENE_CHARS) {
                    current.append(' ')
                }
            }
            if (current.isNotEmpty()) scenes.add(current.toString().trim())
        }
        return scenes.filter { it.isNotBlank() }
    }
}
