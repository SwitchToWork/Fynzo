package com.pebblify.youtube.ui.tv.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.youtube.R
import com.pebblify.youtube.data.account.OAuthStore
import com.pebblify.youtube.innertube.OAuthConfig
import com.pebblify.youtube.ui.screens.account.DeviceSignInViewModel
import com.pebblify.youtube.ui.screens.sync.QrCodeImage
import com.pebblify.youtube.ui.tv.components.TvScreenFrame
import kotlinx.coroutines.delay

/**
 * Signing in on a television.
 *
 * A TV has no browser worth opening, which is why Google's device flow exists: the app shows a code,
 * the reader approves it on a phone, and the token that comes back *is* the credential. This screen is
 * that flow, sized for a screen across the room — a QR code to scan, the code itself in the largest
 * type on the page, and one line telling the reader what to do next.
 *
 * It never stays silent. A build made without an OAuth client used to show a sign-in button that did
 * nothing at all; here the screen says there is no client, and takes one — pasted once, remembered on
 * the device.
 */
@Composable
fun TvSignInScreen(
    onClose: () -> Unit,
    onOpenWebSignIn: () -> Unit = {},
    viewModel: DeviceSignInViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var clientId by remember { mutableStateOf("") }
    var clientSecret by remember { mutableStateOf("") }
    var configured by remember { mutableStateOf(OAuthConfig.isConfigured) }
    val primary = remember { FocusRequester() }

    LaunchedEffect(configured, state.code) {
        if (configured) runCatching { primary.requestFocus() }
    }
    // Signed in: hold the confirmation long enough to be read, then go back to where they were.
    LaunchedEffect(state.signedIn) {
        if (state.signedIn) {
            delay(1_800)
            onClose()
        }
    }

    TvScreenFrame {
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .widthIn(max = 760.dp)
                .padding(horizontal = 56.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.account_sign_in),
                style = MaterialTheme.typography.headlineMedium,
            )

            // The phone's own path, offered first: Google's page in a WebView, then the session it
            // leaves behind. A TV remote is a poor keyboard, so the code stays underneath it.
            if (!state.signedIn && configured) {
                Button(
                    onClick = onOpenWebSignIn,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Sign in with Google") }
                Text(
                    text = "Opens Google's page on this screen. A remote is slow to type on — the code below is the same sign-in with a phone.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            when {
                state.signedIn -> {
                    Text(
                        text = "Signed in.",
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Text(
                        text = "This TV is now using your YouTube account.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    OutlinedButton(onClick = onClose) { Text("Done") }
                }

                !configured -> {
                    Text(
                        text =
                            "This build has no OAuth client, so YouTube cannot hand out a code. " +
                                "Create a TV client in Google Cloud, then paste its id and secret here once — " +
                                "they are kept on this device only.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = clientId,
                        onValueChange = { clientId = it },
                        label = { Text("Client id") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = clientSecret,
                        onValueChange = { clientSecret = it },
                        label = { Text("Client secret") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                if (clientId.isNotBlank() && clientSecret.isNotBlank()) {
                                    OAuthStore.save(context, clientId, clientSecret)
                                    configured = true
                                    viewModel.start()
                                }
                            },
                            modifier = Modifier.focusRequester(primary),
                        ) { Text("Save and get a code") }
                        OutlinedButton(onClick = onClose) { Text("Close") }
                    }
                }

                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        // The code as a QR: point a phone at it and Google's page opens with the code
                        // already in it. This is the closest a TV gets to a login page of its own.
                        if (state.code != null) {
                            QrCodeImage(
                                text = "${state.verificationUrl}?user_code=${state.code}",
                                modifier = Modifier
                                    .size(220.dp)
                                    .padding(4.dp),
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "On your phone, open",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = "youtube.com/activate",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "and enter this code",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            if (state.code != null) {
                                Text(
                                    text = state.code!!,
                                    style = MaterialTheme.typography.displayLarge.copy(fontFamily = FontFamily.Monospace),
                                )
                            }
                            if (state.status.isNotBlank()) {
                                Text(
                                    text = state.status,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { viewModel.start() },
                            modifier = Modifier.focusRequester(primary),
                            shape = RoundedCornerShape(12.dp),
                        ) { Text(if (state.code == null) "Get a code" else "New code") }
                        OutlinedButton(onClick = onClose) { Text("Close") }
                        if (!OAuthConfig.isFromBuild) {
                            OutlinedButton(
                                onClick = {
                                    OAuthStore.clear(context)
                                    configured = false
                                },
                            ) { Text("Forget the client") }
                        }
                    }
                }
            }
        }
    }
}
