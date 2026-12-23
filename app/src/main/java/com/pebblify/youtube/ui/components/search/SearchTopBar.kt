package com.pebblify.youtube.ui.components.search

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.PebbleTubeSearchField

/**
 * The Search tab's bar, laid out the way YouTube lays its own out: the back affordance and the mic
 * sit outside the field, and the field itself is a slim pill carrying only the query and its clear
 * button.
 *
 * Back always leaves the screen. There is no collapse state to fall into first — the suggestions
 * list is part of this screen, not a surface stacked on top of it.
 *
 * The shell's scaffold already insets its content for the status bar, so this row adds none.
 */
@Composable
fun SearchTopBar(
    textFieldState: TextFieldState,
    onSearch: (String) -> Unit,
    onBack: () -> Unit,
    onVoiceSearch: (() -> Unit)?,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onFieldFocused: () -> Unit = {},
    actions: (@Composable () -> Unit)? = null,
    privateKeyboard: Boolean = false,
) {
    androidx.compose.foundation.layout.Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(
                    start = com.pebblify.youtube.ui.components.shared.ChipRowGutter,
                    end = com.pebblify.youtube.ui.components.shared.ChipRowGutter,
                    top = SearchBarCardGutter,
                )
                .clip(
                    androidx.compose.foundation.shape.RoundedCornerShape(
                        com.pebblify.youtube.ui.pebble.PebbleDim.card,
                    ),
                )
                .background(com.pebblify.youtube.ui.pebble.pebble.card),
    ) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = BarHorizontalPadding, vertical = BarVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(ItemSpacing),
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = PebblifyIcons.ArrowBack,
                contentDescription = stringResource(R.string.btn_back),
            )
        }

        PebbleTubeSearchField(
            state = textFieldState,
            placeholder = stringResource(R.string.search_videos_channels_placeholder),
            modifier = Modifier.weight(1f),
            onSearch = onSearch,
            focusRequester = focusRequester,
            onFieldFocused = onFieldFocused,
            privateKeyboard = privateKeyboard,
        )

        if (onVoiceSearch != null) {
            IconButton(onClick = onVoiceSearch) {
                Icon(
                    imageVector = PebblifyIcons.Mic,
                    contentDescription = stringResource(R.string.voice_search_cd),
                )
            }
        }

        actions?.invoke()
    }
    }
}

/** The gap above the header card. */
private val SearchBarCardGutter = 6.dp

/** The filter and layout affordances, shown only once results are on screen. */
@Composable
fun SearchTopBarActions(
    activeFilterCount: Int,
    isGridMode: Boolean,
    onOpenFilters: () -> Unit,
    onToggleGridMode: () -> Unit,
) {
    BadgedBox(
        badge = { if (activeFilterCount > 0) Badge { Text(activeFilterCount.toString()) } },
    ) {
        IconButton(onClick = onOpenFilters) {
            Icon(
                imageVector = PebblifyIcons.Sliders,
                contentDescription = stringResource(R.string.search_filters_title),
            )
        }
    }
    IconButton(onClick = onToggleGridMode) {
        Icon(
            imageVector = if (isGridMode) Icons.Rounded.ViewList else PebblifyIcons.Grid,
            contentDescription = stringResource(R.string.search_toggle_view_mode),
        )
    }
}

private val BarHorizontalPadding = 4.dp
private val BarVerticalPadding = 4.dp
private val ItemSpacing = 2.dp
