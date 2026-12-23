package com.pebblify.youtube.innertube.models.body

import com.pebblify.youtube.innertube.models.Context
import kotlinx.serialization.Serializable

@Serializable
data class ReelBody(
    val context: Context,
    val sequenceParams: String,
)
