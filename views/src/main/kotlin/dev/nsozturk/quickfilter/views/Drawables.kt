package dev.nsozturk.quickfilter.views

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

/**
 * A minimal, dependency-free chevron ("v") glyph drawn directly on the canvas, so this module
 * never needs a vector-drawable resource. Rotate the HOSTING VIEW (not this drawable) via
 * `View.rotation` to flip between the open/closed directions.
 */
internal class ChevronDrawable(color: Int, private val strokeWidthPx: Float = 4f) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = strokeWidthPx
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val inset = strokeWidthPx
        val path = Path().apply {
            moveTo(b.left + inset, b.top + inset)
            lineTo(b.centerX().toFloat(), b.bottom - inset)
            lineTo(b.right - inset, b.top + inset)
        }
        canvas.drawPath(path, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java", ReplaceWith("PixelFormat.TRANSLUCENT"))
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun setTint(tintColor: Int) {
        paint.color = tintColor
        invalidateSelf()
    }
}

/** A minimal, dependency-free "x" (remove) glyph, drawn the same way as [ChevronDrawable]. */
internal class RemoveIconDrawable(color: Int, private val strokeWidthPx: Float = 4f) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = strokeWidthPx
        strokeCap = Paint.Cap.ROUND
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        val inset = strokeWidthPx * 1.2f
        canvas.drawLine(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset, paint)
        canvas.drawLine(b.right - inset, b.top + inset, b.left + inset, b.bottom - inset, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java", ReplaceWith("PixelFormat.TRANSLUCENT"))
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun setTint(tintColor: Int) {
        paint.color = tintColor
        invalidateSelf()
    }
}
