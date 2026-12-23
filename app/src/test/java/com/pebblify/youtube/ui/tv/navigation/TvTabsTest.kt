package com.pebblify.youtube.ui.tv.navigation

import com.google.common.truth.Truth.assertThat
import com.pebblify.youtube.ui.components.layout.navigation.PebbleTab
import com.pebblify.youtube.ui.components.layout.navigation.NavigationVisibility
import org.junit.Test

class TvTabsTest {
    private val allOn = NavigationVisibility(home = true, shorts = true, music = true, search = true, categories = true)

    @Test
    fun `follows the user's order and leaves Shorts and Explore off`() {
        val order = listOf(PebbleTab.Library, PebbleTab.Shorts, PebbleTab.Music, PebbleTab.Explore, PebbleTab.Home).map(PebbleTab::id)

        val tabs = tvNavigation(order, defaultTabId = PebbleTab.Home.id, visibility = allOn).tabs

        assertThat(tabs.take(3)).containsExactly(PebbleTab.Library, PebbleTab.Music, PebbleTab.Home).inOrder()
        assertThat(tabs).containsNoneOf(PebbleTab.Shorts, PebbleTab.Explore)
    }

    @Test
    fun `always shows Search, which TV has nowhere else to put`() {
        val tabs = tvNavigation(emptyList(), PebbleTab.Home.id, NavigationVisibility(search = false)).tabs

        assertThat(tabs).contains(PebbleTab.Search)
    }

    @Test
    fun `hides the tabs the user hid`() {
        val tabs = tvNavigation(emptyList(), PebbleTab.Home.id, NavigationVisibility(home = false, music = false)).tabs

        assertThat(tabs).containsNoneOf(PebbleTab.Home, PebbleTab.Music)
    }

    @Test
    fun `opens on the user's default tab, or the first tab when TV leaves it off`() {
        assertThat(tvNavigation(emptyList(), PebbleTab.Library.id, allOn).startTab).isEqualTo(PebbleTab.Library)

        val fromShorts = tvNavigation(emptyList(), PebbleTab.Shorts.id, allOn)
        assertThat(fromShorts.startTab).isEqualTo(fromShorts.tabs.first())
    }

    @Test
    fun `roots are the tabs plus Settings`() {
        val navigation = tvNavigation(emptyList(), PebbleTab.Home.id, allOn)

        assertThat(navigation.rootRoutes).containsExactlyElementsIn(navigation.tabs.map(PebbleTab::route) + TV_SETTINGS_ROUTE)
    }

    private val navigation = TvNavigation(listOf(PebbleTab.Home, PebbleTab.Music, PebbleTab.Library), startTab = PebbleTab.Home)

    @Test
    fun `a root brought back with a page on top still owns the rail`() {
        val channel = "channel/{channelId}"

        assertThat(navigation.ownerRoot(listOf(null, PebbleTab.Home.route, PebbleTab.Music.route, channel))).isEqualTo(PebbleTab.Music.route)
        assertThat(navigation.ownerRoot(listOf(null, PebbleTab.Home.route, channel))).isEqualTo(PebbleTab.Home.route)
        assertThat(navigation.ownerRoot(listOf(PebbleTab.Home.route, TV_SETTINGS_ROUTE, "settings/page"))).isEqualTo(TV_SETTINGS_ROUTE)
    }

    @Test
    fun `a stack with no root belongs to the start tab`() {
        assertThat(navigation.ownerRoot(listOf(null, "channel/{channelId}"))).isEqualTo(PebbleTab.Home.route)
    }
}
