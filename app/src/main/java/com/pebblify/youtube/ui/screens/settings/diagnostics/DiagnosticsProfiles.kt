package com.pebblify.youtube.ui.screens.settings.diagnostics

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.pebblify.youtube.R
import com.pebblify.youtube.data.profile.Profile
import com.pebblify.youtube.data.profile.ProfileRegistry
import com.pebblify.youtube.data.profile.ProfileRegistryState
import com.pebblify.youtube.data.profile.displayName
import com.pebblify.youtube.ui.components.profiles.ProfileAvatar
import com.pebblify.youtube.ui.components.settings.SettingsListScope
import com.pebblify.youtube.ui.components.shared.PebbleTubeNavRow

/** Debug builds only, until the Profiles screens arrive: add, switch to and delete profiles. Kept out of settings search. */
internal fun SettingsListScope.debugProfiles(
    state: ProfileRegistryState?,
    runningId: String,
    onAdd: () -> Unit,
    onAddCopy: () -> Unit,
    onPhoto: (Uri) -> Unit,
    onSwitch: (String) -> Unit,
    onDelete: (Profile) -> Unit,
) {
    if (state == null) return
    group(key = "diagnostics.profiles", header = R.string.diagnostics_profiles_section, footer = R.string.diagnostics_profiles_footer) {
        state.profiles.forEach { profile ->
            val running = profile.id == runningId
            row("diagnostics.profiles.${profile.id}") { shape ->
                PebbleTubeNavRow(
                    title = profile.displayName(LocalContext.current),
                    supportingText =
                        stringResource(
                            if (running) R.string.diagnostics_profile_running else R.string.diagnostics_profile_switch,
                        ),
                    onClick = { onSwitch(profile.id) },
                    enabled = !running,
                    showChevron = false,
                    shape = shape,
                    leadingContent = { ProfileAvatar(profile) },
                    trailingContent =
                        if (running || profile.id == state.defaultId) {
                            null
                        } else {
                            {
                                IconButton(onClick = { onDelete(profile) }) {
                                    Icon(PebblifyIcons.Trash, contentDescription = stringResource(R.string.diagnostics_profile_delete))
                                }
                            }
                        },
                )
            }
        }
        if (state.profiles.size < ProfileRegistry.MAX_PROFILES) {
            row("diagnostics.profiles.add") { shape ->
                PebbleTubeNavRow(
                    title = stringResource(R.string.diagnostics_profile_add),
                    onClick = onAdd,
                    leadingIcon = Icons.Filled.PersonAdd,
                    showChevron = false,
                    shape = shape,
                )
            }
            row("diagnostics.profiles.photo") { shape ->
                val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(onPhoto) }
                PebbleTubeNavRow(
                    title = stringResource(R.string.diagnostics_profile_photo),
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    leadingIcon = PebblifyIcons.AddAPhoto,
                    showChevron = false,
                    shape = shape,
                )
            }
            row("diagnostics.profiles.add_copy") { shape ->
                PebbleTubeNavRow(
                    title = stringResource(R.string.diagnostics_profile_add_copy),
                    supportingText = stringResource(R.string.diagnostics_profile_add_copy_summary),
                    onClick = onAddCopy,
                    leadingIcon = PebblifyIcons.ContentCopy,
                    showChevron = false,
                    shape = shape,
                )
            }
        }
    }
}
