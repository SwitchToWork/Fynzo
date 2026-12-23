package com.pebblify.youtube.ui.screens.whatsnew

import com.pebblify.youtube.ui.screens.settings.about.TELEGRAM_CHANNEL_URL
import com.pebblify.youtube.ui.screens.settings.about.TELEGRAM_CHANNEL
import com.pebblify.youtube.ui.screens.settings.about.TelegramChannelCard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.background
import com.pebblify.youtube.ui.screens.onboarding.onboardingBackdrop
import com.pebblify.youtube.ui.screens.onboarding.OnboardingStep
import com.pebblify.youtube.ui.screens.onboarding.OnboardingHero
import com.pebblify.youtube.ui.screens.onboarding.HeroReady
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.PebbleActionButton
import com.pebblify.youtube.ui.pebble.PebbleDim
import com.pebblify.youtube.ui.pebble.PebblifyIcons
import com.pebblify.youtube.ui.pebble.pebble

const val WHATS_NEW_ROUTE = "whats_new"

/**
 * What changed in this build, with the controls that turn each change on.
 *
 * Built like the setup pages: one big statement at the top, big cards, and one big button at the
 * bottom. It opens once, the first time a build runs, and not again until the next version. Every
 * row is the real switch from the real settings.
 */
@Composable
fun WhatsNewScreen(
    onDone: () -> Unit,
    onOpenAccount: () -> Unit = {},
    onOpenHallOfFame: () -> Unit = {},
    viewModel: WhatsNewViewModel = hiltViewModel(),
) {
    val pal = pebble
    val uriHandler = LocalUriHandler.current
    val entries by viewModel.entries.collectAsStateWithLifecycle()

    // Opening the page counts as having seen it. If it were marked only on Done, backing out would
    // bring it back on every launch, which is worse than missing it once.
    LaunchedEffect(Unit) { viewModel.markSeen() }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // The setup pages' wash: two large shapes behind the content, drawn in the container
            // colour. Without it the page reads as a settings list on a flat field.
            .onboardingBackdrop(
                fromStep = OnboardingStep.READY,
                step = OnboardingStep.DEVELOPER,
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) { 1f },
    ) {
    Column(Modifier.fillMaxSize()) {
        // The mark and the headline, centred, the way every setup page opens.
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 40.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The same hero the setup pages use: the shape, with the mark inside it.
            OnboardingHero(
                step = OnboardingStep.DEVELOPER,
                fromStep = OnboardingStep.DEVELOPER,
                size = HeroReady,
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.whats_new_title, viewModel.version),
                style = MaterialTheme.typography.displaySmallEmphasized,
                color = pal.ink,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.whats_new_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = pal.muted,
                textAlign = TextAlign.Center,
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // What arrived in this release, before the switches: the account work is the story of
            // 1.0.4, and a reader should see it even if they never open a setting.
            // The channel this release points at, with its own photo and member count, so a reader
            // can join from the page that tells them what changed.
            item(key = "whatsnew_telegram") {
                TelegramChannelCard(
                    handle = TELEGRAM_CHANNEL,
                    onJoin = { uriHandler.openUri(TELEGRAM_CHANNEL_URL) },
                )
            }
            item(key = "whatsnew_hall_of_fame") {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(PebbleDim.card))
                            .background(pal.card)
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.whats_new_hall_of_fame_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = pal.ink,
                    )
                    Text(
                        text = stringResource(R.string.whats_new_hall_of_fame_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = pal.muted,
                    )
                    PebbleActionButton(
                        text = stringResource(R.string.whats_new_hall_of_fame_open),
                        onClick = onOpenHallOfFame,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item(key = "whatsnew_sign_in") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.height(4.dp))
                    PebbleActionButton(
                        text = "Sign in with YouTube",
                        onClick = onOpenAccount,
                        leading = com.pebblify.youtube.ui.pebble.PebblifyIcons.Person,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            items(entries) { entry ->
                when (entry) {
                    is WhatsNewEntry.ClassicDesign -> EntryRow(
                        title = stringResource(R.string.settings_classic_design_title),
                        body = stringResource(R.string.settings_classic_design_summary),
                        checked = entry.enabled,
                        onCheckedChange = viewModel::setClassicDesign,
                    )

                    is WhatsNewEntry.AdaptivePlayerSize -> EntryRow(
                        title = stringResource(R.string.whats_new_adaptive_title),
                        body = stringResource(R.string.whats_new_adaptive_body),
                        checked = entry.enabled,
                        onCheckedChange = viewModel::setAdaptivePlayerSize,
                    )

                    is WhatsNewEntry.ArtworkTheme -> EntryRow(
                        title = stringResource(R.string.whats_new_artwork_title),
                        body = stringResource(R.string.whats_new_artwork_body),
                        checked = entry.enabled,
                        onCheckedChange = viewModel::setArtworkTheme,
                    )
                }
            }
        }

        // One big action, full width, like the setup pages' bottom bar.
        PebbleActionButton(
            text = stringResource(R.string.whats_new_done),
            onClick = {
                viewModel.markSeen()
                onDone()
            },
            leading = PebblifyIcons.Check,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
    }
}

/** A new thing and its real switch, sized like a setup card. */
@Composable
private fun EntryRow(
    title: String,
    body: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val pal = pebble
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(PebbleDim.card))
                .background(pal.card)
                .padding(horizontal = 22.dp, vertical = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = pal.ink,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = pal.muted,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = pal.accent, checkedThumbColor = pal.onAccent),
        )
    }
}
