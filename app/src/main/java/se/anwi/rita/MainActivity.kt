package se.anwi.rita

import android.os.Bundle
import android.widget.LinearLayout
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    private val engine get() = (application as RitaApp).engine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Samsung may otherwise run the app at a lower refresh rate, which makes the pen lag.
        @Suppress("DEPRECATION") val display = windowManager.defaultDisplay
        window.attributes = window.attributes.apply {
            preferredRefreshRate = display.supportedModes.maxOf { it.refreshRate }
        }
        // Plain views side by side, so one hand can press buttons while the other is drawing.
        val rail = ComposeView(this).apply { setContent { ToolRail(engine) } }
        val density = resources.displayMetrics.density
        setContentView(LinearLayout(this).apply {
            addView(rail, LinearLayout.LayoutParams((RAIL_DP * density).toInt(), LinearLayout.LayoutParams.MATCH_PARENT))
            addView(DrawingView(context, engine), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        })
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) WindowCompat.getInsetsController(window, window.decorView).run {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onPause() {
        super.onPause()
        engine.save()
    }

    private companion object { const val RAIL_DP = 168 }
}
