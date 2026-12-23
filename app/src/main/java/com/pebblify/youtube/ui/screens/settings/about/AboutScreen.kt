package com.pebblify.youtube.ui.screens.settings.about

import com.pebblify.youtube.ui.pebble.pebble
import com.pebblify.youtube.ui.pebble.PebbleDim
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import com.pebblify.youtube.ui.pebble.PebblifyIcons

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.settings.SettingsDestination
import com.pebblify.youtube.ui.components.settings.SettingsPage
import com.pebblify.youtube.ui.components.settings.SettingsTarget
import com.pebblify.youtube.ui.components.settings.nav
import com.pebblify.youtube.ui.screens.settings.index.AboutIndex
import com.pebblify.youtube.ui.screens.settings.index.DestinationIndex

private enum class AboutDialog { CHANGELOG, DEVICE, NOTICES }

private const val WEBSITE_URL = "https://github.com/SwitchToWork/PebbleTube"
private const val GITHUB_URL = "https://github.com/SwitchToWork/PebbleTube"
private const val CREATOR_URL = "https://t.me/WorkFluentlySupport"
private const val NEWPIPE_URL = "https://github.com/TeamNewPipe/NewPipeExtractor"
private const val LICENSE_URL = "https://github.com/SwitchToWork/PebbleTube/blob/main/License"
// The portrait ships with the app: it is one small picture, and it should not depend on a
// network fetch to appear.
private const val CREATOR_AVATAR_URL = ""

private val LogoSize = 72.dp
private val HeaderPadding = 24.dp
private val HeaderSpacing = 8.dp
private val AvatarSize = 48.dp

/** The app's version, where to find and reach the project, and its licences; on a TV, the remote's key guide. */
@Composable
internal fun AboutScreen(
    onBack: (() -> Unit)?,
    highlight: String?,
    onNavigate: (SettingsTarget) -> Unit,
    onOpenHallOfFame: () -> Unit = {},
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val hall = remember { HallOfFame(context.applicationContext) }
    var adminSignIn by remember { mutableStateOf(false) }
    var dialog by rememberSaveable { mutableStateOf<AboutDialog?>(null) }
    val open = { url: String -> runCatching { uriHandler.openUri(url) } }

    // Drawn before the page: a dialog is an overlay, so its position in the body does not matter.
    if (adminSignIn) {
        SignInDialog(
            onDismiss = { adminSignIn = false },
            onSignIn = { user, pass -> if (hall.signIn(user, pass)) adminSignIn = false },
        )
    }

    SettingsPage(
        title = stringResource(R.string.settings_item_about_pebble),
        onBack = onBack,
        highlight = highlight,
    ) {
        item("about.header") {
            AboutHeader(
                onVersionTap = {
                    // Seven taps on the version line open the editor. Before that it says how many
                    // are left, so a reader who taps by accident is not left guessing.
                    when (hall.versionTap()) {
                        "login" -> adminSignIn = true
                        else -> Unit
                    }
                },
            )
        }

        item("about.telegram.channel") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                TelegramChannelCard(handle = TELEGRAM_CHANNEL, onJoin = { open(TELEGRAM_CHANNEL_URL) })
            }
        }
        item("about.telegram.group") {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                TelegramChannelCard(handle = TELEGRAM_GROUP, onJoin = { open(TELEGRAM_GROUP_URL) })
            }
        }
        group(key = "about.creator") {
            row(AboutIndex.creator.key) { shape -> CreatorRow(shape = shape, onClick = { open(CREATOR_URL) }) }
        }
        group(key = "about.app", header = R.string.section_app) {
            nav(AboutIndex.changelog, icon = PebblifyIcons.RefreshClockwise, showChevron = false, onClick = { dialog = AboutDialog.CHANGELOG })
            nav(
                DestinationIndex.entry(SettingsDestination.REMOTE_GUIDE),
                icon = Icons.Filled.SettingsRemote,
                onClick = { onNavigate(SettingsTarget(SettingsDestination.REMOTE_GUIDE)) },
            )
        }
        group(key = "about.contact", header = R.string.section_contact) {
            nav(AboutIndex.telegram, icon = PebblifyIcons.ChatBubble, showChevron = false, onClick = { open(CREATOR_URL) })
            nav(AboutIndex.owner, icon = PebblifyIcons.Person, showChevron = false, onClick = { open(GITHUB_URL) })
            nav(AboutIndex.website, icon = PebblifyIcons.Globe, showChevron = false, onClick = { open(WEBSITE_URL) })
            nav(AboutIndex.github, iconRes = R.drawable.ic_github, showChevron = false, onClick = { open(GITHUB_URL) })
        }
        group(key = "about.legal", header = R.string.section_legal) {
            nav(AboutIndex.license, icon = Icons.Filled.Description, showChevron = false, onClick = { open(LICENSE_URL) })
            nav(AboutIndex.newPipe, icon = Icons.Filled.Extension, showChevron = false, onClick = { open(NEWPIPE_URL) })
            nav(AboutIndex.notices, icon = Icons.Filled.Gavel, showChevron = false, onClick = { dialog = AboutDialog.NOTICES })
        }
        group(key = "about.device", header = R.string.section_device) {
            nav(
                AboutIndex.deviceInfo,
                value = "${Build.MANUFACTURER} ${Build.MODEL}",
                icon = Icons.Filled.Smartphone,
                showChevron = false,
                onClick = { dialog = AboutDialog.DEVICE },
            )
        }
    }

    when (dialog) {
        AboutDialog.CHANGELOG -> ChangelogSheet(onDismiss = { dialog = null })
        AboutDialog.DEVICE -> DeviceInfoDialog(onDismiss = { dialog = null })
        AboutDialog.NOTICES -> NoticesDialog(onDismiss = { dialog = null })
        null -> Unit
    }
}

@Composable
private fun AboutHeader(onVersionTap: () -> Unit = {}) {
    val context = LocalContext.current
    val unknown = stringResource(R.string.unknown)
    val version =
        remember {
            runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }
                .getOrNull()
                ?.let { it.versionName to PackageInfoCompat.getLongVersionCode(it).toString() }
        }
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = HeaderPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(HeaderSpacing),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_notification_logo),
            contentDescription = null,
            modifier = Modifier.size(LogoSize),
            tint = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.v_version_template, version?.first ?: unknown, version?.second ?: "0"),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clickable(onClick = onVersionTap),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CreatorRow(
    shape: Shape,
    onClick: () -> Unit,
) {
    SegmentedListItem(
        onClick = onClick,
        verticalAlignment = Alignment.CenterVertically,
        shapes = ListItemDefaults.shapes(shape = shape),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        leadingContent = {
            Box(
                modifier = Modifier.size(AvatarSize).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.dev_avatar),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        },
        overlineContent = { Text(stringResource(R.string.about_creator)) },
        supportingContent = { Text(stringResource(R.string.settings_creator_role)) },
        // The row opens Telegram, so the mark on the right is Telegram's.
        trailingContent = { Icon(PebblifyIcons.ChatBubble, contentDescription = null) },
    ) {
        Text(stringResource(R.string.about_creator_name), style = MaterialTheme.typography.titleMedium)
    }
}
