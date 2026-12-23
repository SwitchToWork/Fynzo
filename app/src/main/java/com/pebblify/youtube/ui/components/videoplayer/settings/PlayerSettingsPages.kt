package com.pebblify.youtube.ui.components.videoplayer.settings

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.data.local.SPHERICAL_DRAG_SPEEDS
import com.pebblify.youtube.player.AudioTrackOption
import com.pebblify.youtube.player.QualityOption
import com.pebblify.youtube.player.SubtitleOption
import com.pebblify.youtube.player.state.SubtitleOrigin
import com.pebblify.youtube.player.stream.VideoCodecUtils
import com.pebblify.youtube.ui.components.shared.PebbleTubeNavRow
import com.pebblify.youtube.ui.components.shared.PebbleRowGroup
import com.pebblify.youtube.ui.components.shared.PebbleSelectionRow
import com.pebblify.youtube.ui.components.shared.MediaAudioTrackRow
import com.pebblify.youtube.ui.components.shared.MediaPlaybackSpeedPicker
import com.pebblify.youtube.ui.components.shared.MediaQualitySelectorContent
import com.pebblify.youtube.ui.components.shared.MediaQualitySelectorOption
import com.pebblify.youtube.ui.components.shared.audioTrackFallbackLabel
import com.pebblify.youtube.ui.components.shared.flowRowGroupShape
import com.pebblify.youtube.ui.components.shared.playbackSpeedLabel

@Composable
internal fun PlayerSettingsQualityPage(
    availableQualities: List<QualityOption>,
    currentQuality: Int,
    currentQualityKey: String?,
    useGroupedQualitySelector: Boolean,
    onQualitySelected: (QualityOption) -> Unit,
    highFrameRateHidden: Boolean = false,
    onStreamOnline: (() -> Unit)? = null,
) {
    val autoLabel = stringResource(R.string.quality_auto)
    val hdrLabel = stringResource(R.string.download_quality_hdr)
    val selectorOptions =
        availableQualities.map { quality ->
            MediaQualitySelectorOption(
                item = quality,
                height = quality.height,
                label = if (quality.height == 0) autoLabel else quality.displayLabel().withHdr(quality, hdrLabel),
                codecKey = quality.codecKey,
                codecLabel =
                    quality.codecKey
                        .takeIf { it.isNotBlank() }
                        ?.let(VideoCodecUtils::codecLabelFromKey)
                        ?.withHdr(quality, hdrLabel)
                        .orEmpty(),
                selected = quality.isSelected(currentQuality, currentQualityKey),
            )
        }

    MediaQualitySelectorContent(
        options = selectorOptions,
        groupedByResolution = useGroupedQualitySelector,
        onOptionSelected = onQualitySelected,
    )
    if (highFrameRateHidden) {
        Text(
            text = stringResource(R.string.quality_high_frame_rate_hidden),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = FooterHorizontalPadding, vertical = FooterVerticalPadding),
        )
    }
    if (onStreamOnline != null) {
        Spacer(modifier = Modifier.height(SubtitleStyleRowSpacing))
        PebbleRowGroup {
            PebbleTubeNavRow(
                title = stringResource(R.string.quality_stream_online),
                supportingText = stringResource(R.string.quality_stream_online_summary),
                leadingIcon = PebblifyIcons.Cloud,
                showChevron = false,
                shape = flowRowGroupShape(0, 1),
                onClick = onStreamOnline,
            )
        }
    }
}

private val FooterHorizontalPadding = 24.dp
private val FooterVerticalPadding = 12.dp

private fun QualityOption.displayLabel(): String = label.takeIf { it.isNotBlank() } ?: "${height}p"

private fun String.withHdr(
    quality: QualityOption,
    hdrLabel: String,
): String = if (quality.isHdr) "$this $hdrLabel" else this

private fun QualityOption.isSelected(
    currentQuality: Int,
    currentQualityKey: String?,
): Boolean =
    if (height == 0) {
        currentQuality == 0
    } else {
        streamKey != null && streamKey == currentQualityKey
    }

@Composable
internal fun PlayerSettingsSpeedPage(
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
    onSpeedSelectionFinished: () -> Unit,
) {
    val context = LocalContext.current
    val playerPrefs =
        remember {
            com.pebblify.youtube.data.local
                .PlayerPreferences(context)
        }
    val customSpeedsEnabled by playerPrefs.customSpeedsEnabled.collectAsState(initial = false)
    val customSpeedPresetsRaw by playerPrefs.customSpeedPresets.collectAsState(initial = "")
    val speedSliderEnabled by playerPrefs.speedSliderEnabled.collectAsState(initial = false)

    MediaPlaybackSpeedPicker(
        currentSpeed = currentSpeed,
        sliderEnabled = speedSliderEnabled,
        customSpeedsEnabled = customSpeedsEnabled,
        customSpeedPresetsRaw = customSpeedPresetsRaw,
        onSpeedSelected = onSpeedSelected,
        onSpeedRowSelected = { onSpeedSelectionFinished() },
    )
}

@Composable
internal fun PlayerSettingsSphericalDragSpeedPage(
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit,
) {
    PebbleRowGroup {
        SPHERICAL_DRAG_SPEEDS.forEachIndexed { index, speed ->
            PebbleSelectionRow(
                title = playbackSpeedLabel(speed),
                selected = speed == currentSpeed,
                shape = flowRowGroupShape(index, SPHERICAL_DRAG_SPEEDS.size),
                onClick = { onSpeedSelected(speed) },
            )
        }
    }
}

@Composable
internal fun PlayerSettingsAudioPage(
    availableAudioTracks: List<AudioTrackOption>,
    currentAudioTrack: Int,
    onTrackSelected: (Int) -> Unit,
) {
    PebbleRowGroup {
        availableAudioTracks.forEachIndexed { index, track ->
            MediaAudioTrackRow(
                label = audioTrackDisplayLabel(track, index),
                supportingText = track.language.takeIf { it.isNotBlank() },
                selected = index == currentAudioTrack,
                shape = flowRowGroupShape(index, availableAudioTracks.size),
                onClick = { onTrackSelected(index) },
            )
        }
    }
}

@Composable
internal fun PlayerSettingsSubtitlesPage(
    availableSubtitles: List<SubtitleOption>,
    selectedSubtitleUrl: String?,
    subtitlesEnabled: Boolean,
    onSubtitleSelected: (Int) -> Unit,
    onDisableSubtitles: () -> Unit,
    onShowStyleCustomizer: () -> Unit,
    onAddSubtitleFile: (() -> Unit)? = null,
    subtitleOffsetMs: Long = 0L,
    onSubtitleOffsetChange: ((Long) -> Unit)? = null,
) {
    val rowCount = availableSubtitles.size + 1
    PebbleRowGroup {
        PebbleSelectionRow(
            title = stringResource(R.string.off),
            selected = !subtitlesEnabled,
            shape = flowRowGroupShape(0, rowCount),
            onClick = onDisableSubtitles,
        )
        availableSubtitles.forEachIndexed { index, subtitle ->
            PebbleSelectionRow(
                title = subtitleRowTitle(subtitle, index),
                supportingText =
                    when (subtitle.origin) {
                        SubtitleOrigin.FILE -> {
                            subtitle.detail?.takeIf { it != subtitle.label }
                                ?: stringResource(R.string.subtitle_origin_file)
                        }

                        SubtitleOrigin.EMBEDDED -> {
                            stringResource(R.string.subtitle_origin_embedded)
                        }

                        SubtitleOrigin.ONLINE -> {
                            subtitle.language.takeIf { it.isNotBlank() }
                        }
                    },
                selected = subtitle.url == selectedSubtitleUrl && subtitlesEnabled,
                shape = flowRowGroupShape(index + 1, rowCount),
                onClick = { onSubtitleSelected(index) },
            )
        }
    }
    if (onSubtitleOffsetChange != null && subtitlesEnabled) {
        Spacer(modifier = Modifier.height(SubtitleStyleRowSpacing))
        SubtitleTimingCard(offsetMs = subtitleOffsetMs, onOffsetChange = onSubtitleOffsetChange)
    }
    Spacer(modifier = Modifier.height(SubtitleStyleRowSpacing))
    val navRows = if (onAddSubtitleFile != null) 2 else 1
    PebbleRowGroup {
        if (onAddSubtitleFile != null) {
            PebbleTubeNavRow(
                title = stringResource(R.string.subtitle_add_file),
                leadingIcon = Icons.Filled.FileOpen,
                shape = flowRowGroupShape(0, navRows),
                onClick = onAddSubtitleFile,
            )
        }
        PebbleTubeNavRow(
            title = stringResource(R.string.subtitle_style),
            leadingIcon = PebblifyIcons.Sliders,
            shape = flowRowGroupShape(navRows - 1, navRows),
            onClick = onShowStyleCustomizer,
        )
    }
}

/** The track's name, with what kind of track it is when that is not a plain authored one. */
@Composable
private fun subtitleRowTitle(
    subtitle: SubtitleOption,
    index: Int,
): String {
    val name = subtitle.label.ifBlank { stringResource(R.string.subtitle_track_number, index + 1) }
    val kind =
        when {
            subtitle.isTranslated -> stringResource(R.string.subtitle_translated)
            subtitle.isLabelFromSource -> return name
            subtitle.isAutoGenerated -> stringResource(R.string.quality_auto)
            subtitle.isForced -> stringResource(R.string.subtitle_forced)
            else -> return name
        }
    return stringResource(R.string.subtitle_auto_generated_template, name, kind)
}

private val SubtitleStyleRowSpacing = 12.dp

@Composable
internal fun audioTrackDisplayLabel(
    track: AudioTrackOption?,
    fallbackIndex: Int,
): String = track?.label?.takeIf { it.isNotBlank() } ?: audioTrackFallbackLabel(fallbackIndex)
