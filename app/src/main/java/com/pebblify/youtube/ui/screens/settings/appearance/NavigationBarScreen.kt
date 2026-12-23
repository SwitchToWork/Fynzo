package com.pebblify.youtube.ui.screens.settings.appearance

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.CallToAction
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.youtube.R
import com.pebblify.youtube.data.local.NavBarLabels
import com.pebblify.youtube.data.local.NavBarScroll
import com.pebblify.youtube.data.local.NavBarStyle
import com.pebblify.youtube.ui.components.layout.navigation.resolveDefaultFlowTab
import com.pebblify.youtube.ui.components.layout.navigation.visibleFlowTabs
import com.pebblify.youtube.ui.components.settings.SettingsPage
import com.pebblify.youtube.ui.components.settings.switch
import com.pebblify.youtube.ui.components.settings.toggleGroup
import com.pebblify.youtube.ui.components.shared.PebbleToggleOption
import com.pebblify.youtube.ui.screens.settings.index.NavigationBarIndex

/** Which tabs the navigation bar shows, in what order, and which one Flow opens on. */
@Composable
internal fun NavigationBarScreen(
    onBack: (() -> Unit)?,
    highlight: String?,
    viewModel: AppearanceViewModel = hiltViewModel(),
) {
    val visibility by viewModel.navigationVisibility.collectAsStateWithLifecycle()
    val shortsContent by viewModel.shortsContent.collectAsStateWithLifecycle()
    val hideOnScroll by viewModel.hideNavOnScroll.collectAsStateWithLifecycle()
    val labels by viewModel.navLabels.collectAsStateWithLifecycle()
    val style by viewModel.navStyle.collectAsStateWithLifecycle()
    val scrub by viewModel.navScrub.collectAsStateWithLifecycle()
    val iconPop by viewModel.navIconPop.collectAsStateWithLifecycle()
    val scroll by viewModel.navScroll.collectAsStateWithLifecycle()
    val miniBeside by viewModel.navMiniBeside.collectAsStateWithLifecycle()
    val searchShowsBar by viewModel.searchShowsNavBar.collectAsStateWithLifecycle()
    val hideTopSearch by viewModel.hideTopSearchWithTab.collectAsStateWithLifecycle()
    val innerPagesShowBar by viewModel.innerPagesShowNavBar.collectAsStateWithLifecycle()
    val order by viewModel.navTabOrder.collectAsStateWithLifecycle()
    val defaultIndex by viewModel.defaultNavTabIndex.collectAsStateWithLifecycle()

    val effectiveVisibility = visibility.copy(shorts = visibility.shorts && shortsContent)
    val visibleTabs = visibleFlowTabs(order, effectiveVisibility)
    val defaultTab = resolveDefaultFlowTab(defaultIndex, order, effectiveVisibility)
    val shortsHiddenSummary = stringResource(R.string.settings_shorts_tab_disabled_summary)
    val styleOptions =
        listOf(
            PebbleToggleOption(NavBarStyle.STANDARD, stringResource(R.string.settings_nav_style_standard)),
            PebbleToggleOption(NavBarStyle.FLOATING, stringResource(R.string.settings_nav_style_floating)),
        )
    val labelOptions =
        listOf(
            PebbleToggleOption(NavBarLabels.ALWAYS, stringResource(R.string.settings_nav_labels_always)),
            PebbleToggleOption(NavBarLabels.SELECTED, stringResource(R.string.settings_nav_labels_selected)),
            PebbleToggleOption(NavBarLabels.NEVER, stringResource(R.string.settings_nav_labels_never)),
        )

    val scrollOptions =
        listOf(
            PebbleToggleOption(NavBarScroll.HIDE, stringResource(R.string.settings_nav_scroll_hide)),
            PebbleToggleOption(NavBarScroll.SHRINK, stringResource(R.string.settings_nav_scroll_shrink)),
        )

    SettingsPage(
        title = stringResource(R.string.settings_navigation_bar_title),
        onBack = onBack,
        highlight = highlight,
    ) {
        group(key = "navigation_bar.style", header = R.string.settings_section_style) {
            toggleGroup(NavigationBarIndex.style, styleOptions, style, viewModel::setNavStyle)
            toggleGroup(NavigationBarIndex.labels, labelOptions, labels, viewModel::setNavLabels)
            if (style == NavBarStyle.FLOATING) {
                toggleGroup(
                    NavigationBarIndex.scroll,
                    scrollOptions,
                    scroll,
                    viewModel::setNavScroll,
                    enabled = hideOnScroll,
                )
                if (scroll == NavBarScroll.SHRINK) {
                    switch(
                        NavigationBarIndex.miniBeside,
                        miniBeside,
                        viewModel::setNavMiniBeside,
                        enabled = hideOnScroll,
                        icon = Icons.Filled.PictureInPictureAlt,
                    )
                }
                switch(NavigationBarIndex.scrub, scrub, viewModel::setNavScrub, icon = Icons.Filled.Swipe)
                switch(NavigationBarIndex.iconPop, iconPop, viewModel::setNavIconPop, icon = PebblifyIcons.Animation)
            }
        }
        group(key = "navigation_bar.tabs", header = R.string.settings_section_tabs) {
            switch(NavigationBarIndex.home, visibility.home, viewModel::setHomeTab, icon = PebblifyIcons.Home)
            switch(
                NavigationBarIndex.shorts,
                checked = visibility.shorts && shortsContent,
                onCheckedChange = viewModel::setShortsTab,
                enabled = shortsContent,
                summary = if (shortsContent) null else shortsHiddenSummary,
                icon = Icons.Filled.Slideshow,
            )
            switch(NavigationBarIndex.music, visibility.music, viewModel::setMusicTab, icon = PebblifyIcons.MusicNote)
            switch(NavigationBarIndex.search, visibility.search, viewModel::setSearchTab, icon = PebblifyIcons.Search)
            if (visibility.search) {
                switch(NavigationBarIndex.hideTopSearch, hideTopSearch, viewModel::setHideTopSearchWithTab, icon = Icons.Filled.SearchOff)
            }
            switch(NavigationBarIndex.explore, visibility.categories, viewModel::setExploreTab, icon = PebblifyIcons.Explore)
            switch(NavigationBarIndex.downloads, visibility.downloads, viewModel::setDownloadsTab, icon = PebblifyIcons.Download)
            switch(NavigationBarIndex.localMedia, visibility.localMedia, viewModel::setLocalMediaTab, icon = PebblifyIcons.Image)
            switch(NavigationBarIndex.hideOnScroll, hideOnScroll, viewModel::setHideNavOnScroll, icon = Icons.Filled.UnfoldLess)
            switch(NavigationBarIndex.showOnSearch, searchShowsBar, viewModel::setSearchShowsNavBar, icon = PebblifyIcons.CallToAction)
            switch(
                NavigationBarIndex.showOnOtherPages,
                innerPagesShowBar,
                viewModel::setInnerPagesShowNavBar,
                icon = Icons.Filled.WebAsset,
            )
        }
        group(
            key = NavigationBarIndex.order.key,
            header = R.string.settings_section_tab_order,
            footer = R.string.content_settings_nav_order_subtitle,
        ) {
            row("navigation_bar.order.list") { shape ->
                NavTabOrderList(
                    order = order,
                    enabledTabs = visibleTabs.toSet(),
                    defaultTab = defaultTab,
                    onOrderChanged = viewModel::setNavTabOrder,
                    onDefaultSelected = { viewModel.setDefaultNavTab(it.id) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                )
            }
        }
    }
}
