package com.pebblify.youtube.ui.components.library

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.WatchLater
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.pebblify.youtube.R

/** Every Library section, each of which the viewer can hide. The names are stored, so they must never be renamed. */
internal enum class LibrarySection(
    @StringRes val titleRes: Int,
) {
    HISTORY(R.string.library_history_label),
    PLAYLISTS(R.string.library_playlists_label),
    VIDEO_PLAYLISTS(R.string.library_video_playlists),
    MUSIC_PLAYLISTS(R.string.library_music_playlists),
    WATCH_LATER(R.string.library_watch_later_label),
    LIKED_VIDEOS(R.string.liked_videos_playlist),
    LIKED_MUSIC(R.string.liked_music_playlist),
    DOWNLOADS(R.string.library_downloads_label),
    SAVED_SHORTS(R.string.library_saved_shorts_label),
    LOCAL_MEDIA(R.string.library_local_media_label),
    NOTES(R.string.notes_title),
    SETTINGS(R.string.settings),
    ;

    val icon: ImageVector
        @Composable get() =
            when (this) {
                HISTORY -> PebblifyIcons.RefreshClockwise
                PLAYLISTS, VIDEO_PLAYLISTS -> PebblifyIcons.Playlist
                MUSIC_PLAYLISTS -> PebblifyIcons.Library
                WATCH_LATER -> PebblifyIcons.Clock
                LIKED_VIDEOS -> Icons.Filled.ThumbUp
                LIKED_MUSIC -> PebblifyIcons.Heart
                DOWNLOADS -> PebblifyIcons.Download
                SAVED_SHORTS -> ImageVector.vectorResource(R.drawable.ic_shorts)
                LOCAL_MEDIA -> PebblifyIcons.Image
                NOTES -> Icons.Filled.StickyNote2
                SETTINGS -> PebblifyIcons.Settings
            }

    val title: String
        @Composable get() = stringResource(titleRes)

    companion object {
        /** The sections under "Your content" in the order Library lays them out. */
        fun content(separatePlaylistKinds: Boolean): List<LibrarySection> =
            buildList {
                add(HISTORY)
                if (separatePlaylistKinds) addAll(listOf(VIDEO_PLAYLISTS, MUSIC_PLAYLISTS)) else add(PLAYLISTS)
                addAll(listOf(WATCH_LATER, LIKED_VIDEOS, LIKED_MUSIC, DOWNLOADS, SAVED_SHORTS))
            }

        val settingsAndData: List<LibrarySection> = listOf(LOCAL_MEDIA, NOTES, SETTINGS)

        fun fromStored(names: Set<String>): Set<LibrarySection> = entries.filterTo(HashSet()) { it.name in names }
    }
}
