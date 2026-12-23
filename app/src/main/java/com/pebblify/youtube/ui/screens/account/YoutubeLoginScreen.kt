package com.pebblify.youtube.ui.screens.account

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.pebblify.youtube.R
import com.pebblify.youtube.ui.components.shared.PebbleActionButton
import com.pebblify.youtube.ui.pebble.pebble
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

const val YOUTUBE_LOGIN_ROUTE = "youtube_login"

/** The value Innertube accepts as `onBehalfOfUser`: the identity half of `account||identity`. */
private fun normalizeDataSyncId(raw: String): String {
    val value = raw.trim()
    if ("||" !in value) return value
    return value.substringAfter("||").ifBlank { value.substringBefore("||") }
}

private const val IDENTITY_PROBE =
    "(function(){try{var c=window.ytcfg;" +
        "if(!c||typeof c.get!=='function'){return '{}'}" +
        "return JSON.stringify({" +
        "pageId:c.get('DELEGATED_SESSION_ID')||''," +
        "channelId:c.get('PAGE_ID')||c.get('CHANNEL_ID')||''," +
        "dataSyncId:c.get('DATASYNC_ID')||''," +
        "authUser:String(c.get('SESSION_INDEX')!=null?c.get('SESSION_INDEX'):'0')," +
        "clientVersion:c.get('INNERTUBE_CLIENT_VERSION')||''," +
        "visitorData:c.get('VISITOR_DATA')||''," +
        "loggedIn:String(!!c.get('LOGGED_IN'))})" +
        "}catch(e){return '{}'}})()"

/** The page's identity, read by name so a field can never land in the wrong slot. */
private data class PageIdentity(
    val loggedIn: Boolean,
    val channelId: String,
    val pageId: String,
    val authUser: String,
    val clientVersion: String,
    val visitorData: String,
)

private fun parseIdentity(raw: String?): PageIdentity {
    val json =
        raw?.let { encoded ->
            runCatching {
                val element = Json.parseToJsonElement(encoded)
                val inner =
                    if (element is kotlinx.serialization.json.JsonPrimitive && element.isString) {
                        element.content
                    } else {
                        encoded
                    }
                Json.parseToJsonElement(inner).jsonObject
            }.getOrNull()
        }
    fun field(key: String) = json?.get(key)?.jsonPrimitive?.contentOrNull.orEmpty()
    val delegatedPageId = field("pageId").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
    val channel =
        field("channelId").ifBlank {
            normalizeDataSyncId(field("dataSyncId"))
        }.ifBlank { delegatedPageId }
    return PageIdentity(
        loggedIn = field("loggedIn") == "true",
        channelId = channel,
        pageId = delegatedPageId,
        authUser = field("authUser").ifBlank { "0" },
        clientVersion = field("clientVersion"),
        visitorData = field("visitorData"),
    )
}

/** Google's own sign-in page, pointed back at YouTube rather than YouTube Music. */
private const val LOGIN_URL =
    "https://accounts.google.com/ServiceLogin" +
        "?ltmpl=music&service=youtube&passive=true" +
        "&continue=https%3A%2F%2Fwww.youtube.com%2Fsignin%3Faction_handle_signin%3Dtrue%26next%3Dhttps%253A%252F%252Fmusic.youtube.com%252F"

private const val YOUTUBE_ORIGIN = "https://www.youtube.com"
private const val YOUTUBE_MOBILE_ORIGIN = "https://m.youtube.com"

private fun isYouTubeUrl(url: String?): Boolean {
    val host = url?.let { runCatching { Uri.parse(it).host?.lowercase() }.getOrNull() } ?: return false
    return host == "youtube.com" || host.endsWith(".youtube.com")
}

/**
 * Collects cookies from YouTube origins only (never mixing google.com cookies which can have
 * different SID/SAPISID values and invalidate SAPISIDHASH), deduplicated by cookie name.
 */
private fun collectYoutubeCookies(currentUrl: String?): String {
    val jar = CookieManager.getInstance()
    jar.flush()
    val origins =
        buildList {
            if (isYouTubeUrl(currentUrl)) add(currentUrl!!)
            add(YOUTUBE_ORIGIN)
            add(YOUTUBE_MOBILE_ORIGIN)
            add("https://youtube.com")
            add("https://music.youtube.com")
            add("https://accounts.youtube.com")
        }.distinct()
    val merged = LinkedHashMap<String, String>()
    for (origin in origins) {
        val raw = jar.getCookie(origin) ?: continue
        for (part in raw.split(';')) {
            val trimmed = part.trim()
            val eq = trimmed.indexOf('=')
            if (eq <= 0) continue
            val name = trimmed.substring(0, eq).trim()
            val value = trimmed.substring(eq + 1).trim()
            if (name.isNotEmpty() && name !in merged) {
                merged[name] = value
            }
        }
    }
    return merged.entries.joinToString("; ") { (k, v) -> "$k=$v" }
}

/** A session read off the page, waiting for the reader to say yes. */
private data class CapturedSession(
    val cookie: String,
    val dataSyncId: String,
    val pageId: String,
    val authUser: String,
    val clientVersion: String,
    val visitorData: String,
)

/**
 * Signs in to YouTube the way the web does: Google's real login page in a WebView, and the session
 * cookie it leaves behind.
 *
 * It does not take the session by itself. Reaching youtube.com only means the page is ready — a
 * login with more than one channel can still be waiting for the reader to pick an identity on that
 * very page, and taking the jar at that moment is how a session ends up attached to the wrong one.
 * So the page reports what it found, and nothing is saved until the button is pressed.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YoutubeLoginScreen(
    onClose: () -> Unit,
    viewModel: YoutubeLoginViewModel = hiltViewModel(),
) {
    val pal = pebble
    var captured by remember { mutableStateOf<CapturedSession?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    fun importSession() {
        val view = webView ?: return
        val cookie = collectYoutubeCookies(view.url)
        android.util.Log.w("PebbleAuth", "manual import: ${cookie.length} chars, hasApiSid=${hasApiSid(cookie)}")
        if (!hasApiSid(cookie)) return
        view.evaluateJavascript(IDENTITY_PROBE) { raw ->
            android.util.Log.w("PebbleAuth", "identity probe: $raw")
            val identity = parseIdentity(raw)
            android.util.Log.w("PebbleAuth", "manual import: loggedIn=${identity.loggedIn}")
            // Proceed whenever SAPISID/__Secure-*PAPISID is present even if mobile ytcfg didn't
            // report LOGGED_IN yet; InnerTube.ensureSessionScope() will resolve the full scope.
            viewModel.saveSession(
                cookie = cookie,
                dataSyncId = identity.channelId,
                authUser = identity.authUser,
                clientVersion = identity.clientVersion,
                visitorData = identity.visitorData,
                pageId = identity.pageId,
                onSaved = onClose,
            )
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                WebView(context).apply {
                    // A television drives this page with a D-pad, so the view itself has to hold
                    // focus and pass the arrows on; without it the page renders and ignores the remote.
                    isFocusable = true
                    isFocusableInTouchMode = true
                    requestFocus()
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient =
                        object : WebViewClient() {
                            override fun onPageFinished(view: WebView, url: String) {
                                android.util.Log.w("PebbleAuth", "page finished: $url")
                                if (!isYouTubeUrl(url)) return
                                val cookie = collectYoutubeCookies(url)
                                android.util.Log.w(
                                    "PebbleAuth",
                                    "cookie ${cookie.length} chars, hasApiSid=${hasApiSid(cookie)}",
                                )
                                if (!hasApiSid(cookie)) return
                                view.evaluateJavascript(IDENTITY_PROBE) { raw ->
                                    val identity = parseIdentity(raw)
                                    if (!identity.loggedIn) return@evaluateJavascript
                                    captured =
                                        CapturedSession(
                                            cookie = cookie,
                                            dataSyncId = identity.channelId,
                                            pageId = identity.pageId,
                                            authUser = identity.authUser,
                                            clientVersion = identity.clientVersion,
                                            visitorData = identity.visitorData,
                                        )
                                }
                            }
                        }
                    webView = this
                    loadUrl(LOGIN_URL)
                }
            },
        )

        if (captured == null) {
            PebbleActionButton(
                text = stringResource(R.string.account_import_session),
                onClick = { importSession() },
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp),
            )
        }

        captured?.let { session ->
            Column(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(pal.card)
                        .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.account_sign_in_found),
                    style = MaterialTheme.typography.titleLarge,
                    color = pal.ink,
                )
                Text(
                    text =
                        if (session.dataSyncId.isBlank()) {
                            stringResource(R.string.account_sign_in_no_channel)
                        } else {
                            session.dataSyncId.substringBefore("||")
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = pal.muted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            android.util.Log.w(
                                "PebbleAuth",
                                "confirmed: channel=${session.dataSyncId} pageId=${session.pageId} authUser=${session.authUser}",
                            )
                            viewModel.saveSession(
                                cookie = session.cookie,
                                dataSyncId = session.dataSyncId,
                                authUser = session.authUser,
                                clientVersion = session.clientVersion,
                                visitorData = session.visitorData,
                                pageId = session.pageId,
                                onSaved = onClose,
                            )
                        },
                    ) {
                        Text(stringResource(R.string.account_sign_in_use))
                    }
                    TextButton(onClick = { captured = null }) {
                        Text(stringResource(R.string.account_sign_in_wait))
                    }
                }
            }
        }
    }
}
