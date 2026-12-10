package com.techdrop.phonedrop

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.random.Random
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class UpgradeChanceView(
    context: Context,
    private val chancePercent: Double,
    private val multiplier: Double
) : View(context) {
    var wheelRotation = 0f
        set(value) {
            field = value
            invalidate()
        }

    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(56, 55, 64) }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(42, 43, 48)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(171, 255, 67)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        setShadowLayer(18f, 0f, 0f, Color.rgb(145, 255, 43))
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(190, 255, 83)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 20, 25) }
    private val hubBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(54, 53, 62)
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val majorTickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(171, 169, 178)
        strokeWidth = 2.2f
    }
    private val minorTickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(86, 85, 94)
        strokeWidth = 1.1f
    }
    private val endpointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(192, 255, 81)
        setShadowLayer(10f, 0f, 0f, Color.rgb(149, 255, 49))
    }
    private val pointerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(208, 255, 110)
        setShadowLayer(8f, 0f, 0f, Color.rgb(150, 255, 55))
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.BOLD)
    }
    private val secondaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(174, 174, 184)
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
    }
    private val percentLabel = String.format(Locale.getDefault(), "%.1f%%", chancePercent)
    private val multiplierLabel = "×${String.format(Locale.getDefault(), "%.1f", multiplier)}"

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        contentDescription = "Шанс апгрейда ${chancePercent.toInt()} процентов"
    }

    fun destinationRotation(success: Boolean): Float {
        val successSweep = (chancePercent * 3.6).toFloat().coerceIn(3.6f, 270f)
        val pointOnWheel = if (success) {
            Random.nextFloat() * successSweep
        } else {
            successSweep + Random.nextFloat() * (360f - successSweep)
        }
        return 5 * 360f + pointOnWheel - 90f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        if (size <= 0f) return
        val centerX = width / 2f
        val centerY = height / 2f
        val radius = size * 0.365f
        val stroke = size * 0.075f
        val oval = RectF(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        val successSweep = (chancePercent * 3.6).toFloat().coerceIn(3.6f, 270f)

        canvas.drawCircle(centerX, centerY, radius + stroke * 0.85f, rimPaint)
        canvas.save()
        canvas.rotate(wheelRotation, centerX, centerY)

        trackPaint.strokeWidth = stroke
        canvas.drawArc(oval, 0f, 360f, false, trackPaint)

        glowPaint.strokeWidth = stroke * 1.65f
        canvas.drawArc(oval, 180f, -successSweep, false, glowPaint)
        glowPaint.clearShadowLayer()
        arcPaint.strokeWidth = stroke * 0.72f
        canvas.drawArc(oval, 180f, -successSweep, false, arcPaint)
        glowPaint.setShadowLayer(18f, 0f, 0f, Color.rgb(145, 255, 43))

        for (tick in 0 until 24) {
            val angle = Math.toRadians(tick * 15.0)
            val inner = radius + stroke * 0.68f
            val outer = radius + stroke * 0.9f
            val tickPaint = if (tick % 3 == 0) majorTickPaint else minorTickPaint
            canvas.drawLine(
                centerX + cos(angle).toFloat() * inner,
                centerY + sin(angle).toFloat() * inner,
                centerX + cos(angle).toFloat() * outer,
                centerY + sin(angle).toFloat() * outer,
                tickPaint
            )
        }

        drawEndpoint(canvas, centerX, centerY, radius, 180.0)
        drawEndpoint(canvas, centerX, centerY, radius, 180.0 - successSweep)
        canvas.restore()

        canvas.drawCircle(centerX, centerY, radius * 0.66f, hubPaint)
        canvas.drawCircle(centerX, centerY, radius * 0.66f, hubBorderPaint)

        secondaryTextPaint.textSize = size * 0.055f
        canvas.drawText("ШАНС АПГРЕЙДА", centerX, centerY - size * 0.105f, secondaryTextPaint)
        textPaint.textSize = size * 0.155f
        canvas.drawText(percentLabel, centerX, centerY + size * 0.045f, textPaint)
        secondaryTextPaint.textSize = size * 0.062f
        canvas.drawText(multiplierLabel, centerX, centerY + size * 0.17f, secondaryTextPaint)

        val pointer = Path().apply {
            moveTo(centerX - size * 0.06f, centerY + radius + stroke * 0.95f)
            lineTo(centerX + size * 0.06f, centerY + radius + stroke * 0.95f)
            lineTo(centerX, centerY + radius + stroke * 0.25f)
            close()
        }
        canvas.drawPath(pointer, pointerPaint)
    }

    private fun drawEndpoint(canvas: Canvas, centerX: Float, centerY: Float, radius: Float, angleDegrees: Double) {
        val angle = Math.toRadians(angleDegrees)
        val x = centerX + cos(angle).toFloat() * radius
        val y = centerY + sin(angle).toFloat() * radius
        canvas.drawCircle(x, y, 7f, endpointPaint)
        endpointPaint.clearShadowLayer()
        endpointPaint.color = Color.WHITE
        canvas.drawCircle(x, y, 3f, endpointPaint)
        endpointPaint.color = Color.rgb(192, 255, 81)
        endpointPaint.setShadowLayer(10f, 0f, 0f, Color.rgb(149, 255, 49))
    }
}
