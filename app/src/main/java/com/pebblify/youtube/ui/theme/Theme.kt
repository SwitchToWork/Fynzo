package com.pebblify.youtube.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import com.pebblify.youtube.ui.pebble.ArtworkTheme
import com.pebblify.youtube.ui.pebble.PebblePalette
import com.pebblify.youtube.ui.pebble.ProvidePebblePal

/**
 * What the theme preference points at: a built-in palette, Material You, the active custom theme,
 * or [SYSTEM] to follow the device's light and dark setting.
 *
 * Stored by name, so a name is never reused or renamed; retired palettes are mapped in [fromStored].
 * [LIGHT] and [OLED] are older spellings of Flow Default's light and AMOLED styles.
 */
enum class ThemeMode {
    SYSTEM,
    DARK,
    MONOCHROME,
    CATPPUCCIN,
    GREEN_APPLE,
    LAVENDER_MIST,
    NORDIC_HORIZON,
    TAKO,
    YIN_YANG,
    STRAWBERRY_DAIQUIRI,
    KANAGAWA,
    TOKYO_NIGHT,
    ROSE_PINE,
    EVERFOREST,
    GRUVBOX,
    DRACULA,
    SOLARIZED,
    TIDE,
    SAGE,
    CAFFEINE,
    CLAUDE,
    OCEAN_BLUE,
    GUNMETAL,
    COSMIC_VOID,
    CYBERPUNK,
    ROYAL_GOLD,
    CREAM_LIGHT,
    MATERIAL_YOU,
    CUSTOM,
    LIGHT,
    OLED,
    ;

    companion object {
        /**
         * Palettes retired when the catalogue moved to Flow Desktop's, and the palette and style each
         * one lands on. Stored preferences and old backups still carry these names.
         */
        private val retired: Map<String, Pair<ThemeMode, ThemeVariant>> =
            mapOf(
                "FOREST_GREEN" to (EVERFOREST to ThemeVariant.DARK),
                "SUNSET_ORANGE" to (CLAUDE to ThemeVariant.DARK),
                "PURPLE_NEBULA" to (COSMIC_VOID to ThemeVariant.DARK),
                "MIDNIGHT_BLACK" to (TIDE to ThemeVariant.AMOLED),
                "ROSE_GOLD" to (STRAWBERRY_DAIQUIRI to ThemeVariant.DARK),
                "ARCTIC_ICE" to (TIDE to ThemeVariant.DARK),
                "CRIMSON_RED" to (DARK to ThemeVariant.DARK),
                "MINTY_FRESH" to (TIDE to ThemeVariant.DARK),
                "SOLAR_FLARE" to (GRUVBOX to ThemeVariant.DARK),
                "ESPRESSO" to (CAFFEINE to ThemeVariant.DARK),
                "MINT_LIGHT" to (TIDE to ThemeVariant.LIGHT),
                "ROSE_LIGHT" to (STRAWBERRY_DAIQUIRI to ThemeVariant.LIGHT),
                "SKY_LIGHT" to (NORDIC_HORIZON to ThemeVariant.LIGHT),
            )

        /** Every retired name, for tests and for the backup reader. */
        val retiredNames: Set<String> get() = retired.keys

        /** The mode a stored name means today, or null for a name that never existed. */
        fun fromStored(raw: String?): ThemeMode? {
            if (raw.isNullOrBlank()) return null
            retired[raw]?.let { return it.first }
            return entries.firstOrNull { it.name == raw }
        }

        /** The style a stored name implies, used only when no style was stored alongside it. */
        fun storedDefaultVariant(raw: String?): ThemeVariant? = retired[raw]?.second ?: fromStored(raw)?.defaultVariant()
    }
}

fun ThemeMode.defaultVariant(): ThemeVariant =
    when (this) {
        ThemeMode.LIGHT, ThemeMode.CREAM_LIGHT -> ThemeVariant.LIGHT
        ThemeMode.OLED -> ThemeVariant.AMOLED
        else -> ThemeVariant.DARK
    }

fun ThemeMode.canonicalFamily(): ThemeMode =
    when (this) {
        ThemeMode.LIGHT, ThemeMode.OLED -> ThemeMode.DARK
        else -> this
    }

fun ThemeMode.resolveSystemDefault(
    isSystemDark: Boolean,
    systemLightThemeMode: ThemeMode = ThemeMode.DARK,
    systemDarkThemeMode: ThemeMode = ThemeMode.DARK,
): ThemeMode {
    if (this != ThemeMode.SYSTEM) return canonicalFamily()

    val selectedMode = if (isSystemDark) systemDarkThemeMode else systemLightThemeMode
    return if (selectedMode == ThemeMode.SYSTEM) ThemeMode.DARK else selectedMode.canonicalFamily()
}

fun ThemeMode.isEffectivelyDark(
    isSystemDark: Boolean,
    systemLightThemeMode: ThemeMode = ThemeMode.DARK,
    systemDarkThemeMode: ThemeMode = ThemeMode.DARK,
    themeVariant: ThemeVariant? = null,
): Boolean {
    if (this == ThemeMode.SYSTEM) return isSystemDark
    themeVariant?.let { return it != ThemeVariant.LIGHT }
    return when (resolveSystemDefault(isSystemDark, systemLightThemeMode, systemDarkThemeMode)) {
        ThemeMode.LIGHT, ThemeMode.CREAM_LIGHT -> false
        ThemeMode.SYSTEM, ThemeMode.MATERIAL_YOU -> isSystemDark
        else -> true
    }
}

data class ExtendedColors(
    val textSecondary: Color,
    val border: Color,
    val success: Color,
    val shortsAccent: Color,
    val creatorHeart: Color,
)

val LocalExtendedColors =
    staticCompositionLocalOf {
        ExtendedColors(
            textSecondary = Color.Unspecified,
            border = Color.Unspecified,
            success = Color.Unspecified,
            shortsAccent = Color.Unspecified,
            creatorHeart = Color.Unspecified,
        )
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PebbleTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeVariant: ThemeVariant = ThemeVariant.DARK,
    customTheme: CustomTheme? = null,
    systemLightThemeMode: ThemeMode = ThemeMode.DARK,
    systemDarkThemeMode: ThemeMode = ThemeMode.DARK,
    systemDarkThemeVariant: ThemeVariant = ThemeVariant.DARK,
    fontFamily: FontFamily = PebbleFontFamily,
    content: @Composable () -> Unit,
) {
    val baseScheme =
        resolveFlowColorScheme(
            context = LocalContext.current,
            isSystemDark = isSystemInDarkTheme(),
            themeMode = themeMode,
            themeVariant = themeVariant,
            customTheme = customTheme,
            systemLightThemeMode = systemLightThemeMode,
            systemDarkThemeMode = systemDarkThemeMode,
            systemDarkThemeVariant = systemDarkThemeVariant,
        )

    // The artwork's colour reaches Material's roles, not just Pebble's own palette.
    //
    // This is the part that was missing: the tint was being applied to the Pebble palette while
    // every screen still read `MaterialTheme.colorScheme`, which stayed sage. The engine was
    // running and painting a room nobody was standing in. Now the scheme itself is rebuilt from the
    // tinted palette, so backgrounds, cards, chips, switches and ripples all move with the picture.
    val artwork = ArtworkTheme.active
    val colorScheme =
        if (artwork != null) {
            PebblePalette
                .tinted(
                    dark = baseScheme.background.luminance() < 0.5f,
                    pitchBlack = themeVariant == ThemeVariant.AMOLED,
                    accent = artwork.colour,
                ).toColorScheme()
        } else {
            baseScheme
        }

    val extendedColors =
        ExtendedColors(
            textSecondary = colorScheme.onSurfaceVariant,
            border = colorScheme.outlineVariant,
            success = colorScheme.tertiary,
            // Brand mark, not a scheme role: the Shorts glyph is red in every theme.
            shortsAccent = YouTubeRed,
            // The creator's like reads as YouTube's own mark, so it keeps the full red in every theme.
            creatorHeart = YouTubeRed,
        )

    // The Pebble palette every rebuilt screen reads directly. A Pebble page hands its palette down
    // once and each card, row, chip and switch under it reads the same object, so a control never
    // becomes a second opinion about what colour the page is. A palette that is not Pebble's own
    // (Material You, a custom theme, one of the catalogue's older entries) still gets a Pebble
    // palette, read back out of the scheme it resolved to — so Pebble components work everywhere.
    // The artwork's own colour, when something is on screen to read it from. It tints the page the
    // way Auris tints a sleeve's page: the same Pebble palette, with the accent moved and a whisper
    // of it through the room.
    val pebblePal =
        remember(colorScheme, themeMode, themeVariant, artwork) {
            if (artwork != null) {
                return@remember PebblePalette.tinted(
                    dark = colorScheme.background.luminance() < 0.5f,
                    pitchBlack = themeVariant == ThemeVariant.AMOLED,
                    accent = artwork.colour,
                )
            }
            val isPebblePalette =
                themeMode == ThemeMode.SAGE || themeMode == ThemeMode.SYSTEM || themeMode == ThemeMode.OLED
            if (isPebblePalette) {
                PebblePalette.sage(
                    dark = themeMode == ThemeMode.OLED || colorScheme.background.luminance() < 0.5f,
                    pitchBlack = themeMode == ThemeMode.OLED || themeVariant == ThemeVariant.AMOLED,
                )
            } else {
                PebblePalette.fromScheme(colorScheme)
            }
        }

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            typography = pebbleTypography(fontFamily),
            shapes = pebbleShapes(),
        ) {
            ProvidePebblePal(pebblePal, content = content)
        }
    }
}

/**
 * Non-composable resolution of the app's active color scheme. Single source of truth
 * shared by [PebbleTheme] and the home-screen widgets, so widgets always render in the
 * exact palette the user selected in-app (including custom and Material You themes).
 */
fun resolveFlowColorScheme(
    context: Context,
    isSystemDark: Boolean,
    themeMode: ThemeMode,
    themeVariant: ThemeVariant,
    customTheme: CustomTheme?,
    systemLightThemeMode: ThemeMode,
    systemDarkThemeMode: ThemeMode,
    systemDarkThemeVariant: ThemeVariant,
): ColorScheme {
    val (effectiveThemeMode, effectiveVariant) =
        resolveFlowThemeSlot(isSystemDark, themeMode, themeVariant, systemLightThemeMode, systemDarkThemeMode, systemDarkThemeVariant)
    return when {
        effectiveThemeMode == ThemeMode.MATERIAL_YOU && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            when (effectiveVariant) {
                ThemeVariant.LIGHT -> dynamicLightColorScheme(context)
                ThemeVariant.DARK -> dynamicDarkColorScheme(context)
                ThemeVariant.AMOLED -> dynamicDarkColorScheme(context).withBlackSurfaces()
            }
        }

        effectiveThemeMode == ThemeMode.CUSTOM && customTheme != null -> {
            customTheme.colorsFor(effectiveVariant).toColorScheme(effectiveVariant)
        }

        // Pebble is the app's own palette, so it is stated in Pebble's roles rather than passed
        // through a nine-colour seed and re-derived: the page has to be exactly the page, and a
        // card exactly the card, or the flat slabs the design is built on stop reading as slabs.
        //
        // True black is the same palette with the page at #000: on an OLED panel a black pixel is
        // off, so the page is the panel and the card is the smallest lift that still reads as a slab.
        effectiveThemeMode == ThemeMode.OLED -> pebbleColorScheme(dark = true, pitchBlack = true)

        effectiveThemeMode == ThemeMode.SAGE -> {
            pebbleColorScheme(
                dark = effectiveVariant != ThemeVariant.LIGHT,
                pitchBlack = effectiveVariant == ThemeVariant.AMOLED,
            )
        }

        else -> {
            PebblePalettes.forMode(effectiveThemeMode).colorsFor(effectiveVariant).toColorScheme(effectiveVariant)
        }
    }
}

/** The palette and variant the app shows while the system is in one night mode. */
data class PebbleThemeSlot(
    val mode: ThemeMode,
    val variant: ThemeVariant,
)

fun resolveFlowThemeSlot(
    isSystemDark: Boolean,
    themeMode: ThemeMode,
    themeVariant: ThemeVariant,
    systemLightThemeMode: ThemeMode,
    systemDarkThemeMode: ThemeMode,
    systemDarkThemeVariant: ThemeVariant,
): PebbleThemeSlot =
    PebbleThemeSlot(
        mode = themeMode.resolveSystemDefault(isSystemDark, systemLightThemeMode, systemDarkThemeMode),
        variant =
            if (themeMode == ThemeMode.SYSTEM) {
                if (isSystemDark) systemDarkThemeVariant else ThemeVariant.LIGHT
            } else {
                themeVariant
            },
    )

/**
 * The system's dynamic scheme is already a complete, tuned Material 3 scheme, so it is used as the
 * system delivers it (#798). Only the AMOLED variant changes it, taking the background and surface
 * ladder to the same near-black steps every palette's AMOLED style uses, while keeping the dynamic
 * accents and containers.
 */
private fun ColorScheme.withBlackSurfaces(): ColorScheme =
    copy(
        background = AmoledBackground,
        surface = AmoledSurface,
        surfaceDim = AmoledBackground,
        surfaceContainerLowest = AmoledBackground,
        surfaceContainerLow = AmoledSurfaceContainerLow,
        surfaceContainer = AmoledSurfaceContainer,
        surfaceContainerHigh = AmoledSurfaceContainerHigh,
        surfaceContainerHighest = AmoledSurfaceContainerHighest,
    )

val MaterialTheme.extendedColors: ExtendedColors
    @Composable
    get() = LocalExtendedColors.current
