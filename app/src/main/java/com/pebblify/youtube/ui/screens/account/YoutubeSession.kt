package com.pebblify.youtube.ui.screens.account

import com.pebblify.youtube.innertube.YouTube

/**
 * The one place that hands the signed-in session to the request layer.
 *
 * A blank cookie is a guest, which is what the app has always been; setting one makes every
 * Innertube call carry the cookie and a SAPISIDHASH signature, the same way the web client
 * authenticates. Nothing else in the app needs to know whether it is signed in.
 */
/** The cookie names Google uses for the signing secret. Modern logins often set only the __Secure ones. */
private val API_SID_NAMES = setOf("SAPISID", "__Secure-3PAPISID", "__Secure-1PAPISID")

/** True when [cookie] carries a signing secret under any of the names Google uses. */
fun hasApiSid(cookie: String): Boolean =
    cookie.split(';').any { entry ->
        val name = entry.substringBefore('=').trim()
        val value = entry.substringAfter('=', "").trim()
        name in API_SID_NAMES && value.isNotEmpty()
    }

object YoutubeSession {
    fun apply(
        cookie: String,
        dataSyncId: String = "",
        authUser: String = "0",
        accessToken: String = "",
        pageId: String = "",
    ) {
        // The token wins when there is one: it is the newer, Google-sanctioned credential, and the
        // request layer sends exactly one of the two.
        val trimmedToken = accessToken.trim()
        YouTube.accessToken = trimmedToken.ifEmpty { null }
        val trimmed = cookie.trim()
        YouTube.cookie = trimmed.ifEmpty { null }
        YouTube.useLoginForBrowse = trimmed.isNotEmpty() || trimmedToken.isNotEmpty()
        // Which channel the cookie acts as.
        val trimmedDataSyncId = dataSyncId.trim().ifEmpty { null }
        YouTube.dataSyncId = trimmedDataSyncId
        // Which login of that account, and delegated brand page id if any.
        // A numeric dataSyncId (e.g. 21-digit Brand Account ID) IS the delegated X-Goog-PageId.
        YouTube.authUser = authUser.trim().ifEmpty { "0" }
        val resolvedPageId = pageId.trim().ifEmpty { null }
        YouTube.pageId = resolvedPageId
        android.util.Log.w(
            "PebbleAuth",
            "applied: cookie=${trimmed.length} sapisid=${hasApiSid(trimmed)} " +
                "token=${trimmedToken.isNotEmpty()} channel=${trimmedDataSyncId?.take(12).orEmpty()} " +
                "pageId=${resolvedPageId?.take(12).orEmpty()} authUser=$authUser login=${YouTube.useLoginForBrowse}",
        )
    }

    fun isSignedIn(cookie: String): Boolean = cookie.isNotBlank() && hasApiSid(cookie)
}
