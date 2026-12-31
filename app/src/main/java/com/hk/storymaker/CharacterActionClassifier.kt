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

    fun isTalking(text: String): Boolean = matches(text, listOf(
        "bola", "boli", "bolta", "bolti", "kaha", "kehta", "kehti", "jawab diya", "bataya",
        "said", "speaking", "talking", "replied", "کہا", "بولا", "بات کی"
    ))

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

    private fun matches(text: String, keywords: List<String>): Boolean {
        val normalized = text.lowercase()
        return keywords.any { normalized.contains(it) }
    }
}
