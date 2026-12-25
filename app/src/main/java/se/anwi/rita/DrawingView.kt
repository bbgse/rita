package se.anwi.rita

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.os.Build
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View

@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class DrawingView(context: Context, private val engine: DrawingEngine) : View(context) {
    // Position and scale of the drawing in this view. The scale is 1 unless the screen changed size.
    private var scale = 1f
    private var left = 0f
    private var top = 0f
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val wipePaint = Paint()

    private val predictor = Predictor(40 * resources.displayMetrics.density)

    private val filter = TouchFilter(resources.displayMetrics.density, object : TouchFilter.Listener {
        override val tapSlop get() = if (engine.tool == Tool.FILL) 40f else 4f
        override fun lineStart(id: Int, x: Float, y: Float) = engine.penDown(id, toX(x), toY(y))
        override fun lineMove(id: Int, x: Float, y: Float) = engine.penMove(id, toX(x), toY(y))
        override fun lineEnd(id: Int) = engine.penUp(id)
        override fun lineDiscard(id: Int) = engine.penDiscard(id)
        override fun tap(x: Float, y: Float) = engine.tap(toX(x), toY(y))
    })

    init { engine.onChanged = ::invalidate }

    private fun toX(v: Float) = (v - left) / scale
    private fun toY(v: Float) = (v - top) / scale

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        engine.fitTo(w, h)
        val p = engine.picture ?: return
        scale = minOf(w.toFloat() / p.width, h.toFloat() / p.height)
        left = (w - p.width * scale) / 2
        top = (h - p.height * scale) / 2
    }

    override fun onDraw(canvas: Canvas) {
        val p = engine.picture ?: return
        canvas.translate(left, top)
        canvas.scale(scale, scale)
        canvas.clipRect(0, 0, p.width, p.height)
        p.drawOn(canvas, if (scale == 1f) null else paint)
        val now = SystemClock.uptimeMillis()
        var guessed = false
        engine.drawTips(canvas) { id ->
            predictor.predict(id, now)?.let { (x, y) -> guessed = true; PointF(toX(x), toY(y)) }
        }
        // Redraw without the guess if the finger stops here.
        if (guessed) postInvalidateDelayed(Predictor.STALE_MS)
        if (engine.wipe > 0f) {
            wipePaint.color = engine.background
            canvas.drawRect(0f, p.height * (1 - engine.wipe), p.width.toFloat(), p.height.toFloat(), wipePaint)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val i = e.actionIndex
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                requestUnbufferedDispatch(e)
                engine.sizesOpen = false
                filter.down(e.getPointerId(i), e.getX(i), e.getY(i), e.getTouchMajor(i), e.eventTime)
            }
            MotionEvent.ACTION_MOVE -> {
                for (p in 0 until e.pointerCount) {
                    val id = e.getPointerId(p)
                    for (k in 0 until e.historySize) filter.move(
                        id, e.getHistoricalX(p, k), e.getHistoricalY(p, k),
                        e.getHistoricalTouchMajor(p, k), e.getHistoricalEventTime(k),
                    )
                    filter.move(id, e.getX(p), e.getY(p), e.getTouchMajor(p), e.eventTime)
                    predictor.add(id, e.getX(p), e.getY(p), e.eventTime)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val canceled = Build.VERSION.SDK_INT >= 33 && e.flags and MotionEvent.FLAG_CANCELED != 0
                predictor.remove(e.getPointerId(i))
                filter.up(e.getPointerId(i), e.eventTime, canceled)
            }
            MotionEvent.ACTION_CANCEL -> {
                predictor.clear()
                filter.cancelAll()
            }
        }
        return true
    }
}
