package com.hk.storymaker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import java.io.File

/**
 * Generates a scene-specific illustrated background locally from the narration text.
 * No user image, API key, paid service, or network is required.
 */
internal object AutoSceneIllustrator {
    private const val W = 1280
    private const val H = 720

    fun render(context: Context, narration: String, outputDir: File, sceneIndex: Int): Uri {
        outputDir.mkdirs()
        val text = narration.lowercase()
        val kind = when {
            listOf("street light", "streetlight", "lamp", "raat", "night", "रात", "چراغ").any { text.contains(it) } -> "street"
            listOf("exam", "result", "imtihan", "imtihaan", "pariksha", "परीक्षा", "نتیجہ").any { text.contains(it) } -> "exam"
            listOf("engineer", "office", "company", "blueprint", "इंजीनियर", "دفتر").any { text.contains(it) } -> "work"
            listOf("ghar", "house", "home", "maa", "mother", "parents", "family", "घर", "माँ", "والدین").any { text.contains(it) } -> "home"
            listOf("school", "study", "padh", "book", "kitaab", "पढ़", "کتاب").any { text.contains(it) } -> "study"
            listOf("gaon", "village", "gareeb", "poor", "mazdoori", "गरीब", "गाँव").any { text.contains(it) } -> "village"
            else -> listOf("journey", "raasta", "safar", "road", "रास्ता").any { text.contains(it) }.let { if (it) "road" else "dream" }
        }
        val bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val night = kind == "street"
        p.shader = LinearGradient(0f, 0f, 0f, H.toFloat(),
            if (night) Color.rgb(13, 25, 58) else Color.rgb(92, 165, 225),
            if (night) Color.rgb(43, 50, 83) else Color.rgb(239, 190, 128), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p); p.shader = null
        // Sun/moon and distant hills.
        p.color = if (night) Color.rgb(238, 230, 194) else Color.rgb(255, 218, 120)
        c.drawCircle(1040f, 125f, 48f, p)
        p.color = Color.rgb(63, 111, 102)
        val hills = Path().apply { moveTo(0f, 460f); cubicTo(220f, 290f, 360f, 430f, 560f, 365f); cubicTo(780f, 270f, 950f, 430f, 1280f, 320f); lineTo(1280f,720f); lineTo(0f,720f); close() }
        c.drawPath(hills, p)
        p.color = if (night) Color.rgb(30, 37, 51) else Color.rgb(73, 91, 75)
        c.drawRect(0f, 570f, W.toFloat(), H.toFloat(), p)
        when (kind) {
            "street" -> {
                p.color = Color.rgb(45, 48, 61); c.drawRect(120f, 120f, 155f, 590f, p)
                p.color = Color.rgb(255, 224, 130); c.drawCircle(180f, 155f, 65f, p)
                p.color = Color.argb(75, 255, 224, 130); c.drawCircle(180f, 155f, 115f, p)
                p.color = Color.rgb(95, 73, 55); c.drawRoundRect(RectF(520f, 475f, 920f, 540f), 12f, 12f, p)
                p.color = Color.rgb(245, 235, 205); c.drawRect(610f, 430f, 825f, 475f, p)
                p.color = Color.rgb(40, 50, 70); c.drawRect(0f, 590f, W.toFloat(), H.toFloat(), p)
            }
            "study", "exam" -> {
                p.color = Color.rgb(125, 78, 54); c.drawRect(420f, 440f, 1040f, 505f, p)
                p.color = Color.rgb(245, 240, 215); c.drawRoundRect(RectF(600f, 375f, 865f, 440f), 8f, 8f, p)
                p.color = Color.rgb(55, 83, 130); c.drawRect(690f, 300f, 790f, 375f, p)
                p.color = Color.rgb(245, 245, 235)
                for (line in 0..3) c.drawLine(625f, 390f + line * 11f, 830f, 390f + line * 11f, p)
                if (kind == "exam") {
                    p.color = Color.rgb(70, 160, 105); c.drawCircle(1020f, 235f, 58f, p)
                    p.color = Color.WHITE; p.textSize = 48f; c.drawText("A+", 988f, 251f, p)
                }
            }
            "work" -> {
                p.color = Color.rgb(30, 55, 86); c.drawRect(120f, 100f, 1160f, 505f, p)
                p.color = Color.rgb(94, 160, 190); c.drawRect(175f, 145f, 1105f, 465f, p)
                p.color = Color.rgb(245, 245, 225)
                for (i in 0..5) c.drawLine(230f, 190f + i * 42f, 1020f, 190f + i * 42f, p)
                p.color = Color.rgb(40, 53, 72); c.drawRect(0f, 530f, W.toFloat(), H.toFloat(), p)
            }
            "home", "village" -> {
                p.color = Color.rgb(166, 101, 69)
                val house = Path().apply { moveTo(260f, 360f); lineTo(510f, 170f); lineTo(760f, 360f); close() }; c.drawPath(house, p)
                p.color = if (kind == "home") Color.rgb(225, 194, 145) else Color.rgb(165, 125, 86)
                c.drawRect(310f, 350f, 710f, 610f, p)
                p.color = Color.rgb(70, 48, 40); c.drawRect(465f, 440f, 570f, 610f, p)
                p.color = Color.rgb(180, 218, 230); c.drawRect(345f, 390f, 425f, 465f, p); c.drawRect(600f, 390f, 680f, 465f, p)
            }
            "road" -> {
                p.color = Color.rgb(113, 104, 91)
                val road = Path().apply { moveTo(450f, 720f); lineTo(590f, 390f); lineTo(700f, 390f); lineTo(940f, 720f); close() }; c.drawPath(road, p)
                p.color = Color.WHITE; c.drawRect(675f, 510f, 692f, 570f, p); c.drawRect(710f, 620f, 730f, 680f, p)
            }
            else -> {
                p.color = Color.rgb(255, 232, 160); c.drawCircle(640f, 340f, 155f, p)
                p.color = Color.rgb(44, 77, 117); c.drawRoundRect(RectF(520f, 470f, 760f, 640f), 38f, 38f, p)
                p.color = Color.WHITE; p.textSize = 52f; c.drawText("DREAM", 535f, 365f, p)
            }
        }
        // Simple foreground silhouette to make the scene read as an illustration.
        p.color = Color.rgb(31, 45, 67)
        c.drawOval(RectF(850f, 490f, 930f, 575f), p)
        c.drawRoundRect(RectF(840f, 560f, 945f, 710f), 34f, 34f, p)
        p.color = Color.argb(70, 0, 0, 0); c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        val file = File(outputDir, "auto_scene_${sceneIndex + 1}.jpg")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        bitmap.recycle()
        return Uri.fromFile(file)
    }
}
