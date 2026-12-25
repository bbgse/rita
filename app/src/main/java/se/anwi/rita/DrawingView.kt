package se.anwi.rita

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View

@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class DrawingView(context: Context, private val engine: DrawingEngine) : View(context) {
    private val target = RectF()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)

    init { engine.onChanged = ::invalidate }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        engine.fitTo(w, h)
        layoutDrawing()
    }

    private fun layoutDrawing() {
        val b = engine.bitmap ?: return
        val scale = minOf(width.toFloat() / b.width, height.toFloat() / b.height)
        val left = (width - b.width * scale) / 2
        val top = (height - b.height * scale) / 2
        target.set(left, top, left + b.width * scale, top + b.height * scale)
    }

    override fun onDraw(canvas: Canvas) {
        engine.bitmap?.let { canvas.drawBitmap(it, null, target, paint) }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val b = engine.bitmap ?: return false
        val scale = b.width / target.width()
        fun x(v: Float) = (v - target.left) * scale
        fun y(v: Float) = (v - target.top) * scale

        val i = e.actionIndex
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (engine.tool == Tool.PEN) {
                    requestUnbufferedDispatch(e)
                    engine.penDown(e.getPointerId(i), x(e.getX(i)), y(e.getY(i)))
                } else if (e.actionMasked == MotionEvent.ACTION_DOWN) {
                    engine.fill(x(e.x).toInt(), y(e.y).toInt())
                }
            }
            MotionEvent.ACTION_MOVE -> for (p in 0 until e.pointerCount) {
                val id = e.getPointerId(p)
                for (k in 0 until e.historySize) {
                    engine.penMove(id, x(e.getHistoricalX(p, k)), y(e.getHistoricalY(p, k)))
                }
                engine.penMove(id, x(e.getX(p)), y(e.getY(p)))
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> engine.penUp(e.getPointerId(i))
            MotionEvent.ACTION_CANCEL -> engine.finishStrokes()
        }
        return true
    }
}
