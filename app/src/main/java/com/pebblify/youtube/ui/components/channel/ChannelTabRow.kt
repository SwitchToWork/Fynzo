package com.pebblify.youtube.ui.components.channel

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.ui.pebble.PebbleDim
import com.pebblify.youtube.ui.pebble.pebble
import com.pebblify.youtube.ui.components.shared.LocalDpadNavigation
import com.pebblify.youtube.ui.components.shared.PebbleFilterChip

/**
 * The channel's sections — Home, Videos, Shorts, Live, Playlists — as Pebble's chips.
 *
 * They were Material's underline tabs: text with a 2dp rule under the chosen one, while the sort row
 * directly below them was already a row of filled pills. Two designs for two rows that sit one above
 * the other is the thing that made the page look unfinished.
 */
@Composable
internal fun ChannelTabRow(
    selectedIndex: Int,
    tabs: List<String>,
    onTabSelected: (Int) -> Unit,
) {
    val selectedTabFocus = remember { FocusRequester() }
    val dpad = LocalDpadNavigation.current

    // The same card the home and search chip rows sit in: the page gutter, the card radius and the
    // card surface, so every chip row in the app is one design.
    Box(
        modifier =
            Modifier
                .padding(horizontal = 16.dp, vertical = ChannelCardGutter)
                .clip(RoundedCornerShape(PebbleDim.card))
                .background(pebble.card),
    ) {
    Row(
        modifier =
            Modifier
                // A remote comes into the row on the open tab, not on whichever tab is nearest.
                .then(
                    if (dpad) {
                        Modifier.focusProperties { onEnter = { selectedTabFocus.requestFocus() } }.focusGroup()
                    } else {
                        Modifier
                    },
                )
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = ChannelChipInset),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, title ->
            Box(
                modifier = if (selectedIndex == index) Modifier.focusRequester(selectedTabFocus) else Modifier,
            ) {
                PebbleFilterChip(
                    label = title,
                    selected = selectedIndex == index,
                    onClick = { onTabSelected(index) },
                )
            }
        }
    }
    }
}

/** Air above and below each chip card, so the two rows read as two rows and not one block. */
private val ChannelCardGutter = 10.dp

/** Air inside the card, so the chips do not touch its top and bottom edges. */
private val ChannelChipInset = 8.dp
