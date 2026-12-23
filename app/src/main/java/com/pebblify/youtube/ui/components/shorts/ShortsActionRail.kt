package com.pebblify.youtube.ui.components.shorts

import com.pebblify.youtube.ui.pebble.PebbleType
import com.pebblify.youtube.ui.pebble.pebble
import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.ChannelAvatarImage
import com.pebblify.youtube.ui.components.videoplayer.controls.PlayerPillIconButton
import com.pebblify.youtube.ui.theme.PlayerScrimContent

private const val DISC_SPIN_MS = 4_000
private val RailSpacing = 16.dp
private val RailButtonSize = 44.dp
private val RailIconSize = 24.dp
private val RailLabelSpacing = 2.dp
private val SoundDiscSize = 36.dp
private val SoundDiscRim = 3.dp

/** The column of actions down a reel's right edge. Labels are the caller's: a count, a name, or nothing. */
@Composable
internal fun ShortsActionRail(
    isLiked: Boolean,
    likeLabel: String,
    onLikeClick: () -> Unit,
    commentLabel: String,
    onCommentsClick: () -> Unit,
    isSaved: Boolean,
    saveLabel: String,
    onSaveClick: () -> Unit,
    shareLabel: String,
    onShareClick: () -> Unit,
    moreLabel: String,
    onMoreClick: () -> Unit,
    channelAvatarUrl: String,
    channelName: String,
    isDiscSpinning: Boolean,
    modifier: Modifier = Modifier,
) {
    // Folding the rail away is the listener's call, and it is a decision about the feed, not about
    // one reel: holding it per page meant every swipe brought the buttons back, so hiding them had
    // to be done again on each short. It lives above the page now.
    val railHidden = ShortsRailVisibility.hidden

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RailSpacing),
        modifier = modifier,
    ) {
        // The toggle is always drawn, so a hidden rail can always be brought back. It wears no puck:
        // it is a handle, not an action.
        PlayerPillIconButton(
            onClick = { ShortsRailVisibility.hidden = !ShortsRailVisibility.hidden },
            icon = if (railHidden) PebblifyIcons.KeyboardArrowUp else PebblifyIcons.KeyboardArrowDown,
            contentDescription = stringResource(R.string.cd_hide_shorts_actions),
            buttonSize = RailButtonSize,
            iconSize = RailIconSize,
            containerColor = Color.Transparent,
            contentColor = PlayerScrimContent,
            rimColor = Color.Transparent,
            haptic = HapticFeedbackType.ContextClick,
        )

        if (!railHidden) {
            ShortsRailAction(
            // Pebble's own vocabulary: a heart, filled when you have liked it. The Material
            // thumb was the one glyph in this rail that came from a different family.
            icon = if (isLiked) PebblifyIcons.HeartFilled else PebblifyIcons.Heart,
            label = likeLabel,
            contentDescription = stringResource(R.string.action_like),
            active = isLiked,
            onClick = onLikeClick,
            haptic = null,
        )
        ShortsRailAction(
            icon = PebblifyIcons.Comment,
            label = commentLabel,
            contentDescription = stringResource(R.string.action_comments),
            onClick = onCommentsClick,
        )
        ShortsRailAction(
            icon = if (isSaved) PebblifyIcons.Bookmark else PebblifyIcons.BookmarkAdd,
            label = saveLabel,
            contentDescription = stringResource(R.string.action_save),
            active = isSaved,
            onClick = onSaveClick,
            haptic = null,
        )
        ShortsRailAction(
            icon = PebblifyIcons.Share,
            label = shareLabel,
            contentDescription = stringResource(R.string.action_share),
            onClick = onShareClick,
        )
        ShortsRailAction(
            icon = PebblifyIcons.More,
            label = moreLabel,
            contentDescription = stringResource(R.string.cd_more_options),
            onClick = onMoreClick,
        )
            ShortsSoundDisc(
                avatarUrl = channelAvatarUrl,
                channelName = channelName,
                spinning = isDiscSpinning,
            )
        }
    }
}

/** Whether the rail is folded away. One value for the whole feed, so a swipe does not undo it. */
internal object ShortsRailVisibility {
    var hidden: Boolean by mutableStateOf(false)
}

@Composable
private fun ShortsRailAction(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    onClick: () -> Unit,
    contentColor: Color? = null,
    /** Whether you have already acted on this one — liked, saved. It fills a shade darker. */
    active: Boolean = false,
    haptic: HapticFeedbackType? = HapticFeedbackType.ContextClick,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        // Every puck is filled with the accent, like the Subscribe pill. Acting on one takes it a
        // shade darker — accentDeep — so the row stays one material and the ones you have touched
        // read as pressed rather than as a different kind of button.
        PlayerPillIconButton(
            onClick = onClick,
            icon = icon,
            contentDescription = contentDescription,
            buttonSize = RailButtonSize,
            iconSize = RailIconSize,
            containerColor = if (active) pebble.accentDeep else pebble.accent,
            contentColor = contentColor ?: pebble.onAccent,
            rimColor = Color.Transparent,
            haptic = haptic,
        )
        if (label.isNotBlank()) {
            Spacer(modifier = Modifier.height(RailLabelSpacing))
            Text(
                text = label,
                style = PebbleType.tab.copy(shadow = ShortsOverlayDefaults.TextShadow),
                color = PlayerScrimContent,
            )
        }
    }
}

/**
 * The channel's avatar as a record that turns while the reel plays. The transition is only
 * composed while it spins: a hidden or paused page must not own a running animation.
 */
@Composable
private fun ShortsSoundDisc(
    avatarUrl: String,
    channelName: String,
    spinning: Boolean,
) {
    Box(
        modifier =
            Modifier
                .size(SoundDiscSize)
                .background(pebble.soft, CircleShape)
                .padding(SoundDiscRim),
    ) {
        ChannelAvatarImage(
            url = avatarUrl,
            contentDescription = channelName,
            modifier =
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .then(if (spinning) spinningDiscModifier() else Modifier),
        )
    }
}

@Composable
private fun spinningDiscModifier(): Modifier {
    val transition = rememberInfiniteTransition(label = "album_spin")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(DISC_SPIN_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "album_rotation",
    )
    return Modifier.graphicsLayer { rotationZ = rotation }
}
