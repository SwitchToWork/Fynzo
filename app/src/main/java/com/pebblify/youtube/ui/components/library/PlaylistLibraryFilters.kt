package com.pebblify.youtube.ui.components.library

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.pebblify.youtube.ui.components.shared.PebbleChipRowCard
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.data.model.PlaylistInfo
import com.pebblify.youtube.data.playlist.PlaylistListOrder
import com.pebblify.youtube.ui.components.shared.PebbleFilterChip
import com.pebblify.youtube.ui.components.shared.PebbleSortChip
import com.pebblify.youtube.ui.components.shared.MediaKind

private val FilterRowPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
private val MenuIconSize = 16.dp

internal enum class PlaylistOwnershipFilter {
    All,
    Owned,
    Saved,
    ;

    fun select(
        owned: List<PlaylistInfo>,
        saved: List<PlaylistInfo>,
    ): List<PlaylistInfo> =
        when (this) {
            All -> (owned + saved).distinctBy(PlaylistInfo::id)
            Owned -> owned
            Saved -> saved
        }
}

@Composable
internal fun PlaylistLibraryFilterRow(
    selectedKind: MediaKind,
    onKindSelected: (MediaKind) -> Unit,
    selectedOwnership: PlaylistOwnershipFilter,
    onOwnershipSelected: (PlaylistOwnershipFilter) -> Unit,
    selectedOrder: PlaylistListOrder,
    onOrderSelected: (PlaylistListOrder) -> Unit,
    showKinds: Boolean = true,
) {
    var ownershipExpanded by remember { mutableStateOf(false) }

    // The card hugs its chips: the row is as wide as what it holds, not the screen.
    PebbleChipRowCard(fillWidth = false) {
        Row(
            modifier = Modifier.padding(FilterRowPadding),
            horizontalArrangement = Arrangement.spacedBy(ChipSpacingForRow),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showKinds) {
                MediaKind.entries.forEach { kind ->
            PebbleFilterChip(
                label = stringResource(kind.labelRes),
                selected = selectedKind == kind,
                onClick = { onKindSelected(kind) },
            )
                }
            }

            Box {
                PebbleFilterChip(
                    label = selectedOwnership.label(),
                    selected = selectedOwnership != PlaylistOwnershipFilter.All,
                    onClick = { ownershipExpanded = true },
                )
                DropdownMenu(
                    expanded = ownershipExpanded,
                    onDismissRequest = { ownershipExpanded = false },
                ) {
                    PlaylistOwnershipFilter.entries.forEach { filter ->
                        DropdownMenuItem(
                            text = { Text(filter.label()) },
                            leadingIcon =
                                if (filter == selectedOwnership) {
                                    {
                                        Icon(
                                            imageVector = PebblifyIcons.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(MenuIconSize),
                                        )
                                    }
                                } else {
                                    null
                                },
                            onClick = {
                                ownershipExpanded = false
                                onOwnershipSelected(filter)
                            },
                        )
                    }
                }
            }

            PebbleSortChip(
                options = PlaylistListOrder.entries,
                selected = selectedOrder,
                default = PlaylistListOrder.NEWEST,
                label = { it.label() },
                onSelected = onOrderSelected,
            )
        }
    }
}

@Composable
private fun PlaylistListOrder.label(): String =
    stringResource(
        when (this) {
            PlaylistListOrder.NEWEST -> R.string.playlists_sort_newest
            PlaylistListOrder.OLDEST -> R.string.playlists_sort_oldest
            PlaylistListOrder.NAME -> R.string.playlists_sort_name
            PlaylistListOrder.CUSTOM -> R.string.playlists_sort_custom
        },
    )

@Composable
private fun PlaylistOwnershipFilter.label(): String =
    stringResource(
        when (this) {
            PlaylistOwnershipFilter.All -> R.string.search_filter_all
            PlaylistOwnershipFilter.Owned -> R.string.playlist_filter_owned
            PlaylistOwnershipFilter.Saved -> R.string.saved
        },
    )

/** One gap for every chip row, so they line up across screens. */
private val ChipSpacingForRow = 8.dp
