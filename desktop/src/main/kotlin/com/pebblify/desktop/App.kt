package com.pebblify.desktop

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.multiplatform.webview.web.WebView
import com.multiplatform.webview.web.rememberWebViewState
import kotlinx.coroutines.launch

private enum class Tab(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Search("Search", Icons.Rounded.Search),
    Subscriptions("Subscriptions", Icons.Rounded.Subscriptions),
    Library("Library", Icons.Rounded.VideoLibrary),
}

/**
 * PebbleTube on a desktop.
 *
 * Home is YouTube's own feed, Search is its search — both read through the same InnerTube endpoint
 * the app uses. Subscriptions and Library are the real YouTube pages in the embedded browser, which
 * is also where signing in happens: Google's page, the same way the TV signs in. Picking any video
 * plays it here, in the app.
 */
@Composable
fun PebbleApp() {
    var tab by remember { mutableStateOf(Tab.Home) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var home by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf<VideoItem?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        busy = true
        status = "Loading the feed…"
        runCatching { InnerTube.home() }
            .onSuccess { found ->
                home = found
                status = if (found.isEmpty()) "The feed came back empty." else ""
            }
            .onFailure { error -> status = error.message ?: "Could not reach YouTube." }
        busy = false
    }

    fun runSearch(text: String) {
        if (text.isBlank() || busy) return
        busy = true
        status = "Searching…"
        scope.launch {
            runCatching { InnerTube.search(text.trim()) }
                .onSuccess { found ->
                    results = found
                    status = if (found.isEmpty()) "Nothing found for “${text.trim()}”." else "${found.size} results"
                }
                .onFailure { error -> status = error.message ?: "Could not reach YouTube." }
            busy = false
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Pebble.bgTop, Pebble.bg, Pebble.bg))),
    ) {
        val nowPlaying = playing
        if (nowPlaying != null) {
            PlayerScreen(video = nowPlaying, onBack = { playing = null })
            return@Box
        }
        Row(Modifier.fillMaxSize()) {
            Rail(current = tab, onSelect = { tab = it })
            Column(Modifier.weight(1f).fillMaxHeight()) {
                when (tab) {
                    Tab.Home -> FeedScreen(
                        title = "Home",
                        videos = home,
                        status = status,
                        busy = busy,
                        onPlay = { playing = it },
                    )
                    Tab.Search -> SearchScreen(
                        query = query,
                        onQuery = { query = it },
                        onSearch = { runSearch(query) },
                        results = results,
                        status = status,
                        busy = busy,
                        onPlay = { playing = it },
                    )
                    Tab.Subscriptions -> WebPage(
                        title = "Subscriptions",
                        url = "https://www.youtube.com/feed/subscriptions",
                    )
                    Tab.Library -> WebPage(
                        title = "Library",
                        url = "https://www.youtube.com/feed/library",
                    )
                }
            }
        }
    }
}

@Composable
private fun Rail(current: Tab, onSelect: (Tab) -> Unit) {
    Column(
        Modifier
            .width(220.dp)
            .fillMaxHeight()
            .padding(horizontal = 14.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("PebbleTube", style = PebbleType.heading, color = Pebble.ink, modifier = Modifier.padding(start = 10.dp, bottom = 10.dp))
        Tab.entries.forEach { entry ->
            val selected = entry == current
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(Pebble.tileRadius))
                    .background(if (selected) Pebble.soft else Color.Transparent)
                    .clickable { onSelect(entry) }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(entry.icon, entry.label, tint = if (selected) Pebble.accentDeep else Pebble.muted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(entry.label, style = PebbleType.row, color = if (selected) Pebble.accentDeep else Pebble.ink)
            }
        }
    }
}

@Composable
private fun FeedScreen(
    title: String,
    videos: List<VideoItem>,
    status: String,
    busy: Boolean,
    onPlay: (VideoItem) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = Pebble.gutter, vertical = 18.dp)) {
        Text(title, style = PebbleType.title, color = Pebble.ink)
        if (status.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(status, style = PebbleType.caption, color = Pebble.muted)
        }
        Spacer(Modifier.height(14.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(videos, key = { it.id }) { video -> VideoRow(video, onPlay) }
        }
    }
}

@Composable
private fun SearchScreen(
    query: String,
    onQuery: (String) -> Unit,
    onSearch: () -> Unit,
    results: List<VideoItem>,
    status: String,
    busy: Boolean,
    onPlay: (VideoItem) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = Pebble.gutter, vertical = 18.dp)) {
        Text("Search", style = PebbleType.title, color = Pebble.ink)
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(Pebble.pillRadius))
                .background(Pebble.chip)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = Pebble.muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text("Search YouTube", style = PebbleType.body, color = Pebble.muted)
                BasicTextField(
                    value = query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = PebbleType.body.copy(color = Pebble.ink),
                    cursorBrush = SolidColor(Pebble.accent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(Pebble.pillRadius))
                    .background(if (busy) Pebble.hair else Pebble.accent)
                    .clickable(enabled = !busy) { onSearch() }
                    .padding(horizontal = 18.dp, vertical = 8.dp),
            ) {
                Text(if (busy) "Searching…" else "Search", style = PebbleType.pill, color = Pebble.onAccent)
            }
        }
        if (status.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(status, style = PebbleType.caption, color = Pebble.muted)
        }
        Spacer(Modifier.height(14.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(results, key = { it.id }) { video -> VideoRow(video, onPlay) }
        }
    }
}

@Composable
private fun VideoRow(video: VideoItem, onPlay: (VideoItem) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Pebble.cardRadius))
            .background(Pebble.card)
            .clickable { onPlay(video) }
            .padding(Pebble.cardPad),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val thumb = rememberThumb(video.thumbnail)
        Box(
            Modifier
                .width(160.dp)
                .height(90.dp)
                .clip(RoundedCornerShape(Pebble.tileRadius))
                .background(Pebble.soft),
            contentAlignment = Alignment.Center,
        ) {
            if (thumb != null) {
                Image(bitmap = thumb, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
            if (video.length.isNotBlank()) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(video.length, style = PebbleType.caption, color = Color.White)
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(video.title, style = PebbleType.row, color = Pebble.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                listOf(video.channel, video.views).filter { it.isNotBlank() }.joinToString(" · "),
                style = PebbleType.caption,
                color = Pebble.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A real YouTube page in the embedded browser — and, for Subscriptions, where signing in happens. */
@Composable
private fun WebPage(title: String, url: String) {
    Column(Modifier.fillMaxSize().padding(horizontal = Pebble.gutter, vertical = 18.dp)) {
        Text(title, style = PebbleType.title, color = Pebble.ink)
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(Pebble.cardRadius))
                .background(Pebble.card),
        ) {
            val state = rememberWebViewState(url)
            WebView(state = state, modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * The player: the video, in the app.
 *
 * YouTube will only play inside a browser engine, so this embeds one — the same Chromium the desktop
 * already has via JCEF. The embed URL is the plainest way to hand a video to it: no page chrome, no
 * recommendations, just the video and its own controls. Back returns to the results without losing
 * them.
 */
@Composable
private fun PlayerScreen(video: VideoItem, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = Pebble.gutter, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(Pebble.pillRadius))
                    .background(Pebble.chip)
                    .clickable(onClick = onBack)
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.ArrowBack, "Back", tint = Pebble.ink, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Back", style = PebbleType.pill, color = Pebble.ink)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(video.title, style = PebbleType.row, color = Pebble.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    listOf(video.channel, video.views).filter { it.isNotBlank() }.joinToString(" · "),
                    style = PebbleType.caption,
                    color = Pebble.muted,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(Pebble.cardRadius))
                .background(Color.Black),
        ) {
            val state = rememberWebViewState("https://www.youtube.com/embed/${video.id}?autoplay=1&rel=0")
            WebView(state = state, modifier = Modifier.fillMaxSize())
        }
    }
}
