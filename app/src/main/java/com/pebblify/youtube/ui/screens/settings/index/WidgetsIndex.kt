package com.pebblify.youtube.ui.screens.settings.index

import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.settings.SettingEntry
import com.pebblify.youtube.ui.components.settings.SettingsDestination
import com.pebblify.youtube.widget.core.PebbleWidgetEntry
import com.pebblify.youtube.widget.core.PebbleWidgets

internal object WidgetsIndex {
    fun entryFor(widget: PebbleWidgetEntry) =
        SettingEntry(
            key = "widgets.${widget.id}",
            title = widget.label,
            summary = widget.description,
            section = R.string.settings_widgets_add_header,
            keywords = R.string.settings_keywords_widgets,
            destination = SettingsDestination.WIDGETS,
        )

    val all = PebbleWidgets.catalog.map(::entryFor)
}
