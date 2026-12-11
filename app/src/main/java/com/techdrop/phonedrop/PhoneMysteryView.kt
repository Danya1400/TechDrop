package com.techdrop.phonedrop

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

class PhoneMysteryView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        contentDescription = "Неизвестная модель телефона"
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = minOf(width / 100f, height / 150f)
        if (scale <= 0f) return

        canvas.save()
        canvas.translate((width - 100f * scale) / 2f, (height - 150f * scale) / 2f)
        canvas.scale(scale, scale)

        paint.color = Color.rgb(45, 42, 54)
        canvas.drawRoundRect(RectF(21f, 8f, 79f, 142f), 15f, 15f, paint)
        paint.color = Color.rgb(25, 24, 31)
        canvas.drawRoundRect(RectF(25f, 13f, 75f, 137f), 11f, 11f, paint)
        paint.color = Color.rgb(104, 96, 123)
        canvas.drawRoundRect(RectF(40f, 18f, 60f, 20f), 1f, 1f, paint)

        paint.color = Color.rgb(191, 176, 224)
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = 55f
        paint.typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.DEFAULT,
            android.graphics.Typeface.BOLD
        )
        canvas.drawText("?", 50f, 91f, paint)
        canvas.restore()
    }
}
