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
            if (listOf("masjid", "mosque", "namaz", "मस्जिद", "نماز").any(words::contains)) add("masjid mosque")
            if (listOf("samundar", "sea", "ocean", "beach", "समुंदर", "سمندر").any(words::contains)) add("sea beach")
            if (listOf("jungle", "forest", "jangal", "जंगल", "جنگل").any(words::contains)) add("forest jungle")
            if (listOf("airport", "hawai adda", "flight", "plane", "हवाई अड्डा", "ہوائی اڈہ").any(words::contains)) add("airport plane")
            if (listOf("restaurant", "hotel", "cafe", "रेस्टोरेंट", "ہوٹل").any(words::contains)) add("restaurant")
            if (listOf("park", "garden", "bagicha", "पार्क", "बगीचा", "باغ").any(words::contains)) add("park garden")
            if (listOf("khet", "farm", "farmer", "fasal", "खेत", "किसान", "کھیت").any(words::contains)) add("farm")
            if (listOf("bus", "bus stop", "बस", "بس").any(words::contains)) add("bus")
            if (listOf("police", "thana", "police station", "पुलिस", "थाना", "پولیس").any(words::contains)) add("police station")
            if (listOf("shaadi", "wedding", "dulhan", "baraat", "शादी", "दुल्हन", "شادی").any(words::contains)) add("wedding")
            if (listOf("library", "bookshelf", "पुस्तकालय", "لائبریری").any(words::contains)) add("library")
            if (listOf("bazaar", "market", "dukaan", "shop", "बाजार", "दुकान").any(words::contains)) add("market shop")
            if (listOf("train", "railway", "platform", "रेल", "پلیٹ فارم").any(words::contains)) add("train railway")
            if (listOf("city", "shehar", "शहर", "شہر").any(words::contains)) add("city")
            if (listOf("ghar", "house", "home", "گھر", "घर").any(words::contains)) add("home")
            if (listOf("school", "classroom", "school", "مدرسہ", "اسکول", "स्कूल").any(words::contains)) add("school study")
        }
        return if (hints.isEmpty()) sceneText else "$sceneText. " + hints.distinct().joinToString(" ")
    }
}
