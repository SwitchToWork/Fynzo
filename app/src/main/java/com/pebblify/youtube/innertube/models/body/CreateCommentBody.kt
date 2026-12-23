package com.pebblify.youtube.innertube.models.body

import com.pebblify.youtube.innertube.models.Context
import kotlinx.serialization.Serializable

/**
 * A comment to post on a video.
 *
 * [createCommentParams] is issued per video in the watch page's `next` response; without it YouTube
 * rejects the comment, so it travels with the text rather than being looked up here.
 */
@Serializable
data class CreateCommentBody(
    val context: Context,
    val commentText: String,
    val createCommentParams: String,
)
