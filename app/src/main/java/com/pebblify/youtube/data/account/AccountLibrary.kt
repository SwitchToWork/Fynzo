package com.pebblify.youtube.data.account

import android.util.Log
import com.pebblify.youtube.data.local.LikedVideoInfo
import com.pebblify.youtube.data.local.LikedVideosRepository
import com.pebblify.youtube.data.local.SubscriptionRepository
import com.pebblify.youtube.data.local.VideoHistoryEntry
import com.pebblify.youtube.data.local.ViewHistory
import com.pebblify.youtube.data.model.Video
import com.pebblify.youtube.data.subscriptions.SubscriptionFeedRepository
import com.pebblify.youtube.innertube.YouTube
import com.pebblify.youtube.innertube.pages.account.accountFeedChannels
import com.pebblify.youtube.innertube.pages.account.accountFeedVideos
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * What the signed-in Google account holds, brought into the app.
 *
 * The subscription list and the subscription feed are local stores, filled from RSS and channel
 * tabs. Neither asks the account anything, so a signed-in reader still saw only the channels this
 * device had added by hand. This is the one place that copies the account's own answers into
 * those stores, and Home reads the same feed, so the uploads reach both screens.
 */
@Singleton
class AccountLibrary
    @Inject
    constructor(
        private val subscriptions: SubscriptionRepository,
        private val subscriptionFeed: SubscriptionFeedRepository,
        private val viewHistory: ViewHistory,
        private val likedVideos: LikedVideosRepository,
        private val playlists: com.pebblify.youtube.data.local.PlaylistRepository,
        private val preferences: com.pebblify.youtube.data.local.PlayerPreferences,
        private val searchHistory: com.pebblify.youtube.data.local.SearchHistoryRepository,
    ) {
        private val syncLock = Mutex()

        /** Enough to cover a normal library without hammering the endpoint on every sync. */
        private val maxPlaylists = 20

        /** One account page, kept for [PAGE_TTL_MS] so a screen that re-reads it does not refetch it. */
        private class CachedPage(
            val videos: List<Video>,
            val readAt: Long,
        )

        private val pages = java.util.concurrent.ConcurrentHashMap<String, CachedPage>()

        /** When history and likes were last copied in. Both lists grow slowly and cost two requests. */
        @Volatile
        private var libraryImportedAt = 0L

        /** True when a signed-in session is on the client, so a [sync] would do something. */
        fun hasSession(): Boolean = YouTube.useLoginForBrowse && (!YouTube.cookie.isNullOrBlank() || !YouTube.accessToken.isNullOrBlank())

        /** Imports the account's channels and their recent uploads. */
        suspend fun sync(force: Boolean = false): Boolean {
            if (!hasSession()) return false
            if (!force && !syncLock.tryLock()) return false
            val runSync: suspend () -> Boolean = {
                pages.clear()
                if (force) libraryImportedAt = 0L
                try {
                    // One line per stage, so a sync that changes nothing says where it stopped
                    // instead of leaving an empty screen to interpret.
                    Log.w(TAG, "sync: channels ${importChannels()}")
                    Log.w(TAG, "sync: uploads ${importUploads()}")
                    Log.w(TAG, "sync: playlists ${importPlaylists()}")
                    importWatchLater()
                    accountAvatar()?.let { preferences.setYoutubeAvatar(it) }
                    importAccountSearchHistory()
                    if (System.currentTimeMillis() - libraryImportedAt > LIBRARY_IMPORT_INTERVAL_MS) {
                        val history = importHistory()
                        val likes = importLikes()
                        if (history > 0 || likes > 0) libraryImportedAt = System.currentTimeMillis()
                    }
                    true
                } catch (error: kotlinx.coroutines.CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.w(TAG, "account sync failed: ${error::class.simpleName}: ${error.message}")
                    false
                }
            }
            return if (force) {
                syncLock.withLock { runSync() }
            } else {
                try {
                    runSync()
                } finally {
                    syncLock.unlock()
                }
            }
        }

        /**
         * The account's own home feed: the videos youtube.com shows this account, in its order.
         *
         * Empty when signed out, so a caller can read "nothing" as "keep what the app already had".
         */
        suspend fun homeVideos(): List<Video> = page("FEwhat_to_watch") { YouTube.accountHomeFeed() }

        /** The account's own subscription videos, newest first as youtube.com lists them. */
        suspend fun subscriptionVideos(): List<Video> = page("FEsubscriptions") { YouTube.accountSubscriptionsFeed() }

        private suspend fun page(
            browseId: String,
            fetch: suspend () -> String,
        ): List<Video> {
            if (!hasSession()) return emptyList()
            val now = System.currentTimeMillis()
            pages[browseId]?.takeIf { now - it.readAt < PAGE_TTL_MS }?.let { return it.videos }
            val videos =
                runCatching { accountFeedVideos(fetch()) }
                    .onFailure { Log.w(TAG, "$browseId failed: ${it.javaClass.simpleName}: ${it.message}") }
                    .getOrDefault(emptyList())
            if (videos.isEmpty()) {
                Log.w(TAG, "$browseId listed no videos")
            } else {
                pages[browseId] = CachedPage(videos, now)
            }
            return videos
        }

        /**
         * The account's watch history, into the History screen's table.
         *
         * Rows the app already holds are kept as they are: an import has no playback position, and
         * overwriting a real one with zero would lose the place the viewer stopped at.
         */
        suspend fun importHistory(): Int {
            val body =
                runCatching { YouTube.accountHistoryFeed() }.getOrElse { error ->
                    Log.w(TAG, "FEhistory failed: ${error.javaClass.simpleName}: ${error.message}")
                    return 0
                }
            val videos = accountFeedVideos(body)
            if (videos.isEmpty()) {
                Log.w(TAG, "FEhistory listed no videos")
                return 0
            }
            val now = System.currentTimeMillis()
            val entries =
                videos.mapIndexed { index, video ->
                    VideoHistoryEntry(
                        videoId = video.id,
                        position = 0L,
                        duration = video.duration * 1000L,
                        // The page lists newest first. Its dates are coarse ("3 days ago"), so the
                        // position breaks ties instead of leaving the order to chance.
                        timestamp = (video.timestamp.takeIf { it > 0L } ?: now) - index * 1_000L,
                        title = video.title,
                        thumbnailUrl = video.thumbnailUrl,
                        channelName = video.channelName,
                        channelId = video.channelId,
                        isShort = video.isShort,
                    )
                }
            viewHistory.bulkSaveHistoryEntries(entries)
            Log.w(TAG, "imported ${entries.size} history entries")
            return entries.size
        }

        /**
         * The account's own playlists, into the local playlists the Library screen reads.
         *
         * Asked as `VL<id>` through the account feed, not the music playlist endpoint: this is a
         * YouTube fork, and the music page returns songs, not the videos a playlist holds.
         */
        suspend fun importPlaylists(): Int {
            // Rows imported before their flags were set are corrected in place: two columns change,
            // nothing is deleted, and the videos they hold stay where they are.
            runCatching { playlists.repairImportedPlaylistFlags() }
                .onSuccess { fixed -> if (fixed > 0) Log.w(TAG, "repaired flags on $fixed playlists") }

            val body =
                runCatching { YouTube.accountPlaylistsFeed() }.getOrElse { error ->
                    Log.w(TAG, "FEplaylist_aggregation failed: ${error.javaClass.simpleName}: ${error.message}")
                    return 0
                }
            Log.w(TAG, "playlists page: ${body.length} chars")
            // The aggregation page under-reports: YTXTube notes it returned only one of a user's
            // playlists, because the rest arrive in untyped sections of the library page.
            val libraryBody =
                runCatching { YouTube.accountLibraryFeed() }
                    .onFailure { Log.w(TAG, "FElibrary failed: ${it.javaClass.simpleName}") }
                    .getOrDefault("")
            val titles = LinkedHashMap<String, String>()
            // Each feed follows its own continuation: the first page of either is often a single
            // section, and the rest of the account's playlists sit behind its own token.
            for (page in listOf(body, libraryBody)) {
                if (page.isBlank()) continue
                titles.putAll(playlistTitles(page))
                val token = continuationIn(page)
                if (token != null) {
                    runCatching { YouTube.accountLibraryContinuation(token) }
                        .getOrNull()
                        ?.let { titles.putAll(playlistTitles(it)) }
                }
            }
            // Music playlists live in a library of their own, so they never appeared in the video
            // tab. Read them separately and keep them marked as music.
            val musicTitles = LinkedHashMap<String, String>()
            runCatching { YouTube.accountMusicPlaylistsFeed() }
                .onSuccess { page ->
                    if (page.isNotBlank()) {
                        musicTitles.putAll(playlistTitles(page))
                        continuationIn(page)?.let { token ->
                            runCatching { YouTube.accountLibraryContinuation(token) }
                                .getOrNull()
                                ?.let { musicTitles.putAll(playlistTitles(it)) }
                        }
                    }
                }
                .onFailure { Log.w(TAG, "FEmusic_liked_playlists failed: ${it.javaClass.simpleName}") }
            Log.w(TAG, "music playlists found: ${musicTitles.size}")

            val ids = titles.keys.toList().take(maxPlaylists)
            if (ids.isEmpty()) {
                Log.w(TAG, "FEplaylist_aggregation listed no playlists")
                return 0
            }
            // A playlist deleted on YouTube is gone from the account's own list, so it is removed
            // here too. `ids` is non-empty at this point, so a failed fetch cannot clear the screen.
            runCatching { playlists.removeImportedPlaylistsNotIn(ids.toSet()) }
                .onSuccess { removed -> if (removed > 0) Log.w(TAG, "removed $removed playlists the account no longer lists") }

            var imported = 0
            for (id in ids) {
                val videos =
                    runCatching { accountFeedVideos(YouTube.accountPlaylistFeed(id)) }
                        .onFailure { Log.w(TAG, "playlist $id failed: ${it.javaClass.simpleName}") }
                        .getOrDefault(emptyList())
                // Register the list even when it is empty: a playlist you have not filled yet is
                // still one of your playlists, and skipping it made them look missing.
                imported += playlists.importIntoFixedList(id, videos, titles[id])
            }
            for ((id, name) in musicTitles) {
                if (id in ids) continue
                val videos =
                    runCatching { accountFeedVideos(YouTube.accountPlaylistFeed(id)) }
                        .getOrDefault(emptyList())
                imported += playlists.importIntoFixedList(id, videos, name, isMusic = true)
            }
            Log.w(TAG, "imported $imported videos across ${ids.size} video and ${musicTitles.size} music playlists")
            return imported
        }

        /**
         * The account's Watch Later, into the local list the save button writes to.
         *
         * The list was local-only: saving in the app never reached the account, and a video saved on
         * youtube.com never arrived. Asked as `VLWL`, the account's own Watch Later playlist.
         */
        suspend fun importWatchLater(): Int {
            val videos =
                runCatching { accountFeedVideos(YouTube.accountPlaylistFeed("WL")) }
                    .onFailure { Log.w(TAG, "VLWL failed: ${it.javaClass.simpleName}: ${it.message}") }
                    .getOrDefault(emptyList())
            if (videos.isEmpty()) {
                Log.w(TAG, "VLWL listed no videos")
                return 0
            }
            val added = playlists.importIntoFixedList(com.pebblify.youtube.data.local.PlaylistRepository.WATCH_LATER_ID, videos)
            Log.w(TAG, "imported $added watch later videos of ${videos.size}")
            return added
        }

        /**
         * Playlist id to name, read beside each other.
         *
         * A playlist that arrives without its name is stored as "Saved Shorts", which is the name the
         * shorts list uses — so the title has to come off the same page as the id.
         */
        /**
         * The account's playlists, read from the response's own renderers.
         *
         * A pattern over the page body cannot tell an id from a word: it accepted
         * `PLAYLIST_EDIT_LIST_TYPE_QUEUE` and video titles as playlists, and paired a playlist with a
         * title from somewhere else entirely. Walking the JSON takes the id and the title from the
         * same object, which is what makes both correct.
         */
        private fun playlistTitles(body: String): Map<String, String> {
            if (body.isBlank()) return emptyMap()
            val root = runCatching { org.json.JSONObject(body) }.getOrNull() ?: return emptyMap()
            val found = LinkedHashMap<String, String>()
            walkForPlaylists(root, found)
            Log.w(TAG, "playlists in a ${body.length}-char page: ${found.size}")
            return found
        }

        private fun walkForPlaylists(value: Any?, out: MutableMap<String, String>) {
            when (value) {
                is org.json.JSONObject -> {
                    val raw =
                        value.optString("playlistId")
                            .ifBlank { value.optString("contentId") }
                    val typedPlaylist = value.optString("contentType") == "LOCKUP_CONTENT_TYPE_PLAYLIST"
                    if (raw.isNotBlank() && (typedPlaylist || isPlaylistId(raw))) {
                        // A playlist without a title here is still a playlist: the id is validated,
                        // and the name is corrected on the next pass. Dropping it lost the list.
                        val id = normalisePlaylistId(raw)
                        out.putIfAbsent(id, titleDeep(value) ?: id)
                    }
                    for (key in value.keys()) walkForPlaylists(value.opt(key), out)
                }

                is org.json.JSONArray -> {
                    for (index in 0 until value.length()) walkForPlaylists(value.opt(index), out)
                }
            }
        }

        private fun titleOf(title: Any?): String? {
            val obj = title as? org.json.JSONObject ?: return null
            obj.optString("simpleText").takeIf { it.isNotBlank() }?.let { return it }
            obj.optString("content").takeIf { it.isNotBlank() }?.let { return it }
            val runs = obj.optJSONArray("runs") ?: return null
            val text = buildString { for (i in 0 until runs.length()) append(runs.optJSONObject(i)?.optString("text").orEmpty()) }
            return text.takeIf { it.isNotBlank() }
        }

        /**
         * The name of a playlist row, wherever the page nests it.
         *
         * Only a sibling `title` was read, and a lockup keeps its name under
         * `metadata.lockupMetadataViewModel.title.content` — so those playlists were stored under
         * their id. The nearest `title` wins, which keeps a row's own name ahead of anything deeper.
         */
        private fun titleDeep(
            value: Any?,
            depth: Int = 0,
        ): String? {
            if (depth > 5) return null
            return when (value) {
                is org.json.JSONObject -> {
                    titleOf(value.opt("title")) ?: run {
                        var found: String? = null
                        val keys = value.keys()
                        while (keys.hasNext() && found == null) {
                            found = titleDeep(value.opt(keys.next()), depth + 1)
                        }
                        found
                    }
                }

                is org.json.JSONArray -> {
                    var found: String? = null
                    var index = 0
                    while (index < value.length() && found == null) {
                        found = titleDeep(value.opt(index), depth + 1)
                        index++
                    }
                    found
                }

                else -> null
            }
        }

        /**
         * Whether an id is a playlist's.
         *
         * The test is YTXTube's: a video id is 11 characters, so anything longer than 12 that starts
         * with a playlist prefix is a playlist. A fixed length per prefix was too strict — real ids
         * vary, and the ones it rejected were the playlists that never appeared.
         */
        private fun isPlaylistId(raw: String): Boolean {
            val id = normalisePlaylistId(raw)
            // Watch Later and Liked have their own lists and their own importers.
            if (id == "WL" || id == "LL" || id == "LM") return false
            return id.length > 12 &&
                (id.startsWith("PL") || id.startsWith("VL") || id.startsWith("UU") || id.startsWith("OL"))
        }

        /**
         * The account's own picture, as `accountPhoto` in the account menu.
         *
         * Walked rather than read by path: the menu nests differently between builds, but the photo
         * and the name always travel in the same object.
         */
        suspend fun accountAvatar(): String? {
            val body =
                runCatching { YouTube.accountMenuFeed() }
                    .onFailure { Log.w(TAG, "account menu failed: ${it.javaClass.simpleName}: ${it.message}") }
                    .getOrNull()
                    ?: return null
            val url =
                runCatching { org.json.JSONObject(body) }.getOrNull()
                    ?.let(::avatarUrlIn)
                    ?.replace("\\/", "/")
            Log.w(TAG, "account avatar: ${url ?: "none"} (menu ${body.length} chars)")
            return url
        }

        /** A browsed id carries a VL prefix; the store keys on the id itself. */
        private fun normalisePlaylistId(raw: String): String =
            if (raw.startsWith("VL")) raw.removePrefix("VL") else raw

        /**
         * The account's own search history, into the searches the search box lists.
         *
         * Read from `complete/search` rather than a feed, so the strings arrive without timestamps;
         * they are kept newest-first in the order YouTube lists them.
         */
        suspend fun importAccountSearchHistory(): Int {
            val queries =
                runCatching { YouTube.accountSearchHistory() }
                    .onFailure { Log.w(TAG, "search history failed: ${it.javaClass.simpleName}: ${it.message}") }
                    .getOrDefault(emptyList())
            if (queries.isEmpty()) {
                Log.w(TAG, "search history listed nothing")
                return 0
            }
            val now = System.currentTimeMillis()
            val items =
                queries.mapIndexed { index, query ->
                    com.pebblify.youtube.data.local.SearchHistoryItem(
                        query = query,
                        timestamp = now - index * 1_000L,
                    )
                }
            val kept = searchHistory.importSearches(
                items,
                com.pebblify.youtube.data.local.SearchHistoryScope.VIDEO,
            )
            Log.w(TAG, "imported $kept of ${items.size} searches")
            return kept
        }

        /** The account's liked videos, into the local likes the Library screen reads. */
        suspend fun importLikes(): Int {
            val body =
                runCatching { YouTube.accountLikedVideosFeed() }.getOrElse { error ->
                    Log.w(TAG, "VLLL failed: ${error.javaClass.simpleName}: ${error.message}")
                    return 0
                }
            val videos = accountFeedVideos(body)
            if (videos.isEmpty()) {
                Log.w(TAG, "VLLL listed no videos")
                return 0
            }
            val now = System.currentTimeMillis()
            val likes =
                videos.mapIndexed { index, video ->
                    LikedVideoInfo(
                        videoId = video.id,
                        title = video.title,
                        thumbnail = video.thumbnailUrl,
                        channelName = video.channelName,
                        // Newest like first on the page; the date keeps that order in the list.
                        likedAt = (video.timestamp.takeIf { it > 0L } ?: now) - index * 1_000L,
                        channelId = video.channelId,
                        durationSeconds = video.duration,
                    )
                }
            val added = likedVideos.importLikes(likes)
            Log.w(TAG, "imported ${added.size} likes of ${likes.size} on the page")
            return added.size
        }

        /**
         * The channels the account subscribes to, into the local list.
         *
         * A channel unsubscribed on this device stays out: [SubscriptionRepository] remembers the
         * unsubscribe, and a sync that re-added it would undo the reader's own choice on every
         * launch.
         */
        suspend fun importChannels(): Int {
            val body =
                runCatching { YouTube.accountChannelsFeed() }.getOrElse { error ->
                    Log.w(TAG, "FEchannels failed: ${error.javaClass.simpleName}: ${error.message}")
                    return 0
                }
            val channels = accountFeedChannels(body)
            if (channels.isEmpty()) {
                Log.w(TAG, "FEchannels listed no channels")
                return 0
            }
            val tombstones: Map<String, Long> =
                runCatching { subscriptions.unsubscribedTombstones() }.getOrDefault(emptyMap())
            val imported = channels.filterNot { it.channelId in tombstones }
            if (imported.isEmpty()) return 0
            val known: Set<String> =
                runCatching { subscriptions.getAllSubscriptions().first().map { it.channelId }.toSet() }
                    .getOrDefault(emptySet())
            subscriptions.subscribeAll(imported)
            val added = imported.count { it.channelId !in known }
            Log.w(TAG, "imported ${imported.size} subscribed channels ($added new)")
            return added
        }

        /** The account's own subscription videos, into the feed Home and Subscriptions both read. */
        suspend fun importUploads(): Int {
            val body =
                runCatching { YouTube.accountSubscriptionsFeed() }.getOrElse { error ->
                    Log.w(TAG, "FEsubscriptions failed: ${error.javaClass.simpleName}: ${error.message}")
                    return 0
                }
            val videos = accountFeedVideos(body)
            if (videos.isEmpty()) {
                Log.w(TAG, "FEsubscriptions listed no videos")
                return 0
            }
            subscriptionFeed.mergeChannelTabUploads(videos)
            Log.w(TAG, "merged ${videos.size} account uploads into the subscription feed")
            return videos.size
        }

        private companion object {
            const val TAG = "AccountLibrary"

            /** A signed-in home page is worth reusing for a few screens' worth of reads. */
            const val PAGE_TTL_MS = 3L * 60L * 1000L

            /** History and likes are two extra requests; half an hour is often enough for them. */
            const val LIBRARY_IMPORT_INTERVAL_MS = 30L * 60L * 1000L
        }
    }

/** The largest thumbnail of the account photo, found wherever the menu nests it. */
private fun avatarUrlIn(value: Any?): String? =
    when (value) {
        is org.json.JSONObject -> {
            val thumbs = value.optJSONObject("accountPhoto")?.optJSONArray("thumbnails")
            val largest =
                if (thumbs != null && thumbs.length() > 0) {
                    thumbs.optJSONObject(thumbs.length() - 1)?.optString("url")
                } else {
                    null
                }
            if (!largest.isNullOrBlank()) {
                largest
            } else {
                var found: String? = null
                val keys = value.keys()
                while (keys.hasNext() && found == null) {
                    found = avatarUrlIn(value.opt(keys.next()))
                }
                found
            }
        }

        is org.json.JSONArray -> {
            var found: String? = null
            var index = 0
            while (index < value.length() && found == null) {
                found = avatarUrlIn(value.opt(index))
                index++
            }
            found
        }

        else -> null
    }

/** The first continuation token in a page, or null when there is no next page. */
private fun continuationIn(body: String): String? {
    if (body.isBlank()) return null
    val root = runCatching { org.json.JSONObject(body) }.getOrNull() ?: return null
    return tokenIn(root)
}

private fun tokenIn(value: Any?): String? =
    when (value) {
        is org.json.JSONObject -> {
            val direct = value.optString("token").ifBlank { value.optString("continuation") }
            if (value.has("continuationCommand") || value.has("nextContinuationData")) {
                if (direct.isNotBlank()) return direct
            }
            var found: String? = null
            val keys = value.keys()
            while (keys.hasNext() && found == null) {
                val key = keys.next()
                if (key == "continuationCommand" || key == "nextContinuationData") {
                    found = tokenIn(value.opt(key))
                } else {
                    found = tokenIn(value.opt(key))
                }
            }
            found
        }

        is org.json.JSONArray -> {
            var found: String? = null
            var index = 0
            while (index < value.length() && found == null) {
                found = tokenIn(value.opt(index))
                index++
            }
            found
        }

        else -> null
    }
