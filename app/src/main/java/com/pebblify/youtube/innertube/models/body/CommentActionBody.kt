package com.pebblify.youtube.innertube.models.body

import com.pebblify.youtube.innertube.models.Context
import kotlinx.serialization.Serializable

/**
 * An action taken on a comment: liking it, or removing your own.
 *
 * [params] is the comment's own action params, taken from the comment itself; a comment id alone is
 * not enough for YouTube to act on.
 */
@Serializable
data class CommentActionBody(
    val context: Context,
    val actions: List<Action>,
) {
    @Serializable
    data class Action(
        val action: String,
        val commentActionParams: CommentActionParams,
    )

    @Serializable
    data class CommentActionParams(
        val commentId: String,
        val params: String,
    ) {
        companion object {
            const val LIKE = "ACTION_LIKE_COMMENT"
            const val DISLIKE = "ACTION_DISLIKE_COMMENT"
            const val DELETE = "ACTION_DELETE_COMMENT"
        }
    }
}
