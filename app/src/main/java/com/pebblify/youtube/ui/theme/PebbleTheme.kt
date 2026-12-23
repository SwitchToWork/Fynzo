package com.pebblify.youtube.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pebblify.youtube.ui.pebble.PebblePal
import com.pebblify.youtube.ui.pebble.PebblePalette

/**
 * Pebble, stated in Material's vocabulary.
 *
 * Pebble does not ask a screen for "white" or "black". It asks for a *card*, a
 * *panel*, *ink*, *muted ink* and a *hairline*, and the palette decides what
 * those are. Material's role names are close enough to carry that mapping
 * without rewriting two thousand call sites: `surface` is the card,
 * `surfaceVariant` is the inset panel, `outline` is the hairline, `primary` is
 * the accent.
 *
 * That mapping is the whole reason this app can be Pebblify without a screen at
 * a time: every existing `MaterialTheme.colorScheme.surface`, every default
 * `Card`, every `NavigationBar` and every `Button` in the tree reads one of
 * these roles, so they all come out in Pebble's colours the moment they are
 * drawn. Screens that were rebuilt by hand use [PebblePal] directly and are
 * simply more precise about it.
 */

/** Black or white, whichever reads on [background]. */
internal fun onColor(background: Color): Color =
    if (background.luminance() > 0.45f) Color(0xFF151515) else Color.White

/**
 * The full Material scheme for a Pebble palette.
 *
 * Every role that has a Pebble counterpart is that counterpart exactly — the
 * page is [PebblePal.bg], not a tint of it, and a card is [PebblePal.card]. The
 * roles Pebble has no name for (the container ladder, the inverse pair) are
 * derived so they stay inside the system: containers are the inset panel, and
 * the inverse pair is the ink and the page swapped, which is what a snackbar
 * has always meant here.
 */
fun PebblePal.toColorScheme(): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = soft,
        onPrimaryContainer = accentDeep,
        inversePrimary = accentDeep,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = soft,
        onSecondaryContainer = accentDeep,
        tertiary = ok,
        onTertiary = onColor(ok),
        tertiaryContainer = soft,
        onTertiaryContainer = accentDeep,
        background = bg,
        onBackground = ink,
        surface = card,
        onSurface = ink,
        surfaceVariant = panel,
        onSurfaceVariant = muted,
        surfaceTint = accent,
        inverseSurface = ink,
        inverseOnSurface = bg,
        error = danger,
        onError = onColor(danger),
        errorContainer = lerp(danger, card, if (dark) 0.76f else 0.86f),
        onErrorContainer = if (dark) lerp(danger, Color.White, 0.45f) else lerp(danger, Color.Black, 0.35f),
        outline = hair,
        outlineVariant = hair,
        scrim = Color.Black,
        surfaceBright = panel,
        surfaceDim = bg,
        surfaceContainerLowest = bg,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = panel,
        surfaceContainerHighest = panel,
    )
}

/** The scheme the app boots into: Pebble sage, at the night mode the device is in. */
fun pebbleColorScheme(dark: Boolean, pitchBlack: Boolean = false): ColorScheme =
    PebblePalette.sage(dark = dark || pitchBlack, pitchBlack = pitchBlack).toColorScheme()

/**
 * Pebble's three radii, as Material's five shape slots.
 *
 * A card is 28, an inset panel inside a card is 22, a tile is 18, and anything
 * you can tap that is not a card — a chip, a button, a switch, a nav bar — is a
 * pill. Material's slots are filled so a component that asks for `medium` lands
 * on the tile rather than on a 12dp corner that belongs to no system at all.
 */
@Composable
fun pebbleShapes(): Shapes =
    remember {
        Shapes(
            extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            small = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
            large = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
            extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(32.dp),
        )
    }

/**
 * Pebble's type scale, mapped onto Material's.
 *
 * The face stays whatever the listener picked (Settings → Appearance → Font);
 * Pebble fixes the *sizes and weights*, which is what makes two screens built
 * months apart look like one app. Headings are heavy with negative tracking,
 * captions are semibold rather than light, and nothing a reader has to act on
 * goes below 11sp.
 */
@Composable
fun pebbleTypography(family: FontFamily): Typography {
    fun t(size: Int, weight: FontWeight, tracking: Float, lineHeight: Int): TextStyle =
        TextStyle(
            fontFamily = family,
            fontSize = size.sp,
            fontWeight = weight,
            letterSpacing = tracking.sp,
            lineHeight = lineHeight.sp,
        )

    return remember(family) {
        Typography(
            // A hero number, then a page's name, then a sheet's.
            displayLarge = t(40, FontWeight.Bold, -1.2f, 44),
            displayMedium = t(32, FontWeight.Bold, -0.7f, 36),
            displaySmall = t(28, FontWeight.Bold, -0.6f, 32),
            // A page's name on a screen that carries a top bar.
            headlineLarge = t(28, FontWeight.Bold, -0.6f, 32),
            headlineMedium = t(24, FontWeight.Bold, -0.4f, 28),
            headlineSmall = t(20, FontWeight.SemiBold, -0.2f, 25),
            // A group's heading, a sheet's row, a card's name.
            titleLarge = t(20, FontWeight.SemiBold, -0.2f, 25),
            titleMedium = t(16, FontWeight.SemiBold, -0.1f, 20),
            titleSmall = t(15, FontWeight.SemiBold, 0.1f, 19),
            // Every paragraph of body copy, and the line under a row's name.
            bodyLarge = t(16, FontWeight.Normal, 0f, 21),
            bodyMedium = t(14, FontWeight.Normal, 0f, 19),
            bodySmall = t(13, FontWeight.Normal, 0f, 18),
            // Buttons, chips, tabs and the small print.
            labelLarge = t(14, FontWeight.Bold, 0f, 18),
            labelMedium = t(13, FontWeight.SemiBold, 0.2f, 17),
            labelSmall = t(11, FontWeight.SemiBold, 0.1f, 14),
        )
    }
}
