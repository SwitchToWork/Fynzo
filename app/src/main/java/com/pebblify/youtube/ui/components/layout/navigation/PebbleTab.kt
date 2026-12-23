package com.pebblify.youtube.ui.components.layout.navigation

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.pebblify.youtube.R
import com.pebblify.youtube.data.local.DEFAULT_NAV_TAB_ORDER

/** The downloads page other screens open over themselves, with a back arrow. */
const val DOWNLOADS_ROUTE = "downloads"

/** The Downloads tab's own copy of that page, so the page opened from Library never shows the bar. */
const val DOWNLOADS_TAB_ROUTE = "downloadsTab"

/** The local media page opened from Library, with a back arrow. */
const val LOCAL_MEDIA_ROUTE = "localMedia"

/** The Local media tab's own copy of that page, kept apart for the same reason as [DOWNLOADS_TAB_ROUTE]. */
const val LOCAL_MEDIA_TAB_ROUTE = "localMediaTab"

/**
 * A root destination of the app's primary navigation.
 *
 * [id] is what `navTabOrder` and `defaultNavTabIndex` persist, so it must never be renumbered.
 */
enum class PebbleTab(
    val id: Int,
    val route: String,
    @StringRes val labelRes: Int,
) {
    Home(0, "home", R.string.nav_home),
    Shorts(1, "shorts", R.string.nav_shorts),
    Music(2, "music", R.string.nav_music),
    Subscriptions(3, "subscriptions", R.string.nav_subs),
    Library(4, "library", R.string.nav_library),
    Search(5, "search", R.string.nav_search),
    Explore(6, "categories", R.string.nav_explore),
    Downloads(7, DOWNLOADS_TAB_ROUTE, R.string.nav_downloads),
    LocalMedia(8, LOCAL_MEDIA_TAB_ROUTE, R.string.nav_local_media),
    ;

    companion object {
        fun fromId(id: Int): PebbleTab? = entries.firstOrNull { it.id == id }
    }
}

@Composable
fun PebbleTab.icon(selected: Boolean): ImageVector =
    // Pebble's set is one weight, but a few glyphs are drawn twice: the fill marks the chosen tab and
    // the outline marks the rest, so the bar reads at a glance without a second colour.
    when (this) {
        PebbleTab.Home -> if (selected) PebblifyIcons.HomeFilled else PebblifyIcons.Home
        PebbleTab.Shorts -> ImageVector.vectorResource(if (selected) R.drawable.ic_shorts_filled else R.drawable.ic_shorts)
        PebbleTab.Music -> PebblifyIcons.MusicNote
        PebbleTab.Subscriptions -> PebblifyIcons.Pebble
        // Both states use the three-bar library. `PebblifyIcons.Library` is a music note in a
        // stack — the wrong mark for a video library, and the reason the tab changed shape the
        // moment you opened it.
        PebbleTab.Library -> PebblifyIcons.LibraryFilled
        PebbleTab.Search -> if (selected) PebblifyIcons.SearchFilled else PebblifyIcons.Search
        PebbleTab.Explore -> PebblifyIcons.Explore
        PebbleTab.Downloads -> PebblifyIcons.Download
        PebbleTab.LocalMedia -> PebblifyIcons.Image
    }

/**
 * Which root destinations the listener has turned on. Subscriptions and Library are not listed
 * because they cannot be turned off: every root destination carries Notifications and Settings in
 * its top bar, so one must always exist.
 */
data class NavigationVisibility(
    val home: Boolean = true,
    val shorts: Boolean = true,
    val music: Boolean = true,
    val search: Boolean = false,
    val categories: Boolean = false,
    val downloads: Boolean = false,
    val localMedia: Boolean = false,
)

/**
 * The tabs to show, in the user's order. Subscriptions and Library cannot be hidden: every root
 * destination carries Notifications and Settings in its top bar, so one must always exist.
 */
fun visibleFlowTabs(
    order: List<Int>,
    visibility: NavigationVisibility,
): List<PebbleTab> {
    val enabled =
        buildSet {
            if (visibility.home) add(PebbleTab.Home)
            if (visibility.shorts) add(PebbleTab.Shorts)
            if (visibility.music) add(PebbleTab.Music)
            add(PebbleTab.Subscriptions)
            add(PebbleTab.Library)
            if (visibility.search) add(PebbleTab.Search)
            if (visibility.categories) add(PebbleTab.Explore)
            if (visibility.downloads) add(PebbleTab.Downloads)
            if (visibility.localMedia) add(PebbleTab.LocalMedia)
        }
    return (order + DEFAULT_NAV_TAB_ORDER)
        .distinct()
        .mapNotNull(PebbleTab::fromId)
        .filter(enabled::contains)
}

/** Whether top bars keep their search button; a Search tab behind "More" still counts as a tab. */
fun topBarSearchVisible(
    tabs: List<PebbleTab>,
    hide: Boolean,
): Boolean = !(hide && PebbleTab.Search in tabs)

fun resolveDefaultFlowTab(
    preferredId: Int,
    order: List<Int>,
    visibility: NavigationVisibility,
): PebbleTab {
    val visible = visibleFlowTabs(order, visibility)
    return visible.firstOrNull { it.id == preferredId } ?: visible.first()
}
