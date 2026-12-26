package com.pebblify.desktop

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pebble's colours, as the app uses them: a page wash, flat white slabs at a wide radius, and one
 * accent spent sparingly. Taken from PebbleTube's `ui/theme` rather than invented for the desktop.
 */
object Pebble {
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
    val onAccent = Color(0xFFFFFFFF)
    val soft = Color(0xFFE3EAD6)
    val ok = Color(0xFF4C7A2B)
    val danger = Color(0xFFB4402C)

    val cardRadius = 28.dp
    val panelRadius = 22.dp
    val tileRadius = 18.dp
    val pillRadius = 50.dp
    val gutter = 20.dp
    val cardPad = 18.dp
    val groupGap = 14.dp
}

object PebbleType {
    val title = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp, lineHeight = 36.sp)
    val heading = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, lineHeight = 26.sp)
    val row = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp, lineHeight = 20.sp)
    val body = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp)
    val caption = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 18.sp)
    val label = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp, lineHeight = 17.sp)
    val pill = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
}

@Composable
fun PebbleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme =
            lightColorScheme(
                primary = Pebble.accent,
                onPrimary = Pebble.onAccent,
                primaryContainer = Pebble.soft,
                onPrimaryContainer = Pebble.ink,
                background = Pebble.bg,
                onBackground = Pebble.ink,
                surface = Pebble.card,
                onSurface = Pebble.ink,
                surfaceVariant = Pebble.panel,
                onSurfaceVariant = Pebble.muted,
                outline = Pebble.hair,
                error = Pebble.danger,
            ),
        typography =
            Typography(
                headlineLarge = PebbleType.title,
                headlineMedium = PebbleType.heading,
                titleMedium = PebbleType.row,
                bodyMedium = PebbleType.body,
                bodySmall = PebbleType.caption,
                labelLarge = PebbleType.pill,
                labelMedium = PebbleType.label,
            ),
        content = content,
    )
}
