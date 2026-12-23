package com.pebblify.youtube.ui.pebble

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * The colour a piece of artwork is "about".
 *
 * Auris derives a whole page from the sleeve: a wash of the artwork's colour, a
 * card, an accent that stays legible on that wash. This is the same idea for a
 * video client — the accent is read off the picture you are looking at, and
 * [PebblePalette.tinted] carries it through the page without turning the app into
 * a different app.
 *
 * Extraction is deliberately crude: a small sample, colours bucketed by hue, the
 * heaviest bucket that is neither grey nor near-white wins. That is enough to make
 * a page feel like it belongs to the video, and it costs a few milliseconds on a
 * background thread rather than a quantiser's worth of work on the frame thread.
 */
@Immutable
data class ArtworkAccent(
    val colour: Color,
    /** How much of the sample the winning bucket held, 0..1. Low means the picture is grey. */
    val weight: Float,
)

object ArtworkColours {

    /** The sample the bitmap is scaled to before bucketing. */
    const val SAMPLE = 24

    /** What to ask the image loader for: cheap to decode, still full of colour. */
    const val SAMPLE_HINT = 96

    /** The accent read out of [bitmap], or null when the picture has no colour worth using. */
    fun accentOf(bitmap: Bitmap): ArtworkAccent? {
        val sample = Bitmap.createScaledBitmap(bitmap, SAMPLE, SAMPLE, true)
        val pixels = IntArray(SAMPLE * SAMPLE)
        sample.getPixels(pixels, 0, SAMPLE, 0, 0, SAMPLE, SAMPLE)

        val buckets = HashMap<Int, FloatArray>()
        var total = 0
        for (pixel in pixels) {
            val a = pixel ushr 24 and 0xFF
            if (a < 200) continue
            val r = pixel shr 16 and 0xFF
            val g = pixel shr 8 and 0xFF
            val b = pixel and 0xFF

            val hi = max(r, max(g, b))
            val lo = min(r, min(g, b))
            val saturation = if (hi == 0) 0f else (hi - lo) / hi.toFloat()
            // Near-greys carry no hue to tint a page with, and near-whites make an accent vanish on
            // a light field. Both are skipped rather than averaged in.
            if (saturation < 0.18f || hi < 48 || lo > 232) continue

            val bucket = (hueOf(r, g, b) / 15f).toInt().coerceIn(0, 23)
            val slot = buckets.getOrPut(bucket) { FloatArray(4) }
            slot[0] += 1f
            slot[1] += r.toFloat()
            slot[2] += g.toFloat()
            slot[3] += b.toFloat()
            total++
        }
        if (total < SAMPLE * SAMPLE / 20) return null

        val best = buckets.maxByOrNull { it.value[0] } ?: return null
        val count = best.value[0]
        val colour =
            Color(
                red = (best.value[1] / count) / 255f,
                green = (best.value[2] / count) / 255f,
                blue = (best.value[3] / count) / 255f,
            )
        return ArtworkAccent(colour = colour, weight = count / total.toFloat())
    }

    private fun hueOf(r: Int, g: Int, b: Int): Float {
        val hi = max(r, max(g, b)).toFloat()
        val lo = min(r, min(g, b)).toFloat()
        val d = hi - lo
        if (d == 0f) return 0f
        val h =
            when (hi) {
                r.toFloat() -> 60f * (((g - b) / d) % 6f)
                g.toFloat() -> 60f * (((b - r) / d) + 2f)
                else -> 60f * (((r - g) / d) + 4f)
            }
        return if (h < 0f) h + 360f else h
    }
}

/**
 * The accent of whatever is on screen right now.
 *
 * Held here rather than threaded through every screen: the theme reads it once,
 * and a screen that wants its page to follow its artwork only has to publish the
 * image it is showing. Clearing it puts the app back on its own sage.
 */
object ArtworkTheme {

    var accent: ArtworkAccent? by mutableStateOf(null)
        private set

    /**
     * Whether the page follows the artwork at all.
     *
     * The listener's switch. Kept here rather than threaded through every caller: the theme reads
     * [active] once, and turning it off empties the page's colour on the next frame without any
     * screen having to know.
     */
    var enabled: Boolean by mutableStateOf(false)

    /** The accent the theme should paint with — null when the switch is off. */
    val active: ArtworkAccent?
        get() = if (enabled) accent else null

    private var lastUrl: String? = null

    /** Publishes [url]'s accent, or clears it when [url] is blank. Cheap to call every frame. */
    suspend fun follow(
        url: String?,
        context: Context,
    ) {
        if (url == lastUrl) return
        lastUrl = url
        if (url.isNullOrBlank()) {
            accent = null
            return
        }
        // A failed fetch must not poison the key. It used to record the url before trying, so one
        // network error meant that artwork could never be read again for the rest of the session —
        // which is exactly what "I don't see the adaptive theme" looks like from the outside.
        val bitmap =
            try {
                val request =
                    ImageRequest
                        .Builder(context)
                        .data(url)
                        .allowHardware(false)
                        .size(ArtworkColours.SAMPLE_HINT)
                        .build()
                val result = SingletonImageLoader.get(context).execute(request)
                (result as? SuccessResult)?.image?.toBitmap()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                lastUrl = null
                null
            }
        publish(bitmap)
    }

    /**
     * Publishes an image a screen already holds.
     *
     * A page that has its artwork in hand — the player, the watch page — should not make the loader
     * fetch it a second time just to read one colour out of it.
     */
    suspend fun followBitmap(bitmap: Bitmap?) {
        publish(bitmap)
    }

    private suspend fun publish(bitmap: Bitmap?) {
        if (bitmap == null) {
            accent = null
            return
        }
        val read =
            withContext(Dispatchers.Default) {
                runCatching { ArtworkColours.accentOf(bitmap) }.getOrNull()
            }
        // A grey picture leaves the last accent alone rather than snapping the app back to sage
        // mid-scroll: the page should not flash every time a thumbnail has no colour in it.
        if (read != null) accent = read
    }
}
