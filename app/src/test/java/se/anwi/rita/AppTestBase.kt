package se.anwi.rita

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.MotionEvent.PointerCoords
import android.view.MotionEvent.PointerProperties
import android.view.View
import android.view.ViewGroup
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.cos
import kotlin.math.sin

/** Drives the real activity with touch events, at the screen size of a Galaxy Tab A9+. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land-notnight-hdpi", application = RitaApp::class)
abstract class AppTestBase {
    protected val controller = Robolectric.buildActivity(MainActivity::class.java)
    protected lateinit var root: View
    protected lateinit var view: DrawingView
    protected lateinit var engine: DrawingEngine
    protected var startColor = 0
    protected val red = PALETTE[0]; protected val yellow = PALETTE[2]; protected val sky = PALETTE[6]; protected val white = WHITE

    @Before fun open() {
        controller.setup().visible()
        root = controller.get().window.decorView
        view = ((controller.get().findViewById<ViewGroup>(android.R.id.content)).getChildAt(0) as ViewGroup).getChildAt(0) as DrawingView
        engine = (controller.get().application as RitaApp).engine
        startColor = engine.color
        engine.color = red
        idle()
    }

    protected fun idle(ms: Long = 300) = shadowOf(Looper.getMainLooper()).idleFor(ms, TimeUnit.MILLISECONDS)

    protected fun send(action: Int, vararg points: Pair<Float, Float>, target: View = view) {
        val props = Array(points.size) { i -> PointerProperties().apply { id = i; toolType = MotionEvent.TOOL_TYPE_FINGER } }
        val coords = Array(points.size) { i -> PointerCoords().apply { x = points[i].first; y = points[i].second; pressure = 1f; size = 1f } }
        val t = SystemClock.uptimeMillis()
        val e = MotionEvent.obtain(t, t, action, points.size, props, coords, 0, 0, 1f, 1f, 0, 0, 0x1002, 0)
        target.dispatchTouchEvent(e); e.recycle()
    }

    /** Presses the screen at a place given in dp, through the whole window. */
    protected fun press(xDp: Float, yDp: Float, ms: Long = 50, during: () -> Unit = {}) {
        val p = xDp * 1.5f to yDp * 1.5f
        send(MotionEvent.ACTION_DOWN, p, target = root)
        // Paused, the choreographer keeps to the simulated clock instead of running ahead of it.
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(java.time.Duration.ofMillis(16))
        val end = SystemClock.uptimeMillis() + ms
        while (SystemClock.uptimeMillis() < end) idle(16)
        during()
        send(MotionEvent.ACTION_UP, p, target = root)
        repeat(20) { idle(16) }
    }

    protected fun stroke(vararg pts: Pair<Float, Float>) {
        send(MotionEvent.ACTION_DOWN, pts[0])
        pts.drop(1).forEach { send(MotionEvent.ACTION_MOVE, it) }
        send(MotionEvent.ACTION_UP, pts.last())
    }

    protected fun circle(cx: Float, cy: Float, r: Float) =
        stroke(*(0..48).map { val a = it * 2 * Math.PI / 48; cx + r * cos(a).toFloat() to cy + r * sin(a).toFloat() }.toTypedArray())

    protected fun tapFill(x: Float, y: Float) {
        engine.tool = Tool.FILL
        val before = at(x.toInt(), y.toInt())
        stroke(x to y)
        val end = System.currentTimeMillis() + 5000
        while (at(x.toInt(), y.toInt()) == before && System.currentTimeMillis() < end) { Thread.sleep(5); idle(1) }
    }

    protected fun at(x: Int, y: Int) = engine.picture!!.read(x, y, 1, 1)[0]

    protected fun shot(name: String, settle: Boolean = true) {
        if (settle) idle()
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(b))
        b.setHasAlpha(false)
        File("build/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
