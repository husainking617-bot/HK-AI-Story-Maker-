package com.hk.storymaker

/**
 * Converts story paragraphs into narration units.
 * Paragraphs stay together where possible; long paragraphs are split at sentence
 * boundaries, then safe clause/word boundaries. This is offline segmentation,
 * not semantic AI understanding.
 */
internal object StoryScenePlanner {
    private const val MAX_SCENE_CHARS = 220

    fun split(story: String): List<String> {
        val normalized = story.replace("\r\n", "\n").replace('\r', '\n').trim()
        if (normalized.isBlank()) return emptyList()

        val paragraphs = normalized.split(Regex("\n\\s*\n+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val scenes = mutableListOf<String>()

        for (paragraph in paragraphs) {
            val sentences = paragraph.split(Regex("(?<=[.!?।؟۔])\\s+"))
                .map { it.trim() }
                .filter { it.isNotBlank() }
            var current = StringBuilder()

            fun flush() {
                if (current.isNotEmpty()) {
                    scenes.add(current.toString().trim())
                    current = StringBuilder()
                }
            }

            for (sentence in sentences) {
                if (current.isNotEmpty() && isSceneTransition(sentence)) flush()
                if (sentence.length > MAX_SCENE_CHARS) {
                    flush()
                    val clauses = sentence.split(Regex("(?<=[,;،؛])\\s+"))
                    for (clause in clauses) {
                        val words = clause.split(Regex("\\s+")).filter { it.isNotBlank() }
                        for (word in words) {
                            if (word.length > MAX_SCENE_CHARS) {
                                flush()
                                var remaining = word
                                while (remaining.length > MAX_SCENE_CHARS) {
                                    scenes.add(remaining.take(MAX_SCENE_CHARS))
                                    remaining = remaining.drop(MAX_SCENE_CHARS)
                                }
                                if (remaining.isNotEmpty()) current.append(remaining)
                            } else {
                                val extra = if (current.isEmpty()) word.length else word.length + 1
                                if (current.isNotEmpty() && current.length + extra > MAX_SCENE_CHARS) flush()
                                if (current.isNotEmpty()) current.append(' ')
                                current.append(word)
                            }
                        }
                    }
                    flush()
                    continue
                }

                val extra = if (current.isEmpty()) sentence.length else sentence.length + 1
                if (current.isNotEmpty() && current.length + extra > MAX_SCENE_CHARS) flush()
                if (current.isNotEmpty()) current.append(' ')
                current.append(sentence)
            }
            flush()
        }
        return scenes.map { it.trim() }.filter { it.isNotBlank() }
    }

    /** Recognizes explicit time/place transitions at the start of a sentence. */
    private fun isSceneTransition(sentence: String): Boolean {
        val cue = sentence.trimStart().lowercase()
        return SCENE_TRANSITION_CUES.any { cue.startsWith(it) }
    }

    private val SCENE_TRANSITION_CUES = listOf(
        "meanwhile", "later that day", "later that night", "the next morning",
        "the following morning", "the next day", "a few moments later", "after a while",
        "some time later", "at that moment", "just then", "at sunrise", "by evening",
        "suddenly, elsewhere",
        "कुछ देर बाद", "थोड़ी देर बाद", "थोड़ी देर बाद", "उसी समय",
        "अचानक", "फिर अगले दिन", "अगली सुबह", "अगले दिन", "सुबह होते ही",
        "शाम होते ही", "कुछ समय बाद", "रात होते ही",
        "दूसरी ओर", "वहीं दूसरी तरफ", "उधर", "तभी",
        "اسی وقت", "کچھ دیر بعد", "اچانک", "پھر اگلے دن", "اگلی صبح",
        "اگلے دن", "صبح ہوتے ہی", "شام ہوتے ہی", "کچھ وقت بعد",
        "دوسری طرف", "اسی دوران", "ادھر"
    )
}
