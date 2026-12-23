package com.pebblify.youtube.ui.tv.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.pebblify.youtube.ui.tv.components.TvScreenFrame

/**
 * Signing in on a television, with a remote.
 *
 * A TV has no browser worth opening, which is why Google's device flow exists: the app shows a code,
 * the reader approves it on a phone, and the token that comes back is the credential. This screen is
 * that flow, sized for a screen across the room — the code is the biggest thing on it.
 *
 * The one thing it will not do is stay silent. A build made without an OAuth client used to show a
 * sign-in button that did nothing at all; here the screen says there is no client, and takes one:
 * paste it once and it is remembered on the device.
 */
@Composable
fun TvSignInScreen(
    onClose: () -> Unit,
    viewModel: DeviceSignInViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var clientId by remember { mutableStateOf("") }
    var clientSecret by remember { mutableStateOf("") }
    var configured by remember { mutableStateOf(OAuthConfig.isConfigured) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(configured) {
        if (configured) focus.requestFocus()
    }

    TvScreenFrame {
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .widthIn(max = 720.dp)
                .padding(horizontal = 48.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.account_sign_in),
                style = MaterialTheme.typography.headlineMedium,
            )

            if (!configured) {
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
                        modifier = Modifier.focusRequester(focus),
                    ) { Text("Save and get a code") }
                    OutlinedButton(onClick = onClose) { Text("Close") }
                }
            } else {
                if (state.code != null) {
                    Text(
                        text = state.code!!,
                        style = MaterialTheme.typography.displayMedium.copy(fontFamily = FontFamily.Monospace),
                    )
                    Text(
                        text = "Open youtube.com/activate on your phone and enter this code.",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                if (state.status.isNotBlank()) {
                    Text(text = state.status, style = MaterialTheme.typography.bodyMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { viewModel.start() },
                        modifier = Modifier.focusRequester(focus),
                    ) { Text(if (state.code == null) "Get a code" else "New code") }
                    OutlinedButton(onClick = onClose) { Text("Close") }
                }
                if (!OAuthConfig.isFromBuild) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            OAuthStore.clear(context)
                            configured = false
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Forget the client on this device") }
                }
            }
        }
    }
}
