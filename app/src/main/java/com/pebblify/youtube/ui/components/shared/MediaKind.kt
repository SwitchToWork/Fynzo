package com.pebblify.youtube.ui.components.shared

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector
import com.pebblify.youtube.R

enum class MediaKind(
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    Videos(R.string.tab_videos, PebblifyIcons.Library),
    Music(R.string.tab_music, PebblifyIcons.MusicNote),
}
