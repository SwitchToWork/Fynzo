package com.pebblify.youtube.ui.screens.whatsnew

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.pebblify.youtube.BuildConfig
import com.pebblify.youtube.data.local.PlayerPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class WhatsNewLaunchViewModel
    @Inject
    constructor(
        preferences: PlayerPreferences,
    ) : ViewModel() {
        /** True when this build has not been opened before. */
        val unseen: StateFlow<Boolean> =
            preferences.whatsNewSeenVersion
                .map { seen -> seen != BuildConfig.VERSION_NAME }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    }

/**
 * Opens the What's New page the first time a build runs, and only then.
 *
 * Waits for onboarding to be done: a fresh install meets setup first, and the page it wants to see
 * afterwards is the one for the version it just installed.
 */
@Composable
fun WhatsNewLaunchEffect(
    needsOnboarding: Boolean?,
    onOpen: () -> Unit,
) {
    val viewModel: WhatsNewLaunchViewModel = hiltViewModel()
    val unseen by viewModel.unseen.collectAsStateWithLifecycle()
    LaunchedEffect(unseen, needsOnboarding) {
        if (unseen && needsOnboarding == false) onOpen()
    }
}
