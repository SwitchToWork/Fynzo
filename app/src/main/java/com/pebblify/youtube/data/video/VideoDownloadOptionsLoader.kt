package com.pebblify.youtube.data.video

import com.pebblify.youtube.data.model.Video
import com.pebblify.youtube.data.video.downloader.resolve.RecentExtractions
import com.pebblify.youtube.innertube.models.response.PlayerResponse
import com.pebblify.youtube.player.state.SubtitleOption
import com.pebblify.youtube.player.stream.CaptionTrackResolver
import com.pebblify.youtube.player.stream.InnerTubeVideoStreamExtractor
import com.pebblify.youtube.player.stream.StreamProcessor
import com.pebblify.youtube.player.stream.StreamSizeEstimator
import com.pebblify.youtube.player.stream.durationMs
import com.pebblify.youtube.player.stream.playableAudioFormats
import com.pebblify.youtube.player.stream.playableVideoFormats
import com.pebblify.youtube.utils.PerformanceDispatcher
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

private const val EXTRACT_TIMEOUT_MS = 8_000L

/** Everything the download dialogs need to offer one video: its formats and each choice's size. */
data class VideoDownloadOptions(
    val video: Video,
    val videoFormats: List<PlayerResponse.StreamingData.Format>,
    val audioFormats: List<PlayerResponse.StreamingData.Format>,
    val streamSizes: Map<String, Long>,
    val subtitles: List<SubtitleOption> = emptyList(),
)

/**
 * Loads the formats for a video that is not playing, so a card can open the same download dialog
 * the player and Shorts open, with the same quality, codec and style settings applied.
 */
class VideoDownloadOptionsLoader
    @Inject
    constructor(
        private val recent: RecentExtractions,
    ) {
        suspend fun load(video: Video): VideoDownloadOptions? =
            withContext(PerformanceDispatcher.networkIO) {
                val result =
                    withTimeoutOrNull(EXTRACT_TIMEOUT_MS) {
                        runCatching { InnerTubeVideoStreamExtractor.extract(video.id, sabrPlayable = false) }.getOrNull()
                    } ?: return@withContext null
                recent.remember(video.id, result)
                val videoFormats = result.playableVideoFormats()
                if (videoFormats.isEmpty()) return@withContext null
                val audioFormats = result.playableAudioFormats()
                VideoDownloadOptions(
                    video = video,
                    videoFormats = videoFormats,
                    audioFormats = audioFormats,
                    streamSizes = StreamSizeEstimator.fromInnerTubeFormats(videoFormats, audioFormats, result.durationMs() ?: 0L),
                    subtitles =
                        StreamProcessor.toSubtitleOptions(
                            StreamProcessor.processCaptions(CaptionTrackResolver.resolve(result.playerResponse)),
                        ),
                )
            }
    }
