package com.pebblify.youtube.ui.screens.music

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.layout.topbar.PebbleTubeTopBar
import com.pebblify.youtube.ui.components.shared.PebbleErrorState

/** The artist route when the page could not be loaded: the error with Retry, under a bar that leads back. */
@Composable
fun ArtistPageError(
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { PebbleTubeTopBar(title = "", onBack = onBackClick) },
    ) { padding ->
        PebbleErrorState(
            error = stringResource(R.string.error_failed_to_load_artist),
            onRetry = onRetry,
            modifier = Modifier.padding(padding),
        )
    }
}
