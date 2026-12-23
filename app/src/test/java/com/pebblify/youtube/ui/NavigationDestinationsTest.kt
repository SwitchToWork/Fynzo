package com.pebblify.youtube.ui

import com.pebblify.youtube.ui.components.layout.navigation.PebbleTab
import com.pebblify.youtube.ui.components.layout.navigation.NavigationVisibility
import com.pebblify.youtube.ui.components.layout.navigation.visibleFlowTabs
import com.pebblify.youtube.ui.screens.update.UPDATE_ROUTE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationDestinationsTest {
    @Test
    fun tabRootsMapToTheirTab() {
        PebbleTab.entries.filter { it != PebbleTab.Shorts }.forEach { tab ->
            assertEquals(tab, flowTabForDestination(tab.route, shortsSourceArg = null))
        }
    }

    @Test
    fun onlyTheShortsFeedIsTheShortsTab() {
        assertEquals(PebbleTab.Shorts, flowTabForDestination(SHORTS_ROUTE_PATTERN, shortsSourceArg = null))
        assertEquals(PebbleTab.Shorts, flowTabForDestination(SHORTS_ROUTE_PATTERN, shortsSourceArg = "feed"))
        assertNull(flowTabForDestination(SHORTS_ROUTE_PATTERN, shortsSourceArg = "feed:dQw4w9WgXcQ"))
        assertNull(flowTabForDestination(SHORTS_ROUTE_PATTERN, shortsSourceArg = "saved:"))
    }

    @Test
    fun aVideoOpenedFromShortsPlaysOverTheFirstOtherTab() {
        assertEquals(PebbleTab.Music, exitTab(listOf(PebbleTab.Shorts, PebbleTab.Music, PebbleTab.Library), PebbleTab.Shorts))
        assertEquals(PebbleTab.Home, exitTab(listOf(PebbleTab.Home, PebbleTab.Shorts), PebbleTab.Shorts))
        assertEquals(PebbleTab.Home, exitTab(listOf(PebbleTab.Shorts), PebbleTab.Shorts))
        assertEquals(PebbleTab.Home, exitTab(emptyList(), PebbleTab.Shorts))
    }

    @Test
    fun backFromSearchAsTheOpeningTabLandsOnAVisibleTab() {
        val homeHidden =
            visibleFlowTabs(listOf(5, 0, 3, 4), NavigationVisibility(home = false, shorts = false, music = false, search = true))
        assertEquals(PebbleTab.Search, homeHidden.first())
        assertEquals(PebbleTab.Subscriptions, exitTab(homeHidden, PebbleTab.Search))
    }

    @Test
    fun detailScreensAreNotTabRoots() {
        listOf("settings", "settings/content", "playlists", "playlist/{playlistId}", "onboarding", null).forEach { route ->
            assertNull(flowTabForDestination(route, shortsSourceArg = null))
        }
    }

    @Test
    fun routesFromOutsideTheGraphResolveToTheirTab() {
        assertEquals(PebbleTab.Search, flowTabForRoute("search", downloadsTab = false))
        assertEquals(PebbleTab.Music, flowTabForRoute("music", downloadsTab = false))
        listOf("downloads", "history", "musicRecognize", "musicPlayer/abc", "settings").forEach { route ->
            assertNull(flowTabForRoute(route, downloadsTab = false))
        }
    }

    @Test
    fun theDownloadsPageOpensAsTheTabOnlyWhenTheBarHasIt() {
        assertEquals(PebbleTab.Downloads, flowTabForRoute("downloads", downloadsTab = true))
        assertNull(flowTabForRoute("downloads", downloadsTab = false))
        assertNull(flowTabForDestination("downloads", shortsSourceArg = null))
    }

    @Test
    fun theLocalMediaPageOpensAsTheTabOnlyWhenTheBarHasIt() {
        assertEquals(PebbleTab.LocalMedia, flowTabForRoute("localMedia", downloadsTab = false, localMediaTab = true))
        assertNull(flowTabForRoute("localMedia", downloadsTab = true, localMediaTab = false))
        assertEquals(PebbleTab.LocalMedia, flowTabForDestination("localMediaTab", shortsSourceArg = null))
        assertNull(flowTabForDestination("localMedia", shortsSourceArg = null))
    }

    @Test
    fun searchIsTheOnlyTabWithoutTheBar() {
        PebbleTab.entries.forEach { tab -> assertEquals(tab != PebbleTab.Search, tab.showsNavigationBar()) }
        assertFalse((null as PebbleTab?).showsNavigationBar())
        assertTrue(PebbleTab.Home.showsNavigationBar())
    }

    @Test
    fun theSwitchPutsTheBarOnSearchOnly() {
        PebbleTab.entries.forEach { tab -> assertTrue(tab.showsNavigationBar(onSearch = true)) }
        assertFalse((null as PebbleTab?).showsNavigationBar(onSearch = true))
    }

    @Test
    fun onlyChannelIdsAreBrowsedDirectly() {
        assertEquals("UCXuqSBlHAE6Xw-yeJA0Tunw", youtubeChannelBrowseId("UCXuqSBlHAE6Xw-yeJA0Tunw"))
        assertEquals("UCXuqSBlHAE6Xw-yeJA0Tunw", youtubeChannelBrowseId("https://m.youtube.com/channel/UCXuqSBlHAE6Xw-yeJA0Tunw?si=abc"))
        assertNull(youtubeChannelBrowseId("@LinusTechTips"))
        assertNull(youtubeChannelBrowseId("https://www.youtube.com/@LinusTechTips"))
        assertNull(youtubeChannelBrowseId("https://www.youtube.com/c/LinusTechTips"))
        assertNull(youtubeChannelBrowseId(" "))
    }

    @Test
    fun channelHandlesUseHandleUrls() {
        assertEquals("https://www.youtube.com/@flow", youtubeChannelUrl("@flow"))
        assertEquals("https://www.youtube.com/@flow", youtubeChannelUrl("flow"))
        assertEquals(
            "https://www.youtube.com/channel/UC123",
            youtubeChannelUrl("UC123"),
        )
    }

    @Test
    fun malformedHandleChannelUrlsAreRepaired() {
        assertEquals(
            "https://www.youtube.com/@flow",
            youtubeChannelUrl("https://youtube.com/channel/@flow"),
        )
        assertEquals(
            "https://www.youtube.com/@flow",
            youtubeChannelUrl("https://m.youtube.com/@flow/videos"),
        )
    }

    @Test
    fun channelRoutesEncodeCanonicalUrls() {
        assertEquals(
            "channel?url=https%3A%2F%2Fwww.youtube.com%2F%40flow",
            youtubeChannelRoute("@flow"),
        )
    }

    @Test
    fun aTabTappedOnSearchOpenedAsAPageLeavesSearchFirst() {
        PebbleTab.entries.filter { it != PebbleTab.Search }.forEach { tapped ->
            assertEquals(
                TabTap.LEAVE_SEARCH,
                tabTapAction(tapped, PebbleTab.Search, ownerTab = PebbleTab.Home, searchIsTab = false, startTab = PebbleTab.Home),
            )
        }
    }

    @Test
    fun withASearchTabInTheBarOtherTabsSwitchAndKeepItsResults() {
        assertEquals(
            TabTap.SWITCH,
            tabTapAction(PebbleTab.Music, PebbleTab.Search, ownerTab = PebbleTab.Search, searchIsTab = true, startTab = PebbleTab.Home),
        )
        assertEquals(
            TabTap.SCROLL_TO_TOP,
            tabTapAction(PebbleTab.Search, PebbleTab.Search, ownerTab = PebbleTab.Search, searchIsTab = true, startTab = PebbleTab.Home),
        )
    }

    @Test
    fun theStartTabLeavesTheSearchTabLikeBack() {
        assertEquals(
            TabTap.LEAVE_SEARCH,
            tabTapAction(PebbleTab.Home, PebbleTab.Search, ownerTab = PebbleTab.Search, searchIsTab = true, startTab = PebbleTab.Home),
        )
        assertEquals(
            TabTap.LEAVE_SEARCH,
            tabTapAction(PebbleTab.Music, PebbleTab.Search, ownerTab = PebbleTab.Search, searchIsTab = true, startTab = PebbleTab.Music),
        )
        assertEquals(
            TabTap.SCROLL_TO_TOP,
            tabTapAction(PebbleTab.Search, PebbleTab.Search, ownerTab = PebbleTab.Search, searchIsTab = true, startTab = PebbleTab.Search),
        )
    }

    @Test
    fun theTabAlreadyOnItsFirstScreenScrollsToTheTop() {
        assertEquals(
            TabTap.SCROLL_TO_TOP,
            tabTapAction(PebbleTab.Home, PebbleTab.Home, ownerTab = PebbleTab.Home, searchIsTab = false, startTab = PebbleTab.Home),
        )
        assertEquals(
            TabTap.SCROLL_TO_TOP,
            tabTapAction(PebbleTab.Music, PebbleTab.Music, ownerTab = PebbleTab.Music, searchIsTab = true, startTab = PebbleTab.Home),
        )
    }

    @Test
    fun theOwningTabOnAPageInsideItGoesBackToItsFirstScreen() {
        assertEquals(
            TabTap.POP_TO_ROOT,
            tabTapAction(PebbleTab.Home, currentTab = null, ownerTab = PebbleTab.Home, searchIsTab = false, startTab = PebbleTab.Home),
        )
        assertEquals(
            TabTap.SWITCH,
            tabTapAction(PebbleTab.Music, currentTab = null, ownerTab = PebbleTab.Home, searchIsTab = false, startTab = PebbleTab.Home),
        )
    }

    @Test
    fun anotherTabSwitches() {
        assertEquals(
            TabTap.SWITCH,
            tabTapAction(PebbleTab.Music, PebbleTab.Home, ownerTab = PebbleTab.Home, searchIsTab = false, startTab = PebbleTab.Home),
        )
    }

    @Test
    fun innerPagesKeepTheBarOnlyWhenAskedFor() {
        assertTrue(navigationBarShown(null, "channel?url={channelUrl}", onSearch = false, onInnerPages = true))
        assertTrue(navigationBarShown(null, MUSIC_ARTIST_ROUTE_PATTERN, onSearch = false, onInnerPages = true))
        assertFalse(navigationBarShown(null, "channel?url={channelUrl}", onSearch = false, onInnerPages = false))
    }

    @Test
    fun settingsPlayersAndFullScreenFlowsNeverGetTheBar() {
        listOf("settings?target={target}", EQUALIZER_ROUTE, UPDATE_ROUTE, MUSIC_PLAYER_ROUTE_PATTERN, "player/{videoId}", "onboarding")
            .forEach { route -> assertFalse(route, navigationBarShown(null, route, onSearch = true, onInnerPages = true)) }
    }

    @Test
    fun tabRootsAndSearchKeepTheirOwnRules() {
        assertTrue(navigationBarShown(PebbleTab.Home, "home", onSearch = false, onInnerPages = false))
        assertFalse(navigationBarShown(PebbleTab.Search, "search", onSearch = false, onInnerPages = true))
        assertTrue(navigationBarShown(PebbleTab.Search, "search", onSearch = true, onInnerPages = false))
    }

    @Test
    fun everySearchPageIsTheSearchTab() {
        assertEquals(
            PebbleTab.Search,
            flowTabForDestination(com.pebblify.youtube.ui.screens.search.SEARCH_ROUTE_PATTERN, shortsSourceArg = null),
        )
    }

    @Test
    fun aTabBroughtBackWithAPageOnTopStillOwnsIt() {
        val tabs = listOf(PebbleTab.Home, PebbleTab.Explore, PebbleTab.Music)
        val homeRoute = flowTabForDestination(PebbleTab.Home.route, null)
        val exploreRoute = flowTabForDestination(PebbleTab.Explore.route, null)
        val channel = flowTabForDestination("channel?url={channelUrl}", null)

        assertEquals(PebbleTab.Home, ownerTab(listOf(homeRoute, channel), tabs))
        assertEquals(PebbleTab.Explore, ownerTab(listOf(homeRoute, exploreRoute, channel), tabs))
        assertEquals(PebbleTab.Explore, ownerTab(listOf(homeRoute, exploreRoute, channel, channel), tabs))
    }

    @Test
    fun aSearchPageBelongsToTheTabUnderItUnlessSearchIsATab() {
        val stack = listOf(PebbleTab.Home, PebbleTab.Explore, PebbleTab.Search)

        assertEquals(PebbleTab.Explore, ownerTab(stack, listOf(PebbleTab.Home, PebbleTab.Explore)))
        assertEquals(PebbleTab.Search, ownerTab(stack, listOf(PebbleTab.Home, PebbleTab.Explore, PebbleTab.Search)))
    }

    @Test
    fun aStackWithNoVisibleTabHasNoOwner() {
        assertNull(ownerTab(listOf(null, PebbleTab.Home), listOf(PebbleTab.Music)))
    }

    @Test
    fun onlyATabsOwnFirstScreenIsLit() {
        val tabs = listOf(PebbleTab.Home, PebbleTab.Explore)

        assertEquals(PebbleTab.Home, highlightedTab(PebbleTab.Home, tabs))
        assertNull(highlightedTab(currentTab = null, tabs))
        assertNull(highlightedTab(PebbleTab.Search, tabs))
    }

    @Test
    fun tappingTheOwnerOnARestoredPageGoesToItsFirstScreen() {
        val owner = ownerTab(listOf(PebbleTab.Home, null), listOf(PebbleTab.Home, PebbleTab.Explore)) ?: PebbleTab.Home

        assertEquals(
            TabTap.POP_TO_ROOT,
            tabTapAction(PebbleTab.Home, currentTab = null, ownerTab = owner, searchIsTab = false, startTab = PebbleTab.Home),
        )
    }
}
