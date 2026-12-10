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
        Color.rgb(126, 91, 220),
        Color.rgb(48, 147, 177),
        Color.rgb(210, 105, 126),
        Color.rgb(77, 158, 125),
        Color.rgb(206, 145, 72),
        Color.rgb(91, 116, 190)
    )
    private val shellColor = colors[Math.floorMod(phone.id.hashCode(), colors.size)]
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.4f
    }
    private val lensPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 21, 28) }
    private val lensHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(114, 139, 173) }
    private val screenGradient = LinearGradient(
        -24f, -58f, 24f, 58f,
        intArrayOf(Color.rgb(41, 47, 76), shellColor, Color.rgb(28, 23, 45)),
        null,
        Shader.TileMode.CLAMP
    )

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

        fillPaint.color = Color.argb(35, Color.red(shellColor), Color.green(shellColor), Color.blue(shellColor))
        canvas.drawCircle(50f, 76f, 48f, fillPaint)

        drawBackPhone(canvas)
        drawFrontPhone(canvas)
        canvas.restore()
    }

    private fun drawBackPhone(canvas: Canvas) {
        canvas.save()
        canvas.translate(64f, 78f)
        canvas.rotate(11f)

        fillPaint.shader = null
        fillPaint.color = Color.rgb(214, 214, 224)
        canvas.drawRoundRect(RectF(-25f, -55f, 25f, 55f), 11f, 11f, fillPaint)
        fillPaint.color = shellColor
        canvas.drawRoundRect(RectF(-23f, -53f, 23f, 53f), 9f, 9f, fillPaint)

        fillPaint.color = Color.argb(110, 0, 0, 0)
        canvas.drawRoundRect(RectF(-20f, -49f, 1f, -25f), 7f, 7f, fillPaint)
        floatArrayOf(-43f, -35f, -27f).forEach { y ->
            canvas.drawCircle(-14f, y, 4.1f, lensPaint)
            canvas.drawCircle(-15f, y - 1f, 1.2f, lensHighlight)
        }
        fillPaint.color = Color.rgb(255, 227, 155)
        canvas.drawCircle(-3f, -43f, 2.2f, fillPaint)

        strokePaint.color = Color.argb(120, 255, 255, 255)
        canvas.drawRoundRect(RectF(-23f, -53f, 23f, 53f), 9f, 9f, strokePaint)
        canvas.restore()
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

        fillPaint.color = Color.argb(90, 211, 199, 255)
        canvas.drawCircle(10f, 24f, 25f, fillPaint)
        fillPaint.color = Color.argb(105, 94, 209, 207)
        canvas.drawCircle(-10f, 40f, 17f, fillPaint)
        fillPaint.color = Color.rgb(13, 14, 21)
        canvas.drawRoundRect(RectF(-9f, -55f, 9f, -49f), 4f, 4f, fillPaint)
        fillPaint.color = Color.rgb(215, 216, 228)
        canvas.drawCircle(5f, -52f, 1.3f, fillPaint)
        fillPaint.color = Color.argb(230, 255, 255, 255)
        canvas.drawRoundRect(RectF(-8f, 49f, 8f, 51f), 2f, 2f, fillPaint)

        strokePaint.color = Color.argb(175, 255, 255, 255)
        canvas.drawRoundRect(RectF(-24f, -58f, 24f, 58f), 9f, 9f, strokePaint)
        canvas.restore()
    }
}
