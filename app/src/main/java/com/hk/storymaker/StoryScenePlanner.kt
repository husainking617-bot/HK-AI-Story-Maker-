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

            // Prefer punctuation boundaries, then words. Split an unusually
            // long unbroken token too, so no scene can exceed the safe limit.
            val clauses = sentence.split(Regex("(?<=[,;،؛])\\s+"))
            var current = StringBuilder()

            fun flushCurrent() {
                if (current.isNotEmpty()) {
                    scenes.add(current.toString().trim())
                    current = StringBuilder()
                }
            }

            for (clause in clauses) {
                val words = clause.split(Regex("\\s+")).filter { it.isNotBlank() }
                for (originalWord in words) {
                    var word = originalWord
                    while (word.length > MAX_SCENE_CHARS) {
                        if (current.isNotEmpty()) flushCurrent()
                        scenes.add(word.take(MAX_SCENE_CHARS))
                        word = word.drop(MAX_SCENE_CHARS)
                    }

                    val extra = if (current.isEmpty()) word.length else word.length + 1
                    if (current.isNotEmpty() && current.length + extra > MAX_SCENE_CHARS) {
                        flushCurrent()
                    }
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(word)
                }
                // Keep clause separation readable without creating empty scenes.
                if (current.isNotEmpty() && current.length < MAX_SCENE_CHARS) {
                    current.append(' ')
                }
            }
            flushCurrent()
        }
        return scenes.map { it.trim() }.filter { it.isNotBlank() }
    }
}
