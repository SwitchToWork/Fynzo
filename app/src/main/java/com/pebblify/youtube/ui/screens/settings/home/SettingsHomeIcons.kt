package com.pebblify.youtube.ui.screens.settings.home

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Update
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.ui.graphics.vector.ImageVector
import com.pebblify.youtube.ui.components.settings.SettingsDestination

/** One distinct icon per settings page, used on its row in the settings list. */
internal fun destinationIcon(destination: SettingsDestination): ImageVector =
    when (destination.root) {
        SettingsDestination.HOME -> PebblifyIcons.Settings
        // The account row had no mark, so it read as a label rather than a page.
        SettingsDestination.ACCOUNT -> PebblifyIcons.Person
        SettingsDestination.TASTE -> Icons.Filled.Psychology
        SettingsDestination.APPEARANCE -> PebblifyIcons.Palette
        SettingsDestination.LANGUAGE_REGION -> PebblifyIcons.Globe
        SettingsDestination.PLAYBACK -> PebblifyIcons.PlayCircle
        SettingsDestination.QUALITY -> PebblifyIcons.HighQuality
        SettingsDestination.CONTENT -> Icons.Filled.ViewAgenda
        SettingsDestination.TOPICS -> Icons.Filled.FilterAlt
        SettingsDestination.INTEGRATIONS -> Icons.Filled.Extension
        SettingsDestination.BACKUP -> PebblifyIcons.CloudSync
        SettingsDestination.SYNC -> Icons.Filled.Devices
        SettingsDestination.HISTORY -> PebblifyIcons.RefreshClockwise
        SettingsDestination.DOWNLOADS -> PebblifyIcons.Download
        SettingsDestination.NOTIFICATIONS -> Icons.Filled.NotificationsNone
        SettingsDestination.NETWORK -> PebblifyIcons.Globe
        SettingsDestination.WELLBEING -> Icons.Filled.SelfImprovement
        SettingsDestination.SECURITY -> PebblifyIcons.Lock
        SettingsDestination.WIDGETS -> Icons.Filled.Widgets
        SettingsDestination.ABOUT -> PebblifyIcons.Info
        SettingsDestination.HALL_OF_FAME -> PebblifyIcons.Star
        SettingsDestination.DIAGNOSTICS -> PebblifyIcons.BugReport
        else -> PebblifyIcons.Settings
    }

internal object HomeRowIcons {
    val DeepFlow: ImageVector = PebblifyIcons.Hidden
    val DeepFlowDuration: ImageVector = PebblifyIcons.Clock
    val DeepFlowHistory: ImageVector = Icons.Filled.WorkHistory
    val DeepFlowScrobble: ImageVector = PebblifyIcons.CloudUpload
    val DeepFlowOnSearch: ImageVector = Icons.AutoMirrored.Filled.ManageSearch
    val Updates: ImageVector = Icons.Filled.Update
    val Support: ImageVector = Icons.Filled.VolunteerActivism
}
