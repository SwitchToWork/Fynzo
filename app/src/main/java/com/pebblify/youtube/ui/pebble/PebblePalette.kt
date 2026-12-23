/**
 * Convx Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.pebblify.youtube.ui.pebble

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/**
 * Pebble's palette, as Auris needs it.
 *
 * Pebble is not one colour — it is a way of using a colour. A page is a wash of
 * something, cards sit on it as flat white (or near-black) slabs with a wide
 * radius and no shadow, and everything inside them is either ink, muted ink, or
 * a hairline. The accent is used sparingly and always as a *fill*: a switch, the
 * chosen segment, a primary button. That is the whole system.
 *
 * Auris already owns a colour engine — the sleeve decides the page. So this
 * palette is the join: [of] takes the artwork's own tint and reads Pebble's
 * roles out of it. Nothing here invents a colour the sleeve did not have, and
 * nothing here is glass. The sage values in [Sage] are what the app falls back
 * to when there is no artwork to read (Settings, an empty library, a first run).
 *
 * Every field is a *role*, not a shade: a screen asks for [card] or [panel] and
 * never for "white" or "sage", which is what lets the same screen sit on a
 * violet sleeve and a khaki one without being touched.
 */
@Immutable
data class PebblePal(
    val dark: Boolean,
    /** The page. A tinted wash, never pure white and never pure black. */
    val bg: Color,
    /** The top of the page, for the vertical gradient every Pebble page carries. */
    val bgTop: Color,
    /** The slab a card is cut from: near-white in light, a lifted grey in dark. */
    val card: Color,
    /** A slab inside a card — the inset group (a list of alerts, a stat strip). */
    val panel: Color,
    /** Text at full strength. */
    val ink: Color,
    /** Text at second strength: labels, captions, the line under a title. */
    val muted: Color,
    /** Hairlines, the empty part of a track, dividers. */
    val hair: Color,
    /** A chip that is not chosen. */
    val chip: Color,
    /** The track behind a segmented control. */
    val seg: Color,
    /** The sleeve's colour, corrected until it can carry [onAccent] text. */
    val accent: Color,
    /** The same colour pushed darker, for pressed states and small type. */
    val accentDeep: Color,
    /** What goes on top of [accent]. */
    val onAccent: Color,
    /** [accent] at a whisper over [card] — the background of a chosen chip or an icon puck. */
    val soft: Color,
    val ok: Color,
    val warn: Color,
    val danger: Color,
) {
    /** A colour for a sleeve-less surface, so nothing has to branch on "is there artwork". */
    val isTinted: Boolean get() = bg != if (dark) Sage.bg else Sage.bg
}

/** Pulls a channel towards black (negative) or white (positive) by [f], 0..1. */
internal fun shade(c: Color, f: Float): Color =
    lerp(c, if (f < 0f) Color.Black else Color.White, kotlin.math.abs(f))

/** Which way round the accent has to go to be readable on top of it. */
private fun readableOn(fill: Color): Color = if (fill.luminance() > 0.45f) Color(0xFF151515) else Color.White

/**
 * The palette the app wears when there is no sleeve to read.
 *
 * These are Pebble's own sage numbers, unchanged. A first run, Settings, and
 * every surface that is not about a song look like this — which is most of what
 * a new listener sees, so it is the app's real identity rather than a fallback.
 */
object Sage {
    val bg = Color(0xFFE9EDE2)
    val bgTop = Color(0xFFEFF2E8)
    val card = Color(0xFFFFFFFF)
    val panel = Color(0xFFF2F5EA)
    val ink = Color(0xFF1D2A17)
    val muted = Color(0xFF5C6B55)
    val hair = Color(0xFFE2E7D8)
    val chip = Color(0xFFEFF2E8)
    val seg = Color(0xFFE2E7D8)
    val accent = Color(0xFF4C6B2F)
    val accentDeep = Color(0xFF3F5A22)
    val soft = Color(0xFFE3EAD6)
    val ok = Color(0xFF4C7A2B)
    val warn = Color(0xFFC08A1E)
    val danger = Color(0xFFB4402C)
}

/** Pebble's dark numbers. A lifted charcoal, not a black: cards have to be visible on the page. */
object SageDark {
    // Warm, not neutral. The old values were a grey charcoal — correct for a
    // Material dark theme and indistinguishable from the app this replaces. A
    // Pebble page is a *tint*, so even at night it carries the sage: green-grey
    // rather than blue-grey, with the cards lifted far enough to read as slabs
    // on it. That lift is what makes a card a card without a shadow.
    val bg = Color(0xFF191C17)
    val bgTop = Color(0xFF1E221B)
    val card = Color(0xFF272B23)
    val panel = Color(0xFF31352B)
    val ink = Color(0xFFF1F3EC)
    val muted = Color(0xFFAAB3A1)
    val hair = Color(0xFF3A3F34)
    val chip = Color(0xFF31352B)
    val seg = Color(0xFF363A30)
    val accent = Color(0xFFA8C97D)
    val accentDeep = Color(0xFFC0DC97)
    val soft = Color(0xFF37402C)
    val ok = Color(0xFF9ACB6B)
    val warn = Color(0xFFE6BC63)
    val danger = Color(0xFFE58469)
}

/**
 * Pitch black: the same roles as [SageDark] with the page at true black.
 *
 * On an OLED panel a black pixel is off, so the page is the panel and a card is
 * the smallest lift that still reads as a slab — not a grey that spends battery
 * drawing light nobody asked for. Ink and accent lift with it, because a page
 * this dark punishes anything dim.
 */
object SagePitch {
    val bg = Color(0xFF000000)
    val bgTop = Color(0xFF050505)
    val card = Color(0xFF12140F)
    val panel = Color(0xFF1A1D14)
    val ink = Color(0xFFF4F6EF)
    val muted = Color(0xFFA9B2A2)
    val hair = Color(0xFF24271D)
    val chip = Color(0xFF1A1D14)
    val seg = Color(0xFF20241A)
    val accent = Color(0xFFB3D489)
    val accentDeep = Color(0xFFCBE6A6)
    val soft = Color(0xFF2A3320)
    val ok = Color(0xFFA6D677)
    val warn = Color(0xFFEFC670)
    val danger = Color(0xFFEE8C71)
}

object PebblePalette {

    /** The sage palette for [dark], with no sleeve involved. */
    fun sage(dark: Boolean, pitchBlack: Boolean = false): PebblePal = when {
        pitchBlack -> PebblePal(
            dark = true, bg = SagePitch.bg, bgTop = SagePitch.bgTop, card = SagePitch.card, panel = SagePitch.panel,
            ink = SagePitch.ink, muted = SagePitch.muted, hair = SagePitch.hair, chip = SagePitch.chip, seg = SagePitch.seg,
            accent = SagePitch.accent, accentDeep = SagePitch.accentDeep, onAccent = readableOn(SagePitch.accent),
            soft = SagePitch.soft, ok = SagePitch.ok, warn = SagePitch.warn, danger = SagePitch.danger,
        )
        dark -> PebblePal(
        dark = true, bg = SageDark.bg, bgTop = SageDark.bgTop, card = SageDark.card, panel = SageDark.panel,
        ink = SageDark.ink, muted = SageDark.muted, hair = SageDark.hair, chip = SageDark.chip, seg = SageDark.seg,
        accent = SageDark.accent, accentDeep = SageDark.accentDeep, onAccent = readableOn(SageDark.accent),
        soft = SageDark.soft, ok = SageDark.ok, warn = SageDark.warn, danger = SageDark.danger,
        )
        else -> PebblePal(
            dark = false, bg = Sage.bg, bgTop = Sage.bgTop, card = Sage.card, panel = Sage.panel,
            ink = Sage.ink, muted = Sage.muted, hair = Sage.hair, chip = Sage.chip, seg = Sage.seg,
            accent = Sage.accent, accentDeep = Sage.accentDeep, onAccent = readableOn(Sage.accent),
            soft = Sage.soft, ok = Sage.ok, warn = Sage.warn, danger = Sage.danger,
        )
    }

    /**
     * The sage palette with its accent replaced.
     *
     * Only the accent moves: [PebblePal.soft], the accent's own wash, is derived
     * from it so a switch filled with the new tint still reads as a control
     * rather than a block of colour. Everything else — page, card, ink — stays
     * Pebble's, which is what keeps a palette from becoming a different app.
     */
    fun tinted(dark: Boolean, pitchBlack: Boolean, accent: Color): PebblePal {
        val base = sage(dark || pitchBlack, pitchBlack)
        val soft = if (base.dark) lerp(accent, base.bg, 0.72f) else lerp(accent, base.card, 0.80f)
        // The accent, and a hint of it through the room.
        //
        // Two things were asked for here and they pull against each other: the
        // page should take the colour you picked, and it should not turn green.
        // Only the amount separates them.
        //
        // At 18% every card in dark went olive — the surfaces stopped being
        // Pebble's. At 0% the controls change and the room does not, which reads
        // as broken. Twelve is the value that does both: a blue accent makes a
        // visibly blue room, and the page still reads as Pebble's own.
        //
        // It was six, which was invisible on a phone. A tint nobody can see is
        // not a tint, it is a bug report.
        val mix = if (base.dark) 0.12f else 0.10f
        val surface = if (base.dark) {
            lerp(base.card, accent, mix)
        } else {
            lerp(base.card, accent, mix * 0.5f)
        }
        return base.copy(
            accent = accent,
            accentDeep = if (base.dark) lerp(accent, Color.White, 0.22f) else lerp(accent, Color.Black, 0.18f),
            onAccent = readableOn(accent),
            soft = soft,
            card = surface,
            panel = lerp(base.panel, surface, 0.55f),
            chip = lerp(base.chip, surface, 0.55f),
            seg = lerp(base.seg, surface, 0.55f),
            // The page itself carries the hue too, or the cards float on a page that is a different
            // colour from the room they are in.
            bg = lerp(base.bg, accent, mix * 0.45f),
            bgTop = lerp(base.bgTop, accent, mix * 0.6f),
            hair = lerp(base.hair, accent, mix * 1.4f),
        )
    }

    /** "#RRGGBB" to a Color, or null when it is not one. */
    fun hex(value: String): Color? {
        val clean = value.trim().removePrefix("#")
        if (clean.length != 6) return null
        val n = clean.toLongOrNull(16) ?: return null
        return Color(0xFF000000 or n)
    }

    /**
     * Pebble roles read back out of a Material scheme.
     *
     * The app's own palettes (a custom theme, Material You, one of the older
     * catalogue entries) are Material schemes and nothing more, so a screen
     * rebuilt in Pebble has to be able to draw itself in them too. The roles are
     * taken straight across — card is the surface, ink is on-surface — and only
     * the two Pebble roles Material has no name for are derived: the inset panel
     * is the surface variant, and the wash behind a chosen chip is the accent at
     * a whisper over the card.
     */
    fun fromScheme(scheme: androidx.compose.material3.ColorScheme): PebblePal {
        val dark = scheme.background.luminance() < 0.5f
        val card = scheme.surface
        val accent = scheme.primary
        return PebblePal(
            dark = dark,
            bg = scheme.background,
            bgTop = scheme.background,
            card = card,
            panel = scheme.surfaceVariant,
            ink = scheme.onSurface,
            muted = scheme.onSurfaceVariant,
            hair = scheme.outline,
            chip = scheme.surfaceVariant,
            seg = scheme.surfaceVariant,
            accent = accent,
            accentDeep = scheme.primaryContainer,
            onAccent = scheme.onPrimary,
            soft = if (dark) lerp(card, accent, 0.20f) else lerp(card, accent, 0.13f),
            ok = scheme.tertiary,
            warn = if (dark) SageDark.warn else Sage.warn,
            danger = scheme.error,
        )
    }

    /** Read off the Material theme, for the rare surface that has neither a sleeve nor a page. */
    @Composable
    fun fromTheme(): PebblePal {
        val scheme = MaterialTheme.colorScheme
        val dark = scheme.background.luminance() < 0.5f
        val sage = sage(dark)
        return sage.copy(
            bg = scheme.background,
            bgTop = scheme.background,
            card = scheme.surface,
            panel = scheme.surfaceVariant,
            ink = scheme.onBackground,
            muted = scheme.onSurfaceVariant,
            hair = scheme.outline,
        )
    }
}

/**
 * The palette in force.
 *
 * Static rather than dynamic on purpose: a page hands its sleeve down once, and
 * every card, row, chip and switch under it reads the same object. A control
 * that resolved the sleeve itself would be a second opinion about the page's
 * colour, and the two would eventually disagree.
 */
val LocalPebblePal = staticCompositionLocalOf { PebblePalette.sage(dark = false) }

/** Hands [pal] to everything under [content]. */
@Composable
fun ProvidePebblePal(pal: PebblePal, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPebblePal provides pal, content = content)
}

/** The palette a composable is drawn in. */
val pebble: PebblePal
    @Composable get() = LocalPebblePal.current
