package com.pebblify.youtube.innertube.models.body

import com.pebblify.youtube.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class GetTranscriptBody(
    val context: Context,
    val params: String,
)
