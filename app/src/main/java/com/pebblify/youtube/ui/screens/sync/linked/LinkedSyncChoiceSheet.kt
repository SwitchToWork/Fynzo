package com.pebblify.youtube.ui.screens.sync.linked

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.PebbleTubeSheetHeader
import com.pebblify.youtube.ui.components.shared.PebbleSwitchRow
import com.pebblify.youtube.ui.components.shared.quickactions.QuickActionRow
import com.pebblify.youtube.ui.components.shared.quickactions.QuickActionsGroup
import com.pebblify.youtube.ui.components.shared.quickactions.QuickActionsSheet
import com.pebblify.youtube.ui.screens.sync.COLLECTION_KEYS
import com.pebblify.youtube.ui.screens.sync.collectionDescription
import com.pebblify.youtube.ui.screens.sync.collectionIcon
import com.pebblify.youtube.ui.screens.sync.collectionLabel

/** A switch per collection: off leaves it out of what this device sends and takes in. */
@Composable
internal fun LinkedSyncChoiceSheet(
    leftOut: Set<String>,
    onLeftOut: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    QuickActionsSheet(onDismiss = onDismiss, expandFully = true) {
        PebbleTubeSheetHeader(
            title = stringResource(R.string.linked_sync_choice),
            subtitle = stringResource(R.string.linked_sync_choice_body),
            onClose = null,
            showDragHandle = false,
            dividerAlpha = null,
        )
        QuickActionsGroup(
            title = null,
            rows =
                COLLECTION_KEYS.map { key ->
                    QuickActionRow(key) { shape ->
                        PebbleSwitchRow(
                            title = collectionLabel(key),
                            checked = key !in leftOut,
                            onCheckedChange = { on -> onLeftOut(if (on) leftOut - key else leftOut + key) },
                            supportingText = collectionDescription(key),
                            leadingIcon = collectionIcon(key),
                            shape = shape,
                        )
                    }
                },
        )
    }
}
