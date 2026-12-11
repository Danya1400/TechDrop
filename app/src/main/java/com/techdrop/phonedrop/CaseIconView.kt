package com.techdrop.phonedrop

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import kotlin.math.min

class CaseIconView(
    context: Context,
    private val seed: String,
    private val accentColor: Int
) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()

    init {
        contentDescription = "Иллюстрация кейса"
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = min(width / 100f, height / 100f)
        if (scale <= 0f) return

        canvas.save()
        canvas.translate((width - 100f * scale) / 2f, (height - 100f * scale) / 2f)
        canvas.scale(scale, scale)

        paint.shader = LinearGradient(
            12f, 10f, 86f, 90f,
            intArrayOf(Color.argb(120, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)), Color.rgb(32, 29, 39)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(50f, 50f, 47f, paint)
        paint.shader = null
        paint.color = Color.argb(35, 255, 255, 255)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.5f
        canvas.drawCircle(50f, 50f, 43f, paint)
        paint.style = Paint.Style.FILL

        paint.color = Color.argb(80, 0, 0, 0)
        canvas.drawOval(RectF(16f, 72f, 87f, 89f), paint)

        paint.shader = LinearGradient(
            16f, 38f, 84f, 78f,
            intArrayOf(accentColor, darken(accentColor)),
            null,
            Shader.TileMode.CLAMP
        )
        path.reset()
        path.moveTo(16f, 36f)
        path.lineTo(50f, 49f)
        path.lineTo(50f, 82f)
        path.lineTo(16f, 67f)
        path.close()
        canvas.drawPath(path, paint)

        paint.shader = LinearGradient(
            50f, 36f, 84f, 80f,
            intArrayOf(darken(accentColor), Color.rgb(35, 32, 43)),
            null,
            Shader.TileMode.CLAMP
        )
        path.reset()
        path.moveTo(50f, 49f)
        path.lineTo(84f, 36f)
        path.lineTo(84f, 67f)
        path.lineTo(50f, 82f)
        path.close()
        canvas.drawPath(path, paint)

        paint.shader = LinearGradient(
            18f, 22f, 82f, 50f,
            intArrayOf(Color.rgb(245, 241, 255), accentColor),
            null,
            Shader.TileMode.CLAMP
        )
        path.reset()
        path.moveTo(16f, 36f)
        path.lineTo(50f, 20f)
        path.lineTo(84f, 36f)
        path.lineTo(50f, 50f)
        path.close()
        canvas.drawPath(path, paint)
        paint.shader = null

        paint.color = Color.argb(155, 255, 255, 255)
        canvas.drawLine(50f, 21f, 50f, 49f, paint.apply { strokeWidth = 2.2f })
        canvas.drawLine(18f, 36f, 50f, 49f, paint)
        canvas.drawLine(82f, 36f, 50f, 49f, paint)
        paint.strokeWidth = 1f
        paint.color = Color.argb(90, 255, 255, 255)
        canvas.drawLine(21f, 42f, 21f, 65f, paint)
        canvas.drawLine(79f, 42f, 79f, 65f, paint)

        paint.color = Color.argb(225, 255, 255, 255)
        val emblem = seed.hashCode().and(Int.MAX_VALUE) % 3
        when (emblem) {
            0 -> {
                canvas.drawCircle(34f, 54f, 5f, paint)
                canvas.drawCircle(34f, 54f, 2f, paint.apply { color = accentColor })
            }
            1 -> {
                path.reset()
                path.moveTo(33f, 48f)
                path.lineTo(39f, 54f)
                path.lineTo(33f, 60f)
                path.lineTo(27f, 54f)
                path.close()
                canvas.drawPath(path, paint)
            }
            else -> {
                canvas.drawRoundRect(RectF(29f, 49f, 38f, 59f), 2f, 2f, paint)
                paint.color = Color.argb(200, 255, 255, 255)
                canvas.drawLine(31f, 52f, 36f, 52f, paint.apply { strokeWidth = 1.3f })
                canvas.drawLine(31f, 55f, 35f, 55f, paint)
            }
        }

        paint.color = Color.argb(225, 255, 255, 255)
        canvas.drawCircle(76f, 22f, 1.7f, paint)
        canvas.drawCircle(22f, 19f, 1f, paint)
        canvas.drawLine(75f, 16f, 75f, 28f, paint.apply { strokeWidth = 1f })
        canvas.drawLine(69f, 22f, 81f, 22f, paint)
        canvas.restore()
    }

    private fun darken(color: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[2] *= 0.55f
        return Color.HSVToColor(hsv)
    }
}
