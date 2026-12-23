package com.pebblify.youtube

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.compose.material3.ComposeMaterial3Flags
import androidx.compose.material3.ExperimentalMaterial3Api
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import dagger.hilt.android.HiltAndroidApp
import com.pebblify.youtube.applock.AppLock
import com.pebblify.youtube.data.account.AccountLibrary
import com.pebblify.youtube.data.contentfilter.MembersOnlyFilter
import com.pebblify.youtube.data.contentfilter.aislist.AiListRepository
import com.pebblify.youtube.data.local.PlayerPreferences
import com.pebblify.youtube.data.local.SubscriptionRepository
import com.pebblify.youtube.data.music.MusicCache
import com.pebblify.youtube.data.profile.ActiveProfile
import com.pebblify.youtube.data.profile.PendingSlice
import com.pebblify.youtube.data.profile.PostSwitchWork
import com.pebblify.youtube.data.profile.ProfileFiles
import com.pebblify.youtube.data.profile.ProfileSlices
import com.pebblify.youtube.data.profile.ProfileWebView
import com.pebblify.youtube.data.profile.ProfileWorkReconciler
import com.pebblify.youtube.data.recommendation.PebbleNeuroEngine
import com.pebblify.youtube.data.repository.YouTubePlaylistRepository
import com.pebblify.youtube.data.repository.YouTubeRepository
import com.pebblify.youtube.data.video.downloader.collection.PlaylistDownloadFollower
import com.pebblify.youtube.discord.DiscordPresenceRuntime
import com.pebblify.youtube.innertube.ChannelBrowseCache
import com.pebblify.youtube.innertube.InnerTubeBodyGate
import com.pebblify.youtube.innertube.YouTube
import com.pebblify.youtube.network.AppProxyManager
import com.pebblify.youtube.network.VpnStateMonitor
import com.pebblify.youtube.notification.AutoBackupWorker
import com.pebblify.youtube.notification.BackgroundCheckScheduler
import com.pebblify.youtube.notification.BreakReminderTimer
import com.pebblify.youtube.notification.DailyLimitGuard
import com.pebblify.youtube.notification.NotificationHelper
import com.pebblify.youtube.platform.memory.DeviceTier
import com.pebblify.youtube.platform.memory.HeapSampler
import com.pebblify.youtube.player.GlobalPlayerState
import com.pebblify.youtube.player.PlaybackShutdown
import com.pebblify.youtube.player.SleepTimerManager
import com.pebblify.youtube.player.stream.StreamClientChoice
import com.pebblify.youtube.sync2.service.LinkedCatchUp
import com.pebblify.youtube.sync2.service.LinkedForeground
import com.pebblify.youtube.sync2.service.LinkedProfiles
import com.pebblify.youtube.sync2.service.LinkedSync
import com.pebblify.youtube.sync2.service.syncAtStart
import com.pebblify.youtube.ui.screens.home.HomeFeedLanguageReset
import com.pebblify.youtube.utils.ActivityCreationBreadcrumbs
import com.pebblify.youtube.utils.AppLanguageManager
import com.pebblify.youtube.utils.PebbleCrashHandler
import com.pebblify.youtube.utils.NetworkState
import com.pebblify.youtube.utils.PerformanceDispatcher
import com.pebblify.youtube.utils.cipher.PipePipeNsigDecoder
import com.pebblify.youtube.utils.contentYouTubeLocale
import com.pebblify.youtube.utils.potoken.VisitorIdentityStore
import com.pebblify.youtube.utils.potoken.WebPoTokenSession
import com.pebblify.youtube.ui.pebble.PebbleIconWarmup
import com.pebblify.youtube.ui.screens.account.YoutubeSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import java.util.Locale
import javax.inject.Inject

@HiltAndroidApp
class PebbleApplication :
    Application(),
    SingletonImageLoader.Factory {
    @Inject
    lateinit var imageLoader: ImageLoader

    @Inject
    lateinit var okHttpClient: OkHttpClient

    @Inject
    lateinit var playlistRepository: YouTubePlaylistRepository

    @Inject
    lateinit var vpnStateMonitor: VpnStateMonitor

    @Inject
    lateinit var visitorIdentityStore: VisitorIdentityStore

    @Inject
    internal lateinit var homeFeedLanguageReset: HomeFeedLanguageReset

    @Inject
    lateinit var profileWorkReconciler: ProfileWorkReconciler

    @Inject
    lateinit var postSwitchWork: PostSwitchWork

    @Inject
    lateinit var profileSlices: dagger.Lazy<ProfileSlices>

    @Inject
    lateinit var linkedForeground: LinkedForeground

    @Inject
    lateinit var breakReminderTimer: BreakReminderTimer

    @Inject
    lateinit var dailyLimitGuard: DailyLimitGuard

    @Inject
    lateinit var appLock: AppLock

    @Inject
    lateinit var linkedProfiles: dagger.Lazy<LinkedProfiles>

    @Inject
    lateinit var linkedSync: dagger.Lazy<LinkedSync>

    @Inject
    lateinit var aiList: AiListRepository

    @Inject
    lateinit var membersOnlyFilter: MembersOnlyFilter

    @Inject
    lateinit var playlistDownloadFollower: PlaylistDownloadFollower

    @Inject
    lateinit var heapSampler: HeapSampler

    @Inject
    lateinit var accountLibrary: AccountLibrary

    @Inject
    lateinit var deviceTier: DeviceTier

    @Inject
    lateinit var youTubeRepository: dagger.Lazy<YouTubeRepository>

    override fun newImageLoader(context: PlatformContext): ImageLoader = imageLoader

    companion object {
        private const val TAG = "PebbleApplication"
        lateinit var appContext: Context
            private set
    }

    override fun attachBaseContext(base: Context) {
        ActiveProfile.attach(base)
        super.attachBaseContext(AppLanguageManager.wrapContext(base, AppLanguageManager.resolveLanguageTag(base)))
    }

    @OptIn(ExperimentalCoroutinesApi::class, ExperimentalMaterial3Api::class)
    override fun onCreate() {
        ProfileWebView.applySuffix(this)
        super.onCreate()
        // A client pasted on the sign-in screen is in place before anything asks whether sign-in is
        // configured, so the device-code flow is available on the first screen that needs it.
        com.pebblify.youtube.data.account.OAuthStore.load(this)
        // A sheet re-anchored mid-animation (a menu that became shorter than half the window) throws
        // AnchoredDraggableUninitializedException with this on; off, M3 places it a frame later (#2065).
        ComposeMaterial3Flags.isAnchoredDraggableComponentsStrictOffsetCheckEnabled = false
        appContext = applicationContext
        linkedForeground.install()
        breakReminderTimer.install()
        dailyLimitGuard.install()
        appLock.install()
        playlistDownloadFollower.install()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            // Left by the InnerTube HTTP cache of older builds; nothing writes to it any more.
            cacheDir.resolve("innertube_http_cache").deleteRecursively()
        }

        // Parse the chrome's glyphs now, off the frame thread, so the first screen does not pay for
        // them on the frame it appears on. See PebbleIconWarmup.
        PebbleIconWarmup.warm(CoroutineScope(SupervisorJob() + Dispatchers.Default))

        DiscordPresenceRuntime.initialize(this, okHttpClient)

        val playerPreferences = PlayerPreferences(this)

        // The Google session the reader signed in with last run, on the client before anything
        // asks YouTube a question. Without it every launch browsed as a guest until the account
        // screen was opened, which is why a signed-in install showed no account data.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { restoreYoutubeSession(playerPreferences) }

        // Install crash handler for real-time monitoring
        PebbleCrashHandler.install(this)
        registerActivityLifecycleCallbacks(ActivityCreationBreadcrumbs())
        heapSampler.install()
        YouTube.limitResponsesInFlight(InnerTubeBodyGate.permitsFor(deviceTier.isSmallHeap))
        if (deviceTier.isSmallHeap) YouTube.limitChannelBrowseChars(ChannelBrowseCache.SMALL_HEAP_MAX_CHARS)

        try {
            com.pebblify.youtube.utils.cipher.CipherDeobfuscator
                .initialize(this)
            Log.d(TAG, "CipherDeobfuscator initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize CipherDeobfuscator", e)
        }

        PipePipeNsigDecoder.initialize(this)

        // Initialize notification channels
        NotificationHelper.createNotificationChannels(this)
        Log.d(TAG, "Notification channels created")

        /*
        try {
            // Initialize YoutubeDL
            com.yausername.youtubedl_android.YoutubeDL.getInstance().init(this)
            Log.d(TAG, "YoutubeDL initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize YoutubeDL", e)
        }
         */

        PendingSlice.start(ProfileFiles.noBackupRoot(this), CoroutineScope(SupervisorJob() + Dispatchers.IO)) { file ->
            profileSlices.get().applyPending(file)
        }
        LinkedCatchUp.start(CoroutineScope(SupervisorJob() + Dispatchers.IO)) {
            PendingSlice.await()
            if (syncAtStart(linkedProfiles.get().catchingUp(), linkedSync.get().lastRunUnfinished())) linkedSync.get().syncNow()
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            PebbleNeuroEngine.getInstance(this@PebbleApplication).apply {
                aiListMatcher = aiList::currentMatcher
                hidesMembersOnly = membersOnlyFilter::current
            }
            launch { profileWorkReconciler.reconcile() }
            launch { AutoBackupWorker.keepScheduled(this@PebbleApplication) }
            launch { postSwitchWork.runIfSwitched() }
            BackgroundCheckScheduler.follow(this@PebbleApplication, playerPreferences)
        }
        SleepTimerManager.attachExitCallback { PlaybackShutdown.closeApp(this) }

        val warmups = StartupWarmups(this)
        warmups.startWithFirstActivity()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            playerPreferences.proxyConfig
                .distinctUntilChanged()
                .flatMapLatest { config ->
                    if (config.watchesVpn()) {
                        vpnStateMonitor.vpnActive().map { vpnActive -> config to vpnActive }
                    } else {
                        flowOf(config to false)
                    }
                }.collectLatest { (proxyConfig, vpnActive) ->
                    applyProxyConfig(proxyConfig, vpnActive)
                    warmups.onProxyApplied()
                }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            playerPreferences.meteredWifiAsMobile.distinctUntilChanged().collect(NetworkState::setMeteredWifiIsMobile)
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            playerPreferences.streamClient.distinctUntilChanged().collect(StreamClientChoice::set)
        }

        YouTube.onVisitorDataChanged = visitorIdentityStore::save
        WebPoTokenSession.bindIdentityStore(visitorIdentityStore)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                visitorIdentityStore.restore()?.let { restored ->
                    YouTube.visitorData = restored
                    Log.d(TAG, "visitorData restored")
                }
            } catch (e: Exception) {
                Log.w(TAG, "visitorData restore error: ${e.message}")
            }
            warmups.onIdentityRestored()
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            AppLanguageManager.appliedLanguage.filterNotNull().collect { tag ->
                if (playerPreferences.appLanguage.first() != tag) playerPreferences.setAppLanguage(tag)
            }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            combine(
                AppLanguageManager.appliedLanguage.filterNotNull(),
                playerPreferences.contentLanguage,
                playerPreferences.trendingRegion,
            ) { appLanguage, contentLanguage, region ->
                contentYouTubeLocale(appLanguage, contentLanguage, region, AppLanguageManager.deviceLocale(this@PebbleApplication))
            }.distinctUntilChanged().collectLatest { newLocale ->
                YouTube.locale = newLocale
                Log.d(TAG, "Dynamic YouTube Locale updated: gl=${newLocale.gl}, hl=${newLocale.hl}")
                homeFeedLanguageReset.onContentLanguage(newLocale.hl)
            }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val repository = SubscriptionRepository.getInstance(this@PebbleApplication)
                val youtubeRepository = YouTubeRepository.getInstance(playerPreferences)
                val repaired =
                    repository.repairVideoThumbnailSubscriptions { channelId ->
                        // Startup's own fetches hold the InnerTube connections for a while; nothing waits on this.
                        withTimeoutOrNull(20_000L) {
                            youtubeRepository.fetchChannelAvatarById(channelId)
                        }.orEmpty()
                    }
                if (repaired > 0) {
                    Log.i(TAG, "Repaired $repaired subscription thumbnails")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Subscription thumbnail repair failed: ${e.message}")
            }
        }
    }

    /**
     * Puts the stored session back on the client at start-up.
     *
     * A profile carries its own session, and a profile that has one wins: after a switch the
     * global store still holds the previous profile's account, and applying that would sign the
     * new profile in as the wrong one. The same order the sign-in screen's view model uses.
     */
    private suspend fun restoreYoutubeSession(preferences: PlayerPreferences) {
        val profileSession =
            runCatching {
                val running = ActiveProfile.get(this)
                ActiveProfile.registry(this).youtubeSessionOf(running.id)
            }.getOrNull()
        if (profileSession != null && profileSession.hasYoutubeSession) {
            YoutubeSession.apply(
                cookie = profileSession.youtubeCookie,
                dataSyncId = profileSession.youtubeDataSyncId,
                authUser = profileSession.youtubeAuthUser.ifBlank { "0" },
                pageId = profileSession.youtubePageId,
            )
            Log.d(TAG, "restored the profile's YouTube session")
        } else {
            runCatching {
                val cookie = preferences.youtubeSessionCookie.first()
                val token = if (cookie.isBlank()) preferences.youtubeAccessToken.first() else ""
                YoutubeSession.apply(
                    cookie = cookie,
                    dataSyncId = preferences.youtubeDataSyncId.first(),
                    authUser = preferences.youtubeAuthUser.first(),
                    accessToken = token,
                )
            }.onFailure { Log.w(TAG, "could not restore the YouTube session: ${it.message}") }
        }
        // The account's own channels and uploads, into the stores Subscriptions and Home read.
        // Signed out, sync() returns at once.
        runCatching { accountLibrary.sync() }.onFailure { Log.w(TAG, "account sync failed: ${it.message}") }
    }

    private fun applyProxyConfig(
        config: com.pebblify.youtube.network.AppProxyConfig,
        vpnActive: Boolean,
    ) {
        AppProxyManager.update(config, vpnActive)
        YouTube.proxy = AppProxyManager.currentProxy()
        YouTube.proxyAuth = AppProxyManager.currentHttpProxyAuthorizationHeader()
    }

    override fun onTerminate() {
        DiscordPresenceRuntime.shutdown()
        super.onTerminate()
        // Clean up performance dispatcher resources
        PerformanceDispatcher.shutdown()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        PebbleCrashHandler.recordPhase("memory", "PebbleApplication.onLowMemory")
        releaseVolatileMemory()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        PebbleCrashHandler.recordPhase("memory", "PebbleApplication.onTrimMemory level=$level")
        if (AppMemoryTrim.releasesRefetchableCaches(level)) {
            releaseRefetchableCaches()
        }
        if (AppMemoryTrim.releasesVolatileMemory(level)) {
            releaseVolatileMemory()
        }
        if (AppMemoryTrim.releasesChannelPages(level)) YouTube.trimMemory()
    }

    private fun releaseRefetchableCaches() {
        if (::youTubeRepository.isInitialized) {
            youTubeRepository.get().trimWatchCache(keepVideoId = GlobalPlayerState.currentVideo.value?.id)
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { MusicCache.clearAll() }
    }

    private fun releaseVolatileMemory() {
        if (::playlistRepository.isInitialized) playlistRepository.trimMemory()
        if (::youTubeRepository.isInitialized) {
            val repository = youTubeRepository.get()
            repository.trimWatchCache(keepVideoId = GlobalPlayerState.currentVideo.value?.id)
            repository.trimMetadataCaches()
        }
    }
}
