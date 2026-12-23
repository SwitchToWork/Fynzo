package com.pebblify.youtube.ui.screens.player

import android.content.Context
import android.widget.Toast
import com.pebblify.youtube.R
import com.pebblify.youtube.player.EnhancedPlayerManager
import com.pebblify.youtube.ui.components.videoplayer.surface.FrameCapture
import com.pebblify.youtube.ui.components.videoplayer.surface.VideoFrameSource
import com.pebblify.youtube.ui.components.videoplayer.surface.frameFileName
import com.pebblify.youtube.ui.components.videoplayer.surface.savedFrameSize
import com.pebblify.youtube.utils.savePngToPictures
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val FRAME_FOLDER = "PebbleTube"

/** Saves the frame on screen, at the video's resolution, to Pictures/Flow and says how it went. */
internal fun CoroutineScope.saveVideoFrame(
    context: Context,
    source: VideoFrameSource,
    title: String?,
) {
    val player = EnhancedPlayerManager.getInstance().getPlayer()
    val size = player?.videoSize?.let { savedFrameSize(it.width, it.height, it.pixelWidthHeightRatio) }
    val positionMs = player?.currentPosition ?: 0L
    launch(Dispatchers.Main.immediate) {
        val capture = size?.let { (width, height) -> source.capture(width, height) } ?: FrameCapture.NotReady
        val message =
            when (capture) {
                is FrameCapture.Frame -> {
                    val saved = savePngToPictures(context, capture.bitmap, FRAME_FOLDER, frameFileName(title, positionMs))
                    capture.bitmap.recycle()
                    if (saved) R.string.player_frame_saved else R.string.player_frame_save_failed
                }

                FrameCapture.NotReady -> {
                    R.string.player_frame_not_ready
                }

                FrameCapture.Failed -> {
                    R.string.player_frame_save_failed
                }
            }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
