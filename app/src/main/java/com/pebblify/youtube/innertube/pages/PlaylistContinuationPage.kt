package com.pebblify.youtube.innertube.pages

import com.pebblify.youtube.innertube.models.SongItem

data class PlaylistContinuationPage(
    val songs: List<SongItem>,
    val continuation: String?,
)
