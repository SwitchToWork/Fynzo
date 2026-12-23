package com.pebblify.youtube.ui.screens.settings.history

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ManageSearch
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.settings.SettingsPage
import com.pebblify.youtube.ui.components.settings.choice
import com.pebblify.youtube.ui.components.settings.nav
import com.pebblify.youtube.ui.components.settings.switch
import com.pebblify.youtube.ui.components.shared.PebbleAlertDialog
import com.pebblify.youtube.ui.components.shared.PebbleChoice
import com.pebblify.youtube.ui.components.shared.PebbleChoiceDialog
import com.pebblify.youtube.ui.screens.settings.index.HistoryIndex

private enum class HistoryDialog { MAX_SIZE, RETENTION, CLEAR }

private val HistorySizes = listOf(25, 50, 100, 200, 500)
private val RetentionPeriods =
    listOf(
        7 to R.string.period_one_week,
        30 to R.string.period_one_month,
        90 to R.string.period_three_months,
        180 to R.string.period_six_months,
        365 to R.string.period_one_year,
    )

/** Whether Flow keeps your watch history, what it remembers about your searches, and for how long. */
@Composable
internal fun HistorySettingsScreen(
    onBack: (() -> Unit)?,
    highlight: String?,
    viewModel: HistorySettingsViewModel = hiltViewModel(),
) {
    val historyEnabled by viewModel.historyEnabled.collectAsStateWithLifecycle()
    val maxSize by viewModel.maxSize.collectAsStateWithLifecycle()
    val autoDelete by viewModel.autoDelete.collectAsStateWithLifecycle()
    val retentionDays by viewModel.retentionDays.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<HistoryDialog?>(null) }

    val autoDeleteSummary =
        if (autoDelete) {
            pluralStringResource(R.plurals.delete_after_days_template, retentionDays, retentionDays)
        } else {
            stringResource(R.string.never_delete_automatically)
        }

    SettingsPage(
        title = stringResource(R.string.settings_history_title),
        onBack = onBack,
        highlight = highlight,
    ) {
        group(key = "history.watch", header = R.string.settings_section_watch_history) {
            switch(
                HistoryIndex.pauseWatchHistory,
                viewModel.watchHistoryPaused,
                viewModel::setWatchHistoryPaused,
                icon = Icons.Filled.PauseCircle,
            )
        }
        group(key = "history.search", header = R.string.search_history_title) {
            switch(HistoryIndex.save, historyEnabled, viewModel::setHistoryEnabled, icon = PebblifyIcons.RefreshClockwise)
            switch(
                HistoryIndex.suggestions,
                viewModel.suggestionsEnabled,
                viewModel::setSuggestionsEnabled,
                icon = Icons.AutoMirrored.Filled.TrendingUp,
            )
            choice(
                HistoryIndex.maxSize,
                onClick = { dialog = HistoryDialog.MAX_SIZE },
                enabled = historyEnabled,
                icon = PebblifyIcons.Storage,
            ) {
                pluralStringResource(R.plurals.currently_searches_template, maxSize, maxSize)
            }
        }
        group(key = "history.cleanup", header = R.string.auto_delete_history_title) {
            switch(
                HistoryIndex.autoDelete,
                autoDelete,
                viewModel::setAutoDelete,
                summary = autoDeleteSummary,
                icon = PebblifyIcons.AutoDelete,
            )
            if (autoDelete) {
                choice(HistoryIndex.retention, onClick = { dialog = HistoryDialog.RETENTION }, icon = PebblifyIcons.Clock) {
                    pluralStringResource(R.plurals.delete_older_than_template, retentionDays, retentionDays)
                }
            }
            nav(
                HistoryIndex.clear,
                icon = Icons.AutoMirrored.Filled.ManageSearch,
                showChevron = false,
                onClick = { dialog = HistoryDialog.CLEAR },
            )
        }
    }

    when (dialog) {
        HistoryDialog.MAX_SIZE -> {
            PebbleChoiceDialog(
                title = stringResource(R.string.max_history_size_title),
                description = stringResource(R.string.choose_history_size),
                options = HistorySizes.map { PebbleChoice(it, pluralStringResource(R.plurals.searches_count_template, it, it)) },
                selected = maxSize,
                onSelect = viewModel::setMaxSize,
                onDismiss = { dialog = null },
            )
        }

        HistoryDialog.RETENTION -> {
            PebbleChoiceDialog(
                title = stringResource(R.string.retention_period_title),
                description = stringResource(R.string.delete_searches_older_than),
                options = RetentionPeriods.map { (days, label) -> PebbleChoice(days, stringResource(label)) },
                selected = retentionDays,
                onSelect = viewModel::setRetentionDays,
                onDismiss = { dialog = null },
            )
        }

        HistoryDialog.CLEAR -> {
            PebbleAlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text(stringResource(R.string.clear_history_dialog_title)) },
                text = { Text(stringResource(R.string.clear_history_dialog_text)) },
                confirmButton = {
                    TextButton(onClick = {
                        viewModel.clear()
                        dialog = null
                    }) { Text(stringResource(R.string.clear), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.cancel)) } },
            )
        }

        null -> {
            Unit
        }
    }
}
