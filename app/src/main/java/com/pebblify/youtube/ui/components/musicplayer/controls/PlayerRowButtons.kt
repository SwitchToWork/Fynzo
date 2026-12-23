package com.pebblify.youtube.ui.components.musicplayer.controls

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.annotation.StringRes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import com.pebblify.youtube.R
import com.pebblify.youtube.data.local.PlayerRowButton
import com.pebblify.youtube.player.RepeatMode

/** Where a button sits in a connected group, which decides which of its corners are round. */
internal enum class SegmentPosition {
    SINGLE,
    LEADING,
    INNER,
    TRAILING,
}

internal fun segmentPosition(
    index: Int,
    count: Int,
): SegmentPosition =
    when {
        count <= 1 -> SegmentPosition.SINGLE
        index == 0 -> SegmentPosition.LEADING
        index == count - 1 -> SegmentPosition.TRAILING
        else -> SegmentPosition.INNER
    }

internal fun SegmentPosition.shape(): Shape =
    when (this) {
        SegmentPosition.SINGLE -> PlayerSegmentSingleShape
        SegmentPosition.LEADING -> PlayerSegmentLeadingShape
        SegmentPosition.INNER -> PlayerSegmentInnerShape
        SegmentPosition.TRAILING -> PlayerSegmentTrailingShape
    }

internal val PlayerSegmentSingleShape: Shape = RoundedCornerShape(PlayerSegmentFullRadius)

/** The icon a button draws; repeat, the sleep timer, like and download change theirs with the state they show. */
internal fun PlayerRowButton.icon(
    repeatMode: RepeatMode = RepeatMode.OFF,
    sleepTimerActive: Boolean = false,
    liked: Boolean = false,
    downloaded: Boolean = false,
): ImageVector =
    when (this) {
        PlayerRowButton.LYRICS -> PebblifyIcons.Lyrics
        PlayerRowButton.SHUFFLE -> PebblifyIcons.Shuffle
        PlayerRowButton.REPEAT -> if (repeatMode == RepeatMode.ONE) PebblifyIcons.RepeatOne else PebblifyIcons.Repeat
        PlayerRowButton.QUEUE -> PebblifyIcons.Queue
        PlayerRowButton.SLEEP_TIMER -> if (sleepTimerActive) PebblifyIcons.Bedtime else PebblifyIcons.Bedtime
        PlayerRowButton.ADD_TO_PLAYLIST -> PebblifyIcons.PlaylistAdd
        PlayerRowButton.AUDIO_EFFECTS -> PebblifyIcons.Equalizer
        PlayerRowButton.CAST -> PebblifyIcons.Cast
        PlayerRowButton.LIKE -> if (liked) PebblifyIcons.Heart else PebblifyIcons.Heart
        PlayerRowButton.DOWNLOAD -> if (downloaded) Icons.Rounded.OfflinePin else PebblifyIcons.Download
    }

@StringRes
internal fun PlayerRowButton.labelRes(): Int =
    when (this) {
        PlayerRowButton.LYRICS -> R.string.mini_button_lyrics
        PlayerRowButton.SHUFFLE -> R.string.shuffle
        PlayerRowButton.REPEAT -> R.string.repeat
        PlayerRowButton.QUEUE -> R.string.mini_button_queue
        PlayerRowButton.SLEEP_TIMER -> R.string.mini_button_sleep_timer
        PlayerRowButton.ADD_TO_PLAYLIST -> R.string.add_to_playlist
        PlayerRowButton.AUDIO_EFFECTS -> R.string.audio_effects
        PlayerRowButton.CAST -> R.string.cast_to_tv
        PlayerRowButton.LIKE -> R.string.like
        PlayerRowButton.DOWNLOAD -> R.string.download
    }

/** The Classic button style keeps shuffle and repeat in its transport, so its button row leaves them out. */
internal fun classicRowButtons(buttons: List<PlayerRowButton>): List<PlayerRowButton> =
    buttons.filterNot { it == PlayerRowButton.SHUFFLE || it == PlayerRowButton.REPEAT }
