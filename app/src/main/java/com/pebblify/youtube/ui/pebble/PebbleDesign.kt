package com.pebblify.youtube.ui.pebble

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Which design language the app draws in.
 *
 * [classic] is 1.0.1's: flat edges, plain rows, no card slabs. It is a single flag rather than a
 * parameter threaded through every screen, because it changes how the shared pieces draw, not what
 * any screen is. Set once from the stored preference when the app starts.
 */
object PebbleDesign {
    var classic by mutableStateOf(false)
        internal set
}
