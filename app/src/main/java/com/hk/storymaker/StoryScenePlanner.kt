package com.hk.storymaker

/**
 * Converts a complete user story into one narration unit per scene.
 * This is deterministic offline text segmentation, not semantic AI understanding.
 */
internal object StoryScenePlanner {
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
            if (sentence.length <= 260) {
                scenes.add(sentence)
            } else {
                // Keep long sentences readable by splitting at natural clause boundaries.
                val clauses = sentence.split(Regex("(?<=[,;،؛])\\s+"))
                var current = StringBuilder()
                for (clause in clauses) {
                    if (current.isNotEmpty() && current.length + clause.length + 1 > 220) {
                        scenes.add(current.toString().trim())
                        current = StringBuilder()
                    }
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(clause)
                }
                if (current.isNotEmpty()) scenes.add(current.toString().trim())
            }
        }
        return scenes.filter { it.isNotBlank() }
    }
}
