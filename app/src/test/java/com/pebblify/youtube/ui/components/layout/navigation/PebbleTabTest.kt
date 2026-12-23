package com.pebblify.youtube.ui.components.layout.navigation

import com.pebblify.youtube.data.local.DEFAULT_NAV_TAB_ORDER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PebbleTabTest {
    @Test
    fun hiddenHomeFallsBackToFirstVisibleDestination() {
        val visibility = NavigationVisibility(home = false, shorts = false, music = false)

        val resolved =
            resolveDefaultFlowTab(
                preferredId = PebbleTab.Home.id,
                order = listOf(0, 4, 3, 1, 2, 5, 6),
                visibility = visibility,
            )

        assertEquals(PebbleTab.Library, resolved)
        assertFalse(visibleFlowTabs(listOf(0, 4, 3), visibility).contains(PebbleTab.Home))
    }

    @Test
    fun reEnabledHomeRestoresAHomeDefault() {
        val resolved =
            resolveDefaultFlowTab(
                preferredId = PebbleTab.Home.id,
                order = listOf(3, 0, 4),
                visibility = NavigationVisibility(home = true),
            )

        assertEquals(PebbleTab.Home, resolved)
    }

    @Test
    fun tabsFollowTheSavedOrder() {
        val tabs =
            visibleFlowTabs(
                order = listOf(4, 3, 2, 1, 0),
                visibility = NavigationVisibility(),
            )

        assertEquals(
            listOf(PebbleTab.Library, PebbleTab.Subscriptions, PebbleTab.Music, PebbleTab.Shorts, PebbleTab.Home),
            tabs,
        )
    }

    @Test
    fun aSavedOrderMissingNewerTabsAppendsThemInDefaultOrder() {
        val tabs =
            visibleFlowTabs(
                order = listOf(3, 0),
                visibility = NavigationVisibility(search = true, categories = true),
            )

        assertEquals(
            listOf(
                PebbleTab.Subscriptions,
                PebbleTab.Home,
                PebbleTab.Shorts,
                PebbleTab.Music,
                PebbleTab.Library,
                PebbleTab.Search,
                PebbleTab.Explore,
            ),
            tabs,
        )
    }

    @Test
    fun unknownPersistedIdsAreIgnored() {
        val tabs = visibleFlowTabs(order = listOf(42, 4, -1, 3), visibility = NavigationVisibility())

        assertEquals(PebbleTab.Library, tabs.first())
        assertEquals(tabs.distinct(), tabs)
    }

    @Test
    fun persistedIdsNeverChange() {
        assertEquals(DEFAULT_NAV_TAB_ORDER, PebbleTab.entries.map(PebbleTab::id))
        PebbleTab.entries.forEach { tab -> assertEquals(tab, PebbleTab.fromId(tab.id)) }
    }

    /**
     * Settings and Notifications live in the top bar of every root destination, which only works if
     * a root destination always exists. Subscriptions and Library are unconditional in
     * [visibleFlowTabs]; this pins that down so hiding tabs can never orphan those screens.
     */
    @Test
    fun everyVisibilityCombinationKeepsAnUnhideableRootDestination() {
        val orders =
            listOf(
                DEFAULT_NAV_TAB_ORDER,
                listOf(6, 5, 4, 3, 2, 1, 0),
                listOf(4, 3),
                emptyList(),
            )

        for (bits in 0 until 32) {
            val visibility =
                NavigationVisibility(
                    home = bits and 1 != 0,
                    shorts = bits and 2 != 0,
                    music = bits and 4 != 0,
                    search = bits and 8 != 0,
                    categories = bits and 16 != 0,
                )

            for (order in orders) {
                val visible = visibleFlowTabs(order, visibility)
                assertTrue(
                    "no unhideable root destination for $visibility / $order",
                    visible.contains(PebbleTab.Subscriptions) || visible.contains(PebbleTab.Library),
                )

                val resolved = resolveDefaultFlowTab(PebbleTab.Home.id, order, visibility)
                assertTrue(
                    "resolved default $resolved is not visible for $visibility / $order",
                    visible.contains(resolved),
                )
            }
        }
    }

    @Test
    fun theDownloadsTabIsOffUntilTurnedOn() {
        assertFalse(PebbleTab.Downloads in visibleFlowTabs(DEFAULT_NAV_TAB_ORDER, NavigationVisibility()))
        assertEquals(
            PebbleTab.Downloads,
            visibleFlowTabs(listOf(3, 0), NavigationVisibility(downloads = true)).last(),
        )
    }

    @Test
    fun theLocalMediaTabJoinsAnOldSavedOrderAtTheEndOnlyWhenTurnedOn() {
        val savedBeforeTheTab = listOf(7, 6, 5, 4, 3, 2, 1, 0)

        assertFalse(PebbleTab.LocalMedia in visibleFlowTabs(savedBeforeTheTab, NavigationVisibility()))
        assertEquals(
            PebbleTab.LocalMedia,
            visibleFlowTabs(savedBeforeTheTab, NavigationVisibility(localMedia = true)).last(),
        )
    }

    @Test
    fun topBarSearchHidesOnlyWhenAskedAndSearchIsATab() {
        val withSearch = listOf(PebbleTab.Home, PebbleTab.Subscriptions, PebbleTab.Search)
        val withoutSearch = listOf(PebbleTab.Home, PebbleTab.Subscriptions)

        assertFalse(topBarSearchVisible(withSearch, hide = true))
        assertTrue(topBarSearchVisible(withSearch, hide = false))
        assertTrue(topBarSearchVisible(withoutSearch, hide = true))
        assertTrue(topBarSearchVisible(withoutSearch, hide = false))
    }

    @Test
    fun aSearchTabBehindMoreStillHidesTheTopBarSearch() {
        val tabs = PebbleTab.entries.toList()
        val (shown, overflow) = splitTabsForOverflow(tabs, capacity = 5)

        assertFalse(PebbleTab.Search in shown)
        assertTrue(PebbleTab.Search in overflow)
        assertFalse(topBarSearchVisible(tabs, hide = true))
    }
}
