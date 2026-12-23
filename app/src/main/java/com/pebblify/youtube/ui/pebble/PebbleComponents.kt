/**
 * Convx Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.pebblify.youtube.ui.pebble

import com.pebblify.youtube.ui.pebble.PebblifyIcons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import androidx.compose.runtime.compositionLocalOf

/**
 * Pebble's shapes and spacing, in one place.
 *
 * Pebble draws with three radii and nothing else: a card (28), an inset panel
 * inside a card (22), and a pill (fully round). Everything else — a chip, a
 * button, a switch, a nav bar — is a pill. There is no small corner, no square
 * corner, and no per-screen exception, which is why a page built from these
 * components lines up with one built later without either author measuring.
 */
object PebbleDim {
    val card = 28.dp
    val panel = 22.dp
    val tile = 18.dp
    val pill = 50.dp
    val gutter = 20.dp
    val cardPad = 18.dp
    val rowGap = 10.dp
    val groupGap = 14.dp
    /** Room a floating bar takes out of the page, so nothing ends up underneath it. */
    val navClearance = 96.dp
}

/**
 * Whether the playing bar draws as a waveform.
 *
 * A local rather than a settings read: the slider lives in sharedUi, which knows
 * nothing about the app's settings store — the app depends on it, not the other
 * way round. The app provides this from its own preference, the same way the
 * glass flag used to arrive.
 */
val LocalWavyProgress = compositionLocalOf { false }

/** The page: a wash from [PebblePal.bgTop] down to [PebblePal.bg], and everything else on top. */
@Composable
fun PebblePage(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val pal = pebble
    // One brush per palette, not one per frame: a gradient is an allocation, and
    // this page recomposes whenever anything on it does.
    val wash = remember(pal.bgTop, pal.bg) {
        Brush.verticalGradient(listOf(pal.bgTop, pal.bg, pal.bg))
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(wash),
    ) { content() }
}

/**
 * A page's head: the small line, the name, and up to two round buttons.
 *
 * The eyebrow is what makes a Pebble screen readable at a glance — "Battery
 * sensor" over "Temperature" says which of two similar pages you are on without
 * reading the number underneath. It is optional because a tab's own page does
 * not need one; a pushed page almost always does.
 */
@Composable
fun PebbleTopBar(
    title: String,
    modifier: Modifier = Modifier,
    eyebrow: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = PebbleDim.gutter, end = PebbleDim.gutter, top = 10.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            PebbleRoundButton(
                icon = PebblifyIcons.ArrowBackIosNew,
                description = "Back",
                onClick = onBack,
                iconSize = 16.dp,
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            if (eyebrow != null) {
                Text(
                    text = eyebrow,
                    style = PebbleType.eyebrow,
                    color = pebble.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = title,
                style = PebbleType.title,
                color = pebble.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), content = actions)
    }
}

/**
 * The circular button every Pebble page uses.
 *
 * It is a *white disc* with a soft shadow, not a tinted icon button: on a tinted
 * page a disc reads as a physical thing to press, and it keeps the icon legible
 * whatever colour the sleeve made the page. [filled] flips it to the accent for
 * the one primary action a page is allowed.
 */
@Composable
fun PebbleRoundButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
) {
    val pal = pebble
    val bg by animateColorAsState(if (filled) pal.accent else pal.card, tween(180), label = "roundBg")
    Box(
        modifier = modifier
            .size(size)
            .shadow(if (filled) 0.dp else 2.dp, CircleShape)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (filled) pal.onAccent else pal.ink,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** A flat slab. No shadow: the page's tint is what makes a card read as raised. */
@Composable
fun PebbleCard(
    modifier: Modifier = Modifier,
    radius: Dp = PebbleDim.card,
    color: Color = pebble.card,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radius),
        color = color,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) { Column(content = content) }
}

/** The group inside a card — a list of rows that belong together, on their own slightly different grey. */
@Composable
fun PebblePanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(PebbleDim.panel))
            .background(pebble.panel),
        content = content,
    )
}

/** The heading over a group. Sits outside the card, on the page, the way Pebble sets it. */
@Composable
fun PebbleSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = PebbleType.section,
            color = pebble.muted,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
}

/**
 * A card with a heading over it — the unit every Pebble settings page is built from.
 *
 * [header] sits on the page rather than inside the card, because a heading inside
 * the slab would have to share the slab's grey and lose the contrast that makes it
 * a heading. [footer] does the same underneath, for the sentence that explains the
 * group rather than belonging to it.
 */
@Composable
fun PebbleGroup(
    modifier: Modifier = Modifier,
    header: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        if (header != null) PebbleSectionLabel(header)
        PebbleCard { content() }
        if (footer != null) {
            Text(
                text = footer,
                style = PebbleType.caption,
                color = pebble.muted,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
            )
        }
    }
}

@Composable
fun PebbleDivider(modifier: Modifier = Modifier, startInset: Dp = 0.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .padding(start = startInset)
            .height(1.dp)
            .background(pebble.hair),
    )
}

/**
 * A segmented control, Pebble's way: one pill track, and the chosen segment filled.
 *
 * Pebble fills the segment with the accent and sets its label in the on-accent
 * colour, rather than floating a white thumb over a grey track. It is a heavier
 * read, which is the point — the control is a choice being *made*, not a toggle
 * sitting idle. [even] spreads the segments across the width; otherwise they hug
 * their labels.
 */
@Composable
fun PebbleSegmented(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    even: Boolean = true,
) {
    val pal = pebble
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(PebbleDim.pill))
            .background(pal.seg)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            val bg by animateColorAsState(if (on) pal.accent else Color.Transparent, tween(220), label = "segBg")
            val fg by animateColorAsState(if (on) pal.onAccent else pal.muted, tween(220), label = "segFg")
            Box(
                modifier = Modifier
                    .then(if (even) Modifier.weight(1f) else Modifier)
                    .clip(RoundedCornerShape(PebbleDim.pill))
                    .background(bg)
                    .clickable { onSelect(index) }
                    .padding(horizontal = if (even) 10.dp else 16.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = PebbleType.pill,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** A chip. [selected] fills it with the accent, which is how a filter says it is in force. */
@Composable
fun PebblePill(
    text: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val pal = pebble
    val bg by animateColorAsState(if (selected) pal.accent else pal.chip, tween(180), label = "pillBg")
    val fg by animateColorAsState(if (selected) pal.onAccent else pal.ink, tween(180), label = "pillFg")
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(PebbleDim.pill))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
        Text(text, style = PebbleType.pill, color = fg, maxLines = 1)
    }
}

/** Pebble's switch: accent track, white thumb, no border. */
@Composable
fun PebbleSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val pal = pebble
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = pal.accent,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = if (pal.dark) pal.hair else Color(0xFFDDE2D2),
            uncheckedBorderColor = Color.Transparent,
        ),
    )
}

/**
 * The alarm row Pebble uses everywhere: an icon, a name, a line explaining it, and a switch.
 *
 * The explanation is not optional decoration. A row that says "Low battery" and
 * nothing else leaves the listener guessing at the threshold, and the threshold
 * is the only thing they came to change. Where there is a value, it goes in the
 * subtitle, in the same sentence as the behaviour.
 */
@Composable
fun PebbleToggleRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val pal = pebble
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = PebbleDim.cardPad, vertical = 13.dp)
            .alpha(if (enabled) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = pal.ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = PebbleType.row, color = pal.ink)
            if (subtitle != null) {
                Text(subtitle, style = PebbleType.body, color = pal.muted)
            }
        }
        Spacer(Modifier.width(10.dp))
        PebbleSwitch(checked, onCheckedChange, enabled)
    }
}

/**
 * A tappable row: icon, name, optional second line, optional trailing content.
 *
 * This is the workhorse. Pebble has almost no bespoke list items — a song, a
 * setting, a source and a history entry are all this row with different trailing
 * content, which is why the app reads as one surface rather than four.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PebbleNavRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    chevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val pal = pebble
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = { onClick?.invoke() },
                        onLongClick = onLongClick,
                    )
                } else {
                    Modifier
                },
            )
            .padding(horizontal = PebbleDim.cardPad, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            leading != null -> {
                leading()
                Spacer(Modifier.width(14.dp))
            }
            icon != null -> {
                Icon(icon, null, tint = pal.ink, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(14.dp))
            }
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = PebbleType.row,
                color = pal.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = PebbleType.body,
                    color = pal.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
        if (chevron) {
            Spacer(Modifier.width(6.dp))
            Icon(PebblifyIcons.Chevron, null, tint = pal.muted, modifier = Modifier.size(20.dp))
        }
    }
}

/**
 * A number with its unit and its name — the small stat tile.
 *
 * The unit is set smaller and raised to sit against the number's shoulder, so
 * "7.6 W" reads as one value rather than two words. The name goes underneath in
 * muted ink, never beside the number.
 */
@Composable
fun PebbleStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    valueColor: Color = pebble.ink,
) {
    PebbleCard(modifier, radius = PebbleDim.panel) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 13.dp)) {
            Text(
                text = buildAnnotatedString {
                    append(value)
                    if (unit != null) {
                        withStyle(SpanStyle(fontSize = PebbleType.unit.fontSize, fontWeight = FontWeight.SemiBold)) {
                            append(unit)
                        }
                    }
                },
                style = PebbleType.stat,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(label, style = PebbleType.statLabel, color = pebble.muted, maxLines = 1)
        }
    }
}

/** The filled button at the foot of a sheet, and anywhere a page has one thing to press. */
@Composable
fun PebblePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val pal = pebble
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(PebbleDim.pill))
            .background(if (enabled) pal.accent else pal.hair)
            .clickable(enabled = enabled, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (enabled) pal.onAccent else pal.muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(9.dp))
        }
        Text(
            text = text,
            style = PebbleType.pill.copy(fontSize = 16.sp),
            color = if (enabled) pal.onAccent else pal.muted,
            maxLines = 1,
        )
    }
}

/** A round play/pause puck, for a shelf or a header. */
@Composable
fun PebblePlayButton(
    playing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
) {
    val pal = pebble
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(pal.accent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (playing) PebblifyIcons.Pause else PebblifyIcons.Play,
            contentDescription = if (playing) "Pause" else "Play",
            tint = pal.onAccent,
            modifier = Modifier.size(size * 0.42f),
        )
    }
}

/**
 * A search field, as a pill.
 *
 * No underline, no floating label, no container that grows: a grey pill with a
 * magnifier at the left and a clear button that only appears once there is
 * something to clear.
 */
@Composable
fun PebbleSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    onSubmit: (() -> Unit)? = null,
    onClear: (() -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val pal = pebble
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(PebbleDim.pill))
            .background(pal.chip)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        } else {
            Icon(PebblifyIcons.Search, null, tint = pal.muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(placeholder, style = PebbleType.body.copy(fontSize = PebbleType.row.fontSize), color = pal.muted)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = PebbleType.row.copy(color = pal.ink),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(pal.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit?.invoke() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(pal.hair)
                    .clickable { onClear?.invoke(); if (onClear == null) onValueChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Icon(PebblifyIcons.Close, "Clear", tint = pal.ink, modifier = Modifier.size(15.dp))
            }
        }
    }
}

/**
 * Artwork, square, with Pebble's corner.
 *
 * A sleeve that has not loaded yet is the panel colour rather than a spinner: a
 * grid of twelve spinners is a worse answer than a grid of quiet squares, and the
 * picture always arrives.
 */
@Composable
fun PebbleArt(
    url: String?,
    modifier: Modifier = Modifier,
    radius: Dp = PebbleDim.tile,
) {
    val pal = pebble
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(pal.panel),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            PebblifyIcons.MusicNote,
            null,
            tint = pal.muted.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxSize(0.32f),
        )
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(radius)),
            )
        }
    }
}

/**
 * A shelf card: square sleeve, a title, and one line of subtitle.
 *
 * Pebble never puts a card in a frame or a shadow; the sleeve's own corners are
 * the shape. The title is bold and clamped to one line, the subtitle is muted and
 * clamped to one line, so a row of five cards is a row of five equal heights
 * whatever the provider wrote.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PebbleTile(
    title: String,
    subtitle: String,
    url: String?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    playing: Boolean = false,
) {
    val pal = pebble
    Column(
        modifier
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
                } else {
                    Modifier
                },
            ),
    ) {
        Box {
            PebbleArt(url, Modifier.fillMaxWidth().aspectRatio(1f))
            if (playing) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(PebbleDim.tile))
                        .background(pal.accent.copy(alpha = 0.22f)),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            title,
            style = PebbleType.row,
            color = if (playing) pal.accentDeep else pal.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            subtitle,
            style = PebbleType.caption,
            color = pal.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A song, in a list: sleeve, name, credit, and whatever the caller wants on the right.
 *
 * [index] replaces the sleeve with a number when a list is a tracklist rather than
 * a set of things — an album page numbers its songs, a search result shows covers.
 * The row that is currently playing is marked by its *title colour*, not by a bar
 * or an icon, so a list stays calm while it plays.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PebbleSongRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    url: String? = null,
    index: Int? = null,
    current: Boolean = false,
    playing: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val pal = pebble
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = PebbleDim.cardPad, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (index != null) {
            Box(Modifier.width(26.dp), contentAlignment = Alignment.CenterStart) {
                Text(
                    text = "$index",
                    style = PebbleType.body,
                    color = if (current) pal.accent else pal.muted,
                )
            }
            Spacer(Modifier.width(8.dp))
        } else {
            PebbleArt(url, Modifier.size(48.dp), radius = 12.dp)
            Spacer(Modifier.width(13.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = PebbleType.row,
                color = if (current) pal.accentDeep else pal.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = PebbleType.caption,
                color = pal.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        } else if (current && playing) {
            Spacer(Modifier.width(8.dp))
            Icon(PebblifyIcons.MusicNote, null, tint = pal.accent, modifier = Modifier.size(18.dp))
        }
    }
}

/** A small word in a rounded box: "Fast charging", "High confidence", "Downloaded". */
@Composable
fun PebbleBadge(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tone: PebbleTone = PebbleTone.Accent,
) {
    val pal = pebble
    val (bg, fg) = when (tone) {
        PebbleTone.Accent -> pal.soft to pal.accentDeep
        PebbleTone.Ok -> pal.soft to pal.ok
        PebbleTone.Warn -> pal.warn.copy(alpha = 0.16f) to pal.warn
        PebbleTone.Danger -> pal.danger.copy(alpha = 0.14f) to pal.danger
        PebbleTone.Quiet -> pal.chip to pal.muted
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(PebbleDim.pill))
            .background(bg)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(14.dp))
        Text(text, style = PebbleType.label, color = fg, maxLines = 1)
    }
}

enum class PebbleTone { Accent, Ok, Warn, Danger, Quiet }

/**
 * What a page says when it has nothing to show.
 *
 * Pebble does not leave a blank page and it does not shout: one line saying what
 * happened, one saying what to do about it, and at most one button.
 */
@Composable
fun PebbleEmpty(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val pal = pebble
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (icon != null) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(pal.panel),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = pal.muted, modifier = Modifier.size(24.dp)) }
            Spacer(Modifier.height(16.dp))
        }
        Text(title, style = PebbleType.row, color = pal.ink, textAlign = TextAlign.Center)
        if (message != null) {
            Spacer(Modifier.height(6.dp))
            Text(message, style = PebbleType.body, color = pal.muted, textAlign = TextAlign.Center)
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(18.dp))
            PebblePill(actionLabel, selected = true, onClick = onAction)
        }
    }
}

/** A placeholder bar, for the frame before a shelf arrives. */
@Composable
fun PebbleSkeleton(modifier: Modifier = Modifier, height: Dp = 16.dp, radius: Dp = 8.dp) {
    Box(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(pebble.panel)
            .height(height),
    )
}

/**
 * A sheet's surface: the drag handle, the title, and the content under it.
 *
 * Every sheet in the app is this. Pebble puts the handle on the surface rather
 * than in a separate grabber, and the title is a sheet title (24) rather than a
 * page title (32), because a sheet is a question being asked of a page, not a page.
 */
@Composable
fun PebbleSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClose: (() -> Unit)? = null,
    handle: Boolean = true,
) {
    val pal = pebble
    Column(modifier.fillMaxWidth()) {
        if (handle) {
            Box(
                Modifier
                    .padding(top = 10.dp, bottom = 12.dp)
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(pal.hair),
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = PebbleDim.gutter, end = PebbleDim.gutter, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = PebbleType.sheetTitle, color = pal.ink)
                if (subtitle != null) {
                    Text(subtitle, style = PebbleType.body, color = pal.muted)
                }
            }
            if (onClose != null) {
                PebbleRoundButton(PebblifyIcons.Close, "Close", onClose, size = 38.dp, iconSize = 18.dp)
            }
        }
    }
}

/** The page's own title, for a page that scrolls under its bar. */
@Composable
fun PebblePageTitle(title: String, modifier: Modifier = Modifier, eyebrow: String? = null) {
    Column(modifier.padding(horizontal = PebbleDim.gutter)) {
        if (eyebrow != null) Text(eyebrow, style = PebbleType.eyebrow, color = pebble.muted)
        Text(title, style = PebbleType.title, color = pebble.ink)
    }
}

/** A number and a name on one line, the way a settings page states a value. */
@Composable
fun PebbleValue(text: String, modifier: Modifier = Modifier, color: Color = pebble.muted) {
    Text(text, style = PebbleType.body, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier)
}

/** A horizontal gap that matches the card rhythm, for use between groups on a page. */
@Composable
fun PebbleGap(height: Dp = PebbleDim.groupGap) = Spacer(Modifier.height(height))

/** Ignores ripple where a Pebble row already answers with colour. */
@Composable
fun noRipple(): MutableInteractionSource = remember { MutableInteractionSource() }

/** A hairline outline, for the rare card that needs an edge (an image, a filled panel). */
fun Modifier.pebbleHairline(color: Color, radius: Dp = PebbleDim.card): Modifier =
    border(1.dp, color, RoundedCornerShape(radius))

/** A style with Pebble's tracking, for a caller that only needs to adjust a size. */
@Composable
fun TextStyle.pebble(size: Int, weight: FontWeight = FontWeight.Normal, tracking: Float = 0f): TextStyle =
    copy(fontSize = size.sp, fontWeight = weight, letterSpacing = tracking.sp, fontFamily = PebbleType.family)
