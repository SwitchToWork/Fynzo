package com.pebblify.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/**
 * The desktop entry point: one window, PebbleTube's own name and a size that leaves room for a rail
 * and a list of results.
 */
fun main() =
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "PebbleTube",
            state = rememberWindowState(width = 1120.dp, height = 760.dp),
        ) {
            PebbleTheme { PebbleApp() }
        }
    }
