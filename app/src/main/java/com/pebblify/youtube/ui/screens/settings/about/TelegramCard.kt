package com.pebblify.youtube.ui.screens.settings.about

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.pebble.PebbleDim
import com.pebblify.youtube.ui.pebble.PebblifyIcons
import com.pebblify.youtube.ui.pebble.pebble
import androidx.compose.foundation.shape.RoundedCornerShape

/** The last channel read, so a card that scrolls back into view draws at once. */
internal object TelegramChannelCache {
    var last: TelegramChannel? = null
}

/**
 * The support channel: its own picture, name and member count, and a way in.
 *
 * The count comes from Telegram's preview page and is refreshed whenever the page opens — there is
 * no public API for it, so the page is the source. Until it loads, the handle is shown, which needs
 * no network at all.
 */
@Composable
internal fun TelegramChannelCard(
    handle: String = TELEGRAM_CHANNEL,
    onJoin: () -> Unit,
) {
    val pal = pebble
    // Seeded from the last read, so scrolling the card off and back does not blank it while the page
    // is fetched again: the picture and the count are already known.
    val channel by produceState<TelegramChannel?>(initialValue = TelegramChannelCache.last) {
        val fresh = fetchTelegramChannel(handle)
        if (fresh != null) TelegramChannelCache.last = fresh
        value = fresh ?: TelegramChannelCache.last
    }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(PebbleDim.card))
                .background(pal.card)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier.size(52.dp).clip(CircleShape).background(pal.soft),
            contentAlignment = Alignment.Center,
        ) {
            val photo = channel?.photoUrl
            if (photo != null) {
                AsyncImage(
                    model = photo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(CircleShape),
                )
            } else {
                androidx.compose.material3.Icon(
                    imageVector = PebblifyIcons.ChatBubble,
                    contentDescription = null,
                    tint = pal.accentDeep,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = channel?.title ?: stringResource(R.string.about_telegram),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = pal.ink,
                // Two lines, not one: the channel's own name is longer than a phone can hold beside
                // the button, and half a name is worse than a taller card.
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                // The member line is Telegram's own wording — "1 234 members" — so it is shown as
                // it arrives rather than reformatted into a number the app guessed at.
                text = channel?.members ?: "@$handle",
                style = MaterialTheme.typography.bodySmall,
                color = pal.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(4.dp))
        Button(
            onClick = onJoin,
            colors = ButtonDefaults.buttonColors(containerColor = pal.accent, contentColor = pal.onAccent),
            shape = RoundedCornerShape(PebbleDim.pill),
            // A pill the width of its word, not the width Material reserves for a button.
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = Modifier.defaultMinSize(minWidth = 1.dp, minHeight = 1.dp),
        ) {
            Text(stringResource(R.string.about_telegram_join), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
    }
}
