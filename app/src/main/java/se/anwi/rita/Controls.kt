package se.anwi.rita

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val HOLD_MS = 1000f
private const val RELEASE_MS = 200f
private val Outline = 4.dp
private val UndoSize = 84.dp
private val ToolSize = 76.dp
private val ClearSize = 100.dp

private class Look(val ink: Color, val paper: Color)

/** Floats over the bottom of the drawing. Touches between the buttons go through to the drawing. */
@Composable
fun Controls(engine: DrawingEngine) {
    val dark = isSystemInDarkTheme()
    val look = if (dark) Look(Color(WHITE), Color(BLACK)) else Look(Color(BLACK), Color(WHITE))
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        // Colors shrink on smaller tablets; the buttons keep their size.
        val swatch = ((maxWidth - UndoSize - ToolSize * 2 - ClearSize - 72.dp) / PALETTE.size).coerceIn(28.dp, 56.dp)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Bottom) {
            Box(Modifier.centered(UndoSize)) {
                RoundButton(look, UndoSize, R.drawable.ic_undo, stringResource(R.string.undo), enabled = engine.canUndo) { engine.undo() }
            }
            Colors(engine, look, swatch)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                Box(Modifier.centered(ToolSize)) {
                    RoundButton(look, ToolSize, R.drawable.ic_fill, stringResource(R.string.fill), engine.tool == Tool.FILL) {
                        engine.tool = Tool.FILL
                        engine.sizesOpen = false
                    }
                }
                Pen(engine, look, Modifier.centered(ToolSize))
                ClearButton(engine, look)
            }
        }
    }
}

/** Lines up the center of an item with that of the clear button, the tallest one. */
private fun Modifier.centered(height: Dp) = padding(bottom = (ClearSize - height) / 2)

@Composable
private fun Colors(engine: DrawingEngine, look: Look, size: Dp) {
    // The outline keeps black and white visible on a canvas of the same color.
    Row(Modifier.centered(size + Outline * 2).background(look.ink, RoundedCornerShape(14.dp)).padding(Outline)) {
        PALETTE.forEachIndexed { i, c ->
            val selected = engine.color == c
            val lift by animateDpAsState(if (selected) 18.dp else 0.dp, label = "lift")
            val shape = when {
                selected -> RoundedCornerShape(12.dp)
                i == 0 -> RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)
                i == PALETTE.lastIndex -> RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
                else -> RoundedCornerShape(0.dp)
            }
            Box(
                Modifier.zIndex(if (selected) 1f else 0f).size(size)
                    .clickable(interactionSource = null, indication = null) { engine.color = c }
                    .semantics { contentDescription = "#%06X".format(c and 0xFFFFFF); this.selected = selected },
            ) {
                // The selected color grows upwards. The double ring makes it stand out whatever the color.
                Box(
                    Modifier.wrapContentHeight(Alignment.Bottom, unbounded = true).size(size, size + lift)
                        .background(Color(c), shape)
                        .then(
                            if (selected) Modifier.border(Outline, look.ink, shape).padding(Outline)
                                .border(3.dp, look.paper, RoundedCornerShape(8.dp))
                            else Modifier
                        ),
                )
            }
        }
    }
}

@Composable
private fun RoundButton(
    look: Look, size: Dp, @DrawableRes icon: Int, label: String,
    selected: Boolean = false, enabled: Boolean = true, onClick: () -> Unit,
) {
    val ink = if (enabled) look.ink else lerp(look.paper, look.ink, 0.35f)
    Box(
        Modifier.size(size).clip(CircleShape).background(if (selected) ink else look.paper)
            .border(Outline, ink, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label; this.selected = selected },
        Alignment.Center,
    ) { Icon(icon, size * 0.5f, if (selected) look.paper else ink) }
}

@Composable
private fun Icon(@DrawableRes icon: Int, size: Dp, tint: Color) =
    Image(painterResource(icon), null, Modifier.size(size), colorFilter = ColorFilter.tint(tint))

/** Selects the pen and opens the pen sizes above it. */
@Composable
private fun Pen(engine: DrawingEngine, look: Look, modifier: Modifier) {
    val open = engine.sizesOpen
    val pill: Shape = RoundedCornerShape(ToolSize / 2)
    Column(modifier.background(if (open) look.ink else Color.Transparent, pill), horizontalAlignment = Alignment.CenterHorizontally) {
        if (open) Column(Modifier.padding(top = 8.dp, bottom = 4.dp)) {
            SizeDot(engine, look, PenSize.LARGE, 42.dp, stringResource(R.string.size_large))
            SizeDot(engine, look, PenSize.MEDIUM, 28.dp, stringResource(R.string.size_medium))
            SizeDot(engine, look, PenSize.SMALL, 16.dp, stringResource(R.string.size_small))
        }
        // While open the button turns dark-on-light, to stand out from the pill it sits in.
        RoundButton(look, ToolSize, R.drawable.ic_pen, stringResource(R.string.pen), engine.tool == Tool.PEN && !open) {
            engine.tool = Tool.PEN
            engine.sizesOpen = !open
        }
    }
}

@Composable
private fun SizeDot(engine: DrawingEngine, look: Look, size: PenSize, dot: Dp, label: String) {
    val selected = engine.size == size
    Box(
        Modifier.size(64.dp).clip(CircleShape)
            .clickable { engine.size = size; engine.sizesOpen = false }
            .semantics { contentDescription = label; this.selected = selected },
        Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(dot + 16.dp).border(3.dp, look.paper, CircleShape))
        Box(Modifier.size(dot).background(look.paper, CircleShape))
    }
}

/** While held, the screen clears from the bottom up. Letting go early brings the drawing back. */
@Composable
private fun ClearButton(engine: DrawingEngine, look: Look) {
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.clear)
    Box(
        Modifier.size(ClearSize).clip(CircleShape).background(look.paper).border(Outline, look.ink, CircleShape)
            .semantics { contentDescription = label; onClick { engine.clear(); true } }
            .pointerInput(engine) {
                var release: Job? = null
                awaitEachGesture {
                    awaitFirstDown()
                    engine.sizesOpen = false
                    release?.cancel()
                    // Timed by the clock: an animation would be instant on a device with animations off.
                    val hold = scope.launch {
                        moveWipe(engine, 1f, HOLD_MS)
                        engine.clear()
                        engine.wipe = 0f
                    }
                    waitForUpOrCancellation()
                    if (hold.isActive) {
                        hold.cancel()
                        release = scope.launch { moveWipe(engine, 0f, RELEASE_MS) }
                    }
                }
            },
        Alignment.Center,
    ) { Icon(R.drawable.ic_clear, ClearSize * 0.5f, look.ink) }
}

private suspend fun moveWipe(engine: DrawingEngine, to: Float, ms: Float) {
    val from = engine.wipe
    val start = withFrameNanos { it }
    do {
        val t = withFrameNanos { ((it - start) / 1_000_000f / ms).coerceAtMost(1f) }
        engine.wipe = from + (to - from) * t
    } while (t < 1f)
}
