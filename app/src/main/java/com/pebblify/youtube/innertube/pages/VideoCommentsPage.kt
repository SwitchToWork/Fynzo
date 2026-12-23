package com.pebblify.youtube.innertube.pages

import kotlinx.serialization.json.contentOrNull
import com.pebblify.youtube.data.model.Comment
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

private const val COMMENT_SECTION_IDENTIFIER = "comment-item-section"
private const val PINNED_RENDERING_PRIORITY = "RENDERING_PRIORITY_PINNED_COMMENT"
private const val COMMENTS_PANEL_IDENTIFIER = "engagement-panel-comments-section"

/** One entry of the comment section's sort menu, with the continuation that loads that order. */
data class VideoCommentSort(
    val title: String,
    val token: String,
    val selected: Boolean,
)

data class VideoCommentsPage(
    val comments: List<Comment>,
    val continuation: String?,
    val sortOptions: List<VideoCommentSort> = emptyList(),
    val totalText: String? = null,
    val totalCount: Long? = null,
)

/** The sort menu and count a `next` response carries in its comments panel. */
data class VideoCommentsPanelHeader(
    val sortOptions: List<VideoCommentSort>,
    val totalText: String?,
    val totalCount: Long?,
)

/** A reel's comment panel: where its first page loads from, and the header beside it. */
data class ReelCommentsPanel(
    val section: VideoCommentsSection,
    val header: VideoCommentsPanelHeader?,
)

/** What a `next` response says about a video's comment section. */
sealed interface VideoCommentsSection {
    /** The section loads from [token]. */
    data class Open(
        val token: String,
    ) : VideoCommentsSection

    /** The uploader turned comments off: the section holds YouTube's notice instead of a continuation. */
    data object TurnedOff : VideoCommentsSection
}

/**
 * The comment section of a `next` response for a video, or null when the response has none.
 *
 * The section arrives as a placeholder the web player would only expand once the user scrolls to
 * it, which is why the first page costs a second request.
 */
internal fun JsonElement.videoCommentsSection(): VideoCommentsSection? {
    val contents =
        objectOrNull()
            ?.get("contents")
            .objectOrNull()
            ?.get("twoColumnWatchNextResults")
            .objectOrNull()
            ?.get("results")
            .objectOrNull()
            ?.get("results")
            .objectOrNull()
            ?.get("contents")
            .arrayOrNull()
            .orEmpty()
    return contents.commentItemSection()?.toCommentsSection()
}

private fun List<JsonElement>.commentItemSection(): JsonArray? =
    firstNotNullOfOrNull { entry ->
        entry
            .objectOrNull()
            ?.get("itemSectionRenderer")
            .objectOrNull()
            ?.takeIf { it["sectionIdentifier"].stringOrNull() == COMMENT_SECTION_IDENTIFIER }
            ?.get("contents")
            .arrayOrNull()
    }

private fun JsonArray.toCommentsSection(): VideoCommentsSection? {
    val token =
        firstNotNullOfOrNull { item ->
            item
                .objectOrNull()
                ?.get("continuationItemRenderer")
                .objectOrNull()
                ?.continuationToken()
        }
    return when {
        token != null -> VideoCommentsSection.Open(token)
        any { it.objectOrNull()?.containsKey("messageRenderer") == true } -> VideoCommentsSection.TurnedOff
        else -> null
    }
}

/**
 * The comments panel's header, for a first page whose own header leaves out the menu and the count,
 * which YouTube does for some visitors.
 */
internal fun JsonElement.videoCommentsPanelHeader(): VideoCommentsPanelHeader? =
    commentsPanel { it["panelIdentifier"].stringOrNull() == COMMENTS_PANEL_IDENTIFIER }?.toPanelHeader()

/**
 * The comment panel of a `reel_item_watch` response, which a reel serves through `/browse` rather
 * than `/next`: the first page's token (or that comments are off) and the header's menu and count.
 */
internal fun JsonElement.reelCommentsPanel(): ReelCommentsPanel? {
    val panel = commentsPanel { it["targetId"].stringOrNull() == COMMENTS_PANEL_IDENTIFIER } ?: return null
    val section =
        panel["content"]
            .objectOrNull()
            ?.get("sectionListRenderer")
            .objectOrNull()
            ?.get("contents")
            .arrayOrNull()
            ?.commentItemSection()
            ?.toCommentsSection()
            ?: return null
    return ReelCommentsPanel(section = section, header = panel.toPanelHeader())
}

private fun JsonElement.commentsPanel(matches: (JsonObject) -> Boolean): JsonObject? =
    objectOrNull()
        ?.get("engagementPanels")
        .arrayOrNull()
        .orEmpty()
        .firstNotNullOfOrNull { entry ->
            entry
                .objectOrNull()
                ?.get("engagementPanelSectionListRenderer")
                .objectOrNull()
                ?.takeIf(matches)
        }

private fun JsonObject.toPanelHeader(): VideoCommentsPanelHeader? {
    val header =
        this["header"]
            .objectOrNull()
            ?.get("engagementPanelTitleHeaderRenderer")
            .objectOrNull()
            ?: return null
    val totalText = header["contextualInfo"].youtubeText()
    return VideoCommentsPanelHeader(
        sortOptions = header["menu"].objectOrNull()?.toSortOptions().orEmpty(),
        totalText = totalText,
        totalCount = totalText?.let(::parseYouTubeViewCount)?.takeIf { it > 0L },
    )
}

/**
 * A page of a video's comments.
 *
 * [ownVideoId] is what lets a `1:57` in a comment be recognised as a seek into this video rather
 * than a link to another one.
 */
internal fun JsonElement.toVideoCommentsPage(ownVideoId: String?): VideoCommentsPage {
    val mutations = commentMutations()
    val items = continuationItems()
    val header =
        items.firstNotNullOfOrNull { item ->
            item.objectOrNull()?.get("commentsHeaderRenderer").objectOrNull()
        }
    val comments = mutableListOf<Comment>()
    var continuation: String? = null
    // The tokens sit in separate entities keyed by entityKey, and a comment names the one it uses in
    // toolbarSurfaceKey. Walking the comment alone never finds them.
    val entities = mutableMapOf<String, JsonObject>()
    this.walkObjects { obj ->
        val key = obj["entityKey"].stringOrNull()
        val payload = obj["payload"].objectOrNull()
        if (!key.isNullOrBlank() && payload != null) entities[key] = payload
    }

    items.forEach { item ->
        val entry = item.objectOrNull() ?: return@forEach
        val thread = entry["commentThreadRenderer"].objectOrNull()
        if (thread != null) {
            thread.toVideoComment(mutations, ownVideoId, entities)?.let(comments::add)
            return@forEach
        }
        if (continuation == null) {
            continuation = entry["continuationItemRenderer"].objectOrNull()?.continuationToken()
        }
    }

    return VideoCommentsPage(
        comments = comments.distinctBy(Comment::id),
        continuation = continuation,
        sortOptions =
            header
                ?.get("sortMenu")
                .objectOrNull()
                ?.toSortOptions()
                .orEmpty(),
        totalText = header?.get("commentsCount").youtubeText(),
        totalCount =
            header
                ?.get("countText")
                .youtubeText()
                ?.let(::parseYouTubeViewCount)
                ?.takeIf { it > 0L },
    )
}

/** A page of one comment's replies: the same threads one level down, with no header of their own. */
internal fun JsonElement.toCommentRepliesPage(ownVideoId: String?): VideoCommentsPage {
    val mutations = commentMutations()
    val comments = mutableListOf<Comment>()
    var continuation: String? = null

    continuationItems().forEach { item ->
        val entry = item.objectOrNull() ?: return@forEach
        val view = entry["commentViewModel"].objectOrNull()
        val model = view?.get("commentViewModel").objectOrNull() ?: view
        if (model != null) {
            model.toModernComment(mutations, null, ownVideoId)?.let(comments::add)
            return@forEach
        }
        entry["commentThreadRenderer"]
            .objectOrNull()
            ?.toVideoComment(mutations, ownVideoId)
            ?.let(comments::add)
        if (continuation == null) {
            continuation = entry["continuationItemRenderer"].objectOrNull()?.continuationToken()
        }
    }

    return VideoCommentsPage(
        comments = comments.distinctBy(Comment::id),
        continuation = continuation,
    )
}

private fun JsonObject.toVideoComment(
    mutations: Map<String, JsonElement?>,
    ownVideoId: String?,
    entities: Map<String, JsonObject> = emptyMap(),
): Comment? {
    val rawViewModel = this["commentViewModel"].objectOrNull()
    val model =
        rawViewModel
            ?.get("commentViewModel")
            .objectOrNull()
            ?: rawViewModel
    val repliesRenderer =
        this["replies"]
            .objectOrNull()
            ?.get("commentRepliesRenderer")
            .objectOrNull()
    val comment =
        model?.toModernComment(
            mutations = mutations,
            repliesRenderer = repliesRenderer,
            ownVideoId = ownVideoId,
            pinnedText = model["pinnedText"].youtubeText(),
        )
            ?: this["comment"]
                .objectOrNull()
                ?.get("commentRenderer")
                .objectOrNull()
                ?.toLegacyComment(repliesRenderer)
    // The tokens sit in whichever renderer this comment arrived as, so they are read off the whole
    // comment rather than a fixed path: the key is stable, its position is not.
    val toolbar =
        model?.get("toolbarSurfaceKey").stringOrNull()?.let { entities[it] }
    val tokens = toolbar ?: this
    // Walked, not matched: the key's name can appear inside a string elsewhere in the toolbar, and a
    // pattern cannot tell the field from a mention of it.
    val replyParams = tokens.firstStringFor("createReplyParams")
    val actionParams = tokens.firstActionParams()
    val withTokens = comment?.copy(replyParams = replyParams, actionParams = actionParams)
    return if (this["renderingPriority"].stringOrNull() == PINNED_RENDERING_PRIORITY) {
        withTokens?.copy(isPinned = true)
    } else {
        withTokens
    }
}

/** The entries of a menu object that holds a `sortFilterSubMenuRenderer`. */
internal fun JsonObject.toSortOptions(): List<VideoCommentSort> =
    this["sortFilterSubMenuRenderer"]
        .objectOrNull()
        ?.get("subMenuItems")
        .arrayOrNull()
        .orEmpty()
        .mapNotNull { item ->
            val entry = item.objectOrNull() ?: return@mapNotNull null
            val token =
                entry["serviceEndpoint"]
                    .objectOrNull()
                    ?.get("continuationCommand")
                    .objectOrNull()
                    ?.get("token")
                    .stringOrNull()
                    ?: return@mapNotNull null
            VideoCommentSort(
                title = entry["title"].youtubeText().orEmpty(),
                token = token,
                selected = entry["selected"].booleanOrFalse(),
            )
        }

/**
 * The items of every reload and append command in the response.
 *
 * A first page splits its header and its threads across two commands; a later page carries one.
 */
/** Every object in the tree, so an entity can be found without knowing where it sits. */
private fun JsonElement.walkObjects(action: (JsonObject) -> Unit) {
    when (this) {
        is JsonObject -> {
            action(this)
            entries.forEach { (_, value) -> value.walkObjects(action) }
        }

        is kotlinx.serialization.json.JsonArray -> forEach { it.walkObjects(action) }
        else -> Unit
    }
}

private fun JsonElement.continuationItems(): List<JsonElement> =
    objectOrNull()
        ?.get("onResponseReceivedEndpoints")
        .arrayOrNull()
        .orEmpty()
        .flatMap { endpoint ->
            val entry = endpoint.objectOrNull() ?: return@flatMap emptyList<JsonElement>()
            val command =
                entry["reloadContinuationItemsCommand"].objectOrNull()
                    ?: entry["appendContinuationItemsAction"].objectOrNull()
                    ?: return@flatMap emptyList<JsonElement>()
            command["continuationItems"].arrayOrNull() ?: JsonArray(emptyList())
        }

/** The first value stored under [key] anywhere in the tree. */
private fun kotlinx.serialization.json.JsonElement.firstStringFor(key: String): String? =
    when (this) {
        is kotlinx.serialization.json.JsonObject ->
            (this[key] as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull
                ?: values.firstNotNullOfOrNull { it.firstStringFor(key) }

        is kotlinx.serialization.json.JsonArray -> firstNotNullOfOrNull { it.firstStringFor(key) }
        else -> null
    }

/** The `params` inside a `commentActionParams`, wherever that object sits. */
private fun kotlinx.serialization.json.JsonElement.firstActionParams(): String? =
    when (this) {
        is kotlinx.serialization.json.JsonObject -> {
            val direct =
                (this["commentActionParams"] as? kotlinx.serialization.json.JsonObject)
                    ?.get("params") as? kotlinx.serialization.json.JsonPrimitive
            direct?.contentOrNull ?: values.firstNotNullOfOrNull { it.firstActionParams() }
        }

        is kotlinx.serialization.json.JsonArray -> firstNotNullOfOrNull { it.firstActionParams() }
        else -> null
    }
