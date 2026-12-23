package com.pebblify.youtube.ui.screens.whatsnew

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pebblify.youtube.BuildConfig
import com.pebblify.youtube.data.local.PlayerPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The controls on the What's New page, wired to the same preferences the settings use.
 *
 * A page that only listed changes would be a second changelog. This one holds the real switch for
 * each new thing, so a reader can try it there and keep it if they like it.
 */
@HiltViewModel
class WhatsNewViewModel
    @Inject
    constructor(
        private val preferences: PlayerPreferences,
    ) : ViewModel() {
        val version: String = BuildConfig.VERSION_NAME

        /** One entry per new control this release ships. */
        val entries: StateFlow<List<WhatsNewEntry>> =
            combine(
                preferences.classicDesign,
                preferences.adaptivePlayerSizeEnabled,
                preferences.artworkThemeEnabled,
            ) { classic, adaptive, artwork ->
                // The Hall of Fame is a page, not a setting, so it has no switch here. It is opened
                // from the button on this page and from Settings.
                emptyList<WhatsNewEntry>()
            }.stateIn(
                scope = viewModelScope,
                started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList(),
            )

        fun setClassicDesign(enabled: Boolean) {
            viewModelScope.launch { preferences.setClassicDesign(enabled) }
        }

        fun setAdaptivePlayerSize(enabled: Boolean) {
            viewModelScope.launch { preferences.setAdaptivePlayerSizeEnabled(enabled) }
        }

        fun setArtworkTheme(enabled: Boolean) {
            viewModelScope.launch { preferences.setArtworkThemeEnabled(enabled) }
        }

        /** Marks this version as read, so the page does not open again until the next update. */
        fun markSeen() {
            viewModelScope.launch { preferences.setWhatsNewSeenVersion(version) }
        }
    }

/** One new thing, with the state of the control that turns it on. */
sealed interface WhatsNewEntry {
    val enabled: Boolean

    data class ClassicDesign(
        override val enabled: Boolean,
    ) : WhatsNewEntry

    data class AdaptivePlayerSize(
        override val enabled: Boolean,
    ) : WhatsNewEntry

    data class ArtworkTheme(
        override val enabled: Boolean,
    ) : WhatsNewEntry
}
