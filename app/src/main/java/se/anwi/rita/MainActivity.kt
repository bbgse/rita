package se.anwi.rita

import android.content.res.Configuration
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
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
        // Separate views, so one hand can press buttons while the other is drawing.
        val controls = ComposeView(this).apply { setContent { Controls(engine) } }
        setContentView(FrameLayout(this).apply {
            addView(DrawingView(context, engine))
            addView(controls, FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.BOTTOM))
            addView(ComposeView(context).apply { setContent { Privacy(engine) } })
        })
        engine.setDark(resources.configuration.isDark)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        engine.setDark(newConfig.isDark)
        window.decorView.setBackgroundColor(engine.background)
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
}
