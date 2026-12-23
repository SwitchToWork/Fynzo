package com.pebblify.youtube.ui.screens.subscriptions

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.data.model.Channel
import com.pebblify.youtube.ui.components.shared.PebbleChipRowCard
import com.pebblify.youtube.ui.components.shared.PebbleFilterChip

internal val GroupRowHorizontalPadding = 12.dp
private val GroupRowVerticalPadding = 8.dp
private val GroupChipSpacing = 8.dp
private val GroupEditButtonSize = 32.dp
private val GroupEditGlyphSize = 18.dp
private val PostsDividerHeight = 24.dp
private val HeaderTopPadding = 8.dp
private val HeaderBottomPadding = 12.dp

/**
 * The top of the Subscriptions feed: the channel shortcuts, then the chips that pick a group. With
 * [onPostsClick], a Posts chip leads the row and switches the feed below between videos and posts;
 * a divider sets it apart from the group chips, since it is selected alongside one of them.
 */
@Composable
internal fun SubscriptionsFeedHeader(
    state: SubscriptionsUiState,
    topChannels: List<Channel>,
    onChannelClick: (Channel) -> Unit,
    onViewAllClick: () -> Unit,
    onMusicSubscriptionsClick: () -> Unit,
    onGroupSelected: (String?) -> Unit,
    onManageGroups: () -> Unit,
    modifier: Modifier = Modifier,
    postsSelected: Boolean = false,
    onPostsClick: (() -> Unit)? = null,
    pinnedCount: Int = 0,
    onTogglePin: ((Channel) -> Unit)? = null,
) {
    Column(modifier = modifier) {
        SubscriptionsQuickAccessRow(
            channels = topChannels,
            onChannelClick = onChannelClick,
            onViewAllClick = onViewAllClick,
            onMusicClick = onMusicSubscriptionsClick,
            pinnedCount = pinnedCount,
            onTogglePin = onTogglePin,
            newUploadChannelIds = state.newUploadChannelIds,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = HeaderTopPadding, bottom = HeaderBottomPadding),
        )

        // The same card every other chip row in the app sits in, so this page's tabs read as the
        // same element as Home's, Search's and the channel's.
        PebbleChipRowCard(fillWidth = false) {
        Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .horizontalScroll(rememberScrollState())
                    .padding(
                        horizontal = GroupRowHorizontalPadding,
                        vertical = GroupRowVerticalPadding,
                    ),
            horizontalArrangement = Arrangement.spacedBy(GroupChipSpacing, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onPostsClick != null) {
                PebbleFilterChip(
                    label = stringResource(R.string.tab_posts),
                    selected = postsSelected,
                    onClick = onPostsClick,
                )
                VerticalDivider(modifier = Modifier.height(PostsDividerHeight))
            }
            val chips = state.groupChips()
            val selected = state.selectedChip(chips)
            if (state.allChipShown(chips)) {
                PebbleFilterChip(
                    label = stringResource(R.string.group_all),
                    selected = selected == null,
                    onClick = { onGroupSelected(null) },
                )
            }
            chips.forEach { group ->
                PebbleFilterChip(
                    label = if (group.isUngrouped()) stringResource(R.string.group_ungrouped) else group.name,
                    selected = selected == group.name,
                    onClick = { onGroupSelected(group.name) },
                )
            }
        }
            // At the card's right edge, where a row's action belongs, rather than trailing the chips
            // wherever the scroll happens to leave it.
            IconButton(
                onClick = onManageGroups,
                modifier = Modifier.size(GroupEditButtonSize),
            ) {
                Icon(
                    imageVector = PebblifyIcons.Edit,
                    contentDescription = stringResource(R.string.manage_groups),
                    modifier = Modifier.size(GroupEditGlyphSize),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        }
    }
}
