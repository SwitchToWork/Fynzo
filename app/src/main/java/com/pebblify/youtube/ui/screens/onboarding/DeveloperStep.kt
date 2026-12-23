@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.pebblify.youtube.ui.screens.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.graphics.shapes.Morph
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.pebble.PebbleDim
import com.pebblify.youtube.ui.pebble.PebblifyIcons
import com.pebblify.youtube.ui.pebble.pebble
import com.pebblify.youtube.ui.screens.settings.about.TELEGRAM_CHANNEL
import com.pebblify.youtube.ui.screens.settings.about.TELEGRAM_CHANNEL_URL
import com.pebblify.youtube.ui.screens.settings.about.TelegramChannelCard

/**
 * Who made the app, on a page of its own.
 *
 * It used to be a block under the "You're all set" page, where it ran past the fold and the
 * Telegram channel was never on screen. Here the portrait takes the place the tick mark has on the
 * page before it, and everything else has room.
 */
@Composable
internal fun DeveloperStep(
    hero: HeroSlot,
    contentPadding: PaddingValues,
) {
    val pal = pebble
    val uri = LocalUriHandler.current
    val open: (String) -> Unit = { url -> runCatching { uri.openUri(url) } }

    BookendLayout(
        contentPadding = contentPadding,
        stage = {
            // The portrait sits inside the hero's shape, where the tick sits on the page before this
            // one — one mark, not a shape and then a separate photo below it. That is also what
            // frees the height the Join button needed.
            hero(HeroDeveloper)
        },
    ) {
        Text(
            text = stringResource(R.string.onboarding_dev_title),
            style = MaterialTheme.typography.displaySmallEmphasized,
            color = pal.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.onboarding_dev_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = pal.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.about_creator_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = pal.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.settings_creator_role),
            style = MaterialTheme.typography.bodyMedium,
            color = pal.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.about_owner) + " · " + stringResource(R.string.about_owner_name),
            style = MaterialTheme.typography.bodySmall,
            color = pal.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))
        // The channel with its live count, on screen this time rather than below the fold.
        TelegramChannelCard(onJoin = { open(TELEGRAM_CHANNEL_URL) })
        Spacer(Modifier.height(16.dp))
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(PebbleDim.card))
                    .background(pal.card)
                    .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.onboarding_dev_about),
                style = MaterialTheme.typography.bodySmall,
                color = pal.muted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DEV_STACK.forEach { item ->
                    Text(
                        text = item,
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.accentDeep,
                        modifier =
                            Modifier
                                .background(pal.soft, RoundedCornerShape(percent = 50))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SocialPill(PebblifyIcons.Star, stringResource(R.string.onboarding_dev_star)) { open(DEV_REPO) }
                SocialPill(PebblifyIcons.PersonAdd, stringResource(R.string.onboarding_dev_follow)) { open(DEV_GITHUB) }
                SocialPill(PebblifyIcons.ChatBubble, stringResource(R.string.onboarding_dev_join)) {
                    open(TELEGRAM_CHANNEL_URL)
                }
            }
            Text(
                text = "@" + TELEGRAM_CHANNEL,
                style = MaterialTheme.typography.bodySmall,
                color = pal.accentDeep,
            )
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SocialPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val pal = pebble
    Row(
        modifier =
            Modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(pal.chip)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        androidx.compose.material3.Icon(icon, contentDescription = null, tint = pal.accentDeep, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = pal.ink, maxLines = 1)
    }
}

/** The portrait fills the hero's shape exactly, so the face is the shape. */
internal val HeroPortraitSize = 180.dp

/** The developer's portrait as the hero's mark, cut to the hero's shape and filling it. */
@Composable
internal fun DeveloperHeroMark() {
    Image(
        painter = painterResource(R.drawable.dev_avatar),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(HeroPortraitSize).clip(CircleShape),
    )
}
private const val DEV_GITHUB = "https://github.com/SwitchToWork"
private const val DEV_REPO = "https://github.com/SwitchToWork/PebbleTube"
private val DEV_STACK = listOf("Kotlin", "Compose", "Gradle", "XML")
