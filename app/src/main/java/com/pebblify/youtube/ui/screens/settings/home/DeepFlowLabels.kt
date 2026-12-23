package com.pebblify.youtube.ui.screens.settings.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.pebblify.youtube.R
import com.pebblify.youtube.data.local.DEEP_FLOW_NEVER_EXPIRES_HOURS

/** How long Deep Flow can stay on before it turns itself off. */
internal val DeepFlowDurations = listOf(DEEP_FLOW_NEVER_EXPIRES_HOURS, 1, 2, 4, 6, 8, 12, 24)

@Composable
internal fun deepFlowDurationLabel(hours: Int): String =
    when (hours) {
        DEEP_FLOW_NEVER_EXPIRES_HOURS -> stringResource(R.string.deep_pebble_duration_never)
        1 -> stringResource(R.string.deep_pebble_duration_1h)
        2 -> stringResource(R.string.deep_pebble_duration_2h)
        4 -> stringResource(R.string.deep_pebble_duration_4h)
        6 -> stringResource(R.string.deep_pebble_duration_6h)
        8 -> stringResource(R.string.deep_pebble_duration_8h)
        12 -> stringResource(R.string.deep_pebble_duration_12h)
        24 -> stringResource(R.string.deep_pebble_duration_24h)
        else -> pluralStringResource(R.plurals.deep_pebble_duration_hours, hours, hours)
    }
