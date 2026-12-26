package com.pebblify.desktop

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** One video as the search returns it. */
data class VideoItem(
    val id: String,
    val title: String,
    val channel: String,
    val length: String,
    val views: String,
    val thumbnail: String,
)

/**
 * YouTube's own front door, the way the app reaches it: the InnerTube endpoint with the WEB client.
 *
 * The API key and the client version are not constants — YouTube rotates them — so they are read
 * from the home page once and remembered, exactly as `InnerTube.kt` in the app does. A search is a
 * plain POST of a query; no key of the reader's, no account, nothing to sign in to.
 */
object InnerTube {
    private val http = HttpClient(OkHttp) { engine { config { followRedirects(true) } } }
    private val json = Json { ignoreUnknownKeys = true }
    private const val UA =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private var apiKey: String? = null
    private var clientVersion: String? = null

    private val keyRegex = Regex("\"INNERTUBE_API_KEY\"\\s*:\\s*\"([^\"]+)\"")
    private val versionRegex = Regex("\"INNERTUBE_CLIENT_VERSION\"\\s*:\\s*\"([^\"]+)\"")

    private suspend fun bootstrap() {
        if (apiKey != null && clientVersion != null) return
        val html = runCatching { http.get("https://www.youtube.com/") { header("User-Agent", UA) }.bodyAsText() }.getOrNull().orEmpty()
        apiKey = keyRegex.find(html)?.groupValues?.get(1) ?: apiKey
        clientVersion = versionRegex.find(html)?.groupValues?.get(1) ?: clientVersion
    }

    /**
     * The home feed: YouTube's own `FEwhat_to_watch` browse, no account needed.
     *
     * The shape of the answer changes between clients, so instead of walking a path this collects
     * every video renderer it can find anywhere in the tree — the same videos the site shows.
     */
    suspend fun home(): List<VideoItem> {
        bootstrap()
        val key = apiKey ?: error("Could not read the YouTube key — check the connection.")
        val version = clientVersion ?: "2.20260101.00.00"
        val body =
            """
            {"context":{"client":{"clientName":"WEB","clientVersion":"$version","hl":"en","gl":"IN"}},
             "browseId":"FEwhat_to_watch"}
            """.trimIndent()
        val text =
            http.post("https://www.youtube.com/youtubei/v1/browse?key=$key&prettyPrint=false") {
                header("User-Agent", UA)
                header("Origin", "https://www.youtube.com")
                header("Referer", "https://www.youtube.com/")
                contentType(ContentType.Application.Json)
                setBody(body)
            }.bodyAsText()
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<VideoItem>()
        collect(root, out, mutableSetOf())
        return out
    }

    suspend fun search(query: String): List<VideoItem> {
        bootstrap()
        val key = apiKey ?: error("Could not read the YouTube key — check the connection.")
        val version = clientVersion ?: "2.20260101.00.00"
        val body =
            """
            {"context":{"client":{"clientName":"WEB","clientVersion":"$version","hl":"en","gl":"IN"}},
             "query":${JsonPrimitive(query)}}
            """.trimIndent()
        val text =
            http.post("https://www.youtube.com/youtubei/v1/search?key=$key&prettyPrint=false") {
                header("User-Agent", UA)
                header("Origin", "https://www.youtube.com")
                header("Referer", "https://www.youtube.com/results?search_query=" + query.replace(" ", "+"))
                contentType(ContentType.Application.Json)
                setBody(body)
            }.bodyAsText()
        return parseSearch(text)
    }

    private fun parseSearch(text: String): List<VideoItem> {
        val root = runCatching { json.parseToJsonElement(text) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<VideoItem>()
        collect(root, out, mutableSetOf())
        return out
    }

    /** Walks the whole answer and picks out every video, whatever renderer it arrived in. */
    private fun collect(element: JsonElement, out: MutableList<VideoItem>, seen: MutableSet<String>) {
        when (element) {
            is JsonObject -> {
                val renderer =
                    element["videoRenderer"] ?: element["gridVideoRenderer"] ?: element["compactVideoRenderer"]
                if (renderer != null) {
                    val video = renderer.obj("") ?: (renderer as? JsonObject)
                    val id = video?.primitive("videoId")
                    if (id != null && seen.add(id)) {
                        out +=
                            VideoItem(
                                id = id,
                                title =
                                    video.obj("title")?.arr("runs")?.firstOrNull()?.primitive("text")
                                        ?: video.primitive("title").orEmpty(),
                                channel =
                                    video.obj("ownerText")?.arr("runs")?.firstOrNull()?.primitive("text")
                                        ?: video.obj("longBylineText")?.arr("runs")?.firstOrNull()?.primitive("text")
                                        ?: video.obj("shortBylineText")?.arr("runs")?.firstOrNull()?.primitive("text").orEmpty(),
                                length = video.obj("lengthText")?.primitive("simpleText").orEmpty(),
                                views = video.obj("viewCountText")?.primitive("simpleText").orEmpty(),
                                thumbnail = video.obj("thumbnail")?.arr("thumbnails")?.lastOrNull()?.primitive("url").orEmpty(),
                            )
                    }
                }
                element.values.forEach { collect(it, out, seen) }
            }
            is JsonArray -> element.forEach { collect(it, out, seen) }
            else -> Unit
        }
    }

    // These read a JSON tree without a schema: any node may be an object, an array or a leaf, and a
    // missing one is null rather than an exception.
    private fun JsonElement.obj(key: String): JsonObject? = (this as? JsonObject)?.get(key)?.let { runCatching { it.jsonObject }.getOrNull() }

    private fun JsonElement.arr(key: String): List<JsonElement> = (this as? JsonObject)?.get(key)?.let { runCatching { it.jsonArray.toList() }.getOrNull() }.orEmpty()

    private fun JsonElement.primitive(key: String): String? =
        (this as? JsonObject)?.get(key)?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }
}
