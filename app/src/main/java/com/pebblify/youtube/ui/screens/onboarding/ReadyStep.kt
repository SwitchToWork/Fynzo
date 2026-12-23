package com.pebblify.youtube.ui.screens.onboarding

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.pebblify.youtube.ui.pebble.PebbleDim
import com.pebblify.youtube.ui.pebble.pebble
import com.pebblify.youtube.ui.screens.settings.about.TelegramChannelCard
import com.pebblify.youtube.ui.screens.settings.about.TELEGRAM_CHANNEL
import com.pebblify.youtube.ui.screens.settings.about.TELEGRAM_CHANNEL_URL
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Interests
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoveToInbox
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.PebbleMorphingPortrait

private val PortraitSize = 56.dp
private val ChipSpacing = 8.dp
private const val PORTRAIT_DELAY = 2

/** Where to find the developer, and what they build in. */
private const val DEV_GITHUB = "https://github.com/SwitchToWork"
private const val DEV_REPO = "https://github.com/SwitchToWork/PebbleTube"
private const val DEV_GITHUB_HANDLE = "SwitchToWork"
private const val DEV_GITHUB_AVATAR = "https://github.com/SwitchToWork.png?size=144"
private val DEV_STACK = listOf("Kotlin", "Compose", "Gradle", "XML")

/** Where subscribed channels land around the hero, in the order they were added. */
private val PortraitOrbit =
    listOf(
        DpOffset((-114).dp, (-78).dp),
        DpOffset(116.dp, (-92).dp),
        DpOffset((-120).dp, 70.dp),
        DpOffset(120.dp, 58.dp),
        DpOffset(0.dp, (-124).dp),
    )

@Composable
internal fun ReadyStep(
    state: OnboardingUiState,
    artistCount: Int,
    hero: HeroSlot,
    onEdit: (OnboardingStep) -> Unit,
    contentPadding: PaddingValues,
) {
    BookendLayout(
        contentPadding = contentPadding,
        stage = {
            hero(HeroReady)
            state.subscribed.take(PortraitOrbit.size).forEachIndexed { index, channel ->
                val offset = PortraitOrbit[index]
                PebbleMorphingPortrait(
                    imageUrl = channel.thumbnailUrl,
                    fallback = channel.name,
                    diameter = PortraitSize,
                    accent = MaterialTheme.colorScheme.secondaryContainer,
                    onAccent = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.offset(offset.x, offset.y),
                    delayIndex = index + PORTRAIT_DELAY,
                )
            }
        },
    ) {
        Text(
            text = stringResource(R.string.onboarding_ready_title),
            style = MaterialTheme.typography.displaySmallEmphasized,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.onboarding_ready_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(ChipSpacing)) {
            SummaryChip(
                text = pluralStringResource(R.plurals.onboarding_ready_interests, state.topics.size, state.topics.size),
                icon = Icons.Filled.Interests,
            ) { onEdit(OnboardingStep.INTERESTS) }
            SummaryChip(
                text = pluralStringResource(R.plurals.onboarding_ready_channels, state.subscribed.size, state.subscribed.size),
                icon = PebblifyIcons.Podcast,
            ) { onEdit(OnboardingStep.CHANNELS) }
            if (artistCount > 0) {
                SummaryChip(
                    text = pluralStringResource(R.plurals.onboarding_ready_artists, artistCount, artistCount),
                    icon = PebblifyIcons.Library,
                ) { onEdit(OnboardingStep.ARTISTS) }
            }
            if (state.importedSources.isNotEmpty()) {
                SummaryChip(
                    text = pluralStringResource(R.plurals.onboarding_ready_imports, state.importedSources.size, state.importedSources.size),
                    icon = Icons.Filled.MoveToInbox,
                ) { onEdit(OnboardingStep.IMPORT) }
            }
        }
    }
}




/** A labelled pill with a mark: the things a reader might do about a project they just installed. */
@Composable
private fun SocialPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pal = pebble
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(percent = 50))
                .background(pal.chip)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = pal.accentDeep, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = pal.ink, maxLines = 1)
    }
}


@Composable
private fun SummaryChip(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    SuggestionChip(
        onClick = onClick,
        label = { Text(text) },
        icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(SuggestionChipDefaults.IconSize)) },
        colors =
            SuggestionChipDefaults.suggestionChipColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                labelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                iconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        border = null,
    )
}
