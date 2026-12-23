package com.pebblify.youtube.ui.screens.settings.about

import com.pebblify.youtube.ui.pebble.pebble
import com.pebblify.youtube.ui.pebble.PebbleDim
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.settings.SettingsPage

/**
 * Where a reader can follow the project.
 *
 * It used to ask for money — Open Collective, Patreon, wallets — none of which belong to this
 * project. What it asks for now is a join: the channel carries the releases and the answers.
 */
@Composable
fun DonationsScreen(onNavigateBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current

    SettingsPage(
        title = stringResource(R.string.support_donations_title),
        onBack = onNavigateBack,
        snackbarHostState = remember { SnackbarHostState() },
    ) {
        item("support.telegram") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                TelegramChannelCard(
                    handle = TELEGRAM_CHANNEL,
                    onJoin = { runCatching { uriHandler.openUri(TELEGRAM_CHANNEL_URL) } },
                )
            }
        }
        item("support.about_app") {
            SupportNote(
                title = stringResource(R.string.support_about_app_title),
                body = stringResource(R.string.support_about_app_desc),
            )
        }
        item("support.about_dev") {
            SupportNote(
                title = stringResource(R.string.support_about_dev_title),
                body = stringResource(R.string.support_about_dev_desc),
            )
        }
    }
}

/** A heading and a paragraph in the card every other block on this page uses. */
@Composable
private fun SupportNote(
    title: String,
    body: String,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(PebbleDim.card))
                .background(pebble.card)
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
