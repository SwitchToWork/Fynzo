package com.pebblify.youtube.ui.components.shared

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.TabletAndroid
import androidx.compose.material.icons.filled.Tv
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * The icon for a linked device: by the [kind] it tells over the live channel ("phone", "tablet",
 * "tv", "desktop"), else by its [platform] until it has said, an Android device as a phone.
 */
fun deviceKindIcon(
    kind: String?,
    platform: String? = null,
): ImageVector =
    when (kind ?: if (platform == "android") "phone" else "desktop") {
        "tv" -> PebblifyIcons.Tv
        "tablet" -> Icons.Filled.TabletAndroid
        "desktop" -> PebblifyIcons.Computer
        else -> Icons.Filled.PhoneAndroid
    }
