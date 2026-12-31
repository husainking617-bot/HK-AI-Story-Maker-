package com.hk.storymaker

internal object CharacterActionClassifier {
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
