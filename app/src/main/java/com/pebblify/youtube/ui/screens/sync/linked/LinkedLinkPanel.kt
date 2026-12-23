package com.pebblify.youtube.ui.screens.sync.linked

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.sync2.service.LinkPhase
import com.pebblify.youtube.ui.components.shared.LocalDpadNavigation
import com.pebblify.youtube.ui.screens.sync.QrCodeImage
import com.pebblify.youtube.ui.screens.sync.SyncActionRow
import com.pebblify.youtube.ui.screens.sync.SyncBusyContent
import com.pebblify.youtube.ui.screens.sync.SyncCard
import com.pebblify.youtube.ui.screens.sync.SyncFailedContent
import com.pebblify.youtube.ui.screens.sync.SyncSasContent
import com.pebblify.youtube.ui.screens.sync.SyncStepHeader
import com.pebblify.youtube.ui.screens.sync.dpadQrPlate

/** Adding or joining a device: the code to show, the six digits to compare, and the outcome. */
@Composable
internal fun LinkedLinkPanel(
    phase: LinkPhase,
    onAnswer: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    when (phase) {
        LinkPhase.Idle -> {}

        is LinkPhase.Waiting -> {
            val code = phase.code
            val cancel: @Composable () -> Unit = {
                SyncActionRow(confirmLabel = stringResource(R.string.linked_cancel), onConfirm = onClose)
            }
            if (code == null) {
                SyncBusyContent(stringResource(R.string.linked_waiting))
                cancel()
            } else {
                // A remote lands on Cancel; above the code, focusing it leaves the whole code on screen.
                val dpad = LocalDpadNavigation.current
                SyncStepHeader(
                    icon = Icons.Filled.QrCode2,
                    title = stringResource(R.string.linked_scan_this_code),
                    body = stringResource(R.string.linked_scan_this_code_body),
                )
                if (dpad) cancel()
                SyncCard(
                    modifier = Modifier.dpadQrPlate(bringIntoView = true),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                ) {
                    QrCodeImage(code, Modifier.fillMaxWidth().aspectRatio(1f).padding(16.dp))
                }
                if (!dpad) cancel()
            }
        }

        is LinkPhase.Confirm -> {
            SyncSasContent(phase.sas, onConfirm = onAnswer)
        }

        LinkPhase.Asked -> {
            SyncBusyContent(stringResource(R.string.linked_asked))
            SyncActionRow(confirmLabel = stringResource(R.string.linked_cancel), onConfirm = onClose)
        }

        LinkPhase.Linking -> {
            SyncBusyContent(stringResource(R.string.linked_linking))
        }

        LinkPhase.Done -> {
            SyncStepHeader(
                icon = PebblifyIcons.CheckCircle,
                title = stringResource(R.string.linked_done_title),
                body = stringResource(R.string.linked_done_body),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            SyncActionRow(confirmLabel = stringResource(R.string.linked_done), onConfirm = onClose)
        }

        is LinkPhase.Failed -> {
            SyncFailedContent(phase.error.message(), onRetry = onClose)
        }
    }
}
