package com.shelfspot.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.util.AttributeSet
import android.view.View
import com.shelfspot.guidance.model.Direction

class GuidanceView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.FILL
        alpha = 200
    }
    private var direction: Direction? = null

    fun setDirection(direction: Direction?) {
        if (this.direction != direction) {
            this.direction = direction
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // This is the fix: clear the canvas to make it transparent
        canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)

        val dir = direction ?: return
        val w = width.toFloat()
        val h = height.toFloat()

        when (dir) {
            Direction.LEFT -> drawArrow(canvas, w * 0.25f, h * 0.5f, w * 0.1f, h * 0.1f, 180f)
            Direction.RIGHT -> drawArrow(canvas, w * 0.75f, h * 0.5f, w * 0.1f, h * 0.1f, 0f)
            Direction.UP -> drawArrow(canvas, w * 0.5f, h * 0.25f, w * 0.1f, h * 0.1f, -90f)
            Direction.DOWN -> drawArrow(canvas, w * 0.5f, h * 0.5f, w * 0.1f, h * 0.1f, 90f)
            Direction.FOUND -> drawFound(canvas, w, h)
        }
    }

    private fun drawArrow(canvas: Canvas, x: Float, y: Float, width: Float, height: Float, angle: Float) {
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(angle)
        val path = Path()
        path.moveTo(-width / 2, -height / 2)
        path.lineTo(width / 2, 0f)
        path.lineTo(-width / 2, height / 2)
        path.close()
        canvas.drawPath(path, paint)
        canvas.restore()
    }

    private fun drawFound(canvas: Canvas, w: Float, h: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 20f
        canvas.drawRect(10f, 10f, w - 10f, h - 10f, paint)
        paint.style = Paint.Style.FILL
    }
}
