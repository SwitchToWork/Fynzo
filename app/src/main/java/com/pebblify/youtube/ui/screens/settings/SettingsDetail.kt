package com.pebblify.youtube.ui.screens.settings

import com.pebblify.youtube.ui.screens.settings.about.HallOfFameScreen
import androidx.compose.runtime.Composable
import com.pebblify.youtube.ui.components.settings.SettingsDestination
import com.pebblify.youtube.ui.components.settings.SettingsTarget
import com.pebblify.youtube.ui.screens.equalizer.EqualizerScreen
import com.pebblify.youtube.ui.screens.settings.about.AboutScreen
import com.pebblify.youtube.ui.screens.settings.account.AccountScreen
import com.pebblify.youtube.ui.screens.settings.appearance.AppearanceScreen
import com.pebblify.youtube.ui.screens.settings.appearance.DateTimeScreen
import com.pebblify.youtube.ui.screens.settings.appearance.FontScreen
import com.pebblify.youtube.ui.screens.settings.appearance.NavigationBarScreen
import com.pebblify.youtube.ui.screens.settings.appearance.player.PlayerAppearanceScreen
import com.pebblify.youtube.ui.screens.settings.appearance.theme.CustomThemeEditorScreen
import com.pebblify.youtube.ui.screens.settings.appearance.theme.CustomThemesScreen
import com.pebblify.youtube.ui.screens.settings.appearance.theme.ThemeScreen
import com.pebblify.youtube.ui.screens.settings.backup.BackupScreen
import com.pebblify.youtube.ui.screens.settings.content.ContentSettingsScreen
import com.pebblify.youtube.ui.screens.settings.content.LibrarySettingsScreen
import com.pebblify.youtube.ui.screens.settings.content.MusicHomeSettingsScreen
import com.pebblify.youtube.ui.screens.settings.diagnostics.DiagnosticsScreen
import com.pebblify.youtube.ui.screens.settings.discord.DiscordCustomizeScreen
import com.pebblify.youtube.ui.screens.settings.downloads.ChannelAutoDownloadScreen
import com.pebblify.youtube.ui.screens.settings.downloads.DownloadSettingsScreen
import com.pebblify.youtube.ui.screens.settings.history.HistorySettingsScreen
import com.pebblify.youtube.ui.screens.settings.integrations.IntegrationsScreen
import com.pebblify.youtube.ui.screens.settings.localmedia.LocalMediaSettingsScreen
import com.pebblify.youtube.ui.screens.settings.network.NetworkSettingsScreen
import com.pebblify.youtube.ui.screens.settings.notifications.NotificationSettingsScreen
import com.pebblify.youtube.ui.screens.settings.playback.BufferSettingsScreen
import com.pebblify.youtube.ui.screens.settings.playback.PlaybackSettingsScreen
import com.pebblify.youtube.ui.screens.settings.profiles.ProfileEditScreen
import com.pebblify.youtube.ui.screens.settings.profiles.ProfilesScreen
import com.pebblify.youtube.ui.screens.settings.quality.QualitySettingsScreen
import com.pebblify.youtube.ui.screens.settings.region.LanguageRegionScreen
import com.pebblify.youtube.ui.screens.settings.scrobbling.ScrobblingScreen
import com.pebblify.youtube.ui.screens.settings.security.SecurityScreen
import com.pebblify.youtube.ui.screens.settings.taste.DiscoverChannelsScreen
import com.pebblify.youtube.ui.screens.settings.taste.FavouriteArtistsScreen
import com.pebblify.youtube.ui.screens.settings.taste.HiddenContentScreen
import com.pebblify.youtube.ui.screens.settings.taste.TasteScreen
import com.pebblify.youtube.ui.screens.settings.topics.TopicPreferencesScreen
import com.pebblify.youtube.ui.screens.settings.wellbeing.WellbeingScreen
import com.pebblify.youtube.ui.screens.settings.widgets.WidgetsSettingsScreen
import com.pebblify.youtube.ui.screens.sync.SyncScreen

/**
 * The page a [SettingsTarget] opens. [onBack] is null for the root page beside the settings list,
 * where there is nothing to go back to; [onNavigate] opens a sub-page over this one.
 */
@Composable
internal fun SettingsDetail(
    target: SettingsTarget,
    onBack: (() -> Unit)?,
    onNavigate: (SettingsTarget) -> Unit,
    onOpenSignIn: () -> Unit = {},
    onOpenDeviceSignIn: () -> Unit = {},
    onOpenHallOfFame: () -> Unit = {},
    onOpenRecap: () -> Unit,
    options: SettingsHostOptions = SettingsHostOptions(),
) {
    options.pages[target.destination]?.let { page ->
        page(onBack)
        return
    }
    when (target.destination) {
        SettingsDestination.HOME,
        SettingsDestination.APPEARANCE,
        -> {
            AppearanceScreen(onBack = onBack, highlight = target.highlight, onNavigate = onNavigate)
        }

        SettingsDestination.TASTE -> {
            TasteScreen(onBack = onBack, highlight = target.highlight, onNavigate = onNavigate, onOpenRecap = onOpenRecap)
        }

        SettingsDestination.HIDDEN_CONTENT -> {
            HiddenContentScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.FAVOURITE_ARTISTS -> {
            FavouriteArtistsScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.DISCOVER_CHANNELS -> {
            DiscoverChannelsScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.THEME -> {
            ThemeScreen(onBack = onBack, highlight = target.highlight, onNavigate = onNavigate)
        }

        SettingsDestination.FONT -> {
            FontScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.CUSTOM_THEME -> {
            CustomThemesScreen(onBack = onBack, highlight = target.highlight, onNavigate = onNavigate)
        }

        SettingsDestination.CUSTOM_THEME_EDIT -> {
            CustomThemeEditorScreen(
                themeId = target.tab,
                onBack = onBack,
                highlight = target.highlight,
            )
        }

        SettingsDestination.NAVIGATION_BAR -> {
            NavigationBarScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.CONTENT -> {
            ContentSettingsScreen(onBack = onBack, highlight = target.highlight, onNavigate = onNavigate)
        }

        SettingsDestination.MUSIC_HOME -> {
            MusicHomeSettingsScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.LIBRARY -> {
            LibrarySettingsScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.DATE_TIME -> {
            DateTimeScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.PLAYER_APPEARANCE -> {
            PlayerAppearanceScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.LANGUAGE_REGION -> {
            LanguageRegionScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.PLAYBACK -> {
            PlaybackSettingsScreen(onBack = onBack, highlight = target.highlight, onNavigate = onNavigate)
        }

        SettingsDestination.BUFFER -> {
            BufferSettingsScreen(onBack = onBack, highlight = target.highlight, onNavigate = onNavigate)
        }

        SettingsDestination.EQUALIZER -> {
            EqualizerScreen(onBack = onBack, inSettings = true, highlight = target.highlight)
        }

        SettingsDestination.QUALITY -> {
            QualitySettingsScreen(onBack = onBack, highlight = target.highlight, tab = target.tab)
        }

        SettingsDestination.TOPICS -> {
            TopicPreferencesScreen(onBack = onBack, highlight = target.highlight, tab = target.tab)
        }

        SettingsDestination.INTEGRATIONS -> {
            IntegrationsScreen(onBack = onBack, highlight = target.highlight, onNavigate = onNavigate)
        }

        SettingsDestination.SCROBBLING -> {
            ScrobblingScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.DISCORD_PRESENCE -> {
            DiscordCustomizeScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.BACKUP -> {
            BackupScreen(onBack = onBack, highlight = target.highlight, tab = target.tab)
        }

        SettingsDestination.SYNC -> {
            SyncScreen(onBack = onBack)
        }

        SettingsDestination.PROFILES -> {
            ProfilesScreen(onBack = onBack, highlight = target.highlight, onNavigate = onNavigate)
        }

        SettingsDestination.PROFILE_EDIT -> {
            ProfileEditScreen(profileId = target.tab, onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.HISTORY -> {
            HistorySettingsScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.DOWNLOADS -> {
            DownloadSettingsScreen(onBack = onBack, highlight = target.highlight, onNavigate = onNavigate)
        }

        SettingsDestination.LOCAL_MEDIA -> {
            LocalMediaSettingsScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.CHANNEL_AUTO_DOWNLOAD -> {
            ChannelAutoDownloadScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.NOTIFICATIONS -> {
            NotificationSettingsScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.NETWORK -> {
            NetworkSettingsScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.WELLBEING -> {
            WellbeingScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.SECURITY -> {
            SecurityScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.WIDGETS -> {
            WidgetsSettingsScreen(onBack = onBack, highlight = target.highlight)
        }

        SettingsDestination.ABOUT -> {
            AboutScreen(
                onBack = onBack,
                highlight = target.highlight,
                onNavigate = onNavigate,
                onOpenHallOfFame = onOpenHallOfFame,
            )
        }

        SettingsDestination.HALL_OF_FAME -> {
            HallOfFameScreen(onNavigateBack = onBack ?: {})
        }

        SettingsDestination.ACCOUNT -> {
            AccountScreen(onBack = onBack, onSignIn = onOpenSignIn, onDeviceSignIn = onOpenDeviceSignIn)
        }

        SettingsDestination.REMOTE_GUIDE -> {
            Unit
        }

        SettingsDestination.DIAGNOSTICS -> {
            DiagnosticsScreen(onBack = onBack, highlight = target.highlight)
        }
    }
}
