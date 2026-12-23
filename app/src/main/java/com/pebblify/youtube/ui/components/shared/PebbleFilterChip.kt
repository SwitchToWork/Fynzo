/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package com.pebblify.youtube.ui.components.shared

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.ui.pebble.PebbleDim
import com.pebblify.youtube.ui.pebble.PebbleType
import com.pebblify.youtube.ui.pebble.PebblifyIcons
import com.pebblify.youtube.ui.pebble.pebble

/**
 * The single filter chip for every surface: home feed chips, search filters, browse tabs,
 * library content filters.
 *
 * Pebble's chip is a pill on the page with no outline: unchosen it is the page's own chip
 * colour with ink on it, chosen it takes the accent's wash and the deeper accent for its
 * label. Selection therefore shows as a *fill*, which is the only thing the accent is
 * allowed to do in this language — and a chip keeps its width when picked, so the row does
 * not shuffle under the finger that just tapped it.
 */
@Composable
fun PebbleFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PebbleChip(label = label, selected = selected, onClick = onClick, modifier = modifier)
}

/**
 * A filter chip that opens a menu instead of toggling. [selected] marks that a non-default option is
 * active; the chevron tells it apart from a chip that toggles.
 */
@Composable
fun PebbleDropdownFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PebbleChip(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        trailing = {
            Icon(
                imageVector = PebblifyIcons.More,
                contentDescription = null,
                tint = if (selected) pebble.accentDeep else pebble.muted,
                modifier = Modifier.size(15.dp),
            )
        },
    )
}

/** The chip itself: one pill, two states, and a trailing glyph for the variants that need one. */
@Composable
internal fun PebbleChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val pal = pebble
    val fill by animateColorAsState(if (selected) pal.soft else pal.chip, label = "chipFill")
    val ink by animateColorAsState(if (selected) pal.accentDeep else pal.ink, label = "chipInk")
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(PebbleDim.pill))
                .background(fill)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(horizontal = ChipSidePadding, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
    ) {
        Text(
            text = label,
            style = PebbleType.pill,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        trailing?.invoke()
    }
}

/**
 * Side padding inside a chip. 11dp rather than 15 so four chips — All, New to you, Recently
 * uploaded, Live — fit a phone's width without the last one losing its end.
 */
private val ChipSidePadding = 11.dp
