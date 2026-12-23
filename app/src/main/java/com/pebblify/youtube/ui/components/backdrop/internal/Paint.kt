/*
 * Vendored from Kyant0/backdrop v2.0.0 (io.github.kyant0:backdrop)
 * https://github.com/Kyant0/backdrop — Copyright 2025 Kyant0, Apache License 2.0
 *
 * Vendored so the library ships as source with this app (binary AARs compiled
 * against older Compose broke at runtime) and to add a backdrop resolution
 * scale for cheaper effect rendering. KMP expect/actual declarations were
 * merged into this single Android source set. Package renamed accordingly.
 */
@file:Suppress("DEPRECATION_ERROR")

package com.pebblify.youtube.ui.components.backdrop.internal

import android.graphics.BlurMaskFilter
import androidx.compose.ui.graphics.Paint
import com.pebblify.youtube.ui.components.backdrop.RuntimeShader
import com.pebblify.youtube.ui.components.backdrop.asAndroidRuntimeShader

// asFrameworkPaint() is deprecated at ERROR level in this Compose version in favour of a
// platform-specific accessor that this vendored copy does not need: it only ever sets a
// mask filter and a shader on the framework paint behind the Compose one.
internal fun Paint.blur(radius: Float) {
    this.asFrameworkPaint().maskFilter =
        if (radius > 0f) BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
        else null
}

internal fun Paint.setRuntimeShader(runtimeShader: RuntimeShader?) {
    this.asFrameworkPaint().shader = runtimeShader?.asAndroidRuntimeShader()
}
