package com.pebblify.youtube.innertube.pages

import com.pebblify.youtube.innertube.models.YTItem

data class LibraryContinuationPage(
    val items: List<YTItem>,
    val continuation: String?,
)
