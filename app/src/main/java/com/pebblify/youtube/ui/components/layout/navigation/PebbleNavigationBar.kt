package com.pebblify.youtube.ui.components.layout.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.ui.components.backdrop.backdrops.LayerBackdrop
import com.pebblify.youtube.ui.pebble.PebbleDim
import com.pebblify.youtube.ui.pebble.PebbleType
import com.pebblify.youtube.ui.pebble.glassRim
import com.pebblify.youtube.ui.pebble.glassTint
import com.pebblify.youtube.ui.pebble.pebble
import com.pebblify.youtube.ui.pebble.pebbleGlass

/**
 * The app's primary navigation, in Pebble.
 *
 * One slab, floating a gutter above the system bar, and one pill per tab inside it.
 * The chosen tab is filled with the accent's wash; everything else is muted ink.
 * The fill belongs to the tab, not to an indicator that travels between them, so a
 * tab can never be wider than the slot it sits in.
 *
 * The slab is glass: the page behind it is recorded once and blurred under it, so
 * the feed keeps moving beneath the bar as you scroll.
 */
@Composable
internal fun PebbleNavBar(
    modifier: Modifier = Modifier,
    selectedIndex: Int = -1,
    slotCount: Int = 0,
    backdrop: LayerBackdrop? = null,
    glassFrozen: () -> Boolean = { false },
    onScrubSelect: (Int) -> Unit = {},
    content: @Composable RowScope.(activeIndex: Int) -> Unit,
) {
    val pal = pebble
    val shape = RoundedCornerShape(PebbleDim.pill)

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    ShortNavigationBarDefaults.windowInsets.only(
                        WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                    ),
                )
                .padding(horizontal = PebbleDim.gutter, vertical = 8.dp)
                .height(66.dp)
                .pebbleGlass(
                    backdrop = backdrop,
                    shape = shape,
                    tint = glassTint(pal),
                    border = glassRim(pal),
                    frozen = glassFrozen,
                )
                .padding(horizontal = 6.dp),
    ) {
        val density = LocalDensity.current
        val haptics = LocalHapticFeedback.current
        val widthPx = with(density) { maxWidth.toPx() }
        val slotWidth = if (slotCount > 0) widthPx / slotCount else widthPx

        // Scrubbing, the way Auris does it: the drag is measured as a distance travelled, not as a
        // position on the bar. Mapping the finger to a slot meant a drag could only ever reach the
        // tabs to one side of where it started — from the leftmost tab, dragging left did nothing at
        // all. A relative drag moves the selection by whole steps whichever way it goes, and needs
        // only about a third of a slot before it commits.
        var dragPx by remember { mutableFloatStateOf(0f) }
        var previewIndex by remember { mutableIntStateOf(-1) }
        var scrubbing by remember { mutableStateOf(false) }
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

        Row(
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(slotCount, slotWidth, selectedIndex, rtl) {
                        if (slotCount <= 0 || slotWidth <= 0f) return@pointerInput
                        val direction = if (rtl) -1f else 1f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragPx = 0f
                                previewIndex = selectedIndex.coerceIn(0, slotCount - 1)
                                scrubbing = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onHorizontalDrag = { change, delta ->
                                change.consume()
                                dragPx += delta * direction
                                val index =
                                    (selectedIndex + (dragPx / slotWidth).roundToInt())
                                        .coerceIn(0, slotCount - 1)
                                if (index != previewIndex) {
                                    previewIndex = index
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = {
                                val ratio = dragPx / slotWidth
                                val shift =
                                    when {
                                        ratio > SCRUB_THRESHOLD -> maxOf(1, ratio.roundToInt())
                                        ratio < -SCRUB_THRESHOLD -> minOf(-1, ratio.roundToInt())
                                        else -> 0
                                    }
                                val target = (selectedIndex + shift).coerceIn(0, slotCount - 1)
                                scrubbing = false
                                if (target != selectedIndex) onScrubSelect(target)
                            },
                            onDragCancel = { scrubbing = false },
                        )
                    },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SLOT_GAP),
        ) {
            content(if (scrubbing) previewIndex else selectedIndex)
        }
    }
}

/** The gap between tabs. The travelling pill is sized and offset from this, so it must be one value. */
private val SLOT_GAP = 2.dp

/** How far a drag must travel, in slots, before it counts as a step rather than a wobble. */
private const val SCRUB_THRESHOLD = 0.35f

/**
 * One tab.
 *
 * The chosen tab takes the wash and the deeper accent for its glyph and name. The
 * fill is this tab's own background, so it is exactly as wide as the tab and cannot
 * spill past the bar.
 */
@Composable
internal fun RowScope.PebbleNavItem(
    icon: ImageVector,
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    showsLabel: Boolean,
    modifier: Modifier = Modifier,
    highlighted: Boolean = selected,
) {
    val pal = pebble
    val active = selected || highlighted
    val fill by animateColorAsState(if (active) pal.soft else pal.card.copy(alpha = 0f), tween(160), label = "navFill")
    val tint by animateColorAsState(if (active) pal.accentDeep else pal.muted, tween(160), label = "navTint")

    Box(
        modifier =
            modifier
                .weight(1f)
                .height(54.dp)
                .clip(RoundedCornerShape(PebbleDim.pill))
                .background(fill)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = if (showsLabel) null else name,
                tint = tint,
                modifier = Modifier.size(23.dp),
            )
            if (showsLabel) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = name,
                    style = PebbleType.tab,
                    color = tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** The "More" slot: a tab that opens the ones the bar had no room for. */
@Composable
internal fun PebbleNavMoreItem(
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    showsLabel: Boolean,
    modifier: Modifier = Modifier,
    highlighted: Boolean = selected,
) {
    val pal = pebble
    val active = selected || highlighted
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(PebbleDim.pill))
                .background(if (active) pal.soft else pal.card.copy(alpha = 0f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "•••",
                style = PebbleType.pill,
                color = if (active) pal.accentDeep else pal.muted,
            )
            if (showsLabel) {
                Spacer(Modifier.height(1.dp))
                Text(text = name, style = PebbleType.tab, color = pal.muted, maxLines = 1)
            }
        }
    }
}
