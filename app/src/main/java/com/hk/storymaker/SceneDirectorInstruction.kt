package com.hk.storymaker

/**
 * Applies simple visual-only director notes to the requested scene.
 * This is keyword routing, not generative AI or natural-language scene understanding.
 */
internal object SceneDirectorInstruction {
    fun visualText(sceneText: String, instruction: String, sceneNumber: Int): String {
        val note = instruction.trim()
        if (note.isBlank()) return sceneText
        val target = Regex("(?i)\\bscene\\s*(\\d+)\\b").find(note)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (target != null && target != sceneNumber) return sceneText

        val words = note.lowercase()
        val hints = buildList {
            if (listOf("raat", "night", "dark", "andhera", "रात", "رات").any(words::contains)) add("raat night dark")
            if (listOf("baarish", "barish", "rain", "rainy", "बारिश", "بارش").any(words::contains)) add("baarish rain")
            if (listOf("din", "day", "sunny", "dhoop", "दिन", "دھوپ").any(words::contains)) add("din sunny")
            if (listOf("subah", "morning", "सुबह", "صبح").any(words::contains)) add("subah morning")
            if (listOf("shaam", "evening", "sunset", "शाम", "شام").any(words::contains)) add("shaam sunset")
            if (listOf("hospital", "aspataal", "हॉस्पिटल", "اسپتال").any(words::contains)) add("hospital")
            if (listOf("masjid", "mosque", "मस्जिद", "مسجد").any(words::contains)) add("masjid mosque")
            if (listOf("samundar", "sea", "ocean", "beach", "समुंदर", "سمندر").any(words::contains)) add("sea beach")
            if (listOf("jungle", "forest", "जंगल", "جنگل").any(words::contains)) add("forest jungle")
        }
        return if (hints.isEmpty()) sceneText else "$sceneText. " + hints.joinToString(" ")
    }
}
