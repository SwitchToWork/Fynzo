package com.pebblify.youtube.ui.screens.sync.linked

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.PebbleTubeNavRow
import com.pebblify.youtube.ui.components.shared.PebbleSwitchRow
import com.pebblify.youtube.ui.screens.sync.COLLECTION_KEYS
import com.pebblify.youtube.ui.screens.sync.SyncRowGroup
import com.pebblify.youtube.ui.screens.sync.SyncSection
import com.pebblify.youtube.ui.screens.sync.collectionLabel

/** How this device takes part in the group, whatever the other devices do. */
@Composable
internal fun LinkedThisDeviceRows(
    autoSync: Boolean,
    leftOut: Set<String>,
    busy: Boolean,
    onAutoSync: (Boolean) -> Unit,
    onLeftOut: (Set<String>) -> Unit,
) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    SyncSection(stringResource(R.string.linked_this_device)) {
        SyncRowGroup(count = 2) { index, shape ->
            if (index == 0) {
                PebbleSwitchRow(
                    title = stringResource(R.string.linked_auto_sync),
                    checked = autoSync,
                    onCheckedChange = onAutoSync,
                    supportingText = stringResource(if (autoSync) R.string.linked_auto_sync_on else R.string.linked_auto_sync_off),
                    leadingIcon = PebblifyIcons.Refresh,
                    enabled = !busy,
                    shape = shape,
                )
            } else {
                PebbleTubeNavRow(
                    title = stringResource(R.string.linked_sync_choice),
                    onClick = { choosing = true },
                    supportingText = choiceSummary(leftOut),
                    leadingIcon = PebblifyIcons.Checklist,
                    enabled = !busy,
                    shape = shape,
                )
            }
        }
    }
    if (choosing) LinkedSyncChoiceSheet(leftOut, onLeftOut, onDismiss = { choosing = false })
}

@Composable
private fun choiceSummary(leftOut: Set<String>): String {
    val left = COLLECTION_KEYS.filter { it in leftOut }
    return when {
        left.isEmpty() -> stringResource(R.string.linked_sync_choice_all)
        left.size <= 2 -> stringResource(R.string.linked_sync_choice_except, left.map { collectionLabel(it) }.joinToString())
        else -> stringResource(R.string.linked_sync_choice_count, COLLECTION_KEYS.size - left.size, COLLECTION_KEYS.size)
    }
}
