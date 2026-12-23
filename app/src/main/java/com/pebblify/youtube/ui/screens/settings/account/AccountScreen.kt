package com.pebblify.youtube.ui.screens.settings.account

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.settings.SettingsPage
import com.pebblify.youtube.ui.components.shared.PebbleTubeNavRow
import com.pebblify.youtube.ui.pebble.pebble
import com.pebblify.youtube.ui.screens.account.YoutubeLoginViewModel
import com.pebblify.youtube.ui.screens.account.hasApiSid

/**
 * The YouTube account: sign in through Google's own page, or paste a cookie header directly.
 *
 * Signing in is what turns the session cookie on. Without it the app browses as a guest, which is
 * how it has always worked.
 */
@Composable
internal fun AccountScreen(
    onBack: (() -> Unit)?,
    onSignIn: () -> Unit,
    onDeviceSignIn: () -> Unit = {},
    viewModel: YoutubeLoginViewModel = hiltViewModel(),
) {
    val signedIn by viewModel.signedIn.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()
    val channels by viewModel.channels.collectAsStateWithLifecycle()
    val accountInfo by viewModel.accountInfo.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()
    var showPasteCookieDialog by remember { mutableStateOf(false) }
    var pastedCookie by remember { mutableStateOf("") }
    var pasteError by remember { mutableStateOf<String?>(null) }

    // Load the account info and channels whenever signed in.
    LaunchedEffect(signedIn) {
        if (signedIn) viewModel.loadChannels()
    }
    val pal = pebble

    SettingsPage(
        title = stringResource(R.string.account_title),
        onBack = onBack,
    ) {
        item("account.body") {
            val infoLine =
                accountInfo?.let { info ->
                    listOfNotNull(
                        info.name.takeIf { it.isNotBlank() },
                        info.channelHandle?.takeIf { it.isNotBlank() },
                        info.email?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                }.orEmpty()
            val headerText =
                when {
                    signedIn && infoLine.isNotBlank() -> infoLine
                    signedIn -> stringResource(R.string.account_signed_in)
                    else -> stringResource(R.string.account_sign_in_summary)
                }
            val details =
                buildList {
                    add(headerText)
                    statusMessage?.takeIf { it.isNotBlank() }?.let { add(it) }
                    if (diagnostics.isNotBlank()) add(diagnostics)
                }.joinToString("\n\n")
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = androidx.compose.ui.Alignment.Top,
            ) {
                // An account page with nothing but text reads like an error report; the mark says
                // whose account this is before the words do.
                androidx.compose.material3.Icon(
                    imageVector = com.pebblify.youtube.ui.pebble.PebblifyIcons.Person,
                    contentDescription = null,
                    tint = if (signedIn) pal.accent else pal.muted,
                    modifier =
                        Modifier
                            .padding(end = 12.dp)
                            .size(24.dp),
                )
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.muted,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (channels.isNotEmpty()) {
            group(key = "account.channels", header = R.string.account_channels) {
                channels.forEach { channel ->
                    row("account.channel.${channel.dataSyncId ?: channel.name}") { shape ->
                        PebbleTubeNavRow(
                            title = channel.name,
                            supportingText = if (channel.selected) stringResource(R.string.account_channel_active) else null,
                            onClick = { viewModel.selectChannel(channel) },
                            showChevron = false,
                            shape = shape,
                        )
                    }
                }
            }
        }
        if (!signedIn) {
            group(key = "account.paste") {
                row("account.paste") { shape ->
                    OutlinedButton(
                        onClick = {
                            pastedCookie = ""
                            pasteError = null
                            showPasteCookieDialog = true
                        },
                        shape = shape,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Text("Paste YouTube cookie")
                    }
                }
            }
        } else {
            group(key = "account.sync") {
                row("account.sync") { shape ->
                    OutlinedButton(
                        onClick = {
                            viewModel.importAccountSubscriptions(force = true)
                            viewModel.loadChannels()
                        },
                        shape = shape,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        Text("Sync account data")
                    }
                }
            }
        }
        group(key = "account.actions") {
            row("account.action") { shape ->
                Button(
                    onClick = { if (signedIn) viewModel.signOut() else onSignIn() },
                    shape = shape,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Text(stringResource(if (signedIn) R.string.account_sign_out else R.string.account_sign_in))
                }
            }
        }
    }

    if (showPasteCookieDialog) {
        AlertDialog(
            onDismissRequest = { showPasteCookieDialog = false },
            title = { Text("Paste YouTube cookie") },
            text = {
                Column {
                    OutlinedTextField(
                        value = pastedCookie,
                        onValueChange = {
                            pastedCookie = it
                            pasteError = null
                        },
                        label = { Text("Cookie header (SAPISID / __Secure-3PAPISID)") },
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    pasteError?.let { err ->
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = pastedCookie.trim()
                        if (!hasApiSid(cleaned)) {
                            pasteError = "Cookie must include SAPISID, __Secure-1PAPISID, or __Secure-3PAPISID."
                        } else {
                            viewModel.saveSession(
                                cookie = cleaned,
                                onSaved = { showPasteCookieDialog = false },
                            )
                        }
                    },
                ) {
                    Text(stringResource(R.string.account_sign_in_use))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteCookieDialog = false }) {
                    Text(stringResource(R.string.account_sign_in_wait))
                }
            },
        )
    }
}
