package com.pebblify.youtube.ui.screens.music.collection

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.layout.topbar.PebbleSearchTopBar
import com.pebblify.youtube.ui.components.layout.topbar.PebbleTubeTopBar

/** What the top bar is doing: showing the page, searching it, or counting a selection. */
internal class CollectionTopBarState(
    val title: String,
    val searchQuery: String?,
    val selectedCount: Int?,
    val allSelected: Boolean,
    val hasSongs: Boolean,
)

internal class CollectionTopBarActions(
    val onBack: () -> Unit,
    val onOpenSearch: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val onCloseSearch: () -> Unit,
    val onSelect: () -> Unit,
    val onClearSelection: () -> Unit,
    val onSelectAll: () -> Unit,
)

/**
 * The page's bar: its name once the header scrolls away, Search and Select. While searching the
 * bar is the field and back closes it; in select mode it counts the selection and back leaves it.
 */
@Composable
internal fun MusicCollectionTopBar(
    state: CollectionTopBarState,
    actions: CollectionTopBarActions,
) {
    val selected = state.selectedCount
    if (state.searchQuery != null && selected == null) {
        PebbleSearchTopBar(
            query = state.searchQuery,
            onQueryChange = actions.onQueryChange,
            onClose = actions.onCloseSearch,
            placeholder = stringResource(R.string.search_in_playlist),
            releaseFocusWithKeyboard = true,
        )
        return
    }
    PebbleTubeTopBar(
        title = if (selected != null) pluralStringResource(R.plurals.selected_count_template, selected, selected) else state.title,
        onBack = if (selected != null) actions.onClearSelection else actions.onBack,
        actions = {
            if (selected != null) {
                IconButton(onClick = actions.onSelectAll) {
                    Icon(
                        imageVector = if (state.allSelected) PebblifyIcons.CheckBox else Icons.Rounded.SelectAll,
                        contentDescription = stringResource(if (state.allSelected) R.string.deselect_all else R.string.select_all),
                    )
                }
                return@PebbleTubeTopBar
            }
            if (state.hasSongs) {
                IconButton(onClick = actions.onOpenSearch) {
                    Icon(PebblifyIcons.Search, contentDescription = stringResource(R.string.search_in_playlist))
                }
                IconButton(onClick = actions.onSelect) {
                    Icon(PebblifyIcons.Checklist, contentDescription = stringResource(R.string.select_songs))
                }
            }
        },
    )
}
