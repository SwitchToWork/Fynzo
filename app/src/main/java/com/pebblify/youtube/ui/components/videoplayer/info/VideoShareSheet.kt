package com.pebblify.youtube.ui.components.videoplayer.info

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.platform.ShareTargetChosenReceiver
import com.pebblify.youtube.ui.components.shared.PebbleTubeNavRow
import com.pebblify.youtube.ui.components.shared.PebbleTubeSheetHeader
import com.pebblify.youtube.ui.components.shared.PebbleTubeSwitch
import com.pebblify.youtube.ui.components.shared.quickactions.QuickActionRow
import com.pebblify.youtube.ui.components.shared.quickactions.QuickActionsGroup
import com.pebblify.youtube.ui.components.shared.quickactions.QuickActionsSheet
import com.pebblify.youtube.ui.components.shared.rememberShareLinksWithoutText
import com.pebblify.youtube.utils.copyLinkToClipboard
import com.pebblify.youtube.utils.formatDuration
import com.pebblify.youtube.utils.shareVideoIntent
import com.pebblify.youtube.utils.videoSendIntent
import com.pebblify.youtube.utils.youtubeShortsUrl
import com.pebblify.youtube.utils.youtubeWatchUrl

private val StartAtSpacing = 8.dp

/** The video a share sheet shares. [startSeconds] is where it is playing, or null when a start time makes no sense. */
internal class ShareSubject(
    val videoId: String,
    val title: String,
    val isShort: Boolean,
    val startSeconds: Long?,
)

/**
 * What the one Share button opens: a start time, the apps shared to recently, Copy link, and the
 * system share sheet for everything else. The system sheet tells Flow which app was picked, which is
 * how the recent apps are learned; nothing here guesses at apps.
 */
@Composable
internal fun VideoShareSheet(
    subject: ShareSubject,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val linkOnly by rememberShareLinksWithoutText()
    val targets by rememberRecentShareTargets()
    var atTime by rememberSaveable(subject.videoId) { mutableStateOf(false) }
    val start = subject.startSeconds?.takeIf { atTime }

    QuickActionsSheet(onDismiss = onDismiss) { sheet ->
        PebbleTubeSheetHeader(
            title = stringResource(R.string.share),
            onClose = sheet::close,
            showDragHandle = false,
            dividerAlpha = null,
            actions = {
                subject.startSeconds?.let { seconds ->
                    StartAtToggle(seconds = seconds, checked = atTime, onCheckedChange = { atTime = it })
                }
            },
        )
        if (targets.isNotEmpty()) {
            RecentShareTargetRow(targets) { target ->
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                sheet.hideThen {
                    val send = videoSendIntent(context, subject.videoId, subject.title, linkOnly, subject.isShort, start)
                    sendTo(context, send.setComponent(target.component), subject, linkOnly, start)
                    onDismiss()
                }
            }
        }
        QuickActionsGroup(
            title = null,
            rows =
                listOf(
                    QuickActionRow("copy_link") { shape ->
                        PebbleTubeNavRow(
                            title = stringResource(R.string.player_action_copy_link),
                            leadingIcon = PebblifyIcons.Link,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                                copyLink(context, subject, start)
                                sheet.close()
                            },
                            showChevron = false,
                            shape = shape,
                        )
                    },
                    QuickActionRow("more_apps") { shape ->
                        PebbleTubeNavRow(
                            title = stringResource(R.string.share_more_apps),
                            leadingIcon = PebblifyIcons.Apps,
                            onClick = {
                                sheet.hideThen {
                                    openChooser(context, subject, linkOnly, start)
                                    onDismiss()
                                }
                            },
                            showChevron = false,
                            shape = shape,
                        )
                    },
                ),
        )
    }
}

@Composable
private fun StartAtToggle(
    seconds: Long,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                .padding(horizontal = StartAtSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.share_start_at, formatDuration(seconds.toInt())),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(StartAtSpacing))
        PebbleTubeSwitch(checked = checked, onCheckedChange = null)
    }
}

private fun copyLink(
    context: Context,
    subject: ShareSubject,
    start: Long?,
) {
    val url = if (subject.isShort) youtubeShortsUrl(subject.videoId) else youtubeWatchUrl(subject.videoId, start)
    copyLinkToClipboard(context, url, if (start != null) R.string.link_with_timestamp_copied else R.string.link_copied)
}

private fun openChooser(
    context: Context,
    subject: ShareSubject,
    linkOnly: Boolean,
    start: Long?,
) {
    context.startActivity(
        shareVideoIntent(
            context,
            subject.videoId,
            subject.title,
            linkOnly,
            subject.isShort,
            start,
            onChosen = ShareTargetChosenReceiver.callback(context),
        ),
    )
}

/** Sends straight to an app picked before; if it can no longer take the share, the system sheet opens instead. */
private fun sendTo(
    context: Context,
    send: Intent,
    subject: ShareSubject,
    linkOnly: Boolean,
    start: Long?,
) {
    try {
        context.startActivity(send)
        send.component?.let { ShareTargetChosenReceiver.record(context, it) }
    } catch (_: ActivityNotFoundException) {
        openChooser(context, subject, linkOnly, start)
    } catch (_: SecurityException) {
        openChooser(context, subject, linkOnly, start)
    }
}
