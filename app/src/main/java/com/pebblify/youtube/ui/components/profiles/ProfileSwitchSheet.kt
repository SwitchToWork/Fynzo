package com.pebblify.youtube.ui.components.profiles

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.pebblify.youtube.ui.screens.account.YoutubeLoginViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.youtube.R
import com.pebblify.youtube.data.profile.Profile
import com.pebblify.youtube.data.profile.ProfileRegistry
import com.pebblify.youtube.data.profile.displayName
import com.pebblify.youtube.ui.components.layout.LocalFlowSnackbarHostState
import com.pebblify.youtube.ui.components.settings.SettingsDestination
import com.pebblify.youtube.ui.components.settings.SettingsTarget
import com.pebblify.youtube.ui.components.shared.PebbleTubeNavRow
import com.pebblify.youtube.ui.components.shared.PebbleRowGroup
import com.pebblify.youtube.ui.components.shared.PebbleSectionHeader
import com.pebblify.youtube.ui.components.shared.PebbleSegmentedGap
import com.pebblify.youtube.ui.components.shared.flowRowGroupShape
import com.pebblify.youtube.ui.components.shared.quickactions.QuickActionRow
import com.pebblify.youtube.ui.components.shared.quickactions.QuickActionsGroup
import com.pebblify.youtube.ui.components.shared.quickactions.QuickActionsSheet

private val TopBarAvatarSize = 32.dp
private val FooterPadding = 20.dp
private val GroupSpacing = 16.dp

/** Tells why a switch through [viewModel] didn't happen. */
@Composable
fun SwitchRefusals(viewModel: ProfileSwitchViewModel) {
    val refused by viewModel.refused.collectAsStateWithLifecycle()
    val snackbarHostState = LocalFlowSnackbarHostState.current
    val refusedText = refused?.let { stringResource(switchRefusalText(it.reason)) }
    LaunchedEffect(refused) {
        if (refusedText == null) return@LaunchedEffect
        try {
            snackbarHostState?.showSnackbar(refusedText)
        } finally {
            viewModel.consumeRefused()
        }
    }
}

/**
 * The running profile's avatar as a top bar action, opening the way to switch, add or manage profiles, and to
 * Settings [withSettings]. It shows with a single profile too, so the feature can be found. The caller shows
 * [SwitchRefusals] once for [viewModel], since several bars can share it.
 */
@Composable
fun ProfileTopBarAction(
    withSettings: Boolean,
    onOpenSettings: () -> Unit,
    onOpenSettingsPage: (SettingsTarget) -> Unit,
    viewModel: ProfileSwitchViewModel,
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val running = state?.profiles?.firstOrNull { it.id == viewModel.runningId } ?: return
    var open by rememberSaveable { mutableStateOf(false) }
    val description =
        stringResource(
            if (withSettings) R.string.profiles_action_settings_description else R.string.profiles_action_description,
            running.displayName(context),
        )

    IconButton(onClick = { open = true }, modifier = Modifier.semantics { contentDescription = description }) {
        ProfileAvatar(running, size = TopBarAvatarSize)
    }

    if (open) {
        ProfileSwitchSheet(
            profiles = state?.profiles.orEmpty(),
            runningId = viewModel.runningId,
            onSwitch = viewModel::switchTo,
            onAdd = { onOpenSettingsPage(SettingsTarget(SettingsDestination.PROFILE_EDIT)) },
            onManage = { onOpenSettingsPage(SettingsTarget(SettingsDestination.PROFILES)) },
            onDismiss = { open = false },
            onOpenSettings = onOpenSettings.takeIf { withSettings },
        )
    }
}

@Composable
internal fun ProfileSwitchSheet(
    profiles: List<Profile>,
    runningId: String,
    onSwitch: (String) -> Unit,
    onAdd: () -> Unit,
    onManage: () -> Unit,
    onDismiss: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val atLimit = profiles.size >= ProfileRegistry.MAX_PROFILES
    QuickActionsSheet(onDismiss = onDismiss) { sheet ->
        PebbleSectionHeader(text = stringResource(R.string.profiles_title))
        ProfileDropdown(
            profiles = profiles,
            runningId = runningId,
            onSwitch = { id ->
                sheet.close()
                onSwitch(id)
            },
        )
        // The account, in the place Pebblify puts it: the sheet you switch profiles from.
        val accountViewModel: YoutubeLoginViewModel = hiltViewModel()
        val accountSignedIn by accountViewModel.signedIn.collectAsStateWithLifecycle()
        val accountLine by accountViewModel.diagnostics.collectAsStateWithLifecycle()
        val accountInfo by accountViewModel.accountInfo.collectAsStateWithLifecycle()
        LaunchedEffect(accountSignedIn) {
            if (accountSignedIn) accountViewModel.loadChannels()
        }
        if (accountLine.isNotBlank() || accountInfo != null) {
            val accountTitle =
                accountInfo?.let { info ->
                    listOfNotNull(
                        info.name.takeIf { it.isNotBlank() },
                        info.channelHandle?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                }?.takeIf { it.isNotBlank() } ?: stringResource(R.string.account_use)
            val accountSubtitle = accountInfo?.email?.takeIf { it.isNotBlank() } ?: accountLine
            Spacer(Modifier.height(GroupSpacing))
            QuickActionsGroup(
                title = null,
                rows =
                    listOf(
                        QuickActionRow("account.use") { shape ->
                            PebbleTubeNavRow(
                                title = accountTitle,
                                supportingText = accountSubtitle,
                                onClick = {
                                    accountViewModel.applyStoredSession()
                                    sheet.close()
                                },
                                showChevron = false,
                                leadingIcon = PebblifyIcons.Person,
                                shape = shape,
                            )
                        },
                    ),
            )
        }
        Spacer(Modifier.height(GroupSpacing))
        QuickActionsGroup(
            title = null,
            rows =
                listOf(
                    QuickActionRow("profiles.add") { shape ->
                        PebbleTubeNavRow(
                            title = stringResource(R.string.profiles_add),
                            supportingText = stringResource(R.string.profiles_limit, ProfileRegistry.MAX_PROFILES).takeIf { atLimit },
                            onClick = {
                                sheet.close()
                                onAdd()
                            },
                            enabled = !atLimit,
                            showChevron = false,
                            leadingIcon = Icons.Filled.PersonAdd,
                            shape = shape,
                        )
                    },
                    QuickActionRow("profiles.manage") { shape ->
                        PebbleTubeNavRow(
                            title = stringResource(R.string.profiles_manage),
                            onClick = {
                                sheet.close()
                                onManage()
                            },
                            leadingIcon = Icons.Filled.ManageAccounts,
                            shape = shape,
                        )
                    },
                ),
        )
        if (onOpenSettings != null) {
            Spacer(Modifier.height(GroupSpacing))
            QuickActionsGroup(
                title = null,
                rows =
                    listOf(
                        QuickActionRow("profiles.settings") { shape ->
                            PebbleTubeNavRow(
                                title = stringResource(R.string.settings),
                                onClick = {
                                    sheet.close()
                                    onOpenSettings()
                                },
                                leadingIcon = PebblifyIcons.Settings,
                                shape = shape,
                            )
                        },
                    ),
            )
        }
        Text(
            text = stringResource(R.string.profiles_sheet_footer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(FooterPadding),
        )
    }
}

/**
 * The profile in use, with the others folded beneath it: one card until it is opened, so the sheet stays short
 * however many profiles there are. With a single profile there is nothing to open, and no arrow.
 */
@Composable
private fun ProfileDropdown(
    profiles: List<Profile>,
    runningId: String,
    onSwitch: (String) -> Unit,
) {
    val context = LocalContext.current
    val running = profiles.firstOrNull { it.id == runningId } ?: return
    val others = profiles.filterNot { it.id == runningId }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = expanded
    // The first card joins the rows below only while they are on screen, including while they fold away.
    val joined = visibility.currentState || visibility.targetState
    val sizeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<IntSize>()
    val fadeSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    PebbleRowGroup {
        Column {
            PebbleTubeNavRow(
                title = running.displayName(context),
                supportingText = stringResource(R.string.profiles_in_use),
                onClick = { if (others.isNotEmpty()) expanded = !expanded },
                selected = true,
                showChevron = false,
                leadingContent = { ProfileAvatar(running) },
                trailingContent =
                    if (others.isEmpty()) {
                        null
                    } else {
                        {
                            Icon(
                                imageVector = if (expanded) PebblifyIcons.ArrowDropUp else PebblifyIcons.ArrowDropDown,
                                contentDescription =
                                    stringResource(
                                        if (expanded) R.string.profiles_hide_others else R.string.profiles_show_others,
                                    ),
                            )
                        }
                    },
                shape = flowRowGroupShape(index = 0, count = if (joined) profiles.size else 1),
            )
            AnimatedVisibility(
                visibleState = visibility,
                enter = expandVertically(sizeSpec) + fadeIn(fadeSpec),
                exit = shrinkVertically(sizeSpec) + fadeOut(fadeSpec),
            ) {
                Column(
                    modifier = Modifier.padding(top = PebbleSegmentedGap),
                    verticalArrangement = Arrangement.spacedBy(PebbleSegmentedGap),
                ) {
                    others.forEachIndexed { index, profile ->
                        PebbleTubeNavRow(
                            title = profile.displayName(context),
                            onClick = { onSwitch(profile.id) },
                            showChevron = false,
                            leadingContent = { ProfileAvatar(profile) },
                            shape = flowRowGroupShape(index = index + 1, count = profiles.size),
                        )
                    }
                }
            }
        }
    }
}
