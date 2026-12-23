package com.pebblify.youtube.ui.screens.settings.index

import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.settings.SettingAvailability
import com.pebblify.youtube.ui.components.settings.SettingEntry
import com.pebblify.youtube.ui.components.settings.SettingsDestination

/** Options that live directly on the settings list rather than on a page of their own. */
internal object HomeIndex {
    private val home = SettingsDestination.HOME

    /** Opens the YouTube account page. A page of its own, not a switch on this list. */
    val account =
        SettingEntry(
            key = "home.account",
            title = R.string.account_title,
            summary = R.string.account_sign_in_summary,
            section = R.string.settings_group_system,
            destination = home,
        )

    val persona =
        SettingEntry(
            key = "home.persona",
            title = R.string.taste_title,
            summary = R.string.taste_summary,
            section = R.string.settings_pebble_engine_header,
            destination = home,
        )
    val deepFlow =
        SettingEntry(
            key = "home.deep_flow",
            title = R.string.deep_pebble_mode_title,
            summary = R.string.deep_pebble_mode_subtitle,
            section = R.string.settings_pebble_engine_header,
            destination = home,
        )
    val deepFlowDuration =
        SettingEntry(
            key = "home.deep_flow_duration",
            title = R.string.deep_pebble_expire_duration_title,
            section = R.string.settings_pebble_engine_header,
            destination = home,
        )
    val deepFlowHistory =
        SettingEntry(
            key = "home.deep_flow_history",
            title = R.string.deep_pebble_save_history_title,
            summary = R.string.deep_pebble_save_history_subtitle,
            section = R.string.settings_pebble_engine_header,
            destination = home,
        )
    val deepFlowScrobble =
        SettingEntry(
            key = "home.deep_flow_scrobble",
            title = R.string.deep_pebble_scrobble_title,
            summary = R.string.deep_pebble_scrobble_subtitle,
            section = R.string.settings_pebble_engine_header,
            destination = home,
        )
    val deepFlowOnSearch =
        SettingEntry(
            key = "home.deep_flow_on_search",
            title = R.string.deep_pebble_on_search_title,
            summary = R.string.deep_pebble_on_search_subtitle,
            section = R.string.settings_pebble_engine_header,
            destination = home,
        )
    val checkForUpdates =
        SettingEntry(
            key = "home.updates",
            title = R.string.check_for_updates,
            summary = R.string.check_for_updates_subtitle,
            section = R.string.settings_header_about,
            destination = home,
            availability = SettingAvailability.GithubOnly,
        )
    /** The persona card is found through Your taste's own destination entry, not listed twice. */
    val all = listOf(deepFlow, deepFlowDuration, deepFlowHistory, deepFlowScrobble, deepFlowOnSearch, checkForUpdates)
}
