package com.example.dailytrack_mobile.presentation.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.math.floor

/**
 * One line that shrinks to fit, down to [minFontSize]: for labels on buttons,
 * tabs and pills that share a row, and amounts in narrow cards. Large text (or
 * a large Display size) makes them a little smaller instead of breaking them
 * over lines or cutting them off. Never grows past [style]'s size.
 *
 * Plain Text underneath, so unlike [FitText] it can sit in a row sized with
 * IntrinsicSize.
 */
@Composable
fun OneLineText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    minFontSize: TextUnit = 10.sp
) {
    val maxFontSize = style.fontSize
    Text(
        text = text,
        modifier = modifier,
        color = color,
        textAlign = textAlign,
        style = style,
        maxLines = 1,
        softWrap = false,
        autoSize = if (maxFontSize.isSp && maxFontSize.value > minFontSize.value) {
            TextAutoSize.StepBased(minFontSize = minFontSize, maxFontSize = maxFontSize, stepSize = 0.5.sp)
        } else null
    )
}

/**
 * One line that shrinks to fit its width instead of wrapping — for hero
 * numbers, where a balance broken over two lines looks broken. A wide font, a
 * small phone or a big number just make it a little smaller, in 5% steps so a
 * number changing under a finger doesn't make it twitch. Never grows past
 * [style]'s size.
 *
 * [sizedFor] is the text the size is worked out for, when it isn't [text]
 * itself: a number counting up is sized for where it ends, so it doesn't
 * shrink as it counts.
 */
@Composable
fun FitText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    minScale: Float = 0.6f,
    sizedFor: String = text
) {
    BoxWithConstraints(modifier) {
        val measurer = rememberTextMeasurer()
        val maxWidth = constraints.maxWidth
        val fitted = remember(sizedFor, style, maxWidth) {
            val size = style.fontSize
            if (maxWidth == Constraints.Infinity || !size.isSp) return@remember style
            val width = measurer.measure(text = sizedFor, style = style, softWrap = false, maxLines = 1).size.width
            if (width <= maxWidth) return@remember style
            val scale = (floor(maxWidth.toFloat() / width * 20f) / 20f).coerceAtLeast(minScale)
            style.copy(fontSize = size * scale)
        }
        Text(
            text = text,
            style = fitted,
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}
