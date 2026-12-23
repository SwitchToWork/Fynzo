package com.pebblify.youtube.ui

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.Brush
import com.pebblify.youtube.ui.pebble.pebble
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.navigation.NamedNavArgument
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.pebblify.youtube.ui.components.shared.LocalPageAnimationScope

/**
 * A screen of the app graph. It paints the theme background behind its content, so while two
 * screens slide past each other neither shows through the other. Routes that leave on their first
 * frame use a bare `composable` instead.
 */
internal fun NavGraphBuilder.page(
    route: String,
    arguments: List<NamedNavArgument> = emptyList(),
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) {
    composable(route = route, arguments = arguments) { entry ->
        val scope = this
        // A Pebble page is a wash, not a flat fill: a touch lighter at the top, settling into the
        // page colour by the first card. It is the whole reason a card can be a flat slab with no
        // shadow and still read as sitting on something.
        val pal = pebble
        // Remembered: a page's wash does not change while the page is on screen, and rebuilding the
        // brush on every recomposition of the route wrapper is work the frame does not have.
        val wash = remember(pal.bgTop, pal.bg) { Brush.verticalGradient(listOf(pal.bgTop, pal.bg)) }
        Box(Modifier.fillMaxSize().background(wash)) {
            CompositionLocalProvider(LocalPageAnimationScope provides scope) { scope.content(entry) }
        }
    }
}
