package com.pebblify.youtube.ui.screens.player.dialogs

import com.pebblify.youtube.ui.pebble.PebblifyIcons
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.data.model.Comment
import com.pebblify.youtube.data.model.Video
import com.pebblify.youtube.player.EnhancedPlayerManager
import com.pebblify.youtube.player.EnhancedPlayerState
import com.pebblify.youtube.player.SleepTimerManager
import com.pebblify.youtube.ui.components.shared.CommentSortFilter
import com.pebblify.youtube.ui.components.shared.PebbleAlertDialog
import com.pebblify.youtube.ui.components.shared.PebbleCommentsBottomSheet
import com.pebblify.youtube.ui.components.shared.oldestCommentsNote
import com.pebblify.youtube.ui.components.videoplayer.sheet.PebbleLiveChatBottomSheet
import com.pebblify.youtube.ui.screens.player.VideoPlayerViewModel
import com.pebblify.youtube.ui.screens.player.state.PlayerCommentsUiState
import com.pebblify.youtube.ui.screens.player.state.PlayerScreenState
import com.pebblify.youtube.ui.screens.player.state.PlayerSheet
import com.pebblify.youtube.ui.screens.player.state.VideoPlayerPreferencesState
import com.pebblify.youtube.ui.screens.player.state.VideoPlayerUiState
import com.pebblify.youtube.ui.screens.player.state.hasTranscriptTrack
import com.pebblify.youtube.ui.screens.player.state.rememberPlayerCommentsTimedFollow
import com.pebblify.youtube.ui.screens.player.state.visibleComments

@Composable
internal fun PlayerBottomSheetsContainer(
    screenState: PlayerScreenState,
    uiState: VideoPlayerUiState,
    video: Video,
    completeVideo: Video,
    disableShortsPlayer: Boolean,
    showShortsPlayerPrompt: Boolean,
    viewModel: VideoPlayerViewModel,
    playerState: EnhancedPlayerState,
    prefs: VideoPlayerPreferencesState,
    commentsUiState: PlayerCommentsUiState,
    commentsEnabled: Boolean = true,
    onLoadMoreComments: (videoId: String) -> Unit = {},
    onSelectCommentSort: (CommentSortFilter) -> Unit = {},
    mediaSheetExpandedHeight: Dp? = null,
    mediaSheetCollapsedHeight: Dp = 0.dp,
    onPlayAsShort: (String) -> Unit,
    onLoadReplies: (Comment) -> Unit = {},
    onLoadMoreReplies: (Comment) -> Unit = {},
    onNavigateToChannel: ((String) -> Unit)? = null,
    hostedInSidePanel: Boolean = false,
    onMediaSheetProgressChange: (Float) -> Unit = {},
) {
    val visibleComments = commentsUiState.visibleComments(screenState)

    val handleSeek: (Long) -> Unit =
        remember {
            { positionMs -> EnhancedPlayerManager.getInstance().seekTo(positionMs, exact = true) }
        }

    LaunchedEffect(Unit) {
        SleepTimerManager.attachToPlayer(
            player = EnhancedPlayerManager.getInstance().getPlayer(),
        ) {
            EnhancedPlayerManager.getInstance().pause()
        }
    }

    val commentScope = androidx.compose.runtime.rememberCoroutineScope()
    // Replying reuses the one composer: the target decides whether the text becomes a comment or an
    // answer to it.
    var replyTarget by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<com.pebblify.youtube.data.model.Comment?>(null)
    }

    // Comments Bottom Sheet
    if (screenState.activeSheet == PlayerSheet.Comments() && commentsEnabled && !hostedInSidePanel) {
        PebbleCommentsBottomSheet(
            comments = visibleComments,
            isLoading = commentsUiState.isLoading,
            selectedFilter = screenState.commentSortFilter,
            sortOptions = commentsUiState.sortOptions,
            sortNote = oldestCommentsNote(screenState.commentSortFilter, commentsUiState.oldestCapped, commentsUiState.comments.size),
            totalText = commentsUiState.totalText,
            artworkUrl = video.thumbnailUrl,
            showTimed = true,
            timedFollow = rememberPlayerCommentsTimedFollow(viewModel, screenState),
            onFilterChanged = onSelectCommentSort,
            onLoadReplies = onLoadReplies,
            onLoadMoreReplies = onLoadMoreReplies,
            onSeekMs = handleSeek,
            isLoadingMore = commentsUiState.isLoadingMore,
            hasMore = commentsUiState.hasMore,
            onLoadMore = { onLoadMoreComments(video.id) },
            onAuthorClick = { authorChannelRef ->
                screenState.closeSheet()
                onNavigateToChannel?.invoke(authorChannelRef)
            },
            expandedHeight = mediaSheetExpandedHeight,
            collapsedHeight = mediaSheetCollapsedHeight,
            onSheetProgressChange = onMediaSheetProgressChange,
            onDismiss = { screenState.closeSheet() },
            listState = screenState.commentsListState,
            threadState = screenState.commentThreads,
            isDisabled = commentsUiState.isDisabled,
            onReply = { comment -> replyTarget = comment },
            replyingTo = replyTarget?.author,
            onAction = { comment, action ->
                val params = comment.actionParams
                if (params != null) {
                    commentScope.launch {
                        runCatching {
                            com.pebblify.youtube.innertube.YouTube.performCommentAction(comment.id, params, action)
                        }.onFailure {
                            android.util.Log.w("PebbleTube", "comment action failed: ${it.javaClass.simpleName}")
                        }
                    }
                }
            },
            onSubmit = { text ->
                val target = replyTarget
                replyTarget = null
                commentScope.launch {
                    if (target != null) {
                        val replyParams = target.replyParams
                        if (replyParams != null) {
                            runCatching {
                                com.pebblify.youtube.innertube.YouTube.createCommentReply(replyParams, text)
                            }.onFailure {
                                android.util.Log.w("PebbleTube", "reply failed: ${it.javaClass.simpleName}")
                            }.onSuccess { onLoadMoreComments(video.id) }
                        }
                        return@launch
                    }
                    val params =
                        runCatching { com.pebblify.youtube.innertube.YouTube.commentParams(video.id) }
                            .getOrNull()
                    if (params == null) {
                        android.util.Log.w("PebbleTube", "no createCommentParams for ${video.id}")
                        return@launch
                    }
                    runCatching { com.pebblify.youtube.innertube.YouTube.createComment(params, text) }
                        .onFailure {
                            android.util.Log.w("PebbleTube", "comment failed: ${it.javaClass.simpleName}: ${it.message}")
                        }
                        .onSuccess { onLoadMoreComments(video.id) }
                }
            },
        )
    }

    if (screenState.activeSheet == PlayerSheet.LiveChat() && uiState.isLiveChatAvailable && !hostedInSidePanel) {
        PebbleLiveChatBottomSheet(
            messages = uiState.liveChatMessages,
            isLoading = uiState.isLiveChatLoading,
            expandedHeight = mediaSheetExpandedHeight,
            collapsedHeight = mediaSheetCollapsedHeight,
            onSheetProgressChange = onMediaSheetProgressChange,
            onDismiss = { screenState.closeSheet() },
            isReplay = !uiState.isLive,
            // No field where the stream cannot be written to: the params are absent on read-only,
            // members-only and replay chats.
            onSend = uiState.liveChatSendParams?.let { params ->
                { text: String ->
                    commentScope.launch {
                        runCatching {
                            com.pebblify.youtube.innertube.YouTube.sendLiveChatMessage(params, text)
                        }.onFailure {
                            android.util.Log.w("PebbleTube", "chat send failed: ${it.javaClass.simpleName}")
                        }
                    }
                }
            },
        )
    }

    // Description Bottom Sheet
    if (screenState.activeSheet == PlayerSheet.Description && !hostedInSidePanel) {
        PlayerDescriptionSheetHost(
            video = video,
            uiState = uiState,
            viewModel = viewModel,
            asSidePanel = false,
            expandedHeight = mediaSheetExpandedHeight,
            onDismiss = { screenState.closeSheet() },
            hasTranscriptTrack = hasTranscriptTrack(playerState),
            onChaptersClick = { screenState.open(PlayerSheet.Chapters) },
            onTranscriptClick = { screenState.open(PlayerSheet.Transcript) },
            onChannelClick = { channelId ->
                screenState.closeSheet()
                onNavigateToChannel?.invoke(channelId)
            },
            collapsedHeight = mediaSheetCollapsedHeight,
            onSheetProgressChange = onMediaSheetProgressChange,
        )
    }

    if (screenState.activeSheet == PlayerSheet.Transcript && !hostedInSidePanel) {
        PlayerTranscriptSheetHost(
            viewModel = viewModel,
            screenState = screenState,
            playerState = playerState,
            prefs = prefs,
            chapters = uiState.chapters,
            artworkUrl = video.thumbnailUrl,
            exportTitle = video.title,
            asSidePanel = false,
            expandedHeight = mediaSheetExpandedHeight,
            onDismiss = { screenState.closeSheet() },
            collapsedHeight = mediaSheetCollapsedHeight,
            onSheetProgressChange = onMediaSheetProgressChange,
        )
    }

    // Chapters Bottom Sheet
    if (screenState.activeSheet == PlayerSheet.Chapters && !hostedInSidePanel) {
        PlayerChaptersSheetHost(
            screenState = screenState,
            chapters = uiState.chapters,
            thumbnailUrl = video.thumbnailUrl,
            asSidePanel = false,
            expandedHeight = mediaSheetExpandedHeight,
            onDismiss = { screenState.closeSheet() },
            collapsedHeight = mediaSheetCollapsedHeight,
            onSheetProgressChange = onMediaSheetProgressChange,
        )
    }

    if (screenState.activeSheet == PlayerSheet.Queue && !hostedInSidePanel) {
        PlayerQueueSheetHost(
            asSidePanel = false,
            expandedHeight = mediaSheetExpandedHeight,
            onDismiss = { screenState.closeSheet() },
            collapsedHeight = mediaSheetCollapsedHeight,
            onSheetProgressChange = onMediaSheetProgressChange,
        )
    }

    if (screenState.activeSheet == PlayerSheet.SleepTimer && !hostedInSidePanel) {
        PlayerSleepTimerSheetHost(
            asSidePanel = false,
            expandedHeight = mediaSheetExpandedHeight,
            onDismiss = { screenState.closeSheet() },
            collapsedHeight = mediaSheetCollapsedHeight,
            onSheetProgressChange = onMediaSheetProgressChange,
        )
    }

    // Shorts Suggestion Dialog
    if (screenState.showShortsPrompt && !disableShortsPlayer && showShortsPlayerPrompt) {
        ShortsSuggestionDialog(
            onPlayAsShort = {
                screenState.showShortsPrompt = false
                onPlayAsShort(completeVideo.id)
            },
            onDismiss = { screenState.showShortsPrompt = false },
        )
    }
}

/**
 * Dialog suggesting to play a short video in the Shorts player.
 */
@Composable
private fun ShortsSuggestionDialog(
    onPlayAsShort: () -> Unit,
    onDismiss: () -> Unit,
) {
    PebbleAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(PebblifyIcons.Tv, null) },
        title = {
            Text(
                text = stringResource(R.string.play_mode_suggestion_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(stringResource(R.string.play_mode_suggestion_body))
        },
        confirmButton = {
            TextButton(onClick = onPlayAsShort) {
                Text(stringResource(R.string.shorts_player))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}
