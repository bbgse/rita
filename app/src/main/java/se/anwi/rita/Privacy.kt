package se.anwi.rita

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Google Play requires a privacy policy inside the app. A small "i" shows it, only while the canvas
 * is empty, so that it is out of the way when drawing. A tap anywhere closes the text again.
 */
@Composable
fun Privacy(engine: DrawingEngine) {
    var open by rememberSaveable { mutableStateOf(false) }
    val dark = isSystemInDarkTheme()
    val ink = Color(if (dark) WHITE else BLACK)
    val title = stringResource(R.string.privacy_title)
    Box(Modifier.fillMaxSize()) {
        if (open) {
            BackHandler { open = false }
            Box(
                Modifier.fillMaxSize().background(Color(if (dark) BLACK else WHITE))
                    .clickable(interactionSource = null, indication = null) { open = false }
                    .displayCutoutPadding(),
                Alignment.Center,
            ) {
                Column(
                    Modifier.widthIn(max = 640.dp).verticalScroll(rememberScrollState()).padding(20.dp),
                    Arrangement.spacedBy(12.dp),
                ) {
                    BasicText(title, style = TextStyle(ink, 26.sp, FontWeight.Bold))
                    BasicText(stringResource(R.string.privacy_text), style = TextStyle(ink, 16.sp, lineHeight = 22.sp))
                }
            }
        } else if (engine.blank) {
            val grey = Color(0xFF888DA7)
            Box(
                Modifier.align(Alignment.TopEnd).displayCutoutPadding().size(56.dp)
                    .clickable(interactionSource = null, indication = null) { open = true }
                    .semantics { contentDescription = title },
                Alignment.Center,
            ) {
                Box(Modifier.size(26.dp).border(2.dp, grey, CircleShape), Alignment.Center) {
                    BasicText("i", style = TextStyle(grey, 15.sp, FontWeight.Bold))
                }
            }
        }
    }
}
