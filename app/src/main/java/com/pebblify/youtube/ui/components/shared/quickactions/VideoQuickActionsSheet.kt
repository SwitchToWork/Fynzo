package com.pebblify.youtube.ui.components.shared.quickactions

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import android.content.ClipData
import android.os.Build
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistRemove
import androidx.compose.material.icons.filled.QueuePlayNext
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.youtube.R
import com.pebblify.youtube.data.model.Video
import com.pebblify.youtube.data.model.VideoCollaborator
import com.pebblify.youtube.ui.components.shared.PebbleTubeNavRow
import com.pebblify.youtube.ui.components.shared.LocalYouTubeFramesOnly
import com.pebblify.youtube.ui.components.shared.MediaThumbnail
import com.pebblify.youtube.ui.components.shared.SaveVideoSheet
import com.pebblify.youtube.ui.components.shared.card.LocalVideoCardPreferences
import com.pebblify.youtube.ui.components.shared.card.isWatchedProgress
import com.pebblify.youtube.ui.components.shared.card.rememberCardTitle
import com.pebblify.youtube.ui.components.shared.card.rememberCollaboratorChannelDisplayName
import com.pebblify.youtube.ui.components.shared.card.rememberCollaboratorItems
import com.pebblify.youtube.ui.components.shared.card.rememberWatchProgress
import com.pebblify.youtube.ui.components.shared.collaboratorRows
import com.pebblify.youtube.ui.components.shared.rememberVideoShareAction
import com.pebblify.youtube.utils.youtubeWatchUrl
import kotlinx.coroutines.launch

private enum class VideoMenuPage { Actions, Details, Collaborators, BlockChannel, Save, ReportAi }

/**
 * A video's menu. [title], [thumbnailUrl] and [youTubeFrames] are what the card shows, so a DeArrow title stays the
 * same in the menu. [showChannel] is false where the screen already is the channel. A playlist that
 * can drop the video passes [onRemoveFromCollection] with its [removeFromCollectionLabel] and icon;
 * it is the last row of the Options group. [whyShown] says why a feed shows
 * the video, on the Details page. [onPlayNow] puts Play now first in the Playback group, for a video
 * that is not open yet, such as one shared to Flow.
 */
@Composable
fun VideoQuickActionsBottomSheet(
    video: Video,
    onDismiss: () -> Unit,
    title: String = rememberCardTitle(video),
    thumbnailUrl: String = video.thumbnailUrl,
    youTubeFrames: Boolean = LocalYouTubeFramesOnly.current && !video.isShort,
    showChannel: Boolean = true,
    whyShown: String? = null,
    onRemoveFromCollection: (() -> Unit)? = null,
    removeFromCollectionLabel: String? = null,
    removeFromCollectionIcon: ImageVector = PebblifyIcons.PlaylistRemove,
    onPlayNow: (() -> Unit)? = null,
    onMoveToTop: (() -> Unit)? = null,
    onMoveToBottom: (() -> Unit)? = null,
    viewModel: QuickActionsViewModel = sharedQuickActionsViewModel(),
) {
    var page by rememberSaveable(video.id) { mutableStateOf(VideoMenuPage.Actions) }
    val collaborators = rememberCollaboratorItems(video)
    val toActions = { page = VideoMenuPage.Actions }

    if (page == VideoMenuPage.Save) {
        SaveVideoSheet(video = video, onDismiss = onDismiss)
        return
    }

    QuickActionsSheet(
        onDismiss = onDismiss,
        page = page,
        onBack = if (page == VideoMenuPage.Actions) null else toActions,
    ) { sheet ->
        val close = sheet::close
        when (page) {
            VideoMenuPage.Details -> {
                QuickActionsPageHeader(title = stringResource(R.string.details_metadata), onBack = toActions, onClose = close)
                MediaDetailsPage(subject = video.toDetailsSubject(rememberCardTitle(video), whyShown))
            }

            VideoMenuPage.ReportAi -> {
                AiReportPage(video = video, viewModel = viewModel, onBack = toActions, onClose = close)
            }

            VideoMenuPage.Collaborators -> {
                QuickActionsPageHeader(title = stringResource(R.string.collaborators), onBack = toActions, onClose = close)
                QuickActionsGroup(title = null, rows = collaboratorRows(collaborators, onOpened = close, viewModel = viewModel))
            }

            VideoMenuPage.BlockChannel -> {
                QuickActionsPageHeader(title = stringResource(R.string.dont_show_which_channel), onBack = toActions, onClose = close)
                QuickActionsGroup(title = null, rows = blockChannelRows(video, collaborators, viewModel, close))
            }

            else -> {
                QuickActionsHeader(
                    title = title,
                    subtitle = rememberCollaboratorChannelDisplayName(video.channelName, collaborators),
                ) {
                    MediaThumbnail(
                        videoId = video.id,
                        thumbnailUrl = thumbnailUrl,
                        width = QuickActionsDefaults.VideoArtworkWidth,
                        shape = MaterialTheme.shapes.medium,
                        showWatchProgress = LocalVideoCardPreferences.current.showWatchProgress,
                        youTubeFrames = youTubeFrames,
                    )
                }
                VideoPrimaryActions(video, viewModel, onSave = { sheet.hideThen { page = VideoMenuPage.Save } }, onDismiss = close)
                if (!video.isShort) {
                    QuickActionsGroup(
                        title = stringResource(R.string.playback_header),
                        rows = playbackRows(video, viewModel, close, onPlayNow),
                    )
                }
                if (showChannel && video.channelId.isNotBlank()) {
                    QuickActionsGroup(
                        title = stringResource(R.string.section_channel),
                        rows =
                            listOf(
                                channelRow(video, collaborators, viewModel, close) {
                                    page = VideoMenuPage.Collaborators
                                },
                            ),
                    )
                }
                QuickActionsGroup(
                    title = stringResource(R.string.section_algorithm),
                    rows =
                        feedRows(
                            video = video,
                            viewModel = viewModel,
                            onDismiss = close,
                            onReportAi = { page = VideoMenuPage.ReportAi },
                            onPickChannelToBlock =
                                { page = VideoMenuPage.BlockChannel }.takeIf { collaborators.count { it.channelId.isNotBlank() } > 1 },
                        ),
                )
                val removeRow =
                    if (onRemoveFromCollection != null && removeFromCollectionLabel != null) {
                        actionRow("remove", removeFromCollectionIcon, removeFromCollectionLabel, destructive = true) {
                            onRemoveFromCollection()
                            close()
                        }
                    } else {
                        null
                    }
                val moveRows =
                    listOfNotNull(
                        onMoveToTop?.let { move ->
                            actionRow("move_to_top", Icons.Filled.VerticalAlignTop, stringResource(R.string.playlist_move_to_top)) {
                                move()
                                close()
                            }
                        },
                        onMoveToBottom?.let { move ->
                            actionRow(
                                "move_to_bottom",
                                Icons.Filled.VerticalAlignBottom,
                                stringResource(R.string.playlist_move_to_bottom),
                            ) {
                                move()
                                close()
                            }
                        },
                    )
                QuickActionsGroup(
                    title = stringResource(R.string.section_options),
                    rows = moreRows(video, viewModel, close) { page = VideoMenuPage.Details } + moveRows + listOfNotNull(removeRow),
                )
            }
        }
    }
}

@Composable
private fun VideoPrimaryActions(
    video: Video,
    viewModel: QuickActionsViewModel,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val watchLaterIds by viewModel.watchLaterIds.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedVideoIds.collectAsStateWithLifecycle()
    val isDownloaded = video.id in downloadedIds
    QuickActionsPrimaryGroup(
        listOf(
            QuickPrimaryAction(icon = PebblifyIcons.PlaylistAdd, label = stringResource(R.string.save), onClick = onSave),
            QuickPrimaryAction(
                icon = PebblifyIcons.Clock,
                checkedIcon = PebblifyIcons.Clock,
                label = stringResource(R.string.watch_later),
                checked = video.id in watchLaterIds,
                onClick = { viewModel.toggleWatchLater(video) },
            ),
            QuickPrimaryAction(
                icon = PebblifyIcons.Download,
                checkedIcon = PebblifyIcons.Download,
                label = stringResource(if (isDownloaded) R.string.downloaded else R.string.download),
                checked = isDownloaded,
                onClick = {
                    if (!isDownloaded) {
                        viewModel.requestDownload(video)
                        onDismiss()
                    }
                },
            ),
        ),
    )
}

@Composable
private fun playbackRows(
    video: Video,
    viewModel: QuickActionsViewModel,
    onDismiss: () -> Unit,
    onPlayNow: (() -> Unit)?,
): List<QuickActionRow> =
    listOfNotNull(
        onPlayNow?.let { play ->
            actionRow(
                "play_now",
                PebblifyIcons.Play,
                stringResource(R.string.shared_link_play_now),
                stringResource(R.string.shared_link_play_now_desc),
            ) {
                play()
                onDismiss()
            }
        },
        actionRow(
            "play_next",
            PebblifyIcons.Queue,
            stringResource(R.string.play_next_video),
            stringResource(R.string.play_next_video_desc),
        ) {
            viewModel.playVideoNext(video)
            onDismiss()
        },
        actionRow(
            "add_to_queue",
            PebblifyIcons.PlaylistAdd,
            stringResource(R.string.add_video_to_queue),
            stringResource(R.string.add_video_to_queue_desc),
        ) {
            viewModel.addVideoToQueue(video)
            onDismiss()
        },
    )

@Composable
private fun feedRows(
    video: Video,
    viewModel: QuickActionsViewModel,
    onDismiss: () -> Unit,
    onReportAi: () -> Unit,
    onPickChannelToBlock: (() -> Unit)?,
): List<QuickActionRow> {
    val haptics = LocalHapticFeedback.current
    val isWatched = isWatchedProgress(rememberWatchProgress(video.id))
    val reportAi by viewModel.aiReportEnabled.collectAsStateWithLifecycle()
    return listOfNotNull(
        actionRow("interested", Icons.Filled.ThumbUp, stringResource(R.string.i_like_this)) {
            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            viewModel.markAsInteresting(video)
            onDismiss()
        },
        actionRow("not_interested", PebblifyIcons.ThumbDown, stringResource(R.string.not_interested)) {
            haptics.performHapticFeedback(HapticFeedbackType.Reject)
            viewModel.markNotInterested(video)
            onDismiss()
        },
        QuickActionRow("watched") { shape ->
            PebbleTubeNavRow(
                title = stringResource(if (isWatched) R.string.mark_as_unwatched else R.string.mark_as_watched),
                leadingIcon = if (isWatched) PebblifyIcons.Hidden else PebblifyIcons.Eye,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
                    if (isWatched) viewModel.markAsUnwatched(video) else viewModel.markAsWatched(video)
                    onDismiss()
                },
                enabled = true,
                showChevron = false,
                shape = shape,
            )
        },
        QuickActionRow("block") { shape ->
            PebbleTubeNavRow(
                title = stringResource(R.string.dont_show_channel),
                supportingText = stringResource(R.string.dont_show_channel_desc),
                leadingIcon = PebblifyIcons.Block,
                onClick = {
                    if (onPickChannelToBlock != null) {
                        onPickChannelToBlock()
                    } else {
                        viewModel.blockChannel(video)
                        onDismiss()
                    }
                },
                showChevron = onPickChannelToBlock != null,
                destructive = true,
                shape = shape,
            )
        },
        if (reportAi && video.channelId.isNotBlank()) {
            QuickActionRow("report_ai") { shape ->
                PebbleTubeNavRow(
                    title = stringResource(R.string.ai_report_action),
                    leadingIcon = Icons.Filled.Flag,
                    onClick = onReportAi,
                    shape = shape,
                )
            }
        } else {
            null
        },
    )
}

@Composable
private fun moreRows(
    video: Video,
    viewModel: QuickActionsViewModel,
    onDismiss: () -> Unit,
    onOpenDetails: () -> Unit,
): List<QuickActionRow> {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val share = rememberVideoShareAction()
    val title = rememberCardTitle(video)
    return listOf(
        actionRow("share", PebblifyIcons.Share, stringResource(R.string.share)) {
            share(video.id, title, video.isShort)
            onDismiss()
        },
        actionRow("copy_link", PebblifyIcons.ContentCopy, stringResource(R.string.copy_video_link)) {
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(title, youtubeWatchUrl(video.id))))
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) viewModel.announce(R.string.link_copied)
                onDismiss()
            }
        },
        QuickActionRow("details") { shape ->
            PebbleTubeNavRow(
                title = stringResource(R.string.details_metadata),
                leadingIcon = PebblifyIcons.Info,
                onClick = onOpenDetails,
                shape = shape,
            )
        },
    )
}

/** A row that runs an action and closes the menu, so it carries no chevron. */
internal fun actionRow(
    key: String,
    icon: ImageVector,
    title: String,
    supporting: String? = null,
    destructive: Boolean = false,
    onClick: () -> Unit,
): QuickActionRow =
    QuickActionRow(key) { shape ->
        PebbleTubeNavRow(
            title = title,
            supportingText = supporting,
            leadingIcon = icon,
            onClick = onClick,
            showChevron = false,
            destructive = destructive,
            shape = shape,
        )
    }

private fun Video.toDetailsSubject(
    displayTitle: String,
    whyShown: String?,
) = MediaDetailsSubject(
    videoId = id,
    title = displayTitle,
    author = channelName,
    channelId = channelId,
    viewCount = viewCount,
    likeCount = likeCount,
    uploadDate = uploadDate,
    timestamp = timestamp,
    timestampIsExact = timestampIsExact,
    durationSeconds = duration,
    whyShown = whyShown,
)
