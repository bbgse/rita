package se.anwi.rita

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws the pictures in the store screenshots, in dp on a 1280 x 720 screen, scaled to the device.
 * One class per picture, because Compose only works in the first test of a process.
 */
abstract class StoreTestBase : AppTestBase() {
    private val sx get() = root.width / 1280f
    private val sy get() = root.height / 720f
    /** Pictures leave the bottom to the controls, which take more of the height on a phone. */
    private val drawable get() = if (phone) 0.82f else 1f
    private val phone get() = controller.get().resources.displayMetrics.density > 2
    private fun map(p: Pair<Float, Float>) = p.first * sx to p.second * sy * drawable

    protected fun pen(color: Int, size: PenSize = PenSize.MEDIUM) {
        engine.tool = Tool.PEN; engine.color = color
        // The pens are as thick in dp on a phone, so a smaller one gives the same picture.
        engine.size = if (phone) PenSize.entries[maxOf(size.ordinal - 1, 0)] else size
    }
    protected fun line(vararg p: Pair<Float, Float>) {
        // Extra points on the way, as from a moving finger.
        val fine = p.toList().zipWithNext().flatMap { (a, b) -> (0 until 8).map { a.first + (b.first - a.first) * it / 8 to a.second + (b.second - a.second) * it / 8 } } + p.last()
        stroke(*fine.map(::map).toTypedArray())
    }
    protected fun arc(cx: Float, cy: Float, rx: Float, ry: Float, from: Double = 0.0, to: Double = 2.0, wobble: Float = 0.015f) =
        stroke(*(0..60).map {
            val a = PI * (from + (to - from) * it / 60)
            val r = 1 + wobble * sin(a * 3 + cx).toFloat()
            map(cx + rx * r * cos(a).toFloat() to cy + ry * r * sin(a).toFloat())
        }.toTypedArray())
    protected fun fill(color: Int, x: Float, y: Float) {
        engine.color = color
        val (px, py) = map(x to y)
        tapFill(px, py)
        assertEquals("fill at $x,$y", color, at(px.toInt(), py.toInt()))
    }
    protected fun save(name: String) {
        engine.size = PenSize.MEDIUM
        shot("store-${if (phone) "phone" else "tablet"}-$name")
    }

    protected fun house() {
        pen(BLACK)
        line(0f to 505f, 300f to 485f, 640f to 497f, 960f to 482f, 1280f to 500f)
        fill(GREEN, 100f, 560f)
        pen(BLACK)
        line(430f to 490f, 434f to 290f, 800f to 286f, 806f to 488f)
        line(385f to 294f, 615f to 130f, 850f to 290f, 385f to 294f)
        line(580f to 490f, 578f to 370f, 660f to 368f, 662f to 490f)
        line(470f to 335f, 545f to 333f, 547f to 400f, 472f to 402f, 470f to 335f)
        line(700f to 335f, 770f to 333f, 772f to 400f, 702f to 402f, 700f to 335f)
        fill(RED, 615f, 220f); fill(YELLOW, 560f, 440f); fill(BROWN, 620f, 430f); fill(SKY, 508f, 365f); fill(SKY, 736f, 365f)
        pen(ORANGE)
        arc(1080f, 130f, 62f, 62f)
        for (i in 0 until 10) { val a = i * PI / 5; line(1080 + 88 * cos(a).toFloat() to 130 + 88 * sin(a).toFloat(), 1080 + 122 * cos(a).toFloat() to 130 + 122 * sin(a).toFloat()) }
        fill(YELLOW, 1080f, 130f)
        flower(180f, 330f, PINK); flower(1010f, 345f, PURPLE)
        pen(SKY, PenSize.LARGE)
        line(120f to 130f, 190f to 100f, 260f to 118f, 330f to 104f); line(150f to 155f, 300f to 150f)
    }

    private fun flower(x: Float, y: Float, color: Int) {
        pen(DARK_GREEN); line(x to y + 25, x + 4 to y + 100, x to y + 190); line(x to y + 150, x + 45 to y + 110)
        pen(color, PenSize.LARGE)
        for (i in 0 until 6) { val a = i * PI / 3; line(x + 24 * cos(a).toFloat() to y + 24 * sin(a).toFloat(), x + 44 * cos(a).toFloat() to y + 44 * sin(a).toFloat()) }
        pen(YELLOW, PenSize.LARGE); line(x - 3 to y, x + 3 to y)
    }

    protected fun rocket() {
        pen(WHITE)
        line(560f to 430f, 545f to 280f, 580f to 160f, 640f to 80f, 700f to 160f, 735f to 280f, 720f to 430f, 560f to 430f)
        line(552f to 330f, 480f to 420f, 480f to 480f, 562f to 425f); line(728f to 330f, 800f to 420f, 800f to 480f, 718f to 425f)
        arc(640f, 250f, 42f, 42f)
        line(574f to 178f, 640f to 172f, 706f to 178f)
        fill(RED, 640f, 135f); fill(GREY, 640f, 360f); fill(SKY, 640f, 250f); fill(RED, 510f, 425f); fill(RED, 770f, 425f)
        pen(ORANGE, PenSize.LARGE); line(605f to 460f, 598f to 520f); line(640f to 460f, 640f to 550f); line(675f to 460f, 682f to 520f)
        pen(YELLOW); line(640f to 460f, 640f to 520f); line(605f to 460f, 602f to 495f); line(675f to 460f, 678f to 495f)
        pen(YELLOW); arc(1050f, 170f, 80f, 80f); fill(YELLOW, 1050f, 170f)
        pen(ORANGE); arc(1025f, 150f, 14f, 14f); arc(1075f, 200f, 10f, 10f)
        pen(PURPLE); arc(230f, 380f, 85f, 85f); fill(PURPLE, 230f, 380f)
        pen(PINK); arc(230f, 380f, 140f, 34f, -0.2, 1.2)
        pen(WHITE)
        for ((x, y) in listOf(130f to 110f, 330f to 180f, 440f to 70f, 860f to 90f, 900f to 330f, 1180f to 380f, 1010f to 470f, 390f to 280f, 90f to 240f, 1210f to 70f)) {
            line(x - 12 to y, x + 12 to y); line(x to y - 12, x to y + 12)
        }
    }

    protected fun cat() {
        pen(BLACK)
        arc(640f, 330f, 225f, 185f, wobble = 0.01f)
        line(452f to 215f, 440f to 75f, 560f to 158f); line(828f to 215f, 840f to 75f, 720f to 158f)
        fill(ORANGE, 640f, 220f); fill(PINK, 478f, 145f); fill(PINK, 802f, 145f)
        pen(BLACK)
        arc(555f, 290f, 30f, 36f); arc(725f, 290f, 30f, 36f)
        fill(WHITE, 555f, 290f); fill(WHITE, 725f, 290f)
        pen(BLACK); line(558f to 295f, 560f to 300f); line(722f to 295f, 720f to 300f)
        line(615f to 365f, 665f to 365f, 640f to 390f, 615f to 365f)
        arc(608f, 392f, 32f, 34f, 0.0, 0.9); arc(672f, 392f, 32f, 34f, 0.1, 1.0)
        pen(BLACK, PenSize.SMALL)
        for (d in listOf(-22f, 0f, 22f)) { line(520f to 375 + d / 2, 350f to 370 + d * 2); line(760f to 375 + d / 2, 930f to 370 + d * 2) }
        pen(RED); heart(200f, 190f); fill(RED, 200f, 190f)
        pen(PURPLE); heart(1080f, 220f); fill(PURPLE, 1080f, 220f)
    }

    private fun heart(x: Float, y: Float) = line(*(0..40).map {
        val t = it * 2 * PI / 40; val s = sin(t)
        x + 4.6f * (16 * s * s * s).toFloat() to y - 4.6f * (13 * cos(t) - 5 * cos(2 * t) - 2 * cos(3 * t) - cos(4 * t)).toFloat()
    }.toTypedArray())

    protected fun rainbow() {
        listOf(RED, ORANGE, YELLOW, GREEN, SKY, PURPLE).forEachIndexed { i, c ->
            pen(c, PenSize.LARGE); arc(540f, 500f, 400f - i * 36, 400f - i * 36, 1.0, 2.0, 0f)
        }
        cloud(140f); cloud(940f)
        pen(RED); heart(540f, 420f); fill(RED, 540f, 420f)
    }

    private fun cloud(x: Float) {
        val y = 490f
        pen(WHITE, PenSize.LARGE)
        for (r in listOf(112f, 100f, 65f, 30f)) arc(x, y, r, r * 0.55f, wobble = 0f)
        line(x - 60 to y, x + 60 to y)
        pen(BLUE)
        line(*(0..72).map {
            val a = it * 2 * PI / 72; val r = 0.95f + 0.2f * kotlin.math.abs(sin(a * 3.5)).toFloat()
            x + 120 * r * cos(a).toFloat() to y + 70 * r * sin(a).toFloat()
        }.toTypedArray())
        pen(BLACK)
        line(x - 34 to y - 14, x - 34 to y - 10); line(x + 34 to y - 14, x + 34 to y - 10)
        arc(x, y + 6, 26f, 18f, 0.1, 0.9)
    }

    protected companion object {
        val RED = PALETTE[0]; val ORANGE = PALETTE[1]; val YELLOW = PALETTE[2]; val GREEN = PALETTE[3]; val DARK_GREEN = PALETTE[4]
        val BLUE = PALETTE[5]; val SKY = PALETTE[6]; val GREY = PALETTE[7]; val PINK = PALETTE[8]; val PURPLE = PALETTE[9]; val BROWN = PALETTE[10]
        const val TABLET = "w1280dp-h720dp-land-notnight-hdpi"
        const val TABLET_DARK = "w1280dp-h720dp-land-night-hdpi"
        const val PHONE = "w640dp-h360dp-land-notnight-xxhdpi"
        const val PHONE_DARK = "w640dp-h360dp-land-night-xxhdpi"
    }
}

@Config(qualifiers = StoreTestBase.TABLET) class StoreHouseTest : StoreTestBase() { @Test fun draw() { house(); engine.color = RED; save("1-house") } }
@Config(qualifiers = StoreTestBase.TABLET_DARK) class StoreRocketTest : StoreTestBase() { @Test fun draw() { rocket(); pen(YELLOW); save("2-rocket") } }
@Config(qualifiers = StoreTestBase.TABLET) class StoreCatTest : StoreTestBase() { @Test fun draw() { cat(); engine.color = PURPLE; engine.tool = Tool.FILL; save("3-cat") } }
@Config(qualifiers = StoreTestBase.TABLET) class StoreRainbowTest : StoreTestBase() { @Test fun draw() { rainbow(); pen(BLUE); engine.sizesOpen = true; save("4-rainbow") } }
@Config(qualifiers = StoreTestBase.PHONE) class StorePhoneHouseTest : StoreTestBase() { @Test fun draw() { house(); pen(RED); save("1-house") } }
@Config(qualifiers = StoreTestBase.PHONE_DARK) class StorePhoneRocketTest : StoreTestBase() { @Test fun draw() { rocket(); pen(YELLOW); save("2-rocket") } }
@Config(qualifiers = StoreTestBase.PHONE) class StorePhoneCatTest : StoreTestBase() { @Test fun draw() { cat(); engine.color = PURPLE; engine.tool = Tool.FILL; save("3-cat") } }
@Config(qualifiers = StoreTestBase.PHONE) class StorePhoneRainbowTest : StoreTestBase() { @Test fun draw() { rainbow(); pen(BLUE); save("4-rainbow") } }

/** The icon and the banner of the store listing. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = RitaApp::class)
class StoreGraphicsTest {
    private fun draw(name: String, w: Int, h: Int, paper: Int, alpha: Boolean, block: (Canvas) -> Unit) {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        b.eraseColor(paper); block(Canvas(b)); b.setHasAlpha(alpha)
        File("build/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun icon() = draw("store-icon", 512, 512, WHITE, true) { canvas ->
        // Launchers show the middle 72 of the 108 units.
        val side = 512 * 108 / 72; val edge = (side - 512) / 2
        RuntimeEnvironment.getApplication().getDrawable(R.drawable.ic_launcher_fg)!!.apply { setBounds(-edge, -edge, side - edge, side - edge) }.draw(canvas)
    }

    @Test fun banner() = draw("store-banner", 1024, 500, WHITE, false) { canvas ->
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND; strokeWidth = 40f }
        fun path(color: Int, block: Path.() -> Unit) { paint.color = color; canvas.drawPath(Path().apply(block), paint) }
        listOf(PALETTE[0], PALETTE[1], PALETTE[2], PALETTE[3], PALETTE[6], PALETTE[9]).forEachIndexed { i, c ->
            val r = 470f - i * 40
            path(c) { addArc(512 - r, 520 - r, 512 + r, 520 + r, 180f, 180f) }
        }
        paint.strokeWidth = 30f
        canvas.scale(0.76f, 0.76f, 512f, 490f); canvas.translate(-22f, 0f)
        path(BLACK) { moveTo(362f, 440f); lineTo(362f, 300f); lineTo(405f, 300f); cubicTo(465f, 300f, 465f, 378f, 405f, 378f); lineTo(366f, 378f); moveTo(405f, 378f); lineTo(450f, 440f) }
        path(BLACK) { moveTo(510f, 356f); lineTo(510f, 440f); moveTo(510f, 306f); lineTo(510f, 307f) }
        path(BLACK) { moveTo(572f, 310f); lineTo(572f, 415f); quadTo(573f, 440f, 598f, 438f); moveTo(546f, 356f); lineTo(600f, 356f) }
        path(BLACK) { addOval(630f, 356f, 706f, 440f, Path.Direction.CW); moveTo(706f, 356f); lineTo(706f, 440f) }
    }
}
