package com.pebblify.youtube.ui.components.videoplayer.controls

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.ui.theme.PlayerScrimAffordance
import com.pebblify.youtube.ui.theme.PlayerScrimContent
import com.pebblify.youtube.ui.theme.PlayerScrimRim

/**
 * A round icon button resting on video.
 *
 * [FilledIconButton] rather than [androidx.compose.material3.IconButton] because the player's
 * buttons are laid out against fixed pill and row heights: `IconButton` reserves a 48dp minimum
 * interactive size, which would grow a 28dp pill's slot and move everything beside it.
 */
@Composable
internal fun PlayerPillIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    buttonSize: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    containerColor: Color = PlayerScrimAffordance,
    contentColor: Color = PlayerScrimContent,
    // No ring by default: the hairline of light around a puck read as a glass border on every
    // control over the video. A caller that wants one asks for it.
    rimColor: Color = Color.Transparent,
    haptic: HapticFeedbackType? = HapticFeedbackType.ContextClick,
    interactionSource: MutableInteractionSource? = null,
) {
    val haptics = LocalHapticFeedback.current
    FilledIconButton(
        onClick = {
            haptic?.let(haptics::performHapticFeedback)
            onClick()
        },
        shapes = IconButtonDefaults.shapes(),
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = containerColor,
                contentColor = contentColor,
            ),
        // A hairline of light along the edge: the rim is what makes a translucent puck read as a
        // piece of glass lying on the video rather than a dark blob painted on it.
        modifier = modifier.size(buttonSize).border(1.dp, rimColor, CircleShape),
        interactionSource = interactionSource,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
        )
    }
}
