package com.hk.storymaker

internal object CharacterActionClassifier {
    fun isRunning(text: String): Boolean = matches(text, listOf(
        "dauda", "daudi", "daud raha", "daudti", "bhaaga", "bhaagi", "running", "sprinting",
        "दौड़", "भागा", "دوڑ", "بھاگا"
    ))

    fun isWalking(text: String): Boolean = matches(text, listOf(
        "chala", "chali", "chalta", "chalti", "chal raha", "chal rahi", "chalne laga",
        "chalte hue", "chal pada", "walking", "walked", "walks", "चल", "چل رہا", "چلتی", "چلنے لگا"
    ))

    fun isWaving(text: String): Boolean = matches(text, listOf(
        "haath hil", "hath hil", "alvida", "bye", "wave", "waved", "waving", "salaam kiya",
        "हाथ हिल", "अलविदा", "ہاتھ ہلایا"
    ))

    fun isTalking(text: String): Boolean {
        val dialogueVerbs = matches(text, listOf(
            "bola", "boli", "bolta", "bolti", "kaha", "kehta", "kehti", "jawab diya", "bataya",
            "said", "speaking", "talking", "replied", "کہا", "بولا", "بات کی"
        ))
        // Treat quoted dialogue as a speaking scene even when no speech verb is written.
        val quotedDialogue = Regex("[\\\"“”‘’][^\\\"“”‘’]{2,}[\\\"“”‘’]").containsMatchIn(text)
        return dialogueVerbs || quotedDialogue
    }

    fun isJumping(text: String): Boolean = matches(text, listOf(
        "kooda", "koodi", "chhalang", "jumped", "jumping", "leapt", "hopped",
        "कूदा", "छलांग", "اچھلا", "چھلانگ"
    ))

    fun isDancing(text: String): Boolean = matches(text, listOf(
        "naacha", "naachi", "dance", "danced", "dancing", "رقص", "ناچا", "नाचा", "नाची"
    ))

    fun isPointing(text: String): Boolean = matches(text, listOf(
        "ishara kiya", "ungli dikh", "pointed", "pointing", "points at",
        "اشارہ کیا", "انگلی", "इशारा किया", "उंगली"
    ))

    fun isTyping(text: String): Boolean = matches(text, listOf(
        "type kar", "typing", "typed", "typing on", "keyboard", "laptop par", "computer par likh", "computer pe likh",
        "ٹائپ", "کی بورڈ", "لیپ ٹاپ پر لکھ", "टाइप कर", "कीबोर्ड", "लैपटॉप पर लिख", "कंप्यूटर पर लिख"
    ))

    fun isWriting(text: String): Boolean = matches(text, listOf(
        "likh raha", "likh rahi", "likhne laga", "note likh", "kalam se likh", "writing", "wrote", "writes", "handwriting", "taking notes",
        "لکھ رہا", "لکھ رہی", "نوٹ لکھ", "قلم سے لکھ", "لکھنے لگا", "लिख रहा", "लिख रही", "नोट लिख", "कलम से लिख", "लिखने लगा"
    ))

    fun isReading(text: String): Boolean = matches(text, listOf(
        "padh raha", "padh rahi", "padhne laga", "kitaab padh", "kitab padh", "reading", "read a book", "reads", "studying",
        "پڑھ رہا", "پڑھ رہی", "کتاب پڑھ", "مطالعہ", "पढ़ रहा", "पढ़ रही", "किताब पढ़", "पढ़ने लगा"
    ))

    fun isPraying(text: String): Boolean = matches(text, listOf(
        "dua", "duaa", "haath utha kar dua", "praying", "prayed", "prayer", "hands raised in prayer",
        "دعا", "ہاتھ اٹھا کر دعا", "نماز", "دعا مانگی", "प्रार्थना", "दुआ", "हाथ उठाकर दुआ"
    ))

    fun isClapping(text: String): Boolean = matches(text, listOf(
        "taali", "taaliyan", "taali baj", "clapped", "clapping", "applauded", "applauding",
        "تالیاں", "تالی", "تالی بجائی", "ताली", "तालियाँ", "तालियां"
    ))

    fun isSitting(text: String): Boolean = matches(text, listOf(
        "baitha", "baithi", "baith gaya", "baith gayi", "baith kar", "baithne laga", "baithi hui",
        "sitting", "sit down", "sat down", "sits", "chair", "बैठ", "بیٹھ", "بیٹھ گیا", "بیٹھی"
    ))

    fun isLooking(text: String): Boolean = matches(text, listOf(
        "dekha", "dekhi", "dekh raha", "dekh rahi", "dekhne laga", "mudkar dekha", "ghoor", "nigah", "nazar",
        "looked", "looking", "looks at", "look at", "turned to see", "देख", "निहार", "घूर", "नज़र", "دیکھ", "نگاہ", "نظر", "مڑ کر دیکھا"
    ))

    fun isHappy(text: String): Boolean = matches(text, listOf(
        "khush", "muskur", "hansa", "hansi", "happy", "smiled", "smiling", "laughed", "خوش", "مسکر", "ہنسا", "हँस", "मुस्कुर"
    ))

    fun isSad(text: String): Boolean = matches(text, listOf(
        "udaas", "roya", "royi", "rote", "sad", "crying", "cried", "wept", "غمگین", "رویا", "اداس", "उदास", "रोया", "रोई"
    ))

    fun isAngry(text: String): Boolean = matches(text, listOf(
        "gussa", "naraz", "chillaya", "angry", "furious", "shouted", "غصہ", "ناراض", "چیخ", "गुस्सा", "नाराज़", "चिल्ला"
    ))

    fun isSurprised(text: String): Boolean = matches(text, listOf(
        "hairan", "chonk", "surprised", "astonished", "shocked", "حیران", "چونک", "हैरान", "चौंक"
    ))

    private fun matches(text: String, keywords: List<String>): Boolean {
        val normalized = text.lowercase()
        return keywords.any { normalized.contains(it) }
    }
}
