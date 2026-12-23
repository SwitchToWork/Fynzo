package com.pebblify.youtube.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The app's spacing rhythm, in Pebble's numbers.
 *
 * A Pebble page is set on a 20dp gutter with 14dp between things and 20dp between groups, and its
 * corners are the system's three radii rather than the near-square ones Flow shipped with: a
 * thumbnail is a tile (18), a card is a card (28). Every list in the app reads these, so the rhythm
 * is one decision rather than a value per screen.
 */
object Dimensions {
    val ListItemHeight: Dp = 64.dp
    val ListThumbnailSize: Dp = 48.dp
    val SuggestionItemHeight: Dp = 56.dp

    val GridThumbnailHeightBig: Dp = 128.dp
    val GridThumbnailHeightSmall: Dp = 104.dp
    val AlbumThumbnailSize: Dp = 144.dp

    val ThumbnailCornerRadius: Dp = 18.dp
    val CardCornerRadius: Dp = 22.dp

    val MoodButtonHeight: Dp = 48.dp

    val ContentPaddingHorizontal: Dp = 20.dp
    val ContentPaddingVertical: Dp = 16.dp
    val ItemSpacing: Dp = 14.dp
    val SectionSpacing: Dp = 20.dp

    val PlayerHorizontalPadding: Dp = 32.dp
}

enum class GridItemSize {
    BIG,
    SMALL,
    ;

    val thumbnailHeight: Dp
        get() =
            when (this) {
                BIG -> Dimensions.GridThumbnailHeightBig
                SMALL -> Dimensions.GridThumbnailHeightSmall
            }
}
