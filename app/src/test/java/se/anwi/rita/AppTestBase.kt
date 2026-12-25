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
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.math.cos
import kotlin.math.sin

/** Drives the real activity with touch events, at the screen size of a Galaxy Tab A9+. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w1280dp-h800dp-land-hdpi", application = RitaApp::class)
abstract class AppTestBase {
    protected val controller = Robolectric.buildActivity(MainActivity::class.java)
    protected lateinit var root: View
    protected lateinit var view: DrawingView
    protected lateinit var engine: DrawingEngine
    protected val red = PALETTE[2]; protected val yellow = PALETTE[4]; protected val white = PALETTE[1]

    @Before fun open() {
        controller.setup().visible()
        root = controller.get().window.decorView
        view = ((controller.get().findViewById<ViewGroup>(android.R.id.content)).getChildAt(0) as ViewGroup).getChildAt(1) as DrawingView
        engine = (controller.get().application as RitaApp).engine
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

    protected fun stroke(vararg pts: Pair<Float, Float>) {
        send(MotionEvent.ACTION_DOWN, pts[0])
        pts.drop(1).forEach { send(MotionEvent.ACTION_MOVE, it) }
        send(MotionEvent.ACTION_UP, pts.last())
    }

    protected fun circle(cx: Float, cy: Float, r: Float) =
        stroke(*(0..48).map { val a = it * 2 * Math.PI / 48; cx + r * cos(a).toFloat() to cy + r * sin(a).toFloat() }.toTypedArray())

    protected fun tapFill(x: Float, y: Float) {
        engine.tool = Tool.FILL
        val before = engine.bitmap!!.getPixel(x.toInt(), y.toInt())
        stroke(x to y)
        val end = System.currentTimeMillis() + 5000
        while (engine.bitmap!!.getPixel(x.toInt(), y.toInt()) == before && System.currentTimeMillis() < end) { Thread.sleep(5); idle(1) }
    }

    protected fun at(x: Int, y: Int) = engine.bitmap!!.getPixel(x, y)

    protected fun shot(name: String) {
        idle()
        val b = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        root.draw(Canvas(b))
        File("build/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
