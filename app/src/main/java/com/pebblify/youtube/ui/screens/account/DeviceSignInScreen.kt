package com.pebblify.youtube.ui.screens.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.PebbleActionButton
import com.pebblify.youtube.ui.pebble.pebble

const val DEVICE_SIGN_IN_ROUTE = "device_sign_in"

/**
 * The television sign-in: a code to type at youtube.com/activate, and a wait for it to be approved.
 *
 * No WebView — the token arrives when the code is approved, so there is nothing to redirect to and
 * nothing to read out of a cookie jar.
 */
@Composable
fun DeviceSignInScreen(
    onClose: () -> Unit,
    viewModel: DeviceSignInViewModel = hiltViewModel(),
) {
    val pal = pebble
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.device_sign_in_title),
            style = MaterialTheme.typography.displaySmallEmphasized,
            color = pal.ink,
        )
        Text(
            text = stringResource(R.string.device_sign_in_body),
            style = MaterialTheme.typography.bodyLarge,
            color = pal.muted,
        )
        Text(
            text = state.code ?: stringResource(R.string.device_sign_in_waiting),
            style = MaterialTheme.typography.displayMedium,
            fontWeight = FontWeight.Bold,
            color = pal.accentDeep,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(pal.card).padding(24.dp),
        )
        Text(text = state.status, style = MaterialTheme.typography.bodyMedium, color = pal.muted)
        // The TV flow does not redirect: the code is typed at this address on another device. A
        // button saves the reader copying it out of the screen.
        val context = androidx.compose.ui.platform.LocalContext.current
        PebbleActionButton(
            text = stringResource(R.string.device_sign_in_open),
            onClick = {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://www.youtube.com/activate"),
                        ),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        PebbleActionButton(
            text = stringResource(R.string.device_sign_in_close),
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
