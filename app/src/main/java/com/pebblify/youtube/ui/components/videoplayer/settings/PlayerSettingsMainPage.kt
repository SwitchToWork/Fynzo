package com.pebblify.youtube.ui.components.videoplayer.settings

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled._360
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PictureInPicture
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import com.pebblify.youtube.R
import com.pebblify.youtube.player.EnhancedPlayerState
import com.pebblify.youtube.ui.components.equalizer.equalizerSummary
import com.pebblify.youtube.ui.components.shared.PebbleTubeNavRow
import com.pebblify.youtube.ui.components.shared.PebbleRowGroup
import com.pebblify.youtube.ui.components.shared.PebbleSectionHeader
import com.pebblify.youtube.ui.components.shared.PebbleSwitchRow
import com.pebblify.youtube.ui.components.shared.flowRowGroupShape
import com.pebblify.youtube.ui.components.shared.playbackSpeedLabel
import com.pebblify.youtube.utils.formatDurationMillis

private const val VIDEO_ROWS = 1
private const val PLAYBACK_ROWS = 3
private const val AUDIO_ROWS = 1
private const val CAPTION_ROWS = 2
private const val OVERLAY_ROWS = 3
private const val EFFECT_ROWS = 4
private const val DISPLAY_ROWS = 2

@Composable
internal fun PlayerSettingsMainPage(
    playerState: EnhancedPlayerState,
    autoplayEnabled: Boolean,
    subtitlesEnabled: Boolean,
    ambientModeEnabled: Boolean,
    onNavigateToPage: (PlayerSettingsPage) -> Unit,
    onShowSubtitleStyle: () -> Unit,
    onCastClick: () -> Unit,
    onPipClick: () -> Unit,
    onSleepTimerClick: () -> Unit,
    onLoopToggle: (Boolean) -> Unit,
    onAutoplayToggle: (Boolean) -> Unit,
    onSkipSilenceToggle: (Boolean) -> Unit,
    onVolumeNormalizationToggle: (Boolean) -> Unit,
    onAmbientModeToggle: (Boolean) -> Unit,
    onStableVolumeToggle: (Boolean) -> Unit = {},
    ambientGlowEnabled: Boolean? = null,
    onAmbientGlowToggle: (Boolean) -> Unit = {},
    zoomToFillEnabled: Boolean? = null,
    onZoomToFillToggle: (Boolean) -> Unit = {},
    sponsorBlockSegmentCount: Int = 0,
    sponsorBlockOffForVideo: Boolean = false,
    onSponsorBlockToggle: (off: Boolean) -> Unit = {},
    notePositionMs: Long? = null,
    onAddNote: () -> Unit = {},
    onStatsForNerds: () -> Unit = {},
    sphericalViewEnabled: Boolean? = null,
    onSphericalViewToggle: (Boolean) -> Unit = {},
    sphericalMotionEnabled: Boolean? = null,
    onSphericalMotionToggle: (Boolean) -> Unit = {},
    sphericalDragSpeed: Float? = null,
    onSaveFrame: (() -> Unit)? = null,
) {
    val videoRows = if (onSaveFrame != null) VIDEO_ROWS + 1 else VIDEO_ROWS
    val playbackRows = if (sponsorBlockSegmentCount > 0) PLAYBACK_ROWS + 1 else PLAYBACK_ROWS
    val qualityResolution =
        qualitySummaryResolution(
            currentQuality = playerState.currentQuality,
            currentQualityKey = playerState.currentQualityKey,
            effectiveQuality = playerState.effectiveQuality,
            options = playerState.availableQualities,
        )
    PebbleSectionHeader(stringResource(R.string.video))
    PebbleRowGroup {
        PebbleTubeNavRow(
            leadingIcon = PebblifyIcons.HighQuality,
            title = stringResource(R.string.quality),
            trailingText =
                when {
                    qualityResolution == null -> stringResource(R.string.quality_auto)
                    playerState.currentQuality == 0 -> stringResource(R.string.quality_auto_with_resolution, qualityResolution)
                    else -> qualityResolution
                },
            shape = flowRowGroupShape(0, videoRows),
            onClick = { onNavigateToPage(PlayerSettingsPage.Quality) },
        )
        if (onSaveFrame != null) {
            PebbleTubeNavRow(
                leadingIcon = Icons.Filled.PhotoCamera,
                title = stringResource(R.string.player_frame_save),
                shape = flowRowGroupShape(1, videoRows),
                onClick = onSaveFrame,
            )
        }
    }

    PebbleSectionHeader(stringResource(R.string.playback_header))
    PebbleRowGroup {
        PebbleTubeNavRow(
            leadingIcon = PebblifyIcons.Speed,
            title = stringResource(R.string.playback_speed),
            trailingText = playbackSpeedLabel(playerState.playbackSpeed),
            shape = flowRowGroupShape(0, playbackRows),
            onClick = { onNavigateToPage(PlayerSettingsPage.Speed) },
        )
        PebbleSwitchRow(
            leadingIcon = PebblifyIcons.Repeat,
            title = stringResource(R.string.loop_video),
            checked = playerState.isLooping,
            shape = flowRowGroupShape(1, playbackRows),
            onCheckedChange = onLoopToggle,
        )
        PebbleSwitchRow(
            leadingIcon = PebblifyIcons.Next,
            title = stringResource(R.string.autoplay_next),
            checked = autoplayEnabled,
            enabled = !playerState.isLooping,
            shape = flowRowGroupShape(2, playbackRows),
            onCheckedChange = onAutoplayToggle,
        )
        if (sponsorBlockSegmentCount > 0) {
            PebbleSwitchRow(
                leadingIcon = ImageVector.vectorResource(R.drawable.ic_block),
                title = stringResource(R.string.player_settings_sponsorblock_video),
                supportingText =
                    pluralStringResource(R.plurals.sb_video_segments, sponsorBlockSegmentCount, sponsorBlockSegmentCount),
                checked = !sponsorBlockOffForVideo,
                shape = flowRowGroupShape(3, playbackRows),
                onCheckedChange = { on -> onSponsorBlockToggle(!on) },
            )
        }
    }

    if (notePositionMs != null) {
        PebbleSectionHeader(stringResource(R.string.note_title))
        PebbleRowGroup {
            PebbleTubeNavRow(
                leadingIcon = Icons.Filled.MoreTime,
                title = stringResource(R.string.note_at_time, formatDurationMillis(notePositionMs)),
                shape = flowRowGroupShape(0, 1),
                onClick = onAddNote,
            )
        }
    }

    PebbleSectionHeader(stringResource(R.string.audio_settings_title))
    PebbleRowGroup {
        PebbleTubeNavRow(
            leadingIcon = PebblifyIcons.AudioFile,
            title = stringResource(R.string.audio_track),
            trailingText =
                audioTrackDisplayLabel(
                    playerState.availableAudioTracks.getOrNull(playerState.currentAudioTrack),
                    playerState.currentAudioTrack,
                ),
            shape = flowRowGroupShape(0, AUDIO_ROWS),
            onClick = { onNavigateToPage(PlayerSettingsPage.Audio) },
        )
    }

    PebbleSectionHeader(stringResource(R.string.captions))
    PebbleRowGroup {
        PebbleTubeNavRow(
            leadingIcon = Icons.Filled.Subtitles,
            title = stringResource(R.string.filter_subtitles),
            trailingText =
                if (subtitlesEnabled) stringResource(R.string.on) else stringResource(R.string.off),
            shape = flowRowGroupShape(0, CAPTION_ROWS),
            onClick = { onNavigateToPage(PlayerSettingsPage.Subtitles) },
        )
        PebbleTubeNavRow(
            leadingIcon = PebblifyIcons.Sliders,
            title = stringResource(R.string.subtitle_style),
            shape = flowRowGroupShape(1, CAPTION_ROWS),
            onClick = onShowSubtitleStyle,
        )
    }

    PebbleSectionHeader(stringResource(R.string.player_settings_overlay_controls))
    PebbleRowGroup {
        PebbleTubeNavRow(
            leadingIcon = PebblifyIcons.Cast,
            title = stringResource(R.string.cast_to_tv),
            shape = flowRowGroupShape(0, OVERLAY_ROWS),
            onClick = onCastClick,
        )
        PebbleTubeNavRow(
            leadingIcon = Icons.Filled.PictureInPicture,
            title = stringResource(R.string.pip_mode),
            shape = flowRowGroupShape(1, OVERLAY_ROWS),
            onClick = onPipClick,
        )
        PebbleTubeNavRow(
            leadingIcon = PebblifyIcons.Bedtime,
            title = stringResource(R.string.sleep_timer),
            shape = flowRowGroupShape(2, OVERLAY_ROWS),
            onClick = onSleepTimerClick,
        )
    }

    PebbleSectionHeader(stringResource(R.string.audio_effects))
    PebbleRowGroup {
        PebbleTubeNavRow(
            leadingIcon = PebblifyIcons.Equalizer,
            title = stringResource(R.string.equalizer),
            trailingText = equalizerSummary(),
            shape = flowRowGroupShape(0, EFFECT_ROWS),
            onClick = { onNavigateToPage(PlayerSettingsPage.Equalizer) },
        )
        PebbleSwitchRow(
            leadingIcon = PebblifyIcons.Equalizer,
            title = stringResource(R.string.player_settings_skip_silence),
            checked = playerState.isSkipSilenceEnabled,
            shape = flowRowGroupShape(1, EFFECT_ROWS),
            onCheckedChange = onSkipSilenceToggle,
        )
        PebbleSwitchRow(
            leadingIcon = PebblifyIcons.VolumeHigh,
            title = stringResource(R.string.player_settings_normalize_volume),
            checked = playerState.isVolumeNormalizationEnabled,
            shape = flowRowGroupShape(2, EFFECT_ROWS),
            onCheckedChange = onVolumeNormalizationToggle,
        )
        PebbleSwitchRow(
            leadingIcon = PebblifyIcons.Compress,
            title = stringResource(R.string.player_settings_stable_volume),
            supportingText =
                stringResource(R.string.player_settings_stable_volume_unavailable).takeUnless { playerState.isStableVolumeAvailable },
            checked = playerState.isStableVolumeEnabled,
            enabled = playerState.isStableVolumeAvailable,
            shape = flowRowGroupShape(3, EFFECT_ROWS),
            onCheckedChange = onStableVolumeToggle,
        )
    }

    val glowRows = if (ambientGlowEnabled != null) 1 else 0
    val sphericalRows = listOfNotNull(sphericalViewEnabled, sphericalMotionEnabled, sphericalDragSpeed).size
    val zoomRows = if (zoomToFillEnabled != null) 1 else 0
    val displayRows = DISPLAY_ROWS + glowRows + sphericalRows + zoomRows
    PebbleSectionHeader(stringResource(R.string.player_settings_display))
    PebbleRowGroup {
        PebbleSwitchRow(
            leadingIcon = ImageVector.vectorResource(R.drawable.ic_ambient_mode),
            title = stringResource(R.string.player_settings_ambient_mode),
            supportingText = stringResource(R.string.player_settings_ambient_mode_subtitle).takeIf { ambientGlowEnabled != null },
            checked = ambientModeEnabled,
            shape = flowRowGroupShape(0, displayRows),
            onCheckedChange = onAmbientModeToggle,
        )
        if (ambientGlowEnabled != null) {
            PebbleSwitchRow(
                leadingIcon = Icons.Filled.WbTwilight,
                title = stringResource(R.string.player_settings_ambient_glow),
                supportingText = stringResource(R.string.player_settings_ambient_glow_subtitle),
                checked = ambientGlowEnabled,
                shape = flowRowGroupShape(1, displayRows),
                onCheckedChange = onAmbientGlowToggle,
            )
        }
        if (sphericalViewEnabled != null) {
            PebbleSwitchRow(
                leadingIcon = Icons.AutoMirrored.Filled._360,
                title = stringResource(R.string.player_settings_spherical_view),
                supportingText = stringResource(R.string.player_settings_spherical_view_summary),
                checked = sphericalViewEnabled,
                shape = flowRowGroupShape(1 + glowRows, displayRows),
                onCheckedChange = onSphericalViewToggle,
            )
        }
        if (sphericalMotionEnabled != null) {
            PebbleSwitchRow(
                leadingIcon = Icons.Filled.ScreenRotation,
                title = stringResource(R.string.player_settings_spherical_motion),
                supportingText = stringResource(R.string.player_settings_spherical_motion_summary),
                checked = sphericalMotionEnabled,
                shape = flowRowGroupShape(glowRows + 2, displayRows),
                onCheckedChange = onSphericalMotionToggle,
            )
        }
        if (sphericalDragSpeed != null) {
            PebbleTubeNavRow(
                leadingIcon = PebblifyIcons.Speed,
                title = stringResource(R.string.player_settings_spherical_drag_speed),
                trailingText = playbackSpeedLabel(sphericalDragSpeed),
                shape = flowRowGroupShape(glowRows + sphericalRows, displayRows),
                onClick = { onNavigateToPage(PlayerSettingsPage.SphericalDragSpeed) },
            )
        }
        if (zoomToFillEnabled != null) {
            PebbleSwitchRow(
                leadingIcon = Icons.Rounded.ZoomIn,
                title = stringResource(R.string.player_settings_zoom_to_fill),
                supportingText = stringResource(R.string.player_fullscreen_zoom_to_fill_subtitle),
                checked = zoomToFillEnabled,
                shape = flowRowGroupShape(displayRows - 2, displayRows),
                onCheckedChange = onZoomToFillToggle,
            )
        }
        PebbleTubeNavRow(
            leadingIcon = Icons.Filled.QueryStats,
            title = stringResource(R.string.stats_for_nerds),
            shape = flowRowGroupShape(displayRows - 1, displayRows),
            onClick = onStatsForNerds,
        )
    }
}
