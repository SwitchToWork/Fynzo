package com.pebblify.youtube.innertube.models.body

import com.pebblify.youtube.innertube.models.Context
import kotlinx.serialization.Serializable

/**
 * A reply to a comment.
 *
 * [createReplyParams] comes from the comment's own reply button, the same way a video's
 * createCommentParams does — it names the comment being answered and the video it belongs to.
 */
@Serializable
data class CreateCommentReplyBody(
    val context: Context,
    val commentText: String,
    val createReplyParams: String,
)
