package com.pebblify.youtube.ui.screens.settings.integrations

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.pebblify.youtube.R
import com.pebblify.youtube.discord.DiscordConnectionState
import com.pebblify.youtube.discord.DiscordSettingsState
import com.pebblify.youtube.discord.DiscordSettingsSummary
import com.pebblify.youtube.ui.components.settings.SettingsDestination
import com.pebblify.youtube.ui.components.settings.SettingsListScope
import com.pebblify.youtube.ui.components.settings.nav
import com.pebblify.youtube.ui.components.settings.notice
import com.pebblify.youtube.ui.components.shared.PebbleLoadingIndicator
import com.pebblify.youtube.ui.components.shared.PebbleTubeNavRow
import com.pebblify.youtube.ui.components.shared.PebbleSwitchRow
import com.pebblify.youtube.ui.screens.settings.index.DestinationIndex
import com.pebblify.youtube.ui.screens.settings.index.IntegrationsIndex

internal fun SettingsListScope.discordSection(
    state: DiscordSettingsState,
    onEnabledChange: (Boolean) -> Unit,
    onConnect: () -> Unit,
    onUnlink: () -> Unit,
    onRetry: () -> Unit,
    onCustomize: () -> Unit,
) {
    group(
        key = "integrations.discord.group",
        header = R.string.discord_presence_title,
        footer = R.string.discord_presence_description,
    ) {
        row(IntegrationsIndex.discord.key) { shape ->
            PebbleSwitchRow(
                title = stringResource(IntegrationsIndex.discord.title),
                supportingText = stringResource(R.string.discord_presence_enable_description),
                checked = state.isEnabled,
                enabled = state.canEnable,
                onCheckedChange = onEnabledChange,
                leadingPainter = painterResource(R.drawable.ic_discord),
                shape = shape,
            )
        }
        row(IntegrationsIndex.discordAccount.key) { shape ->
            DiscordAccountRow(state = state, shape = shape, onConnect = onConnect, onUnlink = onUnlink)
        }
        nav(DestinationIndex.entry(SettingsDestination.DISCORD_PRESENCE), onClick = onCustomize, icon = PebblifyIcons.Sliders)
        if (state.summary == DiscordSettingsSummary.ERROR && state.isAvailable) {
            row("integrations.discord.retry") { shape ->
                PebbleTubeNavRow(
                    title = stringResource(R.string.discord_presence_retry),
                    supportingText = state.errorMessage,
                    leadingIcon = PebblifyIcons.Refresh,
                    showChevron = false,
                    onClick = onRetry,
                    shape = shape,
                )
            }
        }
    }
    notice(
        key = "integrations.discord.privacy",
        title = { stringResource(R.string.discord_presence_privacy_title) },
        text = { stringResource(R.string.discord_presence_privacy_body) },
        icon = Icons.Filled.Security,
    )
    notice(
        key = "integrations.discord.risk",
        title = { stringResource(R.string.discord_presence_privacy_section) },
        text = { stringResource(R.string.discord_presence_gateway_warning) },
        icon = Icons.Filled.WarningAmber,
        isWarning = true,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DiscordAccountRow(
    state: DiscordSettingsState,
    shape: Shape,
    onConnect: () -> Unit,
    onUnlink: () -> Unit,
) {
    val pending =
        state.connectionState == DiscordConnectionState.LINKING ||
            state.connectionState == DiscordConnectionState.CONNECTING
    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        shapes = ListItemDefaults.shapes(shape = shape),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        leadingContent = { Icon(PebblifyIcons.AccountCircle, contentDescription = null) },
        supportingContent = { Text(discordStatusText(state)) },
        trailingContent = {
            when {
                pending -> {
                    PebbleLoadingIndicator()
                }

                state.accountName != null -> {
                    TextButton(onClick = onUnlink) { Text(stringResource(R.string.discord_presence_unlink_action)) }
                }

                state.isAvailable -> {
                    TextButton(onClick = onConnect, enabled = state.isEnabled) {
                        Text(stringResource(R.string.discord_presence_connect_action))
                    }
                }
            }
        },
    ) {
        Text(stringResource(R.string.discord_presence_account))
    }
}

@Composable
private fun discordStatusText(state: DiscordSettingsState): String =
    when (state.connectionState) {
        DiscordConnectionState.LINKING -> stringResource(R.string.discord_presence_linking)
        DiscordConnectionState.CONNECTING -> stringResource(R.string.discord_presence_connecting)
        else -> discordSummaryText(state)
    }

@Composable
internal fun discordSummaryText(state: DiscordSettingsState): String =
    when (state.summary) {
        DiscordSettingsSummary.OFF -> {
            stringResource(R.string.discord_presence_off)
        }

        DiscordSettingsSummary.NOT_CONNECTED -> {
            stringResource(R.string.discord_presence_not_connected)
        }

        DiscordSettingsSummary.READY -> {
            state.accountName?.let { stringResource(R.string.discord_presence_ready_as, it) }
                ?: stringResource(R.string.discord_presence_ready)
        }

        DiscordSettingsSummary.CONNECTED -> {
            state.accountName?.let { stringResource(R.string.discord_presence_connected_as, it) }
                ?: stringResource(R.string.discord_presence_connected)
        }

        DiscordSettingsSummary.UNAVAILABLE -> {
            stringResource(R.string.discord_presence_unavailable)
        }

        DiscordSettingsSummary.ERROR -> {
            stringResource(R.string.discord_presence_connection_error)
        }
    }
