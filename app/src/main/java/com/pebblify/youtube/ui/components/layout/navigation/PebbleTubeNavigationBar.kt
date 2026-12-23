package com.pebblify.youtube.ui.components.layout.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.data.local.NavBarLabels
import com.pebblify.youtube.ui.components.backdrop.backdrops.LayerBackdrop

internal const val MAX_BAR_TABS = 5

/**
 * The bottom navigation bar. Material allows at most five destinations in a bar, so a sixth and
 * seventh enabled tab move behind a "More" item.
 *
 * Pebble's own bar (see [PebbleNavBar]): one floating slab, one pill per tab, the chosen pill
 * filled with the accent's wash. The five-tab limit is kept because it is a fact about the width
 * of a phone, not a Material convention.
 */
@Composable
internal fun PebbleNavigationBar(
    tabs: List<PebbleTab>,
    selectedTab: PebbleTab?,
    onTabSelected: (PebbleTab) -> Unit,
    modifier: Modifier = Modifier,
    labels: NavBarLabels = NavBarLabels.ALWAYS,
    backdrop: LayerBackdrop? = null,
    glassFrozen: () -> Boolean = { false },
) {
    val (barTabs, overflowTabs) = splitTabsForOverflow(tabs, MAX_BAR_TABS)

    // Where the travelling pill has to sit, in slots: the More slot comes last when it is shown.
    val slotCount = barTabs.size + if (overflowTabs.isNotEmpty()) 1 else 0
    val selectedIndex =
        when {
            selectedTab != null && selectedTab in barTabs -> barTabs.indexOf(selectedTab)
            selectedTab != null && selectedTab in overflowTabs -> barTabs.size
            else -> -1
        }

    PebbleNavBar(
        modifier = modifier,
        selectedIndex = selectedIndex,
        slotCount = slotCount,
        backdrop = backdrop,
        glassFrozen = glassFrozen,
        // A drag that ends on a tab opens it; ending on "More" opens nothing, because the slot is a
        // menu rather than a destination.
        onScrubSelect = { index -> barTabs.getOrNull(index)?.let(onTabSelected) },
    ) { activeIndex ->
        barTabs.forEachIndexed { index, tab ->
            val selected = tab == selectedTab
            PebbleNavItem(
                icon = tab.icon(selected || index == activeIndex),
                name = stringResource(tab.labelRes),
                selected = selected,
                highlighted = index == activeIndex,
                onClick = { onTabSelected(tab) },
                showsLabel = labels.shows(selected),
            )
        }
        if (overflowTabs.isNotEmpty()) {
            PebbleOverflowBarItem(
                tabs = overflowTabs,
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
                showsLabel = labels.shows(selectedTab in overflowTabs),
                highlighted = activeIndex == barTabs.size,
            )
        }
    }
}

/** The "More" slot of a bottom bar, opening the tabs it had no room for. */
@Composable
internal fun RowScope.PebbleOverflowBarItem(
    tabs: List<PebbleTab>,
    selectedTab: PebbleTab?,
    onTabSelected: (PebbleTab) -> Unit,
    showsLabel: Boolean,
    modifier: Modifier = Modifier,
    highlighted: Boolean = selectedTab in tabs,
) {
    var expanded by remember { mutableStateOf(false) }
    val name = stringResource(R.string.nav_more)
    // One slot per bar item: the menu's popup anchor would otherwise count as another.
    Box(
        modifier =
            modifier
                .weight(if (selectedTab in tabs) 1.4f else 1f)
                .height(54.dp),
    ) {
        PebbleNavMoreItem(
            name = name,
            selected = selectedTab in tabs,
            onClick = { expanded = true },
            showsLabel = showsLabel,
            highlighted = highlighted,
        )
        PebbleTabOverflowMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            tabs = tabs,
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
        )
    }
}

/**
 * Whether a tab draws its name. Pebble's bar shows every label by default, because a row of glyphs
 * alone is a puzzle; the setting exists for the listener who wants the bar shorter.
 */
internal fun NavBarLabels.shows(selected: Boolean): Boolean =
    when (this) {
        NavBarLabels.ALWAYS -> true
        NavBarLabels.SELECTED -> selected
        NavBarLabels.NEVER -> false
    }
