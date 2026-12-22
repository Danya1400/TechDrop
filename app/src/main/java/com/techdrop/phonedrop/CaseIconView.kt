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

        paint.setShadowLayer(7f, 0f, 5f, Color.argb(120, 0, 0, 0))
        paint.color = Color.argb(18, 255, 255, 255)
        canvas.drawCircle(50f, 50f, 46f, paint)
        paint.clearShadowLayer()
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

        drawCaseHardware(canvas)
        drawCaseEmblem(canvas)

        paint.color = Color.argb(225, 255, 255, 255)
        canvas.drawCircle(76f, 22f, 1.7f, paint)
        canvas.drawCircle(22f, 19f, 1f, paint)
        canvas.drawLine(75f, 16f, 75f, 28f, paint.apply { strokeWidth = 1f })
        canvas.drawLine(69f, 22f, 81f, 22f, paint)
        canvas.restore()
    }

    private fun drawCaseHardware(canvas: Canvas) {
        paint.shader = null
        paint.style = Paint.Style.STROKE

        // Molded handle and its anchor blocks.
        paint.color = Color.argb(210, 255, 255, 255)
        paint.strokeWidth = 2.4f
        val handle = RectF(39f, 18f, 61f, 32f)
        canvas.drawRoundRect(handle, 7f, 7f, paint)
        canvas.drawLine(39f, 29f, 39f, 36f, paint.apply { strokeWidth = 3f })
        canvas.drawLine(61f, 29f, 61f, 36f, paint)

        paint.style = Paint.Style.FILL
        paint.color = darken(accentColor)
        canvas.drawRoundRect(RectF(36f, 31f, 43f, 38f), 2f, 2f, paint)
        canvas.drawRoundRect(RectF(57f, 31f, 64f, 38f), 2f, 2f, paint)

        // Edge rails make the low-profile box read as a solid, reinforced case.
        paint.color = Color.argb(130, 255, 255, 255)
        canvas.drawRoundRect(RectF(14f, 38f, 18f, 69f), 2f, 2f, paint)
        canvas.drawRoundRect(RectF(82f, 38f, 86f, 69f), 2f, 2f, paint)
        canvas.drawLine(18f, 68f, 50f, 84f, paint.apply { strokeWidth = 1.2f })
        canvas.drawLine(82f, 68f, 50f, 84f, paint)

        // Front latches and four visible corner rivets.
        paint.shader = LinearGradient(
            42f, 64f, 58f, 72f,
            intArrayOf(Color.rgb(238, 238, 245), darken(accentColor)),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(RectF(43f, 62f, 57f, 69f), 3f, 3f, paint)
        paint.shader = null
        paint.color = Color.argb(220, 25, 23, 31)
        canvas.drawRoundRect(RectF(47f, 64f, 53f, 67f), 1.2f, 1.2f, paint)

        paint.color = Color.argb(180, 255, 255, 255)
        canvas.drawCircle(20f, 48f, 1f, paint)
        canvas.drawCircle(80f, 48f, 1f, paint)
        canvas.drawCircle(20f, 64f, 1f, paint)
        canvas.drawCircle(80f, 64f, 1f, paint)

        // Accent reflection on the upper-left lid.
        paint.color = Color.argb(55, 255, 255, 255)
        path.reset()
        path.moveTo(20f, 34f)
        path.lineTo(48f, 21f)
        path.lineTo(44f, 29f)
        path.lineTo(21f, 40f)
        path.close()
        canvas.drawPath(path, paint)
    }

    private fun drawCaseEmblem(canvas: Canvas) {
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.strokeWidth = 1.7f
        paint.color = Color.argb(235, 255, 255, 255)
        when (seed) {
            "pocket" -> {
                canvas.drawCircle(31f, 53f, 4f, paint)
                canvas.drawCircle(37f, 56f, 4f, paint)
                paint.color = darken(accentColor)
                canvas.drawCircle(31f, 53f, 1.7f, paint)
                canvas.drawCircle(37f, 56f, 1.7f, paint)
            }
            "red-tag" -> {
                path.reset()
                path.moveTo(28f, 48f)
                path.lineTo(40f, 51f)
                path.lineTo(38f, 61f)
                path.lineTo(27f, 57f)
                path.close()
                canvas.drawPath(path, paint)
                paint.color = darken(accentColor)
                canvas.drawCircle(31f, 52f, 1.2f, paint)
            }
            "student" -> {
                canvas.drawRoundRect(RectF(28f, 49f, 40f, 61f), 3f, 3f, paint)
                paint.color = darken(accentColor)
                canvas.drawRoundRect(RectF(30f, 53f, 38f, 59f), 2f, 2f, paint)
                paint.color = Color.WHITE
                canvas.drawArc(RectF(31f, 46f, 37f, 53f), 180f, 180f, false, paint.apply {
                    style = Paint.Style.STROKE
                })
                paint.style = Paint.Style.FILL
            }
            "battery" -> {
                canvas.drawRoundRect(RectF(28f, 48f, 39f, 61f), 2f, 2f, paint)
                canvas.drawRect(31f, 46f, 36f, 48f, paint)
                path.reset()
                path.moveTo(34f, 50f)
                path.lineTo(31f, 55f)
                path.lineTo(34f, 55f)
                path.lineTo(32f, 59f)
                path.lineTo(37f, 53f)
                path.lineTo(34f, 53f)
                path.close()
                paint.color = darken(accentColor)
                canvas.drawPath(path, paint)
            }
            "colors" -> {
                canvas.drawCircle(29f, 52f, 3.2f, paint)
                paint.color = darken(accentColor)
                canvas.drawCircle(36f, 52f, 3.2f, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(33f, 58f, 3.2f, paint)
            }
            "first-photo" -> {
                canvas.drawRoundRect(RectF(27f, 50f, 41f, 60f), 2f, 2f, paint)
                canvas.drawRoundRect(RectF(30f, 48f, 35f, 51f), 1f, 1f, paint)
                paint.color = darken(accentColor)
                canvas.drawCircle(34f, 55f, 3.2f, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(34f, 55f, 1.5f, paint)
            }
            "turbo" -> {
                path.reset()
                path.moveTo(35f, 47f)
                path.lineTo(28f, 56f)
                path.lineTo(33f, 56f)
                path.lineTo(30f, 62f)
                path.lineTo(40f, 52f)
                path.lineTo(35f, 52f)
                path.close()
                canvas.drawPath(path, paint)
            }
            "pixel" -> {
                canvas.drawRect(28f, 49f, 33f, 54f, paint)
                canvas.drawRect(35f, 49f, 40f, 54f, paint)
                canvas.drawRect(31f, 56f, 36f, 61f, paint)
                paint.color = darken(accentColor)
                canvas.drawRect(35f, 56f, 40f, 61f, paint)
            }
            "apple" -> {
                path.reset()
                path.moveTo(34f, 51f)
                path.cubicTo(28f, 47f, 26f, 55f, 30f, 60f)
                path.cubicTo(33f, 64f, 35f, 59f, 38f, 61f)
                path.cubicTo(44f, 54f, 39f, 48f, 34f, 51f)
                path.close()
                canvas.drawPath(path, paint)
                path.reset()
                path.moveTo(34f, 50f)
                path.cubicTo(34f, 46f, 39f, 46f, 39f, 49f)
                path.cubicTo(37f, 51f, 35f, 51f, 34f, 50f)
                canvas.drawPath(path, paint)
            }
            "night" -> {
                canvas.drawCircle(34f, 54f, 7f, paint)
                paint.color = darken(accentColor)
                canvas.drawCircle(38f, 51f, 6f, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(27f, 49f, 1f, paint)
                canvas.drawCircle(40f, 60f, 1f, paint)
            }
            "fold" -> {
                canvas.drawRoundRect(RectF(27f, 48f, 33f, 61f), 2f, 2f, paint)
                canvas.drawRoundRect(RectF(35f, 48f, 41f, 61f), 2f, 2f, paint)
                canvas.drawLine(34f, 49f, 34f, 60f, paint.apply { strokeWidth = 1.2f })
            }
            "portrait" -> {
                canvas.drawCircle(34f, 51f, 3.2f, paint)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                canvas.drawArc(RectF(28f, 53f, 40f, 65f), 200f, 140f, false, paint)
                paint.style = Paint.Style.FILL
            }
            "neon" -> {
                path.reset()
                path.moveTo(34f, 47f)
                path.lineTo(41f, 54f)
                path.lineTo(34f, 62f)
                path.lineTo(27f, 54f)
                path.close()
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                canvas.drawPath(path, paint)
                canvas.drawCircle(34f, 54f, 2f, paint.apply { style = Paint.Style.FILL })
            }
            "titanium" -> {
                path.reset()
                path.moveTo(34f, 47f)
                path.lineTo(41f, 54f)
                path.lineTo(34f, 62f)
                path.lineTo(27f, 54f)
                path.close()
                canvas.drawPath(path, paint)
                paint.color = darken(accentColor)
                path.reset()
                path.moveTo(34f, 49f)
                path.lineTo(34f, 60f)
                path.lineTo(39f, 54f)
                path.close()
                canvas.drawPath(path, paint)
            }
            "gold" -> {
                path.reset()
                path.moveTo(27f, 50f)
                path.lineTo(30f, 56f)
                path.lineTo(34f, 50f)
                path.lineTo(38f, 56f)
                path.lineTo(41f, 50f)
                path.lineTo(39f, 61f)
                path.lineTo(29f, 61f)
                path.close()
                canvas.drawPath(path, paint)
            }
            "shield" -> {
                path.reset()
                path.moveTo(34f, 47f)
                path.lineTo(41f, 50f)
                path.lineTo(40f, 57f)
                path.lineTo(34f, 63f)
                path.lineTo(28f, 57f)
                path.lineTo(27f, 50f)
                path.close()
                canvas.drawPath(path, paint)
            }
            "orbit" -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                canvas.drawOval(RectF(26f, 50f, 42f, 58f), paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(34f, 54f, 3.5f, paint)
            }
            "lion" -> {
                canvas.drawCircle(34f, 54f, 7f, paint)
                paint.color = darken(accentColor)
                canvas.drawCircle(34f, 54f, 4.5f, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(32f, 53f, 0.8f, paint)
                canvas.drawCircle(36f, 53f, 0.8f, paint)
                canvas.drawCircle(34f, 56f, 1.2f, paint)
            }
            "black-hole" -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.5f
                canvas.drawOval(RectF(27f, 51f, 41f, 58f), paint)
                canvas.drawOval(RectF(30f, 48f, 38f, 61f), paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(34f, 54f, 2.5f, paint)
            }
            "techdrop-legend" -> {
                path.reset()
                for (point in 0 until 10) {
                    val angle = Math.PI * point / 5.0 - Math.PI / 2.0
                    val radius = if (point % 2 == 0) 8f else 3.6f
                    val x = 34f + kotlin.math.cos(angle).toFloat() * radius
                    val y = 54f + kotlin.math.sin(angle).toFloat() * radius
                    if (point == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                path.close()
                canvas.drawPath(path, paint)
            }
            "starter-free" -> {
                canvas.drawLine(34f, 47f, 34f, 61f, paint.apply { strokeWidth = 2.2f })
                canvas.drawLine(27f, 54f, 41f, 54f, paint)
                paint.color = darken(accentColor)
                canvas.drawCircle(34f, 54f, 3f, paint)
            }
            "retro" -> {
                canvas.drawRoundRect(RectF(27f, 49f, 41f, 61f), 3f, 3f, paint)
                paint.style = Paint.Style.STROKE
                canvas.drawCircle(34f, 55f, 3f, paint.apply { strokeWidth = 1.4f })
                paint.style = Paint.Style.FILL
            }
            "gamer" -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                canvas.drawLine(28f, 61f, 40f, 49f, paint)
                canvas.drawLine(28f, 49f, 40f, 61f, paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(34f, 55f, 2.8f, paint)
            }
            "camera-pro" -> {
                canvas.drawRoundRect(RectF(26f, 50f, 42f, 61f), 3f, 3f, paint)
                paint.color = darken(accentColor)
                canvas.drawCircle(34f, 55f, 4f, paint)
                paint.color = Color.WHITE
                canvas.drawCircle(34f, 55f, 1.8f, paint)
            }
            "compact" -> {
                canvas.drawRoundRect(RectF(30f, 47f, 38f, 63f), 3f, 3f, paint)
                paint.color = darken(accentColor)
                canvas.drawRoundRect(RectF(32f, 51f, 36f, 59f), 1f, 1f, paint)
            }
            "ultrafold", "flip-night" -> {
                canvas.drawRoundRect(RectF(27f, 47f, 33f, 62f), 2f, 2f, paint)
                canvas.drawRoundRect(RectF(35f, 47f, 41f, 62f), 2f, 2f, paint)
                paint.color = darken(accentColor)
                canvas.drawRect(33f, 48f, 35f, 61f, paint)
            }
            "samsung" -> {
                path.reset()
                path.moveTo(34f, 47f)
                path.lineTo(41f, 54f)
                path.lineTo(34f, 62f)
                path.lineTo(27f, 54f)
                path.close()
                canvas.drawPath(path, paint)
                paint.color = darken(accentColor)
                canvas.drawCircle(34f, 54f, 2.2f, paint)
            }
            "nothing-lab" -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                canvas.drawCircle(34f, 54f, 7f, paint)
                paint.style = Paint.Style.FILL
                canvas.drawCircle(30f, 51f, 1.2f, paint)
                canvas.drawCircle(38f, 57f, 1.2f, paint)
            }
            else -> {
                canvas.drawCircle(34f, 54f, 6f, paint)
                paint.color = darken(accentColor)
                canvas.drawCircle(34f, 54f, 2.5f, paint)
            }
        }
        paint.style = Paint.Style.FILL
    }

    private fun darken(color: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(color, hsv)
        hsv[2] *= 0.55f
        return Color.HSVToColor(hsv)
    }
}
