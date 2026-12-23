package com.pebblify.youtube.ui.screens.sync.linked

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.PebbleActionButtonPair
import com.pebblify.youtube.ui.components.shared.PebblePairAction
import com.pebblify.youtube.ui.screens.sync.SyncOption
import com.pebblify.youtube.ui.screens.sync.SyncOptions
import com.pebblify.youtube.ui.screens.sync.SyncSection

private val IntroInset = 4.dp

/**
 * The page before this device is linked: what linking does, the two ways most people start as
 * buttons, and the rarer ways as rows. A device without a camera ([hostOnly]) starts by showing a
 * code instead of scanning one.
 */
@Composable
internal fun LinkedStart(
    hostOnly: Boolean,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onJoinWithAdmin: () -> Unit,
    onShowCode: () -> Unit,
    onRestore: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = IntroInset),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.linked_intro_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(R.string.linked_intro_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val create = PebblePairAction(PebblifyIcons.AddLink, stringResource(R.string.linked_create_title), onCreate)
    val join =
        SyncOption(
            Icons.Filled.QrCodeScanner,
            stringResource(R.string.linked_join_title),
            stringResource(R.string.linked_join_body),
            onJoin,
        )
    val showCode =
        SyncOption(
            Icons.Filled.QrCode2,
            stringResource(R.string.linked_show_code_title),
            stringResource(R.string.linked_show_code_body),
            onShowCode,
        )
    val second = if (hostOnly) showCode else join
    PebbleActionButtonPair(primary = create, secondary = PebblePairAction(second.icon, second.title, second.onClick))
    SyncSection(stringResource(R.string.linked_other_ways)) {
        SyncOptions(
            listOfNotNull(
                if (hostOnly) join else null,
                SyncOption(
                    PebblifyIcons.Dns,
                    stringResource(R.string.linked_join_admin_title),
                    stringResource(R.string.linked_join_admin_body),
                    onJoinWithAdmin,
                ),
                if (hostOnly) null else showCode,
                SyncOption(
                    PebblifyIcons.Key,
                    stringResource(R.string.linked_restore_title),
                    stringResource(R.string.linked_restore_body),
                    onRestore,
                ),
            ),
        )
    }
}
