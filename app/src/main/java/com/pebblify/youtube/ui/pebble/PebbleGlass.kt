package com.pebblify.youtube.ui.pebble

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.ui.components.backdrop.Backdrop
import com.pebblify.youtube.ui.components.backdrop.backdrops.LayerBackdrop
import com.pebblify.youtube.ui.components.backdrop.backdrops.layerBackdrop
import com.pebblify.youtube.ui.components.backdrop.backdrops.rememberLayerBackdrop
import com.pebblify.youtube.ui.components.backdrop.drawBackdrop
import com.pebblify.youtube.ui.components.backdrop.isRenderEffectSupported
import com.pebblify.youtube.ui.components.backdrop.effects.blur

/**
 * Pebble's frosted glass.
 *
 * A Pebble page is flat and a card is opaque, so glass is not a texture sprinkled
 * over the app — it is what the *chrome* is made of. The bottom slab, the mini
 * player and a sheet are pieces of the page's own wash seen through frosted
 * glass: the content behind them is blurred, a tint of the card colour sits on
 * top of the blur, and a single hairline holds the edge. Nothing casts a shadow.
 *
 * The machinery is Kyant's backdrop, vendored in `ui/components/backdrop`:
 *
 *  - the **source** is the page content, recorded once with [pebbleBackdropSource];
 *  - a **consumer** draws that recording through [pebbleGlass], which blurs it and
 *    lays the frost over the result.
 *
 * One source, many consumers, so a bar and a sheet over the same page blur the
 * same pixels rather than each keeping its own copy.
 */

/**
 * Records the content under [backdrop], so any glass surface drawn over it can
 * sample what is actually behind it rather than guessing at a colour.
 */
fun Modifier.pebbleBackdropSource(backdrop: LayerBackdrop): Modifier = this.layerBackdrop(backdrop)

/** A source layer to record page content into. Remember it once, high in the tree. */
@Composable
fun rememberPebbleBackdrop(): LayerBackdrop = rememberLayerBackdrop()

/**
 * Frosted glass, in Pebble's terms.
 *
 * [tint] is the frost: it is drawn over the blurred backdrop, so a dark page
 * under a card-coloured frost still reads as a card, and the content behind it
 * still shows through as movement rather than detail. [border] is the hairline
 * that gives the slab its edge without a shadow.
 *
 * A surface with no backdrop to sample — a preview, a screenshot test, a device
 * where the effect is unavailable — falls back to the flat slab it would have
 * been without glass. It never draws a half-transparent rectangle over nothing.
 */
@Composable
fun Modifier.pebbleGlass(
    backdrop: Backdrop?,
    shape: Shape,
    tint: Color,
    border: Color,
    blurRadius: Dp = 16.dp,
    borderWidth: Dp = 1.dp,
    /**
     * Resolution the backdrop is captured at before it is blurred.
     *
     * A blur throws the detail away anyway, so capturing at full resolution is work spent on
     * pixels nobody sees. Half resolution is indistinguishable under a 16dp blur and costs a
     * quarter of the memory traffic, which is the difference between a bar that keeps 60fps over
     * a scrolling feed and one that does not.
     */
    captureScale: Float = 0.5f,
    /**
     * Reuse the last capture instead of re-recording. Held true for the length of a screen
     * transition: the content underneath is moving, so a slightly stale blur cannot be seen,
     * while re-recording a whole screen mid-slide is exactly the work that drops frames.
     */
    frozen: () -> Boolean = { false },
): Modifier {
    // No render effect means no blur: draw the flat slab rather than paying to record a layer
    // nothing will read.
    if (backdrop == null || !isRenderEffectSupported()) {
        return this
            .clip(shape)
            .background(tint)
            .border(borderWidth, border, shape)
    }
    val radiusPx = with(LocalDensity.current) { blurRadius.toPx() * captureScale }
    return this
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(radiusPx) },
            highlight = null,
            shadow = null,
            // The frost goes on top of the blur and under the content, which is the order a sheet
            // of frosted glass is built in: blur, then the glass, then what is printed on it.
            onDrawSurface = { drawRect(tint) },
            backdropScale = captureScale,
            frozen = frozen,
        )
        .border(borderWidth, border, shape)
}

/**
 * The tint a glass surface wears on [pal].
 *
 * Light glass is a mostly-opaque card colour, because a pale page seen through a
 * pale frost has nothing to hide behind; dark glass is more transparent, because
 * the page under it is already dark and the blur is doing the work. Both keep a
 * little of the page's own colour, so the slab belongs to the page rather than
 * sitting on it as a foreign object.
 */
fun glassTint(pal: PebblePal): Color =
    if (pal.dark) pal.card.copy(alpha = 0.62f) else pal.card.copy(alpha = 0.74f)

/**
 * The frost colour for a surface that cannot sample a backdrop — a modal sheet
 * or a dialog, which Android draws in its own window, so there is nothing behind
 * it to blur. It is the same tint [pebbleGlass] lays over a blur, so a sheet and
 * the bar under it read as the same material.
 */
@Composable
fun pebbleGlassSurfaceColor(): Color = glassTint(pebble)

/** The hairline around a glass surface: the rim, not a shadow. */
fun glassRim(pal: PebblePal): Color =
    if (pal.dark) pal.hair.copy(alpha = 0.9f) else pal.hair
