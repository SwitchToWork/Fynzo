package com.pebblify.youtube.ui.screens.account

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pebblify.youtube.data.local.PlayerPreferences
import com.pebblify.youtube.data.profile.ActiveProfile
import com.pebblify.youtube.innertube.AccountChannel
import com.pebblify.youtube.innertube.YouTube
import com.pebblify.youtube.innertube.models.AccountInfo
import com.pebblify.youtube.innertube.parseAccountChannels
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Keeps the signed-in session in one place: stored, and applied to the client. */
@HiltViewModel
class YoutubeLoginViewModel
    @Inject
    constructor(
        private val preferences: PlayerPreferences,
        private val accountLibrary: com.pebblify.youtube.data.account.AccountLibrary,
        private val homeFeedCache: com.pebblify.youtube.data.local.HomeFeedCacheRepository,
        @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
    ) : ViewModel() {
        /** True once a session with a signing secret (or access token) is stored. */
        val signedIn: StateFlow<Boolean> =
            combine(
                preferences.youtubeSessionCookie,
                preferences.youtubeAccessToken,
            ) { cookie, token ->
                YoutubeSession.isSignedIn(cookie) || token.isNotBlank()
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

        /**
         * What is actually stored, in one line. Without it, "signed in but no data" is a guess:
         * a cookie with no SAPISID and a cookie with one look the same from the outside.
         */
        val diagnostics: StateFlow<String> =
            combine(
                preferences.youtubeSessionCookie,
                preferences.youtubeDataSyncId,
                preferences.youtubeAuthUser,
            ) { cookie, dataSyncId, authUser ->
                val jar = com.pebblify.youtube.innertube.utils.parseCookieString(cookie)
                val hasSapisid = hasApiSid(cookie)
                val hasSid = !jar["SID"].isNullOrEmpty()
                val has3Psid = !jar["__Secure-3PSID"].isNullOrEmpty()
                val hasLoginInfo = !jar["LOGIN_INFO"].isNullOrEmpty()
                val channel = dataSyncId.substringBefore("||").ifBlank { "none" }
                val clientCookie = YouTube.cookie
                val browse = YouTube.useLoginForBrowse
                // The cookie diagnostics are read by nothing the reader needs, and the line showed
                // up under the profile in the switcher. Kept in the log instead.
                Log.i(
                    "YoutubeLogin",
                    "session: cookie ${cookie.length} · sapisid=$hasSapisid sid=$hasSid 3psid=$has3Psid " +
                        "login=$hasLoginInfo channel=$channel u/$authUser client=${clientCookie?.length ?: 0} browse=$browse",
                )
                ""
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

        private val _accountInfo = MutableStateFlow<AccountInfo?>(null)
        val accountInfo: StateFlow<AccountInfo?> = _accountInfo.asStateFlow()

        private val _statusMessage = MutableStateFlow<String?>(null)
        val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

        private val importScope =
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)

        init {
            // Apply whatever was saved last run before the first request goes out.
            viewModelScope.launch {
                val profileSession =
                    runCatching {
                        val running = ActiveProfile.get(appContext)
                        ActiveProfile.registry(appContext).youtubeSessionOf(running.id)
                    }.getOrNull()
                if (profileSession?.hasYoutubeSession == true) {
                    YoutubeSession.apply(
                        cookie = profileSession.youtubeCookie,
                        dataSyncId = profileSession.youtubeDataSyncId,
                        authUser = profileSession.youtubeAuthUser.ifBlank { "0" },
                        pageId = profileSession.youtubePageId,
                    )
                    importAccountSubscriptions(force = false)
                    // The picture belongs to the account, so it goes on the running profile —
                    // that is what the avatar circle reads.
                    // The name belongs to the account too: without this the profile sheet said
                    // "Default" while the account page showed the real name.
                    runCatching {
                        com.pebblify.youtube.innertube.YouTube.accountInfo().getOrNull()?.let { info ->
                            if (info.name.isNotBlank()) {
                                val running = com.pebblify.youtube.data.profile.ActiveProfile.get(appContext)
                                com.pebblify.youtube.data.profile.ActiveProfile
                                    .registry(appContext)
                                    .setYoutubeName(running.id, info.name)
                            }
                        }
                    }
                    runCatching {
                        preferences.youtubeAvatar.collect { url ->
                            if (url.isNotBlank()) {
                                val running = com.pebblify.youtube.data.profile.ActiveProfile.get(appContext)
                                com.pebblify.youtube.data.profile.ActiveProfile
                                    .registry(appContext)
                                    .setYoutubeAvatar(running.id, url)
                            }
                        }
                    }
                    loadChannels()
                    return@launch
                }

                val accessToken = preferences.youtubeAccessToken.first()
                combine(
                    preferences.youtubeSessionCookie,
                    preferences.youtubeDataSyncId,
                    preferences.youtubeAuthUser,
                ) { cookie, dataSyncId, authUser -> Triple(cookie, dataSyncId, authUser) }
                    .collect { (cookie, dataSyncId, authUser) ->
                        val effectiveToken = if (cookie.isBlank()) accessToken else ""
                        YoutubeSession.apply(
                            cookie = cookie,
                            dataSyncId = dataSyncId,
                            authUser = authUser,
                            accessToken = effectiveToken,
                        )
                        if (YoutubeSession.isSignedIn(cookie) || effectiveToken.isNotBlank()) {
                            importAccountSubscriptions(force = false)
                    // The picture belongs to the account, so it goes on the running profile —
                    // that is what the avatar circle reads.
                    runCatching {
                        preferences.youtubeAvatar.collect { url ->
                            if (url.isNotBlank()) {
                                val running = com.pebblify.youtube.data.profile.ActiveProfile.get(appContext)
                                com.pebblify.youtube.data.profile.ActiveProfile
                                    .registry(appContext)
                                    .setYoutubeAvatar(running.id, url)
                            }
                        }
                    }
                            loadChannels()
                        } else {
                            _accountInfo.value = null
                            _channels.value = emptyList()
                        }
                    }
            }
        }

        fun importAccountSubscriptions(force: Boolean = false) {
            importScope.launch {
                val synced = accountLibrary.sync(force = force)
                android.util.Log.w("PebbleAuth", "account sync: channels and uploads imported=$synced")
            }
        }

        /** Applies the stored session again — what the profile sheet's button does. */
        fun applyStoredSession() {
            viewModelScope.launch {
                val cookie = preferences.youtubeSessionCookie.first()
                val token = preferences.youtubeAccessToken.first()
                YoutubeSession.apply(
                    cookie = cookie,
                    dataSyncId = preferences.youtubeDataSyncId.first(),
                    authUser = preferences.youtubeAuthUser.first(),
                    accessToken = if (cookie.isBlank()) token else "",
                )
                importAccountSubscriptions(force = true)
            }
        }

        /** The channels the current session carries, as YouTube reports them. */
        private val _channels = MutableStateFlow<List<AccountChannel>>(emptyList())
        val channels: StateFlow<List<AccountChannel>> = _channels.asStateFlow()

        fun loadChannels() {
            if (!accountLibrary.hasSession()) return
            viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                YouTube.accountInfo()
                    .onSuccess { info ->
                        _accountInfo.value = info
                        _statusMessage.value = null
                    }
                    .onFailure { err ->
                        android.util.Log.w("PebbleAuth", "accountInfo failed: ${err.message}")
                        _statusMessage.value = "Account info error: ${err.message ?: err::class.simpleName}"
                    }
                runCatching { parseAccountChannels(YouTube.accountSwitcher()) }
                    .onSuccess { _channels.value = it }
                    .onFailure { err -> android.util.Log.w("PebbleAuth", "accountSwitcher failed: ${err.message}") }
            }
        }

        /** Acts as [channel] from here on, and remembers the choice. */
        fun selectChannel(channel: AccountChannel) {
            viewModelScope.launch {
                val cookie = preferences.youtubeSessionCookie.first()
                val authUser = preferences.youtubeAuthUser.first()
                val dataSyncId = channel.dataSyncId.orEmpty()
                val pageId = channel.pageId.orEmpty()
                preferences.setYoutubeDataSyncId(dataSyncId)
                YoutubeSession.apply(
                    cookie = cookie,
                    dataSyncId = dataSyncId,
                    authUser = authUser,
                    pageId = pageId,
                )
                runCatching {
                    val running = ActiveProfile.get(appContext)
                    ActiveProfile.registry(appContext).setYoutubeSession(
                        id = running.id,
                        cookie = cookie,
                        dataSyncId = dataSyncId,
                        authUser = authUser,
                        pageId = pageId,
                    )
                }
                _channels.value = _channels.value.map { it.copy(selected = it.dataSyncId == channel.dataSyncId) }
                runCatching { homeFeedCache.clearAll() }
                importAccountSubscriptions(force = true)
                loadChannels()
            }
        }

        fun saveSession(
            cookie: String,
            dataSyncId: String = "",
            authUser: String = "0",
            clientVersion: String = "",
            visitorData: String = "",
            pageId: String = "",
            onSaved: () -> Unit = {},
        ) {
            importScope.launch {
                val finished =
                    kotlinx.coroutines.withTimeoutOrNull(25_000) {
                // Do not override YouTube.clientVersionOverride globally with WebView's clientVersion:
                // Android WebView often lands on m.youtube.com (MWEB), whose version breaks WEB/WEB_REMIX.
                YouTube.clientVersionOverride = null
                YouTube.visitorData = visitorData.ifBlank { null }
                YoutubeSession.apply(
                    cookie = cookie,
                    dataSyncId = dataSyncId,
                    authUser = authUser,
                    accessToken = "",
                    pageId = pageId,
                )
                preferences.setYoutubeSessionCookie(cookie)
                preferences.setYoutubeDataSyncId(dataSyncId)
                preferences.setYoutubeAuthUser(authUser)
                runCatching {
                    val running = ActiveProfile.get(appContext)
                    ActiveProfile.registry(appContext).setYoutubeSession(
                        id = running.id,
                        cookie = cookie,
                        dataSyncId = dataSyncId,
                        authUser = authUser,
                        pageId = pageId,
                    )
                }
                runCatching { homeFeedCache.clearAll() }
                importAccountSubscriptions(force = true)
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    onSaved()
                }
                        true
                    }
                if (finished == null) {
                    android.util.Log.w("PebbleAuth", "sign-in timed out after 25s")
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { onSaved() }
                }
            }
        }

        fun signOut() {
            viewModelScope.launch {
                preferences.setYoutubeSessionCookie("")
                preferences.setYoutubeDataSyncId("")
                preferences.setYoutubeAuthUser("0")
                preferences.setYoutubeAccessToken("")
                runCatching {
                    val running = ActiveProfile.get(appContext)
                    ActiveProfile.registry(appContext).setYoutubeSession(
                        id = running.id,
                        cookie = "",
                        dataSyncId = "",
                        authUser = "",
                        pageId = "",
                    )
                }
                _accountInfo.value = null
                _channels.value = emptyList()
                YoutubeSession.apply("")
            }
        }
    }
