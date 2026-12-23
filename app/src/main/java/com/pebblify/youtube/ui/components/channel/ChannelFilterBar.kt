package com.pebblify.youtube.ui.components.channel

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.data.local.WatchState
import com.pebblify.youtube.innertube.pages.channel.ChannelFilterGroup
import com.pebblify.youtube.ui.components.shared.PebbleDropdownFilterChip
import com.pebblify.youtube.ui.pebble.PebbleDim
import com.pebblify.youtube.ui.pebble.pebble
import com.pebblify.youtube.ui.components.shared.PebbleFilterChip
import com.pebblify.youtube.ui.components.shared.PebbleTubeSearchField

/**
 * A tab's filter bar. YouTube ships two controls here and they are not interchangeable: a sort menu
 * opens a dropdown, and the remaining filters are chips. Rendering the menu as chips would show
 * "Latest Popular Oldest" alongside "Members only" as if all five were the same kind of switch.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChannelFilterBar(
    filterGroups: List<ChannelFilterGroup>,
    selected: List<Int>,
    searchActive: Boolean = false,
    searchQuery: String = "",
    showListControls: Boolean = true,
    onFilterSelected: (groupIndex: Int, optionIndex: Int) -> Unit,
    watchState: WatchState? = null,
    onWatchStateChange: (WatchState) -> Unit = {},
    onSearchToggle: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
) {
    // The sort chips get the same card as the section chips above them and the chip rows on Home
    // and Search, so the page reads as one system rather than two rows of two designs.
    Row(
        modifier =
            Modifier
                .padding(horizontal = 16.dp, vertical = ChannelCardGutter)
                .clip(RoundedCornerShape(PebbleDim.card))
                .background(pebble.card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (searchActive && showListControls) {
            PebbleTubeSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = stringResource(R.string.channel_search_hint),
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
            )
            IconButton(onClick = onSearchToggle) {
                Icon(
                    imageVector = PebblifyIcons.Close,
                    contentDescription = stringResource(R.string.channel_search_close),
                    modifier = Modifier.size(22.dp),
                )
            }
            return@Row
        }

        // One lazy item per control: a group emitted as a single item would draw its chips with no
        // gap, because the row's spacing only separates items.
        val controls =
            remember(filterGroups) {
                filterGroups.flatMapIndexed { groupIndex, group ->
                    if (group.isDropdown) {
                        listOf(groupIndex to -1)
                    } else {
                        group.options.indices.map { optionIndex -> groupIndex to optionIndex }
                    }
                }
            }
        // The watch chips show before the tab's first page brings its sort chips. Kept on the same
        // state, the row would hold the watch chips in view as the sort chips arrive in front of
        // them and open scrolled past "Latest", so it starts over at the first control.
        val rowState = rememberSaveable(controls.isEmpty(), saver = LazyListState.Saver) { LazyListState() }

        Box(modifier = Modifier) {
            Row(
                // Air inside the card, so it is taller than the chips it holds. Without it the
                // card and the chips are the same height and the container stops reading as one.
                modifier = Modifier.padding(horizontal = 8.dp, vertical = ChannelChipInset),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                controls.forEach { (groupIndex, optionIndex) ->
                    val group = filterGroups[groupIndex]
                    val chosen = selected.getOrElse(groupIndex) { -1 }
                    if (optionIndex < 0) {
                        ChannelFilterDropdown(
                            group = group,
                            selectedIndex = chosen,
                            onSelected = { option -> onFilterSelected(groupIndex, option) },
                        )
                    } else {
                        val option = group.options[optionIndex]
                        PebbleFilterChip(
                            label = option.label,
                            selected = optionIndex == chosen,
                            onClick = { onFilterSelected(groupIndex, optionIndex) },
                        )
                    }
                }
                if (watchState != null) {
                    WATCH_CHIPS.forEach { (state, label) ->
                        val chosen = watchState == state
                        PebbleFilterChip(
                            label = stringResource(label),
                            selected = chosen,
                            onClick = { onWatchStateChange(if (chosen) WatchState.ANY else state) },
                        )
                    }
                }
            }
        }

        if (!showListControls) return@Row
        IconButton(onClick = onSearchToggle) {
            Icon(
                imageVector = PebblifyIcons.Search,
                contentDescription = stringResource(R.string.channel_search_open),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelFilterDropdown(
    group: ChannelFilterGroup,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val activeIndex = if (selectedIndex >= 0) selectedIndex else group.selectedIndex.coerceAtLeast(0)
    val label =
        group.title ?: group.options
            .getOrNull(activeIndex)
            ?.label
            .orEmpty()

    Box {
        PebbleDropdownFilterChip(
            label = label,
            selected = selectedIndex >= 0,
            onClick = { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            group.options.forEachIndexed { index, option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        expanded = false
                        onSelected(index)
                    },
                    leadingIcon =
                        if (index == activeIndex) {
                            {
                                Icon(
                                    imageVector = PebblifyIcons.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            null
                        },
                )
            }
        }
    }
}

private val WATCH_CHIPS =
    listOf(
        WatchState.UNWATCHED to R.string.search_filter_unwatched,
        WatchState.WATCHED to R.string.search_filter_watched,
    )

/** Air above and below each chip card, so the two rows read as two rows and not one block. */
private val ChannelCardGutter = 10.dp

/** Air inside a chip card, above and below the chips. */
private val ChannelChipInset = 8.dp
