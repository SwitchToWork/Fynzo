package com.pebblify.youtube.ui.components.videoplayer.info

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CommentsDisabled
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.pebble.PebbleDesign
import com.pebblify.youtube.ui.pebble.PebbleDim
import com.pebblify.youtube.ui.pebble.pebble
import com.pebblify.youtube.data.model.Comment

private const val DISABLED_CONTENT_ALPHA = 0.38f
private val DisabledIconSize = 18.dp

@Composable
internal fun CommentsPreview(
    latestComment: Comment?,
    authorAvatar: String?,
    onClick: () -> Unit,
    totalText: String? = null,
    showPreviewText: Boolean = true,
    isDisabled: Boolean = false,
) {
    val disabledContent = MaterialTheme.colorScheme.onSurface.copy(alpha = DISABLED_CONTENT_ALPHA)
    Surface(
        onClick = onClick,
        enabled = !isDisabled,
        // A Pebble card: the same 28dp corner and the same gutter as everything else on the page.
        // It was a 12dp corner inset by 12, which read as a different system next to the cards
        // above and below it.
        shape = RoundedCornerShape(if (PebbleDesign.classic) 12.dp else 32.dp),
        // `panel`, not `card`: on a page that is itself card-toned the card tone disappeared into it,
        // which is why the comments lost their container.
        color = if (PebbleDesign.classic) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else pebble.panel,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.clipToBounds().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text =
                        if (isDisabled || totalText.isNullOrBlank()) {
                            stringResource(R.string.comments)
                        } else {
                            stringResource(R.string.comments_with_count_template, totalText)
                        },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isDisabled) disabledContent else MaterialTheme.colorScheme.onSurface,
                )
            }

            if (isDisabled) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = PebblifyIcons.CommentsDisabled,
                        contentDescription = null,
                        tint = disabledContent,
                        modifier = Modifier.size(DisabledIconSize),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.comments_turned_off),
                        style = MaterialTheme.typography.bodySmall,
                        color = disabledContent,
                    )
                }
            } else if (showPreviewText && latestComment != null && latestComment.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = authorAvatar,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(modifier = Modifier.width(12.dp))

                    // Plain text, deliberately. The rich version carries styled spans and emoji
                    // images, and a two-line clamp on that could draw outside the row — the overlap
                    // that showed above the card. A teaser needs none of it.
                    Text(
                        text = latestComment.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        // Given a share of the row's width rather than its natural width: an
                        // unbounded text in a Row can measure wider than the row and lay itself out
                        // outside it, which is what put the text above the card.
                        modifier = Modifier.weight(1f),
                    )
                }
            } else if (showPreviewText) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.add_comment_placeholder),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
