package com.pebblify.youtube.ui.screens.library

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.youtube.R
import com.pebblify.youtube.data.model.Video
import com.pebblify.youtube.ui.components.layout.flowBottomContentPadding
import com.pebblify.youtube.ui.components.layout.topbar.PebbleTubeTopBar
import com.pebblify.youtube.ui.components.rememberFeedGridLayout
import com.pebblify.youtube.ui.components.shared.PebbleEmptyState
import com.pebblify.youtube.ui.components.shared.MediaShortCard
import com.pebblify.youtube.ui.components.shared.ShortCardDefaults

private val GridPadding = 16.dp

@Composable
fun SavedShortsGridScreen(
    onBackClick: () -> Unit,
    onVideoClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SavedShortsViewModel = hiltViewModel(),
) {
    val savedShorts by viewModel.savedShorts.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            PebbleTubeTopBar(
                title = stringResource(R.string.library_saved_shorts_label),
                onBack = onBackClick,
            )
        },
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
    ) { padding ->
        if (savedShorts.isEmpty()) {
            PebbleEmptyState(
                modifier = Modifier.padding(padding),
                title = stringResource(R.string.empty_saved_shorts),
                icon = PebblifyIcons.Play,
            )
        } else {
            BoxWithConstraints(modifier = Modifier.padding(padding)) {
                val sidePadding = ShortCardDefaults.gridPadding(rememberFeedGridLayout(maxWidth), compactPadding = GridPadding)
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(ShortCardDefaults.MinWidth),
                    contentPadding =
                        PaddingValues(
                            start = sidePadding,
                            top = GridPadding,
                            end = sidePadding,
                            bottom = flowBottomContentPadding(GridPadding),
                        ),
                    horizontalArrangement = Arrangement.spacedBy(ShortCardDefaults.Spacing),
                    verticalArrangement = Arrangement.spacedBy(ShortCardDefaults.Spacing),
                ) {
                    items(
                        items = savedShorts,
                        key = Video::id,
                        contentType = { "short" },
                    ) { video ->
                        MediaShortCard(
                            video = video,
                            onClick = { onVideoClick(video.id) },
                            modifier = Modifier.fillMaxSize(),
                            removableFromSavedShorts = true,
                        )
                    }
                }
            }
        }
    }
}
