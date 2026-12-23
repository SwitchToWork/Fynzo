package com.pebblify.youtube.ui.screens.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pebblify.youtube.data.account.AccountLibrary
import com.pebblify.youtube.data.local.HomeFeedCacheRepository
import com.pebblify.youtube.data.local.PlayerPreferences
import com.pebblify.youtube.innertube.DeviceSignIn
import com.pebblify.youtube.innertube.DeviceToken
import com.pebblify.youtube.innertube.PollResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** What the screen shows while the code is waiting to be approved. */
data class DeviceSignInState(
    val code: String? = null,
    val status: String = "",
    val verificationUrl: String = "https://www.youtube.com/activate",
    val signedIn: Boolean = false,
)

/**
 * The device-code sign-in: ask for a code, show it, poll until it is approved.
 *
 * Two things here are what make it a *sign-in* rather than a code that flashes past: the refresh token
 * is kept, so reopening the screen restores the account instead of asking for another code, and the
 * poll loop reads the endpoint's own answer — pending, slow down, expired, denied — instead of
 * treating every "not yet" as a failure.
 */
@HiltViewModel
class DeviceSignInViewModel
    @Inject
    constructor(
        private val preferences: PlayerPreferences,
        private val accountLibrary: AccountLibrary,
        private val homeFeedCache: HomeFeedCacheRepository,
        @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
    ) : ViewModel() {
        private val _state = MutableStateFlow(DeviceSignInState())
        val state: StateFlow<DeviceSignInState> = _state.asStateFlow()

        init {
            resume()
        }

        /** A stored refresh token first: a TV should come back signed in, not ask for a code again. */
        fun resume() {
            viewModelScope.launch {
                val refresh = preferences.youtubeRefreshToken.first()
                if (refresh.isNotBlank()) {
                    _state.value = _state.value.copy(status = "Restoring the account…")
                    val token = withContext(Dispatchers.IO) { DeviceSignIn.refresh(refresh) }
                    if (token != null) {
                        apply(token)
                        return@launch
                    }
                }
                start()
            }
        }

        /**
         * Runs the device-code flow. Called when the screen opens, and again after a client is pasted
         * or the reader asks for a new code, which is why it is a function rather than the body of
         * `init`.
         */
        fun start() {
            viewModelScope.launch {
                if (!DeviceSignIn.isConfigured) {
                    _state.value = DeviceSignInState(status = "No OAuth client on this device yet.")
                    return@launch
                }
                _state.value = DeviceSignInState(status = "Asking YouTube for a code…")
                val deviceId =
                    android.provider.Settings.Secure.getString(appContext.contentResolver, android.provider.Settings.Secure.ANDROID_ID)
                        ?: "pebbletube"
                val device =
                    withContext(Dispatchers.IO) { DeviceSignIn.requestCode(deviceId) }
                        ?: run {
                            _state.value = DeviceSignInState(status = "Could not reach YouTube. Check the connection and try again.")
                            return@launch
                        }
                _state.value =
                    DeviceSignInState(
                        code = device.userCode,
                        status = "Waiting for approval…",
                        verificationUrl = device.verificationUrl,
                    )
                // Poll until the code is approved or it expires. The interval is YouTube's, not ours:
                // asking faster is how a client gets rate-limited off the endpoint.
                var interval = device.intervalSeconds.toLong()
                val deadline = System.currentTimeMillis() + device.expiresInSeconds * 1000L
                while (System.currentTimeMillis() < deadline) {
                    delay(interval * 1000L)
                    when (val result = withContext(Dispatchers.IO) { DeviceSignIn.pollToken(device.deviceCode) }) {
                        is PollResult.Approved -> {
                            apply(result.token)
                            return@launch
                        }
                        PollResult.Pending -> Unit
                        PollResult.SlowDown -> {
                            interval += 5
                            _state.value = _state.value.copy(status = "Waiting for approval… (slow down)")
                        }
                        PollResult.Expired -> {
                            _state.value = _state.value.copy(code = null, status = "The code expired. Get a new one.")
                            return@launch
                        }
                        PollResult.Denied -> {
                            _state.value = _state.value.copy(code = null, status = "Sign-in was declined on the other device.")
                            return@launch
                        }
                    }
                }
                _state.value = _state.value.copy(code = null, status = "The code expired. Get a new one.")
            }
        }

        /** Stores the pair, turns the session on, and refreshes what the account changed. */
        private suspend fun apply(token: DeviceToken) {
            preferences.setYoutubeAccessToken(token.accessToken)
            token.refreshToken?.takeIf { it.isNotBlank() }?.let { preferences.setYoutubeRefreshToken(it) }
            YoutubeSession.apply(cookie = "", accessToken = token.accessToken)
            runCatching { homeFeedCache.clearAll() }
            withContext(Dispatchers.IO) { accountLibrary.sync(force = true) }
            _state.value = _state.value.copy(code = null, status = "Signed in.", signedIn = true)
        }
    }
