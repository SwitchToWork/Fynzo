package com.pebblify.youtube.innertube.pages.account

import com.pebblify.youtube.data.local.ChannelSubscription
import com.pebblify.youtube.data.model.Video
import com.pebblify.youtube.innertube.pages.objectOrNull
import com.pebblify.youtube.innertube.pages.renderer.FEED_ITEM_PARSERS
import com.pebblify.youtube.innertube.pages.renderer.FeedItem
import com.pebblify.youtube.innertube.pages.renderer.FeedItemOwner
import com.pebblify.youtube.innertube.pages.renderer.videoOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

private val accountJson = Json { ignoreUnknownKeys = true }

/** The renderers a video row arrives under on the account's own pages. */
private val VIDEO_RENDERERS =
    listOf(
        "videoRenderer",
        "gridVideoRenderer",
        // A playlist page lists its contents as playlistVideoRenderer, not videoRenderer. Without
        // this the import read every playlist as empty.
        "playlistVideoRenderer",
        "lockupViewModel",
        "shortsLockupViewModel",
        "reelItemRenderer",
    )

/** The renderers a channel row arrives under on FEchannels. */
private val CHANNEL_RENDERERS = listOf("channelRenderer", "gridChannelRenderer", "compactChannelRenderer", "lockupViewModel")

/**
 * Every video on a page YouTube answers for the signed-in account — FEsubscriptions,
 * FEwhat_to_watch, FEhistory — in the order the page arranges them.
 *
 * Walked rather than read by path. The same rows arrive under a shelfRenderer, a richGridRenderer,
 * an itemSectionRenderer or a section list depending on the page and the build, so a path is a
 * promise about today's shape. A videoRenderer is a video wherever it sits.
 */
internal fun accountFeedVideos(body: String): List<Video> =
    accountFeedNodes(body)
        .mapNotNull { node -> node.firstItem(VIDEO_RENDERERS)?.videoOrNull() }
        .filter { it.id.isNotBlank() }
        .distinctBy { it.id }
        .toList()

/**
 * The channels a signed-in FEchannels page lists, with the names and avatars the page reports.
 *
 * The names matter: the ids alone leave a subscription list of `UC...` strings.
 */
internal fun accountFeedChannels(body: String): List<ChannelSubscription> =
    accountFeedNodes(body)
        .mapNotNull { node -> (node.firstItem(CHANNEL_RENDERERS) as? FeedItem.RelatedChannelItem)?.channel }
        .filter { it.id.isNotBlank() }
        .distinctBy { it.id }
        .map { channel ->
            ChannelSubscription(
                channelId = channel.id,
                channelName = channel.name,
                channelThumbnail = channel.thumbnailUrl,
            )
        }
        .toList()

/** Every object in the page, so a renderer can be found without knowing where it sits. */
private fun accountFeedNodes(body: String): Sequence<JsonObject> {
    // A JSON endpoint answers plain JSON; the trim is for a body that arrives behind Google's XSSI
    // guard, which exists to make the response invalid JavaScript.
    val text = body.substringAfter(")]}'", body).trim()
    val root = runCatching { accountJson.parseToJsonElement(text) }.getOrNull() ?: return emptySequence()
    return root.objects()
}

private fun JsonElement.objects(): Sequence<JsonObject> =
    sequence {
        val element = this@objects
        when (element) {
            is JsonObject -> {
                yield(element)
                element.values.forEach { yieldAll(it.objects()) }
            }

            is JsonArray -> element.forEach { yieldAll(it.objects()) }

            else -> Unit
        }
    }

private fun JsonObject.firstItem(keys: List<String>): FeedItem? {
    val owner = FeedItemOwner()
    keys.forEach { key ->
        val renderer = this[key].objectOrNull() ?: return@forEach
        FEED_ITEM_PARSERS[key]?.parse(renderer, owner)?.let { return it }
    }
    return null
}
