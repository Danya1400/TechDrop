package com.techdrop.phonedrop

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import kotlin.math.min

class PhoneIllustrationView(context: Context, private val phone: Phone) : View(context) {
    private val colors = intArrayOf(
        Color.rgb(113, 120, 132),
        Color.rgb(69, 82, 102),
        Color.rgb(174, 178, 181),
        Color.rgb(112, 137, 130),
        Color.rgb(171, 146, 132),
        Color.rgb(91, 112, 145),
        Color.rgb(154, 126, 146),
        Color.rgb(193, 184, 164)
    )
    private val shellColor = colors[(phone.id.hashCode() and Int.MAX_VALUE) % colors.size]
    private val isApple = phone.model.startsWith("iPhone")
    private val isPixel = phone.model.startsWith("Google Pixel")
    private val isSamsung = phone.model.startsWith("Samsung")
    private val isXiaomi = phone.model.startsWith("Xiaomi") ||
        phone.model.startsWith("Redmi") || phone.model.startsWith("POCO")
    private val isNothing = phone.model.startsWith("Nothing")
    private val isFoldable = phone.model.contains("Fold", ignoreCase = true) ||
        phone.model.contains("Magic V", ignoreCase = true) ||
        phone.model.contains("X Fold", ignoreCase = true) ||
        phone.model.contains("Find N", ignoreCase = true) ||
        phone.model.contains("Open", ignoreCase = true) ||
        phone.model.contains("Mate X", ignoreCase = true) ||
        phone.model.contains("Pura X", ignoreCase = true) ||
        phone.model.contains("Galaxy W", ignoreCase = true)
    private val isFlip = phone.model.contains("Flip", ignoreCase = true) ||
        phone.model.contains("Razr", ignoreCase = true) ||
        phone.model.contains("Pocket", ignoreCase = true)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f
    }
    private val lensRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(113, 116, 128) }
    private val lensPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(15, 17, 24) }
    private val lensHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(114, 139, 173) }
    private val backGradient = LinearGradient(
        -23f, -53f, 23f, 53f,
        intArrayOf(
            Color.rgb(
                (Color.red(shellColor) + 35).coerceAtMost(255),
                (Color.green(shellColor) + 35).coerceAtMost(255),
                (Color.blue(shellColor) + 35).coerceAtMost(255)
            ),
            shellColor,
            Color.rgb(Color.red(shellColor) / 2, Color.green(shellColor) / 2, Color.blue(shellColor) / 2)
        ),
        null,
        Shader.TileMode.CLAMP
    )
    private val screenGradient = LinearGradient(
        -24f, -58f, 24f, 58f,
        intArrayOf(Color.rgb(27, 35, 54), Color.rgb(68, 87, 118), Color.rgb(31, 31, 43)),
        null,
        Shader.TileMode.CLAMP
    )
    private val reflectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(28, 255, 255, 255)
    }

    init {
        contentDescription = phone.model
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = min(width / 100f, height / 150f)
        if (scale <= 0f) return

        canvas.save()
        canvas.translate((width - 100f * scale) / 2f, (height - 150f * scale) / 2f)
        canvas.scale(scale, scale)

        if (isFlip) {
            drawFlipPhone(canvas)
            canvas.restore()
            return
        }

        fillPaint.color = Color.argb(35, Color.red(shellColor), Color.green(shellColor), Color.blue(shellColor))
        canvas.drawCircle(50f, 76f, 48f, fillPaint)
        fillPaint.color = Color.argb(18, 255, 255, 255)
        canvas.drawOval(RectF(8f, 20f, 92f, 132f), fillPaint)
        fillPaint.color = Color.argb(48, 0, 0, 0)
        fillPaint.setShadowLayer(10f, 0f, 7f, Color.argb(85, 0, 0, 0))
        canvas.drawRoundRect(RectF(12f, 12f, 78f, 139f), 16f, 16f, fillPaint)
        fillPaint.clearShadowLayer()

        drawBackPhone(canvas)
        drawFrontPhone(canvas)
        canvas.restore()
    }

    private fun drawFlipPhone(canvas: Canvas) {
        canvas.save()
        canvas.translate(50f, 77f)
        canvas.rotate(-7f)
        canvas.translate(-50f, -77f)

        fillPaint.shader = null
        fillPaint.setShadowLayer(8f, 0f, 5f, Color.argb(90, 0, 0, 0))
        fillPaint.color = Color.rgb(206, 208, 218)
        canvas.drawRoundRect(RectF(23f, 14f, 77f, 72f), 13f, 13f, fillPaint)
        canvas.drawRoundRect(RectF(23f, 82f, 77f, 140f), 13f, 13f, fillPaint)
        fillPaint.clearShadowLayer()

        fillPaint.shader = backGradient
        canvas.drawRoundRect(RectF(26f, 17f, 74f, 69f), 10f, 10f, fillPaint)
        canvas.drawRoundRect(RectF(26f, 85f, 74f, 137f), 10f, 10f, fillPaint)
        fillPaint.shader = null

        fillPaint.color = Color.rgb(18, 20, 27)
        canvas.drawRoundRect(RectF(29f, 22f, 71f, 64f), 7f, 7f, fillPaint)
        canvas.drawRoundRect(RectF(29f, 90f, 71f, 132f), 7f, 7f, fillPaint)

        fillPaint.shader = screenGradient
        canvas.drawRoundRect(RectF(31f, 24f, 69f, 62f), 5f, 5f, fillPaint)
        canvas.drawRoundRect(RectF(31f, 92f, 69f, 130f), 5f, 5f, fillPaint)
        fillPaint.shader = null

        fillPaint.color = Color.rgb(13, 14, 21)
        canvas.drawCircle(50f, 20f, 1.8f, fillPaint)
        canvas.drawCircle(50f, 94f, 1.8f, fillPaint)

        fillPaint.color = Color.rgb(91, 115, 151)
        canvas.drawRoundRect(RectF(38f, 31f, 62f, 33f), 1f, 1f, fillPaint)
        canvas.drawRoundRect(RectF(38f, 99f, 62f, 101f), 1f, 1f, fillPaint)

        fillPaint.color = Color.rgb(35, 36, 43)
        canvas.drawRoundRect(RectF(18f, 66f, 82f, 89f), 11f, 11f, fillPaint)
        fillPaint.color = Color.rgb(210, 212, 220)
        canvas.drawRoundRect(RectF(21f, 68f, 79f, 86f), 8f, 8f, fillPaint)
        fillPaint.color = Color.rgb(35, 36, 43)
        canvas.drawCircle(22f, 77f, 4f, fillPaint)
        canvas.drawCircle(78f, 77f, 4f, fillPaint)
        fillPaint.color = Color.rgb(210, 212, 220)
        canvas.drawRoundRect(RectF(25f, 69f, 75f, 84f), 6f, 6f, fillPaint)
        fillPaint.color = Color.rgb(151, 154, 166)
        canvas.drawRoundRect(RectF(28f, 71f, 72f, 82f), 5f, 5f, fillPaint)
        fillPaint.color = Color.argb(170, 255, 255, 255)
        canvas.drawRoundRect(RectF(45f, 72f, 55f, 74f), 1f, 1f, fillPaint)

        fillPaint.color = Color.rgb(23, 24, 30)
        canvas.drawRoundRect(RectF(33f, 45f, 67f, 58f), 6f, 6f, fillPaint)
        drawLens(canvas, 40f, 51f, 4f)
        drawLens(canvas, 52f, 51f, 4f)
        fillPaint.color = Color.rgb(239, 213, 162)
        canvas.drawCircle(60f, 51f, 1.7f, fillPaint)

        strokePaint.color = Color.argb(180, 255, 255, 255)
        canvas.drawRoundRect(RectF(26f, 17f, 74f, 69f), 10f, 10f, strokePaint)
        canvas.drawRoundRect(RectF(26f, 85f, 74f, 137f), 10f, 10f, strokePaint)
        canvas.restore()
    }

    private fun drawBackPhone(canvas: Canvas) {
        canvas.save()
        canvas.translate(64f, 78f)
        canvas.rotate(11f)

        fillPaint.shader = null
        fillPaint.color = Color.rgb(214, 214, 224)
        val halfWidth = if (isFoldable) 29f else 25f
        canvas.drawRoundRect(RectF(-halfWidth, -55f, halfWidth, 55f), 11f, 11f, fillPaint)
        fillPaint.shader = backGradient
        canvas.drawRoundRect(RectF(-halfWidth + 2f, -53f, halfWidth - 2f, 53f), 9f, 9f, fillPaint)
        fillPaint.shader = null
        fillPaint.color = Color.argb(42, 255, 255, 255)
        canvas.drawRoundRect(RectF(-halfWidth + 3f, -51f, halfWidth - 3f, -48f), 2f, 2f, fillPaint)
        drawCameraSystem(canvas)
        if (isFoldable) {
            fillPaint.shader = null
            fillPaint.color = Color.argb(220, 18, 19, 25)
            canvas.drawRoundRect(RectF(-1.5f, -50f, 1.5f, 50f), 1.5f, 1.5f, fillPaint)
            strokePaint.color = Color.argb(150, 255, 255, 255)
            canvas.drawLine(4f, -50f, 4f, 50f, strokePaint)
            fillPaint.color = Color.rgb(221, 223, 230)
            canvas.drawRoundRect(RectF(-halfWidth - 5f, -58f, -halfWidth - 2f, 58f), 2f, 2f, fillPaint)
            canvas.drawRoundRect(RectF(halfWidth + 2f, -58f, halfWidth + 5f, 58f), 2f, 2f, fillPaint)
        } else if (isFlip) {
            fillPaint.shader = null
            fillPaint.color = Color.argb(245, 24, 25, 31)
            canvas.drawRoundRect(RectF(-24f, -3f, 24f, 3f), 3f, 3f, fillPaint)
            fillPaint.color = Color.argb(170, 255, 255, 255)
            canvas.drawRoundRect(RectF(-20f, -1f, 20f, 1f), 1f, 1f, fillPaint)
            strokePaint.color = Color.argb(120, 255, 255, 255)
            canvas.drawLine(-22f, -8f, 22f, -8f, strokePaint)

            fillPaint.color = Color.rgb(23, 27, 38)
            canvas.drawRoundRect(RectF(-15f, -34f, 15f, -8f), 5f, 5f, fillPaint)
            fillPaint.color = Color.rgb(83, 112, 154)
            canvas.drawRoundRect(RectF(-12f, -31f, 12f, -11f), 4f, 4f, fillPaint)
            fillPaint.color = Color.rgb(18, 20, 27)
            canvas.drawCircle(0f, 0f, 1.5f, fillPaint)
        }
        strokePaint.color = Color.argb(120, 255, 255, 255)
        canvas.drawRoundRect(RectF(-halfWidth + 2f, -53f, halfWidth - 2f, 53f), 9f, 9f, strokePaint)
        drawSideButtons(canvas, halfWidth)
        canvas.restore()
    }

    private fun drawSideButtons(canvas: Canvas, halfWidth: Float) {
        fillPaint.color = Color.rgb(191, 194, 203)
        canvas.drawRoundRect(RectF(halfWidth - 1f, -26f, halfWidth + 2f, -12f), 1.5f, 1.5f, fillPaint)
        canvas.drawRoundRect(RectF(-halfWidth - 2f, -31f, -halfWidth + 1f, -19f), 1.5f, 1.5f, fillPaint)
        canvas.drawRoundRect(RectF(-halfWidth - 2f, -14f, -halfWidth + 1f, -2f), 1.5f, 1.5f, fillPaint)
    }

    private fun drawCameraSystem(canvas: Canvas) {
        when {
            isApple -> drawAppleCameras(canvas)
            isPixel -> drawPixelCameras(canvas)
            isSamsung -> drawSamsungCameras(canvas)
            isXiaomi -> drawXiaomiCameras(canvas)
            isNothing -> drawNothingCameras(canvas)
            else -> drawGenericCameras(canvas)
        }
    }

    private fun drawAppleCameras(canvas: Canvas) {
        fillPaint.color = Color.rgb(42, 43, 49)
        val isSingleCamera = phone.model.contains("SE") || phone.model.contains("Air")
        val isPro = phone.model.contains("Pro")
        if (isSingleCamera) {
            canvas.drawRoundRect(RectF(-20f, -49f, -5f, -34f), 6f, 6f, fillPaint)
            drawLens(canvas, -12.5f, -41.5f, 5f)
        } else {
            canvas.drawRoundRect(RectF(-20f, -49f, 8f, if (isPro) -20f else -27f), 7f, 7f, fillPaint)
            drawLens(canvas, -13f, -42f, 5f)
            drawLens(canvas, 1f, -42f, 5f)
            if (isPro) {
                drawLens(canvas, -13f, -27f, 5f)
                fillPaint.color = Color.rgb(246, 221, 165)
                canvas.drawCircle(1f, -27f, 2.3f, fillPaint)
            }
        }
    }

    private fun drawPixelCameras(canvas: Canvas) {
        fillPaint.color = Color.rgb(39, 42, 48)
        canvas.drawRoundRect(RectF(-22f, -47f, 22f, -32f), 7f, 7f, fillPaint)
        drawLens(canvas, -14f, -39.5f, 4.5f)
        drawLens(canvas, -2f, -39.5f, 4.5f)
        if (phone.model.contains("Pro")) drawLens(canvas, 9f, -39.5f, 4.2f)
        fillPaint.color = Color.rgb(246, 221, 165)
        canvas.drawCircle(13f, -39.5f, 2.2f, fillPaint)
    }

    private fun drawSamsungCameras(canvas: Canvas) {
        floatArrayOf(-43f, -31f, -19f).forEach { y -> drawLens(canvas, -14f, y, 4.7f) }
        fillPaint.color = Color.rgb(248, 224, 172)
        canvas.drawCircle(0f, -42f, 2.3f, fillPaint)
    }

    private fun drawXiaomiCameras(canvas: Canvas) {
        fillPaint.color = Color.rgb(43, 43, 49)
        canvas.drawRoundRect(RectF(-21f, -50f, 7f, -21f), 8f, 8f, fillPaint)
        drawLens(canvas, -13f, -42f, 5f)
        drawLens(canvas, 0f, -42f, 5f)
        drawLens(canvas, -13f, -28f, 4.4f)
        fillPaint.color = Color.rgb(245, 220, 163)
        canvas.drawCircle(0f, -28f, 2.2f, fillPaint)
    }

    private fun drawNothingCameras(canvas: Canvas) {
        fillPaint.color = Color.argb(115, 218, 223, 229)
        canvas.drawCircle(0f, -37f, 17f, fillPaint)
        drawLens(canvas, -7f, -43f, 5.2f)
        drawLens(canvas, 7f, -30f, 5.2f)
        fillPaint.color = Color.argb(185, 225, 228, 231)
        canvas.drawRoundRect(RectF(-2f, -51f, 2f, -47f), 2f, 2f, fillPaint)
        canvas.drawRoundRect(RectF(13f, -33f, 19f, -29f), 2f, 2f, fillPaint)
    }

    private fun drawGenericCameras(canvas: Canvas) {
        fillPaint.color = Color.rgb(39, 42, 48)
        canvas.drawRoundRect(RectF(-20f, -49f, 1f, -24f), 7f, 7f, fillPaint)
        drawLens(canvas, -13f, -43f, 4.5f)
        drawLens(canvas, -13f, -31f, 4.5f)
        fillPaint.color = Color.rgb(247, 224, 177)
        canvas.drawCircle(-2f, -43f, 2.2f, fillPaint)
    }

    private fun drawLens(canvas: Canvas, x: Float, y: Float, radius: Float) {
        canvas.drawCircle(x, y, radius + 1.4f, lensRimPaint)
        canvas.drawCircle(x, y, radius, lensPaint)
        canvas.drawCircle(x - radius * 0.25f, y - radius * 0.25f, radius * 0.28f, lensHighlight)
    }

    private fun drawFrontPhone(canvas: Canvas) {
        canvas.save()
        canvas.translate(38f, 77f)
        canvas.rotate(-8f)

        fillPaint.shader = null
        fillPaint.color = Color.rgb(205, 207, 220)
        canvas.drawRoundRect(RectF(-27f, -61f, 27f, 61f), 12f, 12f, fillPaint)
        fillPaint.shader = screenGradient
        canvas.drawRoundRect(RectF(-24f, -58f, 24f, 58f), 9f, 9f, fillPaint)
        fillPaint.shader = null

        fillPaint.color = Color.argb(58, 255, 255, 255)
        canvas.drawRoundRect(RectF(-20f, -54f, -14f, 42f), 3f, 3f, fillPaint)
        fillPaint.color = Color.argb(24, 255, 255, 255)
        canvas.drawRoundRect(RectF(15f, -50f, 21f, 48f), 3f, 3f, fillPaint)

        fillPaint.color = Color.argb(100, 95, 122, 161)
        canvas.drawCircle(10f, 25f, 28f, fillPaint)
        fillPaint.color = Color.argb(120, 74, 148, 151)
        canvas.drawCircle(-10f, 42f, 20f, fillPaint)
        canvas.drawRoundRect(RectF(-18f, -43f, 18f, -41f), 1f, 1f, reflectionPaint)
        val screenOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(80, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(-21f, -54f, -17f, 42f), 2f, 2f, screenOutline)
        fillPaint.color = Color.rgb(13, 14, 21)
        if (isApple) {
            canvas.drawRoundRect(RectF(-9f, -55f, 9f, -49f), 4f, 4f, fillPaint)
            fillPaint.color = Color.rgb(215, 216, 228)
            canvas.drawCircle(5f, -52f, 1.3f, fillPaint)
        } else {
            canvas.drawCircle(0f, -53f, 2.2f, fillPaint)
            fillPaint.color = Color.rgb(106, 133, 171)
            canvas.drawCircle(-0.5f, -53.5f, 0.8f, fillPaint)
        }
        fillPaint.color = Color.argb(230, 255, 255, 255)
        canvas.drawRoundRect(RectF(-8f, 49f, 8f, 51f), 2f, 2f, fillPaint)

        strokePaint.color = Color.argb(175, 255, 255, 255)
        canvas.drawRoundRect(RectF(-24f, -58f, 24f, 58f), 9f, 9f, strokePaint)

        if (isFlip) {
            fillPaint.shader = null
            fillPaint.color = Color.argb(255, 24, 25, 31)
            canvas.drawRoundRect(RectF(-25f, -3f, 25f, 3f), 3f, 3f, fillPaint)
            fillPaint.color = Color.argb(180, 255, 255, 255)
            canvas.drawRoundRect(RectF(-21f, -1f, 21f, 1f), 1f, 1f, fillPaint)
        } else if (isFoldable) {
            fillPaint.shader = null
            fillPaint.color = Color.argb(220, 18, 19, 25)
            canvas.drawRoundRect(RectF(-1.5f, -54f, 1.5f, 54f), 1.5f, 1.5f, fillPaint)
            strokePaint.color = Color.argb(150, 255, 255, 255)
            canvas.drawLine(3f, -54f, 3f, 54f, strokePaint)
        }
        canvas.restore()
    }
}
