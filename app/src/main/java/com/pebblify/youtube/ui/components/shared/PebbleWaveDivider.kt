package com.pebblify.youtube.ui.components.shared

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.ui.pebble.pebble

/**
 * A single hairline across the page, drawn on from the left once it comes into view and then held.
 *
 * A lazy list composes an item as it nears the viewport, so this running on first composition is
 * the same moment the reader scrolls up to it. One rule, full width, no segments.
 */
@Composable
fun PebbleWaveDivider(modifier: Modifier = Modifier) {
    val colour = pebble.hair
    val settle = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        settle.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
    }

    // Inset to the page gutter, so the rule's round ends are visible the way a card's corners are,
    // instead of running into the screen edge and being clipped square.
    Canvas(modifier = modifier.fillMaxWidth().padding(horizontal = LineGutter).height(LineHeight)) {
        val middle = size.height / 2f
        drawLine(
            color = colour,
            start = Offset(0f, middle),
            end = Offset(size.width * settle.value, middle),
            strokeWidth = LineThickness.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private val LineHeight = 4.dp
private val LineGutter = 16.dp
private val LineThickness = 1.dp
