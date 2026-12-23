@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.pebblify.youtube.ui.screens.update

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SyncAlt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.youtube.BuildConfig
import com.pebblify.youtube.R
import com.pebblify.youtube.data.update.AppRelease
import com.pebblify.youtube.data.update.AppVersions
import com.pebblify.youtube.data.update.UpdateFailure
import com.pebblify.youtube.ui.components.layout.topbar.PebbleTubeTopBar
import com.pebblify.youtube.ui.components.shared.PebbleEmptyState
import com.pebblify.youtube.ui.components.shared.PebbleLoadingIndicator
import com.pebblify.youtube.ui.components.shared.PebbleLogo
import com.pebblify.youtube.ui.components.shared.PebbleMaxContentWidth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val ContentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)
private val HeroSize = 96.dp
private val HeroLogoWidth = 44.dp
private val HeaderSpacing = 12.dp
private val FactSpacing = 8.dp
private val NoticePadding = 16.dp

/**
 * A new release and the path to installing it. Downloads keep going when the page is closed, so
 * reopening it shows where the download got to.
 */
@Composable
fun UpdateScreen(
    onClose: () -> Unit,
    viewModel: UpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    val release = state.release

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            PebbleTubeTopBar(
                title = "",
                onBack = onClose,
                actions = {
                    if (release != null) {
                        UpdateMenu(
                            enabled = state.stage !is UpdateStage.Installing,
                            onSkip = {
                                viewModel.skip()
                                onClose()
                            },
                            onStopOpeningAtLaunch = {
                                viewModel.stopOpeningAtLaunch()
                                Toast.makeText(context, R.string.update_page_launch_off_toast, Toast.LENGTH_SHORT).show()
                                onClose()
                            },
                            onOpenGitHub = { uriHandler.openUri(release.pageUrl) },
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (release != null) {
                UpdateActionBar(
                    stage = state.stage,
                    onPrimary = {
                        if (state.stage == UpdateStage.NeedsPermission) {
                            runCatching { context.startActivity(viewModel.installPermissionIntent()) }
                        } else {
                            viewModel.primaryAction()
                        }
                    },
                    onSecondary = { if (state.stage is UpdateStage.Downloading) viewModel.cancelDownload() else onClose() },
                )
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            when {
                state.loading -> {
                    PebbleLoadingIndicator()
                }

                release == null -> {
                    // Up to date, and still worth opening: the changelog below says what changed in
                    // the builds this one already has.
                    LazyColumn(
                        modifier = Modifier.widthIn(max = PebbleMaxContentWidth).fillMaxWidth(),
                        contentPadding = ContentPadding,
                    ) {
                        item(key = "current") {
                            PebbleEmptyState(title = stringResource(R.string.pebble_is_up_to_date), icon = Icons.Filled.Verified)
                        }
                        state.notes?.let { releaseNotes(it) }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = PebbleMaxContentWidth).fillMaxWidth(),
                        contentPadding = ContentPadding,
                    ) {
                        item(key = "header") { ReleaseHeader(release) }
                        item(key = "notice") { StageNotice(state.stage) }
                        state.notes?.let { releaseNotes(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseHeader(release: AppRelease) {
    val context = LocalContext.current
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    Column(verticalArrangement = Arrangement.spacedBy(HeaderSpacing), modifier = Modifier.padding(bottom = HeaderSpacing)) {
        Surface(
            shape = MaterialShapes.SoftBurst.toShape(),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(HeroSize),
        ) {
            Box(contentAlignment = Alignment.Center) { PebbleLogo(Modifier.width(HeroLogoWidth)) }
        }
        Text(
            text = stringResource(R.string.update_title, release.version),
            style = MaterialTheme.typography.headlineMediumEmphasized,
            color = MaterialTheme.colorScheme.onBackground,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(FactSpacing), verticalArrangement = Arrangement.spacedBy(FactSpacing)) {
            ReleaseFact(
                Icons.Filled.SyncAlt,
                stringResource(
                    R.string.update_version_change,
                    AppVersions.installedLabel(BuildConfig.VERSION_NAME, BuildConfig.NIGHTLY_RUN),
                    release.version,
                ),
            )
            release.apk?.sizeBytes?.takeIf { it > 0 }?.let {
                ReleaseFact(
                    PebblifyIcons.Download,
                    Formatter.formatShortFileSize(context, it),
                )
            }
            release.publishedAt?.let {
                ReleaseFact(PebblifyIcons.CalendarToday, it.atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormatter))
            }
        }
    }
}

@Composable
private fun StageNotice(stage: UpdateStage) {
    val (icon, text) =
        when (stage) {
            UpdateStage.NeedsPermission -> PebblifyIcons.Shield to R.string.update_permission_notice
            is UpdateStage.Failed -> PebblifyIcons.Alert to stage.reason.messageRes()
            else -> return
        }
    val failed = stage is UpdateStage.Failed
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (failed) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (failed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth().padding(bottom = HeaderSpacing),
    ) {
        Row(Modifier.padding(NoticePadding), horizontalArrangement = Arrangement.spacedBy(HeaderSpacing)) {
            Icon(icon, contentDescription = null)
            Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun UpdateFailure.messageRes(): Int =
    when (this) {
        UpdateFailure.NETWORK -> R.string.update_failed_network
        UpdateFailure.STORAGE -> R.string.update_failed_storage
        UpdateFailure.CHECKSUM -> R.string.update_failed_checksum
        UpdateFailure.PACKAGE -> R.string.update_failed_package
        UpdateFailure.INSTALL -> R.string.update_failed_install
    }

@Composable
private fun UpdateMenu(
    enabled: Boolean,
    onSkip: () -> Unit,
    onStopOpeningAtLaunch: () -> Unit,
    onOpenGitHub: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, enabled = enabled) {
            Icon(PebblifyIcons.More, contentDescription = stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.update_skip_version)) },
                leadingIcon = { Icon(Icons.Filled.NotificationsOff, contentDescription = null) },
                onClick = {
                    open = false
                    onSkip()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.update_dont_open_at_launch)) },
                leadingIcon = { Icon(Icons.Filled.DoNotDisturbOn, contentDescription = null) },
                onClick = {
                    open = false
                    onStopOpeningAtLaunch()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.update_open_github)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null) },
                onClick = {
                    open = false
                    onOpenGitHub()
                },
            )
        }
    }
}
