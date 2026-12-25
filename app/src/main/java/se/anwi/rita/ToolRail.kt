package se.anwi.rita

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Ink = Color(0xFF34405A)
private val Accent = Color(0xFF3D6BE0)
private val Danger = Color(0xFFE57373)
private const val HOLD_MS = 800
private val ButtonShape = RoundedCornerShape(20.dp)

@Composable
fun ToolRail(engine: DrawingEngine) {
    Column(
        Modifier.fillMaxSize().background(colorResource(R.color.rail))
            .verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolButton(R.drawable.ic_pen, stringResource(R.string.pen), engine.tool == Tool.PEN) { engine.tool = Tool.PEN }
            ToolButton(R.drawable.ic_fill, stringResource(R.string.fill), engine.tool == Tool.FILL) { engine.tool = Tool.FILL }
        }
        Row(Modifier.padding(vertical = 8.dp)) {
            SizeButton(engine, PenSize.SMALL, 12, stringResource(R.string.size_small))
            SizeButton(engine, PenSize.MEDIUM, 22, stringResource(R.string.size_medium))
            SizeButton(engine, PenSize.LARGE, 36, stringResource(R.string.size_large))
        }
        for (pair in PALETTE.toList().chunked(2)) Row {
            for (c in pair) Swatch(c, engine.color == c) { engine.color = c }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolButton(R.drawable.ic_undo, stringResource(R.string.undo), false, engine.canUndo) { engine.undo() }
            ClearButton { engine.clear() }
        }
    }
}

@Composable
private fun ToolButton(@DrawableRes icon: Int, label: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(72.dp).alpha(if (enabled) 1f else 0.4f).clip(ButtonShape)
            .background(if (selected) Accent else Color.White)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label; this.selected = selected },
        Alignment.Center,
    ) { Icon(icon, if (selected) Color.White else Ink) }
}

@Composable
private fun Icon(@DrawableRes icon: Int, tint: Color) =
    Image(painterResource(icon), null, Modifier.size(40.dp), colorFilter = ColorFilter.tint(tint))

@Composable
private fun SizeButton(engine: DrawingEngine, size: PenSize, dot: Int, label: String) {
    val selected = engine.size == size
    Box(
        Modifier.size(52.dp).clip(CircleShape)
            .background(if (selected) Color.White else Color.Transparent)
            .border(3.dp, if (selected) Accent else Color.Transparent, CircleShape)
            .clickable { engine.size = size; engine.tool = Tool.PEN }
            .semantics { contentDescription = label; this.selected = selected },
        Alignment.Center,
    ) { Box(Modifier.size(dot.dp).background(Ink, CircleShape)) }
}

@Composable
private fun Swatch(color: Int, selected: Boolean, onClick: () -> Unit) {
    val scale by animateFloatAsState(if (selected) 1f else 0.8f, label = "swatch")
    Box(
        Modifier.size(72.dp).clip(CircleShape).clickable(onClick = onClick)
            .semantics { contentDescription = "#%06X".format(color and 0xFFFFFF); this.selected = selected },
        Alignment.Center,
    ) {
        Box(
            Modifier.size(68.dp).scale(scale).background(Color(color), CircleShape)
                .border(if (selected) 6.dp else 2.dp, if (selected) Accent else Color(0x33000000), CircleShape)
        )
    }
}

/** Fills up red while held, and clears only once it is full. */
@Composable
private fun ClearButton(onClear: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.clear)
    Box(
        Modifier.size(72.dp).clip(ButtonShape).background(Color.White)
            .drawBehind {
                val h = size.height * progress.value
                drawRect(Danger, Offset(0f, size.height - h), Size(size.width, h))
            }
            .semantics { contentDescription = label; onClick { onClear(); true } }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    // Timed separately from the animation, which is instant when a device has animations off.
                    val hold = scope.launch {
                        launch { progress.animateTo(1f, tween(HOLD_MS, easing = LinearEasing)) }
                        delay(HOLD_MS.toLong())
                        onClear()
                    }
                    waitForUpOrCancellation()
                    hold.cancel()
                    scope.launch { progress.animateTo(0f, tween(150)) }
                }
            },
        Alignment.Center,
    ) { Icon(R.drawable.ic_clear, Ink) }
}
