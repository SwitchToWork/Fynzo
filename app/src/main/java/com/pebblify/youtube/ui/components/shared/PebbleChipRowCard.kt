package com.pebblify.youtube.ui.components.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.ui.pebble.PebbleDesign
import com.pebblify.youtube.ui.pebble.PebbleDim
import com.pebblify.youtube.ui.pebble.pebble

/**
 * The container every chip row in the app sits in: the page gutter, the card radius, the card
 * surface. One row of chips, wherever it is, is the same element.
 */
@Composable
fun PebbleChipRowCard(
    modifier: Modifier = Modifier,
    /** False makes the card hug its chips instead of spanning the screen. */
    fillWidth: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (PebbleDesign.classic) {
        // 1.0.1: the row is just a row, on the page.
        content()
    } else {
        Box(
            modifier =
                modifier
                    .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                    .padding(horizontal = ChipRowGutter, vertical = ChipRowVerticalGutter)
                    .clip(RoundedCornerShape(PebbleDim.card))
                    .background(pebble.card),
        ) {
            content()
        }
    }
}

/** The page's own gutter, so a chip row lines up with the cards under it. */
val ChipRowGutter = 16.dp

/** Space between a chip row's card and what sits above and below it. */
val ChipRowVerticalGutter = 6.dp
