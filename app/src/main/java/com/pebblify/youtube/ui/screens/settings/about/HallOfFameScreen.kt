package com.pebblify.youtube.ui.screens.settings.about

import androidx.compose.ui.res.painterResource
import com.pebblify.youtube.ui.pebble.PebblifyIcons
import androidx.compose.material3.Icon
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.border
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.fillMaxSize
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.settings.SettingsPage
import com.pebblify.youtube.ui.pebble.PebbleDim
import com.pebblify.youtube.ui.pebble.pebble
import org.json.JSONObject

/**
 * The people who helped build PebbleTube.
 *
 * The list arrives on a shared topic and is cached, so this page reads instantly and works offline;
 * a refresh replaces it with whatever the owner last published. Admin is reached from the version
 * line on About, which is why nothing here is behind a password until that tap counter fires.
 */
@Composable
fun HallOfFameScreen(
    onNavigateBack: () -> Unit,
    hall: HallOfFame = rememberHallOfFame(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val uriHandler = LocalUriHandler.current
    var showSignIn by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<JSONObject?>(null) }
    var adding by remember { mutableStateOf(false) }
    var person by remember { mutableStateOf<JSONObject?>(null) }
    var fullPerson by remember { mutableStateOf<JSONObject?>(null) }

    LaunchedEffect(Unit) {
        hall.refresh()
        hall.keepAlive()
    }

    SettingsPage(
        title = stringResource(R.string.hall_of_fame_title),
        onBack = onNavigateBack,
        snackbarHostState = snackbarHostState,
    ) {
        if (hall.members.size > 1) {
            item("hof.spotlight") {
                ContributorSpotlight(
                    members = hall.members,
                    label = hall::label,
                    contribution = hall::contribution,
                    about = hall::about,
                    onOpen = { person = it },
                )
            }
        }

        if (hall.admin) {
            item("hof.admin") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SolidButton(text = "Add a person", modifier = Modifier.weight(1f), onClick = { adding = true })
                    PillButton(text = "Publish", modifier = Modifier.weight(1f), onClick = { hall.publish() })
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PillButton(text = "Refresh all", modifier = Modifier.weight(1f), onClick = { hall.refresh(force = true) })
                    PillButton(text = "Sign out", modifier = Modifier.weight(1f), onClick = { hall.signOut() })
                }
                }
            }
        }

        if (hall.admin) {
            item("hof.admin.footer") {
                Text(
                    text = stringResource(R.string.hall_of_fame_admin_footer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }

        if (hall.upload != null) {
            item("hof.upload") {
                Text(
                    text = hall.upload.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }

        item("hof.refresh") {
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                PillButton(
                    text = stringResource(R.string.hall_of_fame_refresh_profiles),
                    onClick = { hall.refresh(force = true) },
                )
            }
        }

        item("hof.list") {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(PebbleDim.card))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                hall.members.forEachIndexed { index, member ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                            thickness = 0.5.dp,
                            modifier = Modifier.padding(start = 68.dp),
                        )
                    }
                    MemberRow(
                    name = hall.label(member),
                    contribution = hall.contribution(member),
                    about = hall.about(member),
                    picture = member.optString("picLocal").ifBlank { member.optString("ghAvatar") }.ifBlank { member.optString("tgAvatar") },
                    github = member.optString("login"),
                    telegram = member.optString("telegram"),
                    admin = hall.admin,
                    onOpen = { person = member },
                        onEdit = { editing = member },
                        onRemove = { hall.remove(member) },
                    )
                }
            }
        }
    }

    fullPerson?.let { opened ->
        PersonFull(
            name = hall.label(opened),
            contribution = hall.contribution(opened),
            about = hall.about(opened),
            picture = opened.optString("picLocal").ifBlank { opened.optString("ghAvatar") }.ifBlank { opened.optString("tgAvatar") },
            github = opened.optString("login"),
            telegram = opened.optString("telegram"),
            onOpenLink = { url -> runCatching { uriHandler.openUri(url) } },
            onBack = { fullPerson = null },
        )
    }

    person?.let { opened ->
        PersonSheet(
            name = hall.label(opened),
            contribution = hall.contribution(opened),
            about = hall.about(opened),
            picture = opened.optString("picLocal").ifBlank { opened.optString("ghAvatar") }.ifBlank { opened.optString("tgAvatar") },
            github = opened.optString("login"),
            telegram = opened.optString("telegram"),
            onOpenLink = { url -> runCatching { uriHandler.openUri(url) } },
            onFullDetails = {
                fullPerson = opened
                person = null
            },
            onDismiss = { person = null },
        )
    }

    if (showSignIn) {
        SignInDialog(
            onDismiss = { showSignIn = false },
            onSignIn = { user, pass ->
                if (hall.signIn(user, pass)) showSignIn = false
            },
        )
    }

    if (adding || editing != null) {
        MemberDialog(
            existing = editing,
            onDismiss = { adding = false; editing = null },
            onSave = { member ->
                hall.upsert(editing, member)
                adding = false
                editing = null
            },
        )
    }
}

@Composable
private fun rememberHallOfFame(): HallOfFame {
    val context = LocalContext.current
    return remember { HallOfFame(context.applicationContext) }
}

@Composable
private fun MemberRow(
    name: String,
    contribution: String,
    about: String,
    picture: String,
    github: String,
    telegram: String,
    admin: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MemberPhoto(path = picture, name = name, size = 44.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val reach = handleLine(github = github, telegram = telegram)
                Text(
                    text = reach.ifBlank { contribution },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "\u203a",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (admin) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PillButton(text = "Edit", onClick = onEdit)
                PillButton(text = "Remove", onClick = onRemove)
            }
        }
    }
}

@Composable
internal fun SignInDialog(
    onDismiss: () -> Unit,
    onSignIn: (String, String) -> Unit,
) {
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.hall_of_fame_admin_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = user, onValueChange = { user = it }, label = { Text("Name") })
                OutlinedTextField(value = pass, onValueChange = { pass = it }, label = { Text("Password") })
            }
        },
        confirmButton = { TextButton(onClick = { onSignIn(user, pass) }) { Text("Sign in") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun MemberDialog(
    existing: JSONObject?,
    onDismiss: () -> Unit,
    onSave: (JSONObject) -> Unit,
) {
    var github by remember { mutableStateOf(existing?.optString("login").orEmpty()) }
    var telegram by remember { mutableStateOf(existing?.optString("telegram").orEmpty()) }
    var name by remember { mutableStateOf(existing?.optString("name").orEmpty()) }
    var helped by remember { mutableStateOf(existing?.optString("helped").orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add a person" else "Edit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = github, onValueChange = { github = it }, label = { Text("GitHub username") })
                OutlinedTextField(value = telegram, onValueChange = { telegram = it }, label = { Text("Telegram username") })
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (optional)") })
                OutlinedTextField(value = helped, onValueChange = { helped = it }, label = { Text("What they contributed") })
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    // Start from the existing row so fetched pictures and bios are kept.
                    val member = existing?.let { JSONObject(it.toString()) } ?: JSONObject()
                    member.put("login", github.trim())
                    member.put("telegram", telegram.trim())
                    member.put("name", name.trim())
                    member.put("helped", helped.trim())
                    onSave(member)
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** The cached picture, or the person's first letter until one is downloaded. */
@Composable
private fun MemberPhoto(
    path: String,
    name: String,
    size: androidx.compose.ui.unit.Dp,
) {
    val bitmap =
        remember(path) {
            path.takeIf { it.isNotBlank() }
                ?.let { file -> runCatching { android.graphics.BitmapFactory.decodeFile(file) }.getOrNull() }
                ?.asImageBitmap()
        }
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape),
            )
        } else {
            Text(
                text = name.trimStart('@').take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * One person, for anyone who taps their row.
 *
 * The same parts the recording shows: the picture, the name, where they can be reached, their about,
 * the thank-you banner, and what they contributed as whole bullet lines.
 */
@Composable
private fun PersonSheet(
    name: String,
    contribution: String,
    about: String,
    picture: String,
    github: String,
    telegram: String,
    onOpenLink: (String) -> Unit,
    onFullDetails: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Hall of Fame",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDismiss) { Text("\u2715") }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MemberPhoto(path = picture, name = name, size = 92.dp)
                Text(text = name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                val reach = handleLine(github = github, telegram = telegram)
                if (reach.isNotBlank()) {
                    Text(
                        text = reach,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            HandlesSection(github = github, telegram = telegram, onOpenLink = onOpenLink)

            if (about.isNotBlank()) {
                Text(text = "About", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = about,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(PebbleDim.card))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }

            // The banner is the same sentence the spotlight carries.
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(PebbleDim.card))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = "\u2665", color = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Thank you for your contribution and your support.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val lines =
                contribution.lines()
                    .map { it.trim().trimStart('-', '\u2022', '*', '\u00b7').trim() }
                    .filter { it.isNotEmpty() }
            if (lines.isNotEmpty()) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(PebbleDim.card))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    lines.forEachIndexed { index, line ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }
                        Text(
                            text = "\u2022 $line",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            // Two by two, the way the panel pairs them.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (telegram.isNotBlank()) {
                    PillButton(
                        text = "Telegram",
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenLink("https://t.me/" + telegram.trim().removePrefix("@")) },
                    )
                }
                PillButton(text = "Full details", modifier = Modifier.weight(1f), onClick = onFullDetails)
            }
            SolidButton(text = "Close", modifier = Modifier.fillMaxWidth(), onClick = onDismiss)
        }
        }
    }
}

/**
 * The full page: the same person, with room to breathe.
 *
 * The panel is a glance; this is where the whole contribution fits — a large picture, the name, where
 * they can be reached, their about, the thank-you, and every line they are credited with.
 */
@Composable
private fun PersonFull(
    name: String,
    contribution: String,
    about: String,
    picture: String,
    github: String,
    telegram: String,
    onOpenLink: (String) -> Unit,
    onBack: () -> Unit,
) {
    Dialog(onDismissRequest = onBack, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PillButton(text = "\u2039 Back", onClick = onBack)
                Text(
                    text = "Hall of Fame",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }

            MemberPhoto(path = picture, name = name, size = 120.dp)
            Text(
                text = name,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            val reach = handleLine(github = github, telegram = telegram)
            if (reach.isNotBlank()) {
                Text(
                    text = reach,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = "CONTRIBUTOR",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
            )

            HandlesSection(github = github, telegram = telegram, onOpenLink = onOpenLink)

            if (about.isNotBlank()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(text = "About", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = about,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(PebbleDim.card))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(PebbleDim.card))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = "\u2665", color = MaterialTheme.colorScheme.primary)
                Text(
                    text = "Thank you for your contribution and your support.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val lines =
                contribution.lines()
                    .map { it.trim().trimStart('-', '\u2022', '*', '\u00b7').trim() }
                    .filter { it.isNotEmpty() }
            if (lines.isNotEmpty()) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(PebbleDim.card))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    lines.forEachIndexed { index, line ->
                        if (index > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                thickness = 0.5.dp,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                        }
                        Text(
                            text = "\u2022 $line",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (telegram.isNotBlank()) {
                    PillButton(
                        text = "Telegram",
                        onClick = { onOpenLink("https://t.me/" + telegram.trim().removePrefix("@")) },
                    )
                }
                if (github.isNotBlank()) {
                    PillButton(
                        text = "GitHub",
                        onClick = { onOpenLink("https://github.com/" + github.trim().removePrefix("@")) },
                    )
                }
            }
        }
    }
}

/** "@name on Telegram", "@name on GitHub", or both. */
private fun handleLine(github: String, telegram: String): String {
    val tg = telegram.trim().removePrefix("@")
    val gh = github.trim().removePrefix("@")
    return when {
        tg.isNotBlank() && gh.isNotBlank() -> "@$tg on Telegram, @$gh on GitHub"
        tg.isNotBlank() -> "@$tg on Telegram"
        gh.isNotBlank() -> "@$gh on GitHub"
        else -> ""
    }
}

/**
 * One contributor at a time, moving on by itself.
 *
 * A fixed-height card so a long contribution never pushes the page around, and only the inner card
 * moves: the arriving one comes in from the side the motion comes from while the leaving one goes out
 * the other way and fades. 5.2 seconds a slide, and it holds still when animations are switched off.
 */
@Composable
private fun ContributorSpotlight(
    members: List<JSONObject>,
    label: (JSONObject) -> String,
    contribution: (JSONObject) -> String,
    about: (JSONObject) -> String,
    onOpen: (JSONObject) -> Unit,
) {
    if (members.isEmpty()) return
    val order = remember(members.size) { members.indices.shuffled() }
    var index by remember(members.size) { mutableIntStateOf(0) }
    var step by remember(members.size) { mutableIntStateOf(1) }

    val context = LocalContext.current
    val reduced =
        remember(context) {
            runCatching {
                android.provider.Settings.Global.getFloat(
                    context.contentResolver,
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                ) == 0f
            }.getOrDefault(false)
        }

    val current = members.getOrNull(order[index % order.size]) ?: return

    LaunchedEffect(index, order.size, reduced) {
        if (reduced || order.size < 2) return@LaunchedEffect
        delay(SpotlightIntervalMs)
        step = 1
        index = (index + 1) % order.size
    }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .clip(RoundedCornerShape(PebbleDim.card))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "CONTRIBUTOR SPOTLIGHT",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PillButton(
                    text = "\u2039",
                    modifier = Modifier.width(40.dp),
                    onClick = { step = -1; index = (index - 1 + order.size) % order.size },
                )
                PillButton(
                    text = "\u203a",
                    modifier = Modifier.width(40.dp),
                    onClick = { step = 1; index = (index + 1) % order.size },
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(text = "\u2665", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
            Text(
                text = "Thank you for your contribution and your support.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), thickness = 0.5.dp)

        Box(modifier = Modifier.fillMaxWidth().height(SpotlightHeight)) {
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    val forward = step >= 0
                    // A slide is measured in pixels and a fade in alpha, so they take different specs.
                    val incoming = slideInHorizontally(SpotlightSlide) { width -> if (forward) width else -width } +
                        fadeIn(SpotlightFade)
                    val outgoing = slideOutHorizontally(SpotlightSlide) { width -> if (forward) -width else width } +
                        fadeOut(SpotlightFade)
                    incoming togetherWith outgoing
                },
                label = "spotlight",
            ) { member ->
                Column(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(PebbleDim.card))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onOpen(member) }
                            .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MemberPhoto(
                            path = member.optString("picLocal").ifBlank { member.optString("ghAvatar") }.ifBlank { member.optString("tgAvatar") },
                            name = label(member),
                            size = 46.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = label(member),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "CONTRIBUTOR",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier =
                                    Modifier
                                        .padding(top = 3.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                    // The spotlight names the person. What they did lives one tap away, in the panel.
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            order.indices.forEach { dot ->
                val active = dot == index % order.size
                Box(
                    modifier =
                        Modifier
                            .padding(horizontal = 2.5.dp)
                            .height(6.dp)
                            .width(if (active) 18.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            ),
                )
            }
        }
    }
}

private const val SpotlightIntervalMs = 5200L
private const val SpotlightLines = 3
private val SpotlightHeight = 74.dp
private val SpotlightSlide =
    tween<IntOffset>(durationMillis = 440, easing = CubicBezierEasing(0.22f, 0.8f, 0.24f, 1f))
private val SpotlightFade =
    tween<Float>(durationMillis = 440, easing = CubicBezierEasing(0.22f, 0.8f, 0.24f, 1f))

/** A secondary action: a pale pill, the way the panel pairs its buttons. */
@Composable
private fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .clip(RoundedCornerShape(PebbleDim.card))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(PebbleDim.card),
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/** A primary action: filled, so it reads as the one to take. */
@Composable
private fun SolidButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onPrimary,
        textAlign = TextAlign.Center,
        modifier =
            modifier
                .clip(RoundedCornerShape(PebbleDim.card))
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}

/**
 * One way to reach a person: the platform's mark, the handle, and the platform named underneath.
 *
 * The whole row is the target, so the chevron is a hint rather than the only place to press.
 */
@Composable
private fun HandleRow(
    icon: androidx.compose.ui.graphics.painter.Painter,
    handle: String,
    platform: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(PebbleDim.card))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(PebbleDim.card),
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = icon,
                contentDescription = platform,
                tint = androidx.compose.ui.graphics.Color.Unspecified,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = handle,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = platform,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = "\u203a",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The Handles block: a heading and a row per platform the person is reachable on. */
@Composable
private fun HandlesSection(
    github: String,
    telegram: String,
    onOpenLink: (String) -> Unit,
) {
    val tg = telegram.trim().removePrefix("@")
    val gh = github.trim().removePrefix("@")
    if (tg.isBlank() && gh.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Handles",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        if (tg.isNotBlank()) {
            HandleRow(
                icon = painterResource(R.drawable.ic_brand_telegram),
                handle = "@$tg",
                platform = "Telegram",
                onClick = { onOpenLink("https://t.me/$tg") },
            )
        }
        if (gh.isNotBlank()) {
            HandleRow(
                icon = painterResource(R.drawable.ic_brand_github),
                handle = "@$gh",
                platform = "GitHub",
                onClick = { onOpenLink("https://github.com/$gh") },
            )
        }
    }
}
