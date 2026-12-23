package com.pebblify.youtube.ui.screens.subscriptions

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.ChannelOrganizeActions

/**
 * The long-press menu of a subscribed channel: pin or unpin it, open it where a tap does something
 * else, and the note and group actions every channel menu has.
 */
@Composable
internal fun SubscriptionChannelMenu(
    expanded: Boolean,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onOpenChannel: (() -> Unit)? = null,
    organize: ChannelOrganizeActions? = null,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(if (isPinned) R.string.subscriptions_unpin_channel else R.string.subscriptions_pin_channel)) },
            leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
            onClick = {
                onDismiss()
                onTogglePin()
            },
        )
        if (onOpenChannel != null) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.subscriptions_open_channel)) },
                leadingIcon = { Icon(PebblifyIcons.AccountCircle, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onOpenChannel()
                },
            )
        }
        val onAddNote = organize?.onAddNote
        val onManageGroups = organize?.onManageGroups
        if (onAddNote != null || onManageGroups != null) HorizontalDivider()
        if (onAddNote != null) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.note_add)) },
                leadingIcon = { Icon(Icons.Filled.StickyNote2, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onAddNote()
                },
            )
        }
        if (onManageGroups != null) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.channel_add_to_group)) },
                leadingIcon = { Icon(PebblifyIcons.Folder, contentDescription = null) },
                onClick = {
                    onDismiss()
                    onManageGroups()
                },
            )
        }
    }
}
