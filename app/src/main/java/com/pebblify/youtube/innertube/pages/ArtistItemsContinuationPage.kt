package com.pebblify.youtube.innertube.pages

import com.pebblify.youtube.innertube.models.YTItem

data class ArtistItemsContinuationPage(
    val items: List<YTItem>,
    val continuation: String?,
)
