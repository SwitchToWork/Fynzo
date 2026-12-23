package com.pebblify.youtube.ui.components.layout.topbar

import androidx.compose.foundation.layout.Box
import com.pebblify.youtube.ui.pebble.pebble
import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import com.pebblify.youtube.R

/**
 * Which screens show the app-shell actions ([PebbleGlobalActions]).
 *
 * [Auto] is the default and resolves from the bar's own shape: a bar with no back affordance is a
 * root destination, and every root destination must be able to reach Notifications and Settings.
 * A new root tab therefore cannot forget them — it would have to opt out with [None].
 */
enum class PebbleGlobalActionsMode {
    Auto,
    Always,
    None,
}

/**
 * The single top bar for every non-player screen.
 *
 * Pass [onBack] for a detail screen; leave it null for a root tab. See [PebbleTopBarDefaults] for why
 * the colours and window insets differ from the Material defaults.
 *
 * @param leading replaces the default back button — used by Home for its logo + wordmark. A bar
 *   with a [leading] slot is still treated as a root destination.
 * @param actions screen-specific actions. Keep this to two on a root destination; put the rest in
 *   [PebbleTopBarOverflow] so the title keeps its width.
 * @param crowded set by a root destination with two [actions]: its profile avatar holds Settings by
 *   default, so the bar ends with three global actions rather than four.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PebbleTubeTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    globalActions: PebbleGlobalActionsMode = PebbleGlobalActionsMode.Auto,
    windowInsets: WindowInsets = PebbleTopBarDefaults.WindowInsets,
    crowded: Boolean = false,
) {
    PebbleTubeTopBar(
        modifier = modifier,
        title = {
            // The arrow sat against the first letter. A little air separates the two without
            // putting a disc behind the arrow, which reads as a button among buttons.
            Box(modifier = Modifier.padding(start = 6.dp)) {
                PebbleTopBarTitle(title = title, subtitle = subtitle)
            }
        },
        onBack = onBack,
        leading = leading,
        actions = actions,
        globalActions = globalActions,
        windowInsets = windowInsets,
        crowded = crowded,
    )
}

/**
 * Slot-based overload for bars whose title is not plain text — a branded wordmark, a tab row, or an
 * inline field. Prefer the string overload; this exists so such screens still share the container,
 * colours, insets and global-action behaviour instead of hand-rolling a bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PebbleTubeTopBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    globalActions: PebbleGlobalActionsMode = PebbleGlobalActionsMode.Auto,
    windowInsets: WindowInsets = PebbleTopBarDefaults.WindowInsets,
    crowded: Boolean = false,
) {
    val showGlobalActions =
        when (globalActions) {
            PebbleGlobalActionsMode.Always -> true
            PebbleGlobalActionsMode.None -> false
            PebbleGlobalActionsMode.Auto -> onBack == null
        }

    TopAppBar(
        // A bar that sits flush on the content below it makes the page look pushed into the top of
        // the window. A few dp of air is the difference between a title and a lid.
        modifier = modifier.padding(bottom = PebbleTopBarDefaults.BarToContentSpacing),
        title = title,
        navigationIcon = {
            when {
                leading != null -> {
                    leading()
                }

                onBack != null -> {
                    // Bare on the page. A disc behind it made the arrow look like one button among
                    // several, when it is the one control that is not part of the content.
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = PebblifyIcons.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back),
                            tint = pebble.ink,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        },
        actions = {
            actions()
            if (showGlobalActions) {
                PebbleGlobalActionsRow(crowded)
            }
        },
        colors = PebbleTopBarDefaults.colors(),
        windowInsets = windowInsets,
    )
}

@Composable
private fun PebbleTopBarTitle(
    title: String,
    subtitle: String?,
) {
    // A page's name is set large, but the bar shares its width with up to four actions. A long name
    // at that size is an ellipsis — "Subscriptio…" — so the type steps down by length instead: the
    // name stays whole, and only the size gives way.
    val titleStyle = PebbleTopBarDefaults.titleStyleFor(title.length)

    if (subtitle == null) {
        Text(
            text = title,
            style = titleStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    } else {
        Column {
            Text(
                text = title,
                style = titleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = PebbleTopBarDefaults.subtitleStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
