package com.pebblify.youtube.ui.screens.settings.downloads

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.youtube.R
import com.pebblify.youtube.data.local.AutoDownloadMode
import com.pebblify.youtube.data.local.DownloadDialogStyle
import com.pebblify.youtube.data.local.MAX_CONCURRENT_DOWNLOADS
import com.pebblify.youtube.data.local.MAX_DOWNLOAD_THREADS
import com.pebblify.youtube.data.local.MusicAudioQuality
import com.pebblify.youtube.data.local.VideoCodec
import com.pebblify.youtube.data.repository.MediaCacheType
import com.pebblify.youtube.data.video.downloader.work.RetagStatus
import com.pebblify.youtube.data.video.storage.DownloadFiles
import com.pebblify.youtube.data.video.storage.DownloadLocation
import com.pebblify.youtube.data.video.storage.StorageAccess
import com.pebblify.youtube.ui.components.settings.SettingsDestination
import com.pebblify.youtube.ui.components.settings.SettingsPage
import com.pebblify.youtube.ui.components.settings.SettingsTarget
import com.pebblify.youtube.ui.components.settings.choice
import com.pebblify.youtube.ui.components.settings.info
import com.pebblify.youtube.ui.components.settings.nav
import com.pebblify.youtube.ui.components.settings.slider
import com.pebblify.youtube.ui.components.settings.switch
import com.pebblify.youtube.ui.components.settings.toggleGroup
import com.pebblify.youtube.ui.components.shared.PebbleChoice
import com.pebblify.youtube.ui.components.shared.PebbleChoiceDialog
import com.pebblify.youtube.ui.components.shared.PebbleToggleOption
import com.pebblify.youtube.ui.screens.settings.index.DestinationIndex
import com.pebblify.youtube.ui.screens.settings.index.DownloadsIndex
import com.pebblify.youtube.ui.screens.settings.quality.MusicQualities
import com.pebblify.youtube.ui.screens.settings.quality.VideoQualities
import com.pebblify.youtube.ui.screens.settings.quality.codecLabel
import com.pebblify.youtube.ui.screens.settings.quality.musicQualityLabel
import com.pebblify.youtube.ui.screens.settings.quality.videoQualityLabel
import com.pebblify.youtube.ui.utils.rememberDocumentPickerAvailable

private enum class DownloadPicker { QUALITY, CODEC, MUSIC_QUALITY, AUTO_DOWNLOAD }

private val UsageSpacing = 8.dp

/** Where downloads are saved, how they are made, and the storage access that lists them. */
@Composable
internal fun DownloadSettingsScreen(
    onBack: (() -> Unit)?,
    highlight: String?,
    onNavigate: (SettingsTarget) -> Unit,
    viewModel: DownloadSettingsViewModel = hiltViewModel(),
    cacheViewModel: DownloadCacheViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val locations by viewModel.locations.collectAsStateWithLifecycle()
    val quickQuality by viewModel.quickQuality.collectAsStateWithLifecycle()
    val musicQuality by viewModel.musicQuality.collectAsStateWithLifecycle()
    val retagStatus by viewModel.retagStatus.collectAsStateWithLifecycle()
    val retagValue = retagStatus?.let { retagLabel(it) }
    val earlierDownloads by viewModel.earlierDownloads.collectAsStateWithLifecycle()
    val earlierDownloadsValue = earlierDownloads?.let { earlierDownloadsLabel(it) }
    val codec by viewModel.codec.collectAsStateWithLifecycle()
    val menuStyle by viewModel.menuStyle.collectAsStateWithLifecycle()
    val threads by viewModel.threads.collectAsStateWithLifecycle()
    val concurrentDownloads by viewModel.concurrentDownloads.collectAsStateWithLifecycle()
    val autoDownloadOpened by viewModel.autoDownloadOpened.collectAsStateWithLifecycle()
    val channelAutoDownloadCount by viewModel.channelAutoDownloadCount.collectAsStateWithLifecycle()

    var picker by rememberSaveable { mutableStateOf<DownloadPicker?>(null) }
    var locationTarget by rememberSaveable { mutableStateOf<DownloadTarget?>(null) }
    var cacheLimit by rememberSaveable { mutableStateOf<MediaCacheType?>(null) }
    LaunchedEffect(Unit) { cacheViewModel.measure() }
    var access by remember { mutableStateOf(StorageAccess.read(context)) }
    LifecycleResumeEffect(Unit) {
        access = StorageAccess.read(context)
        viewModel.refresh()
        onPauseOrDispose { }
    }

    val folderPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
            val target = locationTarget
            if (uri != null && target != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                    )
                }
                val tree = uri.toString()
                viewModel.setLocation(target, DownloadLocation(path = DownloadFiles.treePath(tree), treeUri = tree))
                locationTarget = null
            }
        }
    val mediaPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { access = StorageAccess.read(context) }
    val legacyWrite = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { viewModel.refresh() }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q && !context.granted(Manifest.permission.WRITE_EXTERNAL_STORAGE)) {
            legacyWrite.launch(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.READ_EXTERNAL_STORAGE))
        }
    }

    val storage = locations?.storage
    val videoPath = locations?.video?.label().orEmpty()
    val musicPath = locations?.music?.label().orEmpty()
    val usage =
        storage?.let {
            stringResource(
                R.string.settings_storage_usage,
                Formatter.formatShortFileSize(context, it.freeBytes),
                Formatter.formatShortFileSize(context, it.totalBytes),
            )
        } ?: stringResource(R.string.unknown)
    val grantedLabel = stringResource(R.string.media_access_granted_subtitle)
    val videoDeniedLabel = stringResource(R.string.media_access_denied_subtitle)
    val audioDeniedLabel = stringResource(R.string.audio_access_denied_subtitle)
    val allFilesLabel =
        stringResource(if (access.allFiles) R.string.files_access_granted_subtitle else R.string.files_access_denied_subtitle)
    val menuStyles =
        listOf(
            PebbleToggleOption(DownloadDialogStyle.FULL, stringResource(R.string.download_menu_style_classic)),
            PebbleToggleOption(DownloadDialogStyle.COMPACT, stringResource(R.string.download_menu_style_compact)),
        )

    SettingsPage(
        title = stringResource(R.string.settings_downloads_title),
        onBack = onBack,
        highlight = highlight,
    ) {
        group(key = "downloads.storage", header = R.string.storage_header) {
            nav(DownloadsIndex.videoLocation, value = videoPath, icon = Icons.Filled.VideoFile, showChevron = false, onClick = {
                locationTarget = DownloadTarget.VIDEO
            })
            nav(DownloadsIndex.musicLocation, value = musicPath, icon = PebblifyIcons.AudioFile, showChevron = false, onClick = {
                locationTarget = DownloadTarget.MUSIC
            })
            row(DownloadsIndex.usage.key) { shape -> StorageUsageRow(usage, storage?.usedFraction, shape) }
        }
        downloadCacheSection(cacheViewModel, onEditLimit = { cacheLimit = it })
        group(key = "downloads.defaults", header = R.string.settings_section_download_defaults) {
            choice(DownloadsIndex.quickQuality, onClick = { picker = DownloadPicker.QUALITY }) {
                stringResource(videoQualityLabel(quickQuality))
            }
            choice(DownloadsIndex.codec, onClick = { picker = DownloadPicker.CODEC }) { codecLabel(codec) }
            choice(DownloadsIndex.musicQuality, onClick = { picker = DownloadPicker.MUSIC_QUALITY }) {
                stringResource(musicQualityLabel(musicQuality))
            }
            toggleGroup(DownloadsIndex.menuStyle, menuStyles, menuStyle, viewModel::setMenuStyle)
            switch(DownloadsIndex.askEveryTime, viewModel.askEveryTime, viewModel::setAskEveryTime)
            switch(DownloadsIndex.autoDownloadLikes, viewModel.autoDownloadLikes, viewModel::setAutoDownloadLikes)
            switch(
                DownloadsIndex.autoDownloadPlaylistAdditions,
                viewModel.autoDownloadPlaylistAdditions,
                viewModel::setAutoDownloadPlaylistAdditions,
            )
            choice(DownloadsIndex.autoDownloadOpened, onClick = { picker = DownloadPicker.AUTO_DOWNLOAD }) {
                stringResource(autoDownloadLabel(autoDownloadOpened))
            }
            nav(
                DestinationIndex.entry(SettingsDestination.CHANNEL_AUTO_DOWNLOAD),
                valueText = { channelAutoDownloadValue(channelAutoDownloadCount) },
                onClick = { onNavigate(SettingsTarget(SettingsDestination.CHANNEL_AUTO_DOWNLOAD)) },
            )
            switch(DownloadsIndex.wifiOnly, viewModel.wifiOnly, viewModel::setWifiOnly)
            switch(DownloadsIndex.subtitleFile, viewModel.subtitleFile, viewModel::setSubtitleFile)
        }
        group(key = "downloads.library", header = R.string.local_section_library) {
            nav(
                DestinationIndex.entry(SettingsDestination.LOCAL_MEDIA),
                icon = PebblifyIcons.Image,
                onClick = { onNavigate(SettingsTarget(SettingsDestination.LOCAL_MEDIA)) },
            )
            switch(DownloadsIndex.storageCard, viewModel.storageCard, viewModel::setStorageCard)
            switch(DownloadsIndex.confirmDelete, viewModel.confirmDelete, viewModel::setConfirmDelete)
            info(DownloadsIndex.retag, value = retagValue)
            nav(
                DownloadsIndex.findEarlier,
                value = earlierDownloadsValue,
                icon = Icons.AutoMirrored.Filled.ManageSearch,
                showChevron = false,
                onClick = viewModel::findEarlierDownloads,
            )
        }
        group(key = "downloads.performance", header = R.string.performance_header, footer = R.string.performance_optimization_note) {
            slider(
                DownloadsIndex.concurrentDownloads,
                value = concurrentDownloads.toFloat(),
                onValueCommitted = { viewModel.setConcurrentDownloads(it.toInt()) },
                valueRange = 1f..MAX_CONCURRENT_DOWNLOADS.toFloat(),
                steps = MAX_CONCURRENT_DOWNLOADS - 2,
                valueLabel = { it.toInt().toString() },
            )
            slider(
                DownloadsIndex.threads,
                value = threads.toFloat(),
                onValueCommitted = { viewModel.setThreads(it.toInt()) },
                valueRange = 1f..MAX_DOWNLOAD_THREADS.toFloat(),
                steps = MAX_DOWNLOAD_THREADS - 2,
                valueLabel = { it.toInt().toString() },
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            group(
                key = "downloads.access",
                header = R.string.settings_section_storage_access,
                footer = R.string.settings_storage_access_summary,
            ) {
                nav(
                    DownloadsIndex.allFilesAccess,
                    value = allFilesLabel,
                    icon = Icons.Filled.FolderSpecial,
                    enabled = !access.allFiles,
                    showChevron = false,
                    onClick = { context.openAllFilesAccess() },
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    nav(
                        DownloadsIndex.videoAccess,
                        value = if (access.video) grantedLabel else videoDeniedLabel,
                        icon = PebblifyIcons.Image,
                        enabled = !access.video,
                        showChevron = false,
                        onClick = { mediaPermission.launch(Manifest.permission.READ_MEDIA_VIDEO) },
                    )
                    nav(
                        DownloadsIndex.audioAccess,
                        value = if (access.audio) grantedLabel else audioDeniedLabel,
                        icon = PebblifyIcons.Folder,
                        enabled = !access.audio,
                        showChevron = false,
                        onClick = { mediaPermission.launch(Manifest.permission.READ_MEDIA_AUDIO) },
                    )
                }
            }
        }
    }

    val dialogTarget = locationTarget
    val dialogLocation =
        when (dialogTarget) {
            DownloadTarget.VIDEO -> locations?.video
            DownloadTarget.MUSIC -> locations?.music
            null -> null
        }
    cacheLimit?.let { type -> DownloadCacheLimitDialog(type, cacheViewModel, onDismiss = { cacheLimit = null }) }
    if (dialogTarget != null && dialogLocation != null) {
        val canPickFolder = rememberDocumentPickerAvailable()
        DownloadLocationDialog(
            target = dialogTarget,
            current = dialogLocation.chosen,
            defaultPath = dialogLocation.defaultFolder,
            downloadsPath = viewModel.downloadsPath(),
            internalPath = viewModel.internalPath(),
            onSelect = { path -> viewModel.setLocation(dialogTarget, path?.let { DownloadLocation(path = it) }) },
            onBrowse = { folderPicker.launch(null) }.takeIf { canPickFolder },
            onDismiss = { locationTarget = null },
        )
    }

    when (picker) {
        DownloadPicker.QUALITY -> {
            PebbleChoiceDialog(
                title = stringResource(R.string.settings_quick_download_quality),
                options = VideoQualities.drop(1).map { PebbleChoice(it, stringResource(videoQualityLabel(it))) },
                selected = quickQuality,
                onSelect = viewModel::setQuickQuality,
                onDismiss = { picker = null },
            )
        }

        DownloadPicker.CODEC -> {
            PebbleChoiceDialog(
                title = stringResource(R.string.default_download_codec_label),
                options =
                    VideoCodec.entries.map { codecOption ->
                        PebbleChoice(
                            codecOption,
                            codecLabel(codecOption),
                            if (codecOption == VideoCodec.AUTO) stringResource(R.string.default_download_codec_auto_subtitle) else null,
                        )
                    },
                selected = codec,
                onSelect = viewModel::setCodec,
                onDismiss = { picker = null },
            )
        }

        DownloadPicker.MUSIC_QUALITY -> {
            PebbleChoiceDialog(
                title = stringResource(R.string.settings_music_download_quality),
                options =
                    MusicQualities.filter { it != MusicAudioQuality.AUTO }.map {
                        PebbleChoice(
                            it,
                            stringResource(musicQualityLabel(it)),
                        )
                    },
                selected = musicQuality,
                onSelect = viewModel::setMusicQuality,
                onDismiss = { picker = null },
            )
        }

        DownloadPicker.AUTO_DOWNLOAD -> {
            PebbleChoiceDialog(
                title = stringResource(R.string.settings_auto_download_opened_title),
                options = AutoDownloadMode.entries.map { PebbleChoice(it, stringResource(autoDownloadLabel(it))) },
                selected = autoDownloadOpened,
                onSelect = viewModel::setAutoDownloadOpened,
                onDismiss = { picker = null },
            )
        }

        null -> {
            Unit
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StorageUsageRow(
    usage: String,
    usedFraction: Float?,
    shape: Shape,
) {
    SegmentedListItem(
        verticalAlignment = Alignment.CenterVertically,
        shapes = ListItemDefaults.shapes(shape = shape),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        leadingContent = { Icon(Icons.Filled.SdStorage, contentDescription = null) },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(UsageSpacing)) {
                Text(usage)
                usedFraction?.let { LinearProgressIndicator(progress = { it }, modifier = Modifier.fillMaxWidth()) }
            }
        },
    ) {
        Text(stringResource(DownloadsIndex.usage.title))
    }
}

private fun Context.granted(permission: String) = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.openAllFilesAccess() {
    val appPage = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.fromParts("package", packageName, null))
    runCatching { startActivity(appPage) }
        .onFailure { runCatching { startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) } }
}
