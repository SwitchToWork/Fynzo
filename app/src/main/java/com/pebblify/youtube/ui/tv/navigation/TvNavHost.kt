package com.pebblify.youtube.ui.tv.navigation

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.pebblify.youtube.R
import com.pebblify.youtube.data.model.Video
import com.pebblify.youtube.data.music.DownloadedTrack
import com.pebblify.youtube.data.music.model.toMusicTrack
import com.pebblify.youtube.data.music.model.toVideo
import com.pebblify.youtube.data.video.DownloadedVideo
import com.pebblify.youtube.player.queue.QueuePageSource
import com.pebblify.youtube.ui.components.layout.navigation.PebbleTab
import com.pebblify.youtube.ui.components.shared.MediaKind
import com.pebblify.youtube.ui.screens.channel.ChannelScreen
import com.pebblify.youtube.ui.screens.history.HistoryScreen
import com.pebblify.youtube.ui.screens.home.HomeViewModel
import com.pebblify.youtube.ui.screens.library.DownloadsScreen
import com.pebblify.youtube.ui.screens.music.MusicPlayerViewModel
import com.pebblify.youtube.ui.screens.playlists.PlaylistDetailScreen
import com.pebblify.youtube.ui.screens.playlists.PlaylistsScreen
import com.pebblify.youtube.ui.screens.search.SearchViewModel
import com.pebblify.youtube.ui.screens.subscriptions.SubscriptionsViewModel
import com.pebblify.youtube.ui.tv.components.TvScreenFrame
import com.pebblify.youtube.ui.tv.screens.TvHomeScreen
import com.pebblify.youtube.ui.tv.screens.TvLibraryScreen
import com.pebblify.youtube.ui.tv.screens.TvSearchScreen
import com.pebblify.youtube.ui.tv.screens.TvSignInScreen
import com.pebblify.youtube.ui.tv.screens.TvSubscriptionsScreen

/** Top-level TV navigation graph plus detail routes (channel, …). */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun TvNavHost(
    navController: NavHostController,
    startRoute: String,
    homeViewModel: HomeViewModel,
    musicPlayerViewModel: MusicPlayerViewModel,
    onPlayVideo: (Video) -> Unit,
    onPlayPlaylist: (videos: List<Video>, startIndex: Int, title: String, shuffle: Boolean, more: QueuePageSource?) -> Unit,
    onPlayVideoId: (String) -> Unit,
    onSelectRoot: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Activity scoped like the phone tabs, but created when their page first opens: Home alone is on screen at launch.
    val activity = LocalContext.current as ComponentActivity
    val openChannel: (String) -> Unit = { channelRef ->
        navController.navigate(TvRoutes.channel(channelRef))
    }
    val downloadsTitle = stringResource(R.string.library_downloads_label)
    val playDownloadedVideos: (List<DownloadedVideo>, Int) -> Unit = { videos, index ->
        onPlayPlaylist(videos.map { it.video }, index, downloadsTitle, false, null)
    }
    val playDownloadedMusic: (List<DownloadedTrack>, Int) -> Unit = { tracks, index ->
        val queue = tracks.map { it.track }
        musicPlayerViewModel.loadAndPlayTrack(queue[index], queue, downloadsTitle)
    }

    NavHost(
        navController = navController,
        startDestination = startRoute,
        modifier = modifier,
    ) {
        composable(TvRoutes.SIGN_IN) {
            TvSignInScreen(
                onClose = { navController.popBackStack() },
                onOpenWebSignIn = { navController.navigate(TvRoutes.SIGN_IN_WEB) },
            )
        }
        // Deliberately not inside TvScreenFrame: the login page is a WebView and wants every pixel,
        // the way it has all of them on a phone.
        composable(TvRoutes.SIGN_IN_WEB) {
            com.pebblify.youtube.ui.screens.account.YoutubeLoginScreen(onClose = { navController.popBackStack() })
        }
        composable(PebbleTab.Home.route) {
            TvHomeScreen(
                viewModel = homeViewModel,
                onVideoClick = onPlayVideo,
                onPlayPlaylist = { videos, title -> onPlayPlaylist(videos, 0, title, false, null) },
                onOpenLibrary = { onSelectRoot(PebbleTab.Library.route) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(PebbleTab.Subscriptions.route) {
            TvSubscriptionsScreen(
                viewModel = hiltViewModel<SubscriptionsViewModel>(activity),
                onVideoClick = onPlayVideo,
                onChannelClick = { channel -> openChannel(channel.url.ifBlank { channel.id }) },
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(PebbleTab.Search.route) {
            TvSearchScreen(
                viewModel = hiltViewModel<SearchViewModel>(activity),
                onVideoClick = onPlayVideo,
                onChannelClick = { channel -> openChannel(channel.url.ifBlank { channel.id }) },
                onPlaylistClick = { playlist -> navController.navigate(TvRoutes.playlist(playlist.id)) },
                onPlayTrack = musicPlayerViewModel::loadAndPlayTrack,
                onOpenAlbum = { navController.navigate(TvRoutes.musicCollection(it)) },
                onOpenArtist = { navController.navigate(TvRoutes.musicArtist(it)) },
                onOpenChannel = { openChannel(it) },
                onOpenMusicPlaylist = { navController.navigate(TvRoutes.musicCollection(it)) },
                onOpenMood = { navController.navigate(TvRoutes.musicBrowse(it)) },
                onOpenMoods = { navController.navigate(TvRoutes.MOODS) },
                onStartRadio = musicPlayerViewModel::startRadio,
                onPlayWatchPlaylist = musicPlayerViewModel::playWatchPlaylist,
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(PebbleTab.Library.route) {
            TvLibraryScreen(
                onVideoClick = onPlayVideo,
                onMusicClick = musicPlayerViewModel::loadAndPlayTrack,
                onOpenHistory = { navController.navigate(TvRoutes.HISTORY) },
                onOpenPlaylists = { kind -> navController.navigate(TvRoutes.playlists(kind)) },
                onOpenPlaylist = { navController.navigate(TvRoutes.playlist(it)) },
                onOpenMusicPlaylist = { navController.navigate(TvRoutes.musicCollection(it)) },
                onOpenDownloads = { navController.navigate(TvRoutes.DOWNLOADS) },
                onDownloadedVideoClick = playDownloadedVideos,
                onDownloadedMusicClick = playDownloadedMusic,
                modifier = Modifier.fillMaxSize(),
            )
        }
        composable(TvRoutes.DOWNLOADS) {
            TvScreenFrame {
                DownloadsScreen(
                    onBackClick = { navController.popBackStack() },
                    onVideoClick = playDownloadedVideos,
                    onMusicClick = playDownloadedMusic,
                    onOpenCollection = { summary ->
                        val id = summary.collection.id
                        navController.navigate(if (summary.collection.kind.isMusic) TvRoutes.musicCollection(id) else TvRoutes.playlist(id))
                    },
                    onHomeClick = { onSelectRoot(startRoute) },
                )
            }
        }
        composable(TvRoutes.HISTORY) {
            TvScreenFrame {
                HistoryScreen(
                    onVideoClick = { track -> onPlayVideo(track.toVideo()) },
                    onBackClick = { navController.popBackStack() },
                    onShortsQueue = {},
                    onMusicClick = { track, queue -> musicPlayerViewModel.loadAndPlayTrack(track, queue) },
                )
            }
        }
        composable(
            route = TvRoutes.PLAYLISTS,
            arguments =
                listOf(
                    navArgument(TvRoutes.PLAYLISTS_KIND_ARG) {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
        ) { entry ->
            val kind =
                entry.arguments?.getString(TvRoutes.PLAYLISTS_KIND_ARG)?.let { name ->
                    MediaKind.entries.firstOrNull {
                        it.name ==
                            name
                    }
                }
            TvScreenFrame {
                PlaylistsScreen(
                    fixedKind = kind,
                    onBackClick = { navController.popBackStack() },
                    onVideoPlaylistClick = { navController.navigate(TvRoutes.playlist(it.id)) },
                    onMusicPlaylistClick = { navController.navigate(TvRoutes.musicCollection(it.id)) },
                )
            }
        }
        composable(
            route = TvRoutes.CHANNEL,
            arguments =
                listOf(
                    navArgument(TvRoutes.CHANNEL_ARG) {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
        ) { entry ->
            val channelRef =
                entry.arguments
                    ?.getString(TvRoutes.CHANNEL_ARG)
                    ?.let { java.net.URLDecoder.decode(it, "UTF-8") }
                    .orEmpty()
            TvScreenFrame {
                ChannelScreen(
                    channelUrl = channelRef,
                    onVideoClick = onPlayVideo,
                    onChannelClick = openChannel,
                    onShortClick = { videoId, _ -> onPlayVideoId(videoId) },
                    onPlaylistClick = { navController.navigate(TvRoutes.playlist(it)) },
                    onBackClick = { navController.popBackStack() },
                    showShorts = false,
                )
            }
        }
        composable(
            route = TvRoutes.PLAYLIST,
            arguments = listOf(navArgument(TvRoutes.PLAYLIST_ARG) { type = NavType.StringType }),
        ) {
            TvScreenFrame {
                PlaylistDetailScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onPlayPlaylist = { videos, index, shuffle, title, more ->
                        val start = videos[index]
                        if (start.isMusic) {
                            val tracks = videos.filter { it.isMusic }.map { it.toMusicTrack() }
                            musicPlayerViewModel.loadAndPlayTrack(start.toMusicTrack(), tracks, title)
                        } else {
                            onPlayPlaylist(videos, index, title, shuffle, more)
                        }
                    },
                )
            }
        }
        tvMusicRoutes(
            navController = navController,
            musicPlayerViewModel = musicPlayerViewModel,
            onPlayVideo = onPlayVideo,
            onSelectRoot = onSelectRoot,
        )
        tvSettingsRoutes(navController = navController)
    }
}
