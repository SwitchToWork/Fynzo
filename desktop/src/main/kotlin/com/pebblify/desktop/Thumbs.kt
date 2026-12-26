package com.pebblify.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image

/**
 * Thumbnails, fetched once and kept.
 *
 * A shelf of twenty videos is twenty small images; fetching them as the row appears keeps the window
 * responsive, and the map means scrolling back costs nothing. Decoding is Skia's, which is already
 * in the window because Compose Desktop draws with it.
 */
object Thumbs {
    private val http = HttpClient(OkHttp)
    private val cache = mutableMapOf<String, ImageBitmap>()

    suspend fun load(url: String): ImageBitmap? =
        cache[url] ?: runCatching {
            withContext(Dispatchers.IO) {
                val bytes = http.get(url).body<ByteArray>()
                Image.makeFromEncoded(bytes).toComposeImageBitmap()
            }
        }.onSuccess { cache[url] = it }.getOrNull()
}

@Composable
fun rememberThumb(url: String): ImageBitmap? {
    var bitmap by remember(url) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url) {
        if (url.isNotBlank() && bitmap == null) bitmap = Thumbs.load(url)
    }
    return bitmap
}
