package com.wnormcor.fthangouts

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

/** One white letter in the middle; the coloured circle behind it is the view's background. */
class LetterDrawable(private val letter: String) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
    }

    override fun draw(canvas: Canvas) {
        paint.textSize = bounds.height() * 0.45f
        val baseline = bounds.exactCenterY() - (paint.ascent() + paint.descent()) / 2
        canvas.drawText(letter, bounds.exactCenterX(), baseline, paint)
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha }
    override fun setColorFilter(filter: ColorFilter?) { paint.colorFilter = filter }

    @Deprecated("Required by Drawable")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
