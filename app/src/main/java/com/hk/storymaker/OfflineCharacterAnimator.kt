package com.hk.storymaker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

/**
 * Offline 2D character animation layer.
 * Builds an eight-pose speaking/gesturing cycle over each scene background.
 */
internal object OfflineCharacterAnimator {
    private const val WIDTH = 1280
    private const val HEIGHT = 720
    private const val POSE_COUNT = 8

    fun renderPoseFrames(context: Context, backgroundUri: Uri, outputDir: File, sceneIndex: Int, visualStyle: String, narration: String): List<Uri> {
        outputDir.mkdirs()
        // Decode very large phone photos at a bounded size to avoid memory spikes.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(backgroundUri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 2560 || bounds.outHeight / sampleSize > 1440) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val source = context.contentResolver.openInputStream(backgroundUri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOptions)
        } ?: throw IllegalStateException("Scene ${sceneIndex + 1} ki image read nahi hui.")
        val frames = mutableListOf<Uri>()
        try {
            for (pose in 0 until POSE_COUNT) {
                val frame = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(frame)
                // Give successive scenes different gentle camera moves:
                // push-in, pull-out, pan-right, and pan-left. This adds shot variety
                // without cropping beyond the background's cover-scaled bounds.
                val zoom = SceneCameraMotion.zoom(sceneIndex, pose, POSE_COUNT)
                val scale = maxOf(WIDTH.toFloat() / source.width, HEIGHT.toFloat() / source.height) * zoom
                val dw = source.width * scale
                val dh = source.height * scale
                val drift = SceneCameraMotion.horizontalDrift(sceneIndex, pose, POSE_COUNT)
                val left = (WIDTH - dw) / 2f - drift
                val top = (HEIGHT - dh) / 2f
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(source, null, RectF(left, top, left + dw, top + dh), paint)
                // Cinematic soft tint and edge vignette.
                canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(48, 8, 14, 30) })
                val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(0f, 0f, 0f, HEIGHT.toFloat(),
                        Color.argb(0, 0, 0, 0), Color.argb(105, 0, 0, 0), Shader.TileMode.CLAMP)
                }
                canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), glow)
                drawCharacter(canvas, pose, sceneIndex, visualStyle, narration)
                val file = File(outputDir, "scene_${sceneIndex + 1}_pose_$pose.jpg")
                try {
                    file.outputStream().use { frame.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                } finally {
                    frame.recycle()
                }
                frames.add(Uri.fromFile(file))
            }
        } finally {
            source.recycle()
        }
        return frames
    }

    /** Creates a short visual cross-dissolve at a scene boundary without changing scene duration. */
    fun blendSceneTransitionFrames(
        context: Context,
        previousFrameUri: Uri,
        currentFrames: List<Uri>,
        outputDir: File,
        sceneIndex: Int
    ): List<Uri> {
        if (currentFrames.isEmpty()) return currentFrames
        val transitionCount = minOf(4, currentFrames.size)
        val previous = context.contentResolver.openInputStream(previousFrameUri)?.use {
            BitmapFactory.decodeStream(it)
        } ?: throw IllegalStateException("Previous scene frame read nahi hua.")
        try {
            val transitionFrames = mutableListOf<Uri>()
            for (index in 0 until transitionCount) {
                val current = context.contentResolver.openInputStream(currentFrames[index])?.use {
                    BitmapFactory.decodeStream(it)
                } ?: throw IllegalStateException("Next scene frame read nahi hua.")
                try {
                    val blended = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
                    try {
                        val canvas = Canvas(blended)
                        canvas.drawBitmap(previous, null, RectF(0f, 0f, current.width.toFloat(), current.height.toFloat()), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                        val progress = (index + 1).toFloat() / transitionCount.toFloat()
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                            alpha = (progress * 255f).toInt().coerceIn(0, 255)
                        }
                        canvas.drawBitmap(current, null, RectF(0f, 0f, current.width.toFloat(), current.height.toFloat()), paint)
                        val file = File(outputDir, "scene_${sceneIndex + 1}_transition_$index.jpg")
                        file.outputStream().use { blended.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                        transitionFrames.add(Uri.fromFile(file))
                    } finally {
                        blended.recycle()
                    }
                } finally {
                    current.recycle()
                }
            }
            return transitionFrames + currentFrames.drop(transitionCount)
        } finally {
            previous.recycle()
        }
    }

    private fun drawCharacter(canvas: Canvas, pose: Int, sceneIndex: Int, visualStyle: String, narration: String) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val phase = pose * (Math.PI.toFloat() / 4f)
        val actionText = narration.lowercase()
        val isSitting = CharacterActionClassifier.isSitting(actionText)
        val isRunning = CharacterActionClassifier.isRunning(actionText)
        val isJumping = CharacterActionClassifier.isJumping(actionText)
        val isDancing = CharacterActionClassifier.isDancing(actionText)
        val isPointing = CharacterActionClassifier.isPointing(actionText)
        val isClapping = CharacterActionClassifier.isClapping(actionText)
        val isPraying = CharacterActionClassifier.isPraying(actionText)
        val isReading = CharacterActionClassifier.isReading(actionText)
        val isWriting = CharacterActionClassifier.isWriting(actionText)
        val isTyping = CharacterActionClassifier.isTyping(actionText)
        val isWalking = !isRunning && !isJumping && CharacterActionClassifier.isWalking(actionText)
        val isWaving = CharacterActionClassifier.isWaving(actionText)
        val isTalking = CharacterActionClassifier.isTalking(actionText)
        val isLooking = CharacterActionClassifier.isLooking(actionText)
        val isHappy = CharacterActionClassifier.isHappy(actionText)
        val isSad = CharacterActionClassifier.isSad(actionText)
        val isAngry = CharacterActionClassifier.isAngry(actionText)
        val isSurprised = CharacterActionClassifier.isSurprised(actionText)
        val bounce = when {
            isSitting -> sin(phase) * 2f
            isJumping -> kotlin.math.abs(sin(phase)) * 42f
            isRunning -> kotlin.math.abs(sin(phase)) * 17f
            isDancing -> sin(phase * 2f) * 22f
            else -> sin(phase) * 7f
        }
        val stride = when {
            isRunning -> cos(phase) * 76f
            isJumping -> cos(phase) * 92f
            isDancing -> sin(phase * 2f) * 38f
            isWalking -> cos(phase) * 42f
            isSitting -> 0f
            else -> cos(phase) * 8f
        }
        val cx = 835f
        val bodyShift = if (isSitting) 38f else 0f
        val headY = 272f + bounce + bodyShift
        val lookShift = if (isLooking) (if (pose < 4) 15f else -15f) else 0f
        val cinematic = visualStyle.contains("Cinematic", ignoreCase = true)
        val skin = if (cinematic) Color.rgb(190, 133, 98) else Color.rgb(214, 157, 116)
        val skinLight = if (cinematic) Color.rgb(232, 181, 142) else Color.rgb(246, 199, 157)
        val jacket = if (cinematic) Color.rgb(32, 49, 72) else Color.rgb(27, 72, 133)
        val jacketLight = if (cinematic) Color.rgb(91, 119, 148) else Color.rgb(65, 139, 218)

        // Chair silhouette gives seated scenes a distinct posture.
        if (isSitting) {
            p.color = Color.rgb(55, 64, 82)
            p.strokeWidth = 18f
            p.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(cx + 112f, 475f, cx + 145f, 650f, p)
            canvas.drawLine(cx - 112f, 575f, cx - 140f, 650f, p)
            canvas.drawRoundRect(RectF(cx - 132f, 545f, cx + 132f, 580f), 14f, 14f, p)
            canvas.drawRoundRect(RectF(cx + 95f, 350f, cx + 130f, 570f), 16f, 16f, p)
        }

        // Soft contact shadow.
        p.color = Color.argb(105, 0, 0, 0)
        canvas.drawOval(RectF(cx - 170f, 650f, cx + 170f, 696f), p)

        // Shoes and animated legs.
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 48f
        p.color = Color.rgb(25, 31, 48)
        val legTop = 515f + bounce + bodyShift
        val legBottom = if (isSitting) 635f else 642f
        if (isSitting) {
            canvas.drawLine(cx - 42f, legTop, cx - 105f, 585f, p)
            canvas.drawLine(cx - 105f, 585f, cx - 120f, 642f, p)
            canvas.drawLine(cx + 42f, legTop, cx + 105f, 585f, p)
            canvas.drawLine(cx + 105f, 585f, cx + 120f, 642f, p)
        } else {
            canvas.drawLine(cx - 42f, legTop, cx - 64f + stride, legBottom, p)
            canvas.drawLine(cx + 42f, legTop, cx + 64f - stride, legBottom, p)
        }
        p.strokeWidth = 24f
        p.color = Color.rgb(18, 22, 32)
        canvas.drawLine(cx - 64f + stride, 642f, cx - 105f + stride, 650f, p)
        canvas.drawLine(cx + 64f - stride, 642f, cx + 105f - stride, 650f, p)

        // Neck behind the jacket.
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(cx - 24f, 350f, cx + 30f, 410f, skinLight, skin, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(RectF(cx - 32f, 340f + bounce + bodyShift, cx + 32f, 414f + bounce + bodyShift), 20f, 20f, p)
        p.shader = null

        // Jacket with a shaded, rounded silhouette.
        p.shader = LinearGradient(cx - 115f, 385f, cx + 125f, 570f,
            jacketLight, jacket, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(RectF(cx - 120f, 378f + bounce + bodyShift, cx + 120f, 570f + bounce + bodyShift), 62f, 62f, p)
        p.shader = null
        p.color = Color.rgb(230, 235, 246)
        val shirt = Path().apply {
            moveTo(cx - 34f, 390f + bounce + bodyShift)
            lineTo(cx, 448f + bounce + bodyShift)
            lineTo(cx + 34f, 390f + bounce + bodyShift)
            lineTo(cx + 18f, 490f + bounce + bodyShift)
            lineTo(cx - 18f, 490f + bounce + bodyShift)
            close()
        }
        canvas.drawPath(shirt, p)
        p.color = Color.rgb(218, 174, 79)
        p.strokeWidth = 7f
        p.style = Paint.Style.STROKE
        canvas.drawLine(cx, 400f + bounce + bodyShift, cx, 548f + bounce + bodyShift, p)
        p.style = Paint.Style.FILL

        // A visible open book marks reading/studying scenes.
        if (isReading) {
            p.style = Paint.Style.FILL
            p.color = Color.rgb(238, 226, 193)
            canvas.drawRoundRect(RectF(cx - 72f, 455f + bounce, cx + 72f, 548f + bounce), 8f, 8f, p)
            p.color = Color.rgb(94, 65, 44)
            p.strokeWidth = 4f
            p.style = Paint.Style.STROKE
            canvas.drawLine(cx, 462f + bounce, cx, 540f + bounce, p)
            canvas.drawLine(cx - 58f, 475f + bounce, cx - 12f, 480f + bounce, p)
            canvas.drawLine(cx + 12f, 480f + bounce, cx + 58f, 475f + bounce, p)
            p.style = Paint.Style.FILL
        }

        // Notebook and pen prop for handwriting scenes.
        if (isWriting) {
            p.style = Paint.Style.FILL
            p.color = Color.rgb(239, 232, 210)
            canvas.drawRoundRect(RectF(cx - 105f, 470f + bounce, cx + 105f, 550f + bounce), 7f, 7f, p)
            p.color = Color.rgb(80, 105, 145)
            p.strokeWidth = 3f
            p.style = Paint.Style.STROKE
            for (line in 0..3) {
                val y = 488f + line * 14f + bounce
                canvas.drawLine(cx - 82f, y, cx + 78f, y, p)
            }
            p.color = Color.rgb(202, 153, 70)
            p.strokeWidth = 8f
            canvas.drawLine(cx + 45f, 450f + bounce, cx + 5f, 520f + bounce, p)
            p.style = Paint.Style.FILL
        }

        // Laptop/tablet prop for typing scenes.
        if (isTyping) {
            p.style = Paint.Style.FILL
            p.color = Color.rgb(42, 48, 62)
            canvas.drawRoundRect(RectF(cx - 125f, 445f + bounce, cx + 125f, 525f + bounce), 12f, 12f, p)
            p.color = Color.rgb(100, 166, 206)
            canvas.drawRoundRect(RectF(cx - 113f, 456f + bounce, cx + 113f, 514f + bounce), 6f, 6f, p)
            p.color = Color.rgb(180, 190, 205)
            canvas.drawRoundRect(RectF(cx - 145f, 526f + bounce, cx + 145f, 545f + bounce), 6f, 6f, p)
            p.color = Color.rgb(65, 73, 89)
            for (key in 0..5) canvas.drawLine(cx - 112f + key * 44f, 533f + bounce, cx - 112f + key * 44f, 538f + bounce, p)
        }

        // Moving arms: one relaxed arm and one expressive speaking gesture.
        val gesture = when {
            isRunning || isJumping -> arrayOf(-0.8f, -1.35f, -0.7f, -1.3f, -0.8f, -1.35f, -0.7f, -1.3f)[pose]
            isWaving -> arrayOf(-1.2f, -1.7f, -2.0f, -1.65f, -1.15f, -1.7f, -2.0f, -1.65f)[pose]
            isPointing -> arrayOf(0.05f, 0.12f, 0.2f, 0.1f, 0.05f, 0.12f, 0.2f, 0.1f)[pose]
            isClapping -> arrayOf(-0.15f, -0.45f, -0.15f, -0.45f, -0.15f, -0.45f, -0.15f, -0.45f)[pose]
            isPraying -> -1.1f
            isWriting -> -0.7f
            isReading -> -0.85f
            isDancing -> arrayOf(-0.5f, -1.2f, -1.8f, -1.0f, -0.4f, -1.4f, -1.9f, -0.9f)[pose]
            isTalking -> arrayOf(-0.25f, -0.8f, -1.35f, -1.0f, -0.3f, -0.9f, -1.4f, -0.8f)[pose]
            isSitting -> arrayOf(-0.1f, -0.25f, -0.4f, -0.2f, -0.1f, -0.35f, -0.2f, -0.1f)[pose]
            isWalking -> arrayOf(-0.5f, -0.9f, -0.4f, -0.8f, -0.5f, -0.9f, -0.4f, -0.8f)[pose]
            else -> arrayOf(-0.25f, -0.72f, -1.12f, -1.42f, -1.05f, -0.55f, -0.15f, -0.65f)[pose]
        }
        val shoulderY = 425f + bounce + bodyShift
        val leftShoulder = cx - 105f
        val rightShoulder = cx + 105f
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = 43f
        p.color = jacket
        val clapGap = if (isClapping) 12f + kotlin.math.abs(sin(phase * 2f)) * 30f else 55f
        val leftHandX = when { isRunning -> leftShoulder - 75f * cos(gesture + 1.2f); isWaving -> leftShoulder - 18f; isClapping -> cx - clapGap; isPraying -> cx - 34f; isReading -> cx - 62f; isWriting -> cx - 48f; isTyping -> cx - 70f; else -> leftShoulder - 55f }
        val leftHandY = when { isRunning -> shoulderY + 85f * sin(gesture + 1.2f); isWaving -> shoulderY - 115f + sin(phase) * 22f; isClapping -> shoulderY + 28f; isPraying -> shoulderY - 105f; isReading -> 520f + bounce; isWriting -> 515f + bounce; isTyping -> 520f + bounce; else -> 520f + bounce }
        canvas.drawLine(leftShoulder, shoulderY, leftHandX, leftHandY, p)
        val elbowX = if (isPraying) cx + 62f else if (isReading || isWriting || isTyping) cx + 80f else rightShoulder + 65f * cos(gesture + 0.35f)
        val elbowY = if (isPraying) shoulderY - 48f else if (isReading || isWriting) shoulderY + 90f else shoulderY + 65f * sin(gesture + 0.35f)
        val handX = when { isClapping -> cx + clapGap; isPraying -> cx + 34f; isReading -> cx + 62f; isWriting -> cx + 48f; isTyping -> cx + 70f; else -> elbowX + 88f * cos(gesture) }
        val handY = when { isClapping -> shoulderY + 28f; isPraying -> shoulderY - 105f; isReading -> 520f + bounce; isWriting -> 515f + bounce; isTyping -> 520f + bounce; else -> elbowY + 88f * sin(gesture) }
        canvas.drawLine(rightShoulder, shoulderY, elbowX, elbowY, p)
        canvas.drawLine(elbowX, elbowY, handX, handY, p)
        p.style = Paint.Style.FILL
        p.color = skin
        canvas.drawCircle(leftHandX, leftHandY, 23f, p)
        canvas.drawCircle(handX, handY, 24f, p)
        // Small fingers make the raised hand read as a gesture.
        p.strokeWidth = 8f
        p.strokeCap = Paint.Cap.ROUND
        p.color = skinLight
        for (finger in -1..1) {
            canvas.drawLine(handX + finger * 8f, handY - 8f,
                handX + finger * 12f, handY - 30f - (if (finger == 0) 8f else 0f), p)
        }

        // Face and all facial details move together when looking aside.
        val faceX = lookShift
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(cx - 85f, headY - 75f, cx + 80f, headY + 100f,
            skinLight, skin, Shader.TileMode.CLAMP)
        canvas.drawOval(RectF(cx - 83f + lookShift, headY - 92f, cx + 83f + lookShift, headY + 92f), p)
        p.shader = null
        p.color = Color.argb(38, 160, 70, 55)
        canvas.drawOval(RectF(cx - 67f + faceX, headY + 22f, cx - 36f + faceX, headY + 43f), p)
        canvas.drawOval(RectF(cx + 36f + faceX, headY + 22f, cx + 67f + faceX, headY + 43f), p)

        // Styled hair and side locks.
        p.color = Color.rgb(35, 27, 26)
        val hair = Path().apply {
            moveTo(cx - 82f + faceX, headY - 18f)
            cubicTo(cx - 102f + faceX, headY - 115f, cx + 25f + faceX, headY - 128f, cx + 82f + faceX, headY - 48f)
            lineTo(cx + 78f + faceX, headY - 12f)
            cubicTo(cx + 35f + faceX, headY - 48f, cx - 8f + faceX, headY - 55f, cx - 82f + faceX, headY - 18f)
            close()
        }
        canvas.drawPath(hair, p)
        canvas.drawOval(RectF(cx - 84f + faceX, headY - 36f, cx - 66f + faceX, headY + 30f), p)
        canvas.drawOval(RectF(cx + 66f + faceX, headY - 38f, cx + 84f + faceX, headY + 28f), p)

        // Blinking eyes and eyebrows.
        p.color = Color.rgb(48, 35, 30)
        p.strokeWidth = 7f
        p.strokeCap = Paint.Cap.ROUND
        val blink = pose == 3
        if (blink) {
            canvas.drawLine(cx - 40f + faceX, headY + 1f, cx - 20f + faceX, headY + 1f, p)
            canvas.drawLine(cx + 20f + faceX, headY + 1f, cx + 40f + faceX, headY + 1f, p)
        } else {
            canvas.drawOval(RectF(cx - 42f + lookShift, headY - 8f, cx - 20f + lookShift, headY + 18f), p)
            canvas.drawOval(RectF(cx + 20f + lookShift, headY - 8f, cx + 42f + lookShift, headY + 18f), p)
            p.color = Color.WHITE
            canvas.drawCircle(cx - 32f + faceX, headY + 1f, 4f, p)
            canvas.drawCircle(cx + 30f + faceX, headY + 1f, 4f, p)
        }
        p.color = Color.rgb(55, 34, 29)
        p.strokeWidth = 8f
        val browTilt = if (isAngry) 12f else if (isSad) -9f else if (isSurprised) -13f else 0f
        canvas.drawLine(cx - 48f + faceX, headY - 18f + browTilt, cx - 18f + faceX, headY - 22f, p)
        canvas.drawLine(cx + 18f + faceX, headY - 22f, cx + 48f + faceX, headY - 18f + browTilt, p)

        // Keep the mouth closed for non-speaking actions; animate only when
        // the scene narration explicitly describes dialogue (visual cue, not audio lip-sync).
        p.style = Paint.Style.FILL
        p.color = Color.rgb(112, 42, 43)
        if (isSurprised) {
            canvas.drawOval(RectF(cx - 12f + faceX, headY + 38f, cx + 12f + faceX, headY + 67f), p)
        } else if (isSad) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = 6f
            canvas.drawArc(RectF(cx - 22f + faceX, headY + 48f, cx + 22f + faceX, headY + 75f), 190f, 160f, false, p)
        } else if (isHappy) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = 7f
            canvas.drawArc(RectF(cx - 28f + faceX, headY + 30f, cx + 28f + faceX, headY + 70f), 15f, 150f, false, p)
        } else if (isTalking) {
            // A varied eight-frame dialogue mouth cycle. The export repeats these
            // poses at 10 fps, giving speech scenes more than a simple open/closed jaw.
            when (pose % 8) {
                1, 5 -> canvas.drawOval(
                    RectF(cx - 11f + faceX, headY + 41f, cx + 11f + faceX, headY + 57f), p
                )
                2, 6 -> canvas.drawOval(
                    RectF(cx - 17f + faceX, headY + 37f, cx + 17f + faceX, headY + 64f), p
                )
                3 -> canvas.drawOval(
                    RectF(cx - 12f + faceX, headY + 39f, cx + 12f + faceX, headY + 64f), p
                )
                else -> {
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = 5f
                    canvas.drawArc(
                        RectF(cx - 18f + faceX, headY + 42f, cx + 18f + faceX, headY + 59f),
                        10f, 160f, false, p
                    )
                }
            }
        } else {
            p.style = Paint.Style.STROKE
            p.strokeWidth = 5f
            canvas.drawArc(RectF(cx - 18f + faceX, headY + 42f, cx + 18f + faceX, headY + 59f), 10f, 160f, false, p)
        }
        p.shader = null
    }
}
