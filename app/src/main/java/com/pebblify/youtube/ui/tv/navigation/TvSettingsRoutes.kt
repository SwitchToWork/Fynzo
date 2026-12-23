package com.pebblify.youtube.ui.tv.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.pebblify.youtube.ui.components.settings.SettingsDestination
import com.pebblify.youtube.ui.components.settings.SettingsTarget
import com.pebblify.youtube.ui.screens.recap.RecapRoutes
import com.pebblify.youtube.ui.screens.recap.RecapScreen
import com.pebblify.youtube.ui.screens.recap.story.RecapStoryScreen
import com.pebblify.youtube.ui.screens.settings.SettingsHost
import com.pebblify.youtube.ui.screens.settings.SettingsHostOptions
import com.pebblify.youtube.ui.screens.settings.about.DonationsScreen
import com.pebblify.youtube.ui.screens.sync.SyncScreen
import com.pebblify.youtube.ui.screens.update.UPDATE_ROUTE
import com.pebblify.youtube.ui.screens.update.UpdateScreen
import com.pebblify.youtube.ui.tv.components.TvScreenFrame
import com.pebblify.youtube.ui.tv.screens.TvRemoteGuideScreen

/** Settings, hosted from the phone with TV's own Sync and remote guide pages, and the screens it opens. */
internal fun NavGraphBuilder.tvSettingsRoutes(navController: NavHostController) {
    composable(TV_SETTINGS_ROUTE) { TvSettings(start = null, navController = navController) }
    composable(
        route = TvRoutes.SETTINGS_PAGE,
        arguments = listOf(navArgument(TvRoutes.SETTINGS_PAGE_ARG) { type = NavType.StringType }),
    ) { entry ->
        TvSettings(start = SettingsTarget.decode(entry.arguments?.getString(TvRoutes.SETTINGS_PAGE_ARG)), navController = navController)
    }
    composable(TvRoutes.DONATIONS) {
        TvScreenFrame { DonationsScreen(onNavigateBack = { navController.popBackStack() }) }
    }
    composable(UPDATE_ROUTE) {
        TvScreenFrame { UpdateScreen(onClose = { navController.popBackStack() }) }
    }
    composable(
        route = RecapRoutes.STATS,
        arguments =
            listOf(
                navArgument(RecapRoutes.ARG_PERIOD) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        TvScreenFrame {
            RecapScreen(
                onBack = { navController.popBackStack() },
                onPlayStory = { period, source -> navController.navigate(RecapRoutes.story(period, source)) },
                startAt = RecapRoutes.decode(backStackEntry.arguments?.getString(RecapRoutes.ARG_PERIOD)),
            )
        }
    }
    composable(
        route = RecapRoutes.STORY,
        arguments =
            listOf(
                navArgument(RecapRoutes.ARG_PERIOD) { type = NavType.StringType },
                navArgument(RecapRoutes.ARG_SOURCE) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        val period = RecapRoutes.decode(backStackEntry.arguments?.getString(RecapRoutes.ARG_PERIOD))
        if (period == null) {
            LaunchedEffect(Unit) { navController.popBackStack() }
        } else {
            RecapStoryScreen(
                period = period,
                source = RecapRoutes.decodeSource(backStackEntry.arguments?.getString(RecapRoutes.ARG_SOURCE)),
                onClose = { navController.popBackStack() },
            )
        }
    }
}

@Composable
private fun TvSettings(
    start: SettingsTarget?,
    navController: NavHostController,
) {
    val options =
        remember {
            SettingsHostOptions(
                pages =
                    mapOf(
                        SettingsDestination.SYNC to { onBack -> SyncScreen(onBack = onBack, hostOnly = true) },
                        SettingsDestination.REMOTE_GUIDE to { onBack -> TvRemoteGuideScreen(onBack = onBack) },
                    ),
            )
        }
    TvScreenFrame {
        SettingsHost(
            start = start,
            onExit = { navController.popBackStack() },
            // Both of the account page's sign-in paths land on the TV's own device-code screen: the
            // phone's WebView flow has nothing to open here, and the no-op defaults were why the
            // button appeared to do nothing at all on a television.
            // Same split as the phone: "Sign in" is Google's page in a WebView, and the device-code
            // flow is the second entry. Both used to be no-ops here, which is why a TV showed nothing.
            onOpenSignIn = { navController.navigate(TvRoutes.SIGN_IN_WEB) },
            onOpenDeviceSignIn = { navController.navigate(TvRoutes.SIGN_IN) },
            onOpenDonations = { navController.navigate(TvRoutes.DONATIONS) },
            onOpenRecap = { navController.navigate(RecapRoutes.stats()) },
            onOpenUpdate = { navController.navigate(UPDATE_ROUTE) },
            options = options,
        )
    }
}
