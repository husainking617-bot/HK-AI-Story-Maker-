package com.hk.storymaker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

/**
 * Offline 2D motion layer. Creates four reusable character poses over each
 * user-selected scene background; the MP4 exporter sequences these frames.
 */
internal object OfflineCharacterAnimator {
    private const val WIDTH = 1280
    private const val HEIGHT = 720

    fun renderPoseFrames(context: Context, backgroundUri: Uri, outputDir: File, sceneIndex: Int): List<Uri> {
        outputDir.mkdirs()
        val source = context.contentResolver.openInputStream(backgroundUri)?.use {
            BitmapFactory.decodeStream(it)
        } ?: throw IllegalStateException("Scene ${sceneIndex + 1} ki image read nahi hui.")
        val frames = mutableListOf<Uri>()
        try {
            for (pose in 0 until 4) {
                val frame = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(frame)
                val scale = maxOf(WIDTH.toFloat() / source.width, HEIGHT.toFloat() / source.height)
                val dw = source.width * scale
                val dh = source.height * scale
                val left = (WIDTH - dw) / 2f
                val top = (HEIGHT - dh) / 2f
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(source, null, RectF(left, top, left + dw, top + dh), paint)
                canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 0, 0, 0) })
                drawCharacter(canvas, pose)
                val file = File(outputDir, "scene_${sceneIndex + 1}_pose_$pose.png")
                file.outputStream().use { frame.compress(Bitmap.CompressFormat.PNG, 92, it) }
                frame.recycle()
                frames.add(Uri.fromFile(file))
            }
        } finally {
            source.recycle()
        }
        return frames
    }

    private fun drawCharacter(canvas: Canvas, pose: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val bounce = if (pose == 1 || pose == 3) -12f else 0f
        val cx = 640f
        val headY = 315f + bounce
        // Soft ground shadow.
        p.color = Color.argb(110, 0, 0, 0)
        canvas.drawOval(RectF(455f, 650f, 825f, 700f), p)
        // Legs with changing stride.
        p.color = Color.rgb(28, 42, 76); p.strokeWidth = 42f; p.strokeCap = Paint.Cap.ROUND
        val stride = if (pose % 2 == 0) 28f else -28f
        canvas.drawLine(cx - 48f, 535f + bounce, cx - 75f + stride, 650f, p)
        canvas.drawLine(cx + 48f, 535f + bounce, cx + 75f - stride, 650f, p)
        // Body and neck.
        p.style = Paint.Style.FILL; p.color = Color.rgb(35, 112, 205)
        canvas.drawRoundRect(RectF(535f, 390f + bounce, 745f, 565f + bounce), 58f, 58f, p)
        p.color = Color.rgb(224, 170, 125)
        canvas.drawRoundRect(RectF(610f, 360f + bounce, 670f, 420f + bounce), 18f, 18f, p)
        // Arms move between four poses.
        p.style = Paint.Style.STROKE; p.strokeWidth = 34f; p.strokeCap = Paint.Cap.ROUND
        p.color = Color.rgb(35, 112, 205)
        val armAngles = arrayOf(-0.55f, -1.25f, -0.25f, -1.05f)
        val a = armAngles[pose]
        val leftX = cx - 92f
        val rightX = cx + 92f
        canvas.drawLine(leftX, 425f + bounce, leftX - 90f, 505f + bounce, p)
        val handX = rightX + 130f * cos(a)
        val handY = 425f + bounce + 130f * sin(a)
        canvas.drawLine(rightX, 425f + bounce, handX, handY, p)
        p.style = Paint.Style.FILL; p.color = Color.rgb(224, 170, 125)
        canvas.drawCircle(leftX - 90f, 505f + bounce, 23f, p)
        canvas.drawCircle(handX, handY, 23f, p)
        // Head, hair, eyes and smile.
        p.color = Color.rgb(224, 170, 125)
        canvas.drawCircle(cx, headY, 93f, p)
        p.color = Color.rgb(42, 30, 27)
        canvas.drawArc(RectF(cx - 96f, headY - 103f, cx + 96f, headY + 28f), 180f, 180f, true, p)
        p.color = Color.rgb(35, 27, 25)
        canvas.drawCircle(cx - 32f, headY + 2f, 8f, p)
        canvas.drawCircle(cx + 32f, headY + 2f, 8f, p)
        p.color = Color.rgb(120, 48, 42); p.style = Paint.Style.STROKE; p.strokeWidth = 7f
        canvas.drawArc(RectF(cx - 28f, headY + 18f, cx + 28f, headY + 60f), 15f, 150f, false, p)
    }
}
