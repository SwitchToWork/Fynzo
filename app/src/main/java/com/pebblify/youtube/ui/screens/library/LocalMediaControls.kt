package com.pebblify.youtube.ui.screens.library

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import com.pebblify.youtube.ui.components.shared.PebbleChipRowCard
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.PebbleFilterChip
import com.pebblify.youtube.ui.components.shared.PebbleSortChip

/**
 * The chips under the search field: All or Folders, then sort and the filters that apply to this
 * tab. Video-only filters (quality, orientation, unwatched) are left out on the Music tab.
 */
@Composable
internal fun LocalMediaFilterBar(
    isVideos: Boolean,
    view: LocalView,
    filters: LocalFilters,
    onViewChange: (LocalView) -> Unit,
    onFiltersChange: ((LocalFilters) -> LocalFilters) -> Unit,
    modifier: Modifier = Modifier,
) {
    PebbleChipRowCard(fillWidth = false) {
Row(
        modifier = modifier.padding(PaddingValues(horizontal = 16.dp)),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        run {
            PebbleFilterChip(
                stringResource(R.string.local_view_all),
                selected = view == LocalView.ALL,
                onClick = { onViewChange(LocalView.ALL) },
            )
        }
        run {
            PebbleFilterChip(
                stringResource(R.string.local_view_folders),
                selected = view == LocalView.FOLDERS,
                onClick = { onViewChange(LocalView.FOLDERS) },
            )
        }
        run {
            PebbleSortChip(
                options = LocalSort.entries,
                selected = filters.sort,
                default = LocalSort.DATE_ADDED,
                label = { stringResource(it.labelRes) },
                onSelected = { sort -> onFiltersChange { it.copy(sort = sort) } },
            )
        }
        run {
            PebbleSortChip(
                options = LengthFilter.entries,
                selected = filters.length,
                default = LengthFilter.ANY,
                label = { stringResource(it.labelRes) },
                onSelected = { length -> onFiltersChange { it.copy(length = length) } },
            )
        }
        if (isVideos) {
            run {
                PebbleSortChip(
                    options = QualityFilter.entries,
                    selected = filters.quality,
                    default = QualityFilter.ANY,
                    label = { stringResource(it.labelRes) },
                    onSelected = { quality -> onFiltersChange { it.copy(quality = quality) } },
                )
            }
            run {
                PebbleFilterChip(
                    stringResource(R.string.local_filter_unwatched),
                    selected = filters.unwatchedOnly,
                    onClick = { onFiltersChange { it.copy(unwatchedOnly = !it.unwatchedOnly) } },
                )
            }
            run {
                PebbleFilterChip(
                    stringResource(R.string.local_filter_portrait),
                    selected = filters.portraitOnly,
                    onClick = { onFiltersChange { it.copy(portraitOnly = !it.portraitOnly) } },
                )
            }
        }
    }
    }
}
