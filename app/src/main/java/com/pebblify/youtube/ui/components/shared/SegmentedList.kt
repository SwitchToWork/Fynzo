/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package com.pebblify.youtube.ui.components.shared

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.ui.pebble.PebbleDim

/**
 * Vertical gap between the rows of a segmented track list.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val PebbleSegmentedGap: Dp = ListItemDefaults.SegmentedGap

/**
 * Shape of row [index] in a segmented list of [count] rows: the outer rows carry the group's
 * rounded ends, the middle rows the small corners. The playing row keeps the group shape and is
 * told apart by its artwork colours instead.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun flowSegmentShape(
    index: Int,
    count: Int,
): Shape {
    // Pebble's group, not Material's: the first and last row of a group carry the card's own 28dp
    // corner and the rows between them square off to 6, so the group reads as one slab that has been
    // sliced rather than as a stack of separate lozenges. A single-row group is just a card.
    val card = PebbleDim.card.value
    val join = 6f
    return when {
        count <= 1 -> RoundedCornerShape(card.dp)
        index == 0 -> RoundedCornerShape(topStart = card.dp, topEnd = card.dp, bottomStart = join.dp, bottomEnd = join.dp)
        index == count - 1 -> RoundedCornerShape(topStart = join.dp, topEnd = join.dp, bottomStart = card.dp, bottomEnd = card.dp)
        else -> RoundedCornerShape(join.dp)
    }
}
