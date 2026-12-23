package com.pebblify.youtube.ui.pebble

import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Parses the glyphs before anything asks for them.
 *
 * Every icon in [PebblifyIcons] is a `by lazy` that turns a path string into an
 * [ImageVector] the first time it is read. That parse is cheap for one glyph and
 * expensive in the aggregate, and it happens on whichever thread reads it — which
 * is the frame thread, on the frame where a new screen is first composed. That is
 * precisely the frame a tab change lands on, so the bar stutters as the screen
 * arrives.
 *
 * The fix is to spend the cost where nobody is waiting: touch the glyphs the
 * chrome uses on a background thread at startup, so the lazy values are already
 * populated by the time the first screen asks for them. Nothing else changes —
 * an icon that is never warmed is still parsed on demand, exactly as before.
 */
object PebbleIconWarmup {

    /**
     * The glyphs the app cannot draw its first frame without: navigation, top-bar
     * actions, and the transport controls.
     */
    private fun chromeIcons(): List<ImageVector> =
        listOf(
            PebblifyIcons.Home, PebblifyIcons.HomeFilled,
            PebblifyIcons.Search, PebblifyIcons.SearchFilled,
            PebblifyIcons.Library, PebblifyIcons.LibraryFilled,
            PebblifyIcons.Podcast, PebblifyIcons.Explore, PebblifyIcons.MusicNote,
            PebblifyIcons.Download, PebblifyIcons.Image, PebblifyIcons.More,
            PebblifyIcons.Play, PebblifyIcons.Pause, PebblifyIcons.Next, PebblifyIcons.Previous,
            PebblifyIcons.Replay, PebblifyIcons.Shuffle, PebblifyIcons.Repeat,
            PebblifyIcons.Heart, PebblifyIcons.HeartFilled,
            PebblifyIcons.Star, PebblifyIcons.StarFilled,
            PebblifyIcons.Comment, PebblifyIcons.Share, PebblifyIcons.Queue, PebblifyIcons.Playlist,
            PebblifyIcons.Settings, PebblifyIcons.Close, PebblifyIcons.Check, PebblifyIcons.Add,
            PebblifyIcons.ArrowBack, PebblifyIcons.Chevron, PebblifyIcons.ChevronRight,
            PebblifyIcons.Trash, PebblifyIcons.Edit, PebblifyIcons.Refresh, PebblifyIcons.Info,
            PebblifyIcons.Cast, PebblifyIcons.Person, PebblifyIcons.AccountCircle,
            PebblifyIcons.Eye, PebblifyIcons.Hidden, PebblifyIcons.Lock, PebblifyIcons.Clock,
        )

    /**
     * Runs on [scope] at default priority. Safe to call more than once: a lazy that
     * has already resolved is free to read.
     */
    fun warm(scope: CoroutineScope) {
        scope.launch(Dispatchers.Default) { warmNow() }
    }

    /** Suspends until every chrome glyph is parsed; for tests and for a cold-start measurement. */
    suspend fun warmNow() =
        withContext(Dispatchers.Default) {
            // Building the list is what forces the lazies; the sum is only there so the compiler
            // cannot decide the whole expression is dead.
            var parsed = 0
            chromeIcons().forEach { icon ->
                if (icon.defaultWidth.value > 0f) parsed++
            }
            parsed
        }
}
