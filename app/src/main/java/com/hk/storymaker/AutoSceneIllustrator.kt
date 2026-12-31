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
        // Match more everyday story settings so unrelated scenes do not all fall back to DREAM.
        val kind = when {
            listOf("barish", "baarish", "rain", "raining", "monsoon", "बारिश", "بارش").any { text.contains(it) } -> "rain"
            listOf("hospital", "doctor", "nurse", "bimaar", "बीमार", "अस्पताल", "ڈاکٹر").any { text.contains(it) } -> "hospital"
            listOf("bazaar", "market", "dukaan", "shop", "shopping", "बाजार", "दुकान").any { text.contains(it) } -> "market"
            listOf("train", "railway", "station", "platform", "रेल", "स्टेशन").any { text.contains(it) } -> "train"
            listOf("samundar", "sea", "beach", "ocean", "समुद्र", "सागर").any { text.contains(it) } -> "sea"
            listOf("jungle", "forest", "trees", "पेड़", "जंगल").any { text.contains(it) } -> "forest"
            listOf("masjid", "mosque", "namaz", "मस्जिद", "نماز").any { text.contains(it) } -> "mosque"
            listOf("city", "shehar", "शहर", "عمارت").any { text.contains(it) } -> "city"
            listOf("airport", "hawai adda", "flight", "plane", "हवाई अड्डा", "ہوائی اڈہ").any { text.contains(it) } -> "airport"
            listOf("restaurant", "hotel", "cafe", "रेस्टोरेंट", "ہوٹل").any { text.contains(it) } -> "restaurant"
            listOf("park", "garden", "bagicha", "पार्क", "बगीचा", "باغ").any { text.contains(it) } -> "park"
            listOf("khet", "farm", "farmer", "fasal", "खेत", "किसान", "کھیت").any { text.contains(it) } -> "farm"
            listOf("bus", "bus stop", "बस", "بس").any { text.contains(it) } -> "bus"
            listOf("police", "thana", "पुलिस", "थाना", "پولیس").any { text.contains(it) } -> "police"
            listOf("shaadi", "wedding", "dulhan", "baraat", "शादी", "दुल्हन", "شادی").any { text.contains(it) } -> "wedding"
            listOf("library", "bookshelf", "पुस्तकालय", "لائبریری").any { text.contains(it) } -> "library"
            listOf("street light", "streetlight", "lamp", "raat", "night", "रात", "چراغ").any { text.contains(it) } -> "street"
            listOf("exam", "result", "imtihan", "imtihaan", "pariksha", "परीक्षा", "نتیجہ").any { text.contains(it) } -> "exam"
            listOf("engineer", "office", "company", "blueprint", "इंजीनियर", "دفتر").any { text.contains(it) } -> "work"
            listOf("ghar", "house", "home", "maa", "mother", "parents", "family", "घर", "माँ", "والدین").any { text.contains(it) } -> "home"
            listOf("school", "study", "padh", "book", "kitaab", "पढ़", "کتاب").any { text.contains(it) } -> "study"
            listOf("gaon", "village", "gareeb", "poor", "mazdoori", "गरीब", "गाँव").any { text.contains(it) } -> "village"
            listOf("journey", "raasta", "safar", "road", "रास्ता").any { text.contains(it) } -> "road"
            else -> "dream"
        }
        val bitmap = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bitmap)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val night = kind == "street" || listOf(
            "raat", "night", "dark", "andhera", "midnight", "रात", "رات"
        ).any { text.contains(it) }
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
            "rain" -> {
                p.color = Color.rgb(50, 75, 105); c.drawRect(0f, 470f, W.toFloat(), H.toFloat(), p)
                p.color = Color.rgb(105, 125, 145)
                for (i in 0..24) { val x = ((i * 173 + sceneIndex * 47) % W).toFloat(); c.drawLine(x, 90f + (i % 5) * 35f, x - 35f, 260f + (i % 5) * 35f, p) }
                p.color = Color.rgb(70, 83, 99); c.drawRoundRect(RectF(390f, 360f, 880f, 600f), 20f, 20f, p)
                p.color = Color.rgb(220, 190, 110); c.drawRect(470f, 410f, 570f, 500f, p); c.drawRect(690f, 410f, 790f, 500f, p)
            }
            "hospital" -> {
                p.color = Color.rgb(225, 235, 240); c.drawRect(180f, 130f, 1100f, 590f, p)
                p.color = Color.rgb(55, 135, 175); c.drawRect(180f, 130f, 1100f, 220f, p)
                p.color = Color.WHITE; c.drawRect(590f, 270f, 690f, 440f, p); c.drawRect(555f, 305f, 725f, 405f, p)
                p.color = Color.rgb(205, 55, 65); c.drawRect(625f, 285f, 655f, 425f, p); c.drawRect(575f, 340f, 705f, 370f, p)
            }
            "market" -> {
                p.color = Color.rgb(180, 90, 65); c.drawRect(120f, 330f, 1160f, 600f, p)
                for (i in 0..3) { val x = 170f + i * 245f; p.color = intArrayOf(Color.rgb(225,150,70), Color.rgb(65,145,125), Color.rgb(190,80,90), Color.rgb(75,115,175))[i]; c.drawRect(x, 385f, x + 190f, 575f, p); p.color = Color.rgb(245,225,185); c.drawRect(x - 12f, 350f, x + 202f, 390f, p) }
            }
            "train" -> {
                p.color = Color.rgb(70, 80, 95); c.drawRect(0f, 560f, W.toFloat(), 590f, p)
                p.color = Color.rgb(220, 225, 230); c.drawRoundRect(RectF(240f, 320f, 1080f, 555f), 35f, 35f, p)
                p.color = Color.rgb(50, 105, 155); c.drawRect(300f, 355f, 1010f, 455f, p)
                p.color = Color.WHITE; for (i in 0..4) c.drawRect(330f + i * 135f, 370f, 425f + i * 135f, 440f, p)
                p.color = Color.rgb(45, 50, 60); c.drawCircle(420f, 555f, 48f, p); c.drawCircle(900f, 555f, 48f, p)
            }
            "sea" -> {
                p.color = Color.rgb(35, 125, 175); c.drawRect(0f, 390f, W.toFloat(), H.toFloat(), p)
                p.color = Color.rgb(185, 225, 235); for (i in 0..5) c.drawLine(0f, 430f + i * 42f, W.toFloat(), 430f + i * 42f, p)
                p.color = Color.rgb(235, 205, 145); c.drawRect(0f, 590f, W.toFloat(), H.toFloat(), p)
            }
            "forest" -> {
                for (i in 0..8) { val x = 70f + i * 145f; p.color = Color.rgb(75, 65, 45); c.drawRect(x, 300f, x + 28f, 620f, p); p.color = Color.rgb(35 + (i % 3) * 12, 105, 68); c.drawCircle(x + 14f, 300f, 100f, p) }
            }
            "mosque" -> {
                p.color = Color.rgb(225, 220, 195); c.drawRect(260f, 330f, 1020f, 610f, p)
                p.color = Color.rgb(50, 125, 115); c.drawArc(RectF(470f, 150f, 810f, 490f), 180f, 180f, true, p)
                p.color = Color.rgb(235, 220, 170); c.drawRect(170f, 180f, 220f, 600f, p); c.drawCircle(195f, 165f, 42f, p)
                p.color = Color.rgb(50, 125, 115); c.drawRect(580f, 400f, 700f, 610f, p)
            }
            "city" -> {
                for (i in 0..5) { val x = 35f + i * 205f; val top = 190f + (i % 3) * 55f; p.color = Color.rgb(55 + i * 12, 80 + i * 7, 115 + i * 8); c.drawRect(x, top, x + 160f, 590f, p); p.color = Color.rgb(245, 215, 130); for (j in 0..3) c.drawRect(x + 25f + (j % 2) * 65f, top + 35f + (j / 2) * 80f, x + 55f + (j % 2) * 65f, top + 65f + (j / 2) * 80f, p) }
            }
            "airport" -> {
                p.color = Color.rgb(225, 235, 240); c.drawRect(90f, 250f, 1190f, 570f, p)
                p.color = Color.rgb(70, 120, 155); c.drawRect(90f, 250f, 1190f, 325f, p)
                p.color = Color.WHITE
                for (i in 0..5) c.drawRect(150f + i * 170f, 360f, 285f + i * 170f, 485f, p)
                p.color = Color.rgb(190, 195, 200)
                val plane = Path().apply { moveTo(390f, 170f); lineTo(760f, 210f); lineTo(920f, 175f); lineTo(800f, 245f); lineTo(650f, 255f); lineTo(560f, 210f); close() }
                c.drawPath(plane, p)
            }
            "restaurant" -> {
                p.color = Color.rgb(115, 65, 48); c.drawRect(160f, 170f, 1120f, 600f, p)
                p.color = Color.rgb(245, 195, 115); c.drawRect(160f, 170f, 1120f, 250f, p)
                p.color = Color.rgb(70, 105, 125)
                for (i in 0..3) c.drawRect(220f + i * 225f, 300f, 390f + i * 225f, 440f, p)
                p.color = Color.rgb(105, 65, 45); c.drawRoundRect(RectF(390f, 480f, 900f, 535f), 18f, 18f, p)
            }
            "park" -> {
                p.color = Color.rgb(65, 145, 85); c.drawRect(0f, 420f, W.toFloat(), H.toFloat(), p)
                for (i in 0..5) { val x = 100f + i * 210f; p.color = Color.rgb(95, 65, 42); c.drawRect(x, 330f, x + 25f, 600f, p); p.color = Color.rgb(40, 125, 65); c.drawCircle(x + 10f, 300f, 95f, p) }
                p.color = Color.rgb(185, 170, 130); c.drawRoundRect(RectF(500f, 500f, 820f, 545f), 14f, 14f, p)
            }
            "farm" -> {
                p.color = Color.rgb(165, 125, 65); c.drawRect(0f, 500f, W.toFloat(), H.toFloat(), p)
                p.color = Color.rgb(55, 125, 65)
                for (i in 0..9) c.drawLine(i * 140f, 510f, i * 140f + 90f, 710f, p)
                p.color = Color.rgb(180, 75, 45)
                val barn = Path().apply { moveTo(430f, 430f); lineTo(650f, 270f); lineTo(870f, 430f); close() }; c.drawPath(barn, p)
                c.drawRect(475f, 430f, 825f, 610f, p)
            }
            "bus" -> {
                p.color = Color.rgb(230, 185, 65); c.drawRoundRect(RectF(230f, 310f, 1060f, 560f), 45f, 45f, p)
                p.color = Color.rgb(80, 145, 180)
                for (i in 0..4) c.drawRect(300f + i * 140f, 345f, 410f + i * 140f, 435f, p)
                p.color = Color.rgb(35, 40, 48); c.drawCircle(400f, 560f, 48f, p); c.drawCircle(890f, 560f, 48f, p)
            }
            "police" -> {
                p.color = Color.rgb(205, 220, 230); c.drawRect(210f, 180f, 1070f, 600f, p)
                p.color = Color.rgb(35, 70, 110); c.drawRect(210f, 180f, 1070f, 275f, p)
                p.color = Color.WHITE; c.drawRect(570f, 330f, 710f, 600f, p)
                p.color = Color.rgb(190, 65, 55); c.drawCircle(640f, 300f, 28f, p)
            }
            "wedding" -> {
                p.color = Color.rgb(155, 65, 105); c.drawRect(120f, 170f, 1160f, 600f, p)
                p.color = Color.rgb(245, 205, 135)
                for (i in 0..5) c.drawCircle(200f + i * 175f, 205f, 38f, p)
                p.color = Color.rgb(220, 175, 125); c.drawRoundRect(RectF(420f, 410f, 860f, 570f), 24f, 24f, p)
                p.color = Color.rgb(245, 225, 195); c.drawRect(600f, 330f, 680f, 430f, p)
            }
            "library" -> {
                p.color = Color.rgb(115, 75, 55); c.drawRect(180f, 140f, 1100f, 600f, p)
                for (row in 0..2) {
                    p.color = Color.rgb(65, 45, 35); c.drawRect(230f, 245f + row * 115f, 1050f, 265f + row * 115f, p)
                    for (i in 0..9) { p.color = intArrayOf(Color.rgb(190,75,65), Color.rgb(65,125,165), Color.rgb(195,155,65))[i % 3]; c.drawRect(245f + i * 78f, 170f + row * 115f, 300f + i * 78f, 245f + row * 115f, p) }
                }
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
