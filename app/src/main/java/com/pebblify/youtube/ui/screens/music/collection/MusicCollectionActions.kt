package com.pebblify.youtube.ui.screens.music.collection

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SaveAs
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.PebbleSelectionAction

/**
 * The header's ⋮ menu: add songs, edit or delete your own playlist, or add all of these to one of yours.
 * A stored playlist can also move to the video library.
 */
@Composable
internal fun collectionMenu(
    state: MusicCollectionUiState,
    onAddSongs: () -> Unit,
    onAddAll: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
    onSaveAsPlaylist: () -> Unit,
    onMoveToVideos: () -> Unit,
): List<CollectionMenuItem> =
    buildList {
        if (state.kind == MusicCollectionKind.DAILY_MIX) {
            add(CollectionMenuItem(stringResource(R.string.save_as_playlist), Icons.Rounded.LibraryAdd, onClick = onSaveAsPlaylist))
        }
        if (state.canExport) {
            add(
                CollectionMenuItem(stringResource(R.string.export_playlist_action), Icons.Rounded.SaveAs, onClick = onExport),
            )
        }
        if (state.isOwn || state.kind == MusicCollectionKind.SAVED) {
            add(CollectionMenuItem(stringResource(R.string.playlist_move_to_videos), PebblifyIcons.Library, onClick = onMoveToVideos))
        }
        if (state.isOwn) {
            add(CollectionMenuItem(stringResource(R.string.ui_add_songs), PebblifyIcons.Add, onClick = onAddSongs))
            add(CollectionMenuItem(stringResource(R.string.edit_playlist_action), PebblifyIcons.Edit, onClick = onEdit))
            add(
                CollectionMenuItem(
                    stringResource(R.string.delete_playlist_action),
                    PebblifyIcons.Trash,
                    destructive = true,
                    onClick = onDelete,
                ),
            )
        } else {
            val label = stringResource(R.string.add_all_to_playlist)
            add(CollectionMenuItem(label, PebblifyIcons.PlaylistAdd, onClick = onAddAll))
        }
    }

/** The collection's own order reads as what it is: album order, playlist order, or when you liked them. */
@Composable
internal fun sortLabel(
    order: MusicSortOrder,
    kind: MusicCollectionKind?,
): String =
    if (order != MusicSortOrder.COLLECTION) {
        stringResource(order.labelRes)
    } else {
        stringResource(
            when (kind) {
                MusicCollectionKind.ALBUM -> R.string.music_sort_album_order
                MusicCollectionKind.LIKED -> R.string.music_sort_recently_liked
                else -> R.string.music_sort_collection
            },
        )
    }

/** What the floating toolbar offers for the selected songs; taking them out only where that is possible. */
@Composable
internal fun selectionActions(
    state: MusicCollectionUiState,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddTo: () -> Unit,
    onDownload: () -> Unit,
    onRemove: () -> Unit,
): List<PebbleSelectionAction> =
    buildList {
        add(PebbleSelectionAction(PebblifyIcons.Queue, stringResource(R.string.play_next), onClick = onPlayNext))
        add(PebbleSelectionAction(PebblifyIcons.AddToQueue, stringResource(R.string.add_to_queue), onClick = onAddToQueue))
        add(PebbleSelectionAction(PebblifyIcons.PlaylistAdd, stringResource(R.string.add_to_playlist), onClick = onAddTo))
        add(PebbleSelectionAction(PebblifyIcons.Download, stringResource(R.string.download), onClick = onDownload))
        when (state.kind) {
            MusicCollectionKind.OWN -> {
                add(
                    PebbleSelectionAction(
                        Icons.Rounded.RemoveCircleOutline,
                        stringResource(R.string.remove),
                        onClick = onRemove,
                    ),
                )
            }

            MusicCollectionKind.LIKED -> {
                add(PebbleSelectionAction(Icons.Rounded.HeartBroken, stringResource(R.string.unlike), onClick = onRemove))
            }

            else -> {
                Unit
            }
        }
    }
