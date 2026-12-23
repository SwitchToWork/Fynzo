package com.pebblify.youtube.ui.screens.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pebblify.youtube.data.account.AccountLibrary
import com.pebblify.youtube.data.local.HomeFeedCacheRepository
import com.pebblify.youtube.data.local.PlayerPreferences
import com.pebblify.youtube.innertube.DeviceSignIn
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** What the screen shows while the code is waiting to be approved. */
data class DeviceSignInState(
    val code: String? = null,
    val status: String = "",
)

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
            start()
        }

        /**
         * Runs the device-code flow: ask for a code, show it, poll until it is approved.
         *
         * Called once when the screen is created and again after a client is pasted, which is why it
         * is a function rather than the body of `init`.
         */
        fun start() {
            viewModelScope.launch {
                _state.value = DeviceSignInState(status = "Asking YouTube for a code…")
                if (!DeviceSignIn.isConfigured) {
                    _state.value = DeviceSignInState(status = "No OAuth client on this device yet.")
                    return@launch
                }
                val device =
                    withContext(Dispatchers.IO) { DeviceSignIn.requestCode(android.provider.Settings.Secure.getString(appContext.contentResolver, android.provider.Settings.Secure.ANDROID_ID) ?: "pebbletube") }
                        ?: run {
                            _state.value = DeviceSignInState(status = "Could not reach YouTube.")
                            return@launch
                        }
                _state.value = DeviceSignInState(code = device.userCode, status = "Waiting for approval…")
                // Poll until the code is approved or it expires. The interval is YouTube's, not ours:
                // asking faster is how a client gets rate-limited off the endpoint.
                val deadline = System.currentTimeMillis() + device.expiresInSeconds * 1000L
                while (System.currentTimeMillis() < deadline) {
                    delay(device.intervalSeconds * 1000L)
                    val token = withContext(Dispatchers.IO) { DeviceSignIn.pollToken(device.deviceCode) }
                    if (token != null) {
                        preferences.setYoutubeAccessToken(token)
                        YoutubeSession.apply(cookie = "", accessToken = token)
                        runCatching { homeFeedCache.clearAll() }
                        withContext(Dispatchers.IO) { accountLibrary.sync(force = true) }
                        _state.value = _state.value.copy(status = "Signed in.")
                        return@launch
                    }
                }
                _state.value = _state.value.copy(status = "The code expired. Open this again for a new one.")
            }
        }
    }
