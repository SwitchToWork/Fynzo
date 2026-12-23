package com.pebblify.youtube.ui.screens.settings.wellbeing

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.pebblify.youtube.R
import com.pebblify.youtube.data.wellbeing.DailyLimitPolicy
import com.pebblify.youtube.data.wellbeing.DailyLimitSettings
import com.pebblify.youtube.ui.components.settings.SettingsListScope
import com.pebblify.youtube.ui.components.settings.choice
import com.pebblify.youtube.ui.components.settings.switch
import com.pebblify.youtube.ui.components.shared.PebbleAlertDialog
import com.pebblify.youtube.ui.components.shared.PebbleChoice
import com.pebblify.youtube.ui.components.shared.PebbleChoiceDialog
import com.pebblify.youtube.ui.components.stats.spentTimeLabel
import com.pebblify.youtube.ui.screens.settings.index.WellbeingIndex

private const val MILLIS_PER_MINUTE = 60_000L

/** The daily limit switch, and while it is on, how long it allows and whether music counts. */
internal fun SettingsListScope.dailyLimitGroup(
    settings: DailyLimitSettings,
    onEnabledChange: (Boolean) -> Unit,
    onPickMinutes: () -> Unit,
    onChange: (DailyLimitSettings) -> Unit,
) {
    group(key = "wellbeing.daily_limit", footer = R.string.daily_limit_footer) {
        switch(WellbeingIndex.dailyLimit, settings.enabled, onEnabledChange, icon = Icons.Filled.HourglassBottom)
        if (settings.enabled) {
            choice(WellbeingIndex.dailyLimitTime, onClick = onPickMinutes, icon = Icons.Filled.Timelapse) {
                spentTimeLabel(settings.minutes * MILLIS_PER_MINUTE)
            }
            switch(
                WellbeingIndex.dailyLimitMusic,
                settings.countMusic,
                { onChange(settings.copy(countMusic = it)) },
                icon = PebblifyIcons.MusicNote,
            )
        }
    }
}

@Composable
internal fun DailyLimitMinutesDialog(
    selected: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    PebbleChoiceDialog(
        title = stringResource(R.string.daily_limit_time_title),
        description = stringResource(R.string.daily_limit_time_description),
        options = DailyLimitPolicy.minuteChoices.map { PebbleChoice(it, spentTimeLabel(it * MILLIS_PER_MINUTE)) },
        selected = selected,
        onSelect = onSelect,
        onDismiss = onDismiss,
        searchable = false,
    )
}

/** Holds a change to a limit already used up today until its wait has passed. */
@Composable
internal fun DailyLimitWaitDialog(
    pending: PendingLimitChange,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val secondsLeft = rememberSecondsUntil(pending.waitEndsAt)
    PebbleAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.daily_limit_wait_title)) },
        text = { Text(stringResource(R.string.daily_limit_wait_body)) },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = secondsLeft == 0) {
                Text(
                    if (secondsLeft == 0) {
                        stringResource(R.string.daily_limit_wait_confirm)
                    } else {
                        stringResource(R.string.daily_limit_wait_countdown, secondsLeft)
                    },
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
