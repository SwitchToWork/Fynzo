package com.pebblify.youtube.innertube

import com.pebblify.youtube.network.ProxyAwareClient
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/** The pair a device flow ends with: the token used now, and the one that renews it. */
data class DeviceToken(
    val accessToken: String,
    val refreshToken: String?,
)

/** One poll's outcome, so the screen can tell "not yet" from "wrong" instead of guessing. */
sealed interface PollResult {
    data class Approved(val token: DeviceToken) : PollResult

    data object Pending : PollResult

    data object SlowDown : PollResult

    data object Expired : PollResult

    data object Denied : PollResult
}

/** What YouTube hands back when a device asks to be signed in. */
data class DeviceCode(
    val userCode: String,
    val deviceCode: String,
    val verificationUrl: String,
    val intervalSeconds: Int,
    val expiresInSeconds: Int,
)

/**
 * Signing in the way a television does, as MeetTube does it: ask for a code, show it, and poll until
 * the reader approves it on another device.
 *
 * No WebView and no cookie jar — the token that comes back *is* the credential. It is the flow Google
 * expects a third-party client to use, which is why it sidesteps every failure mode the cookie path
 * has: nothing to redirect to, nothing to flush, no login index to guess.
 *
 * The client id and secret are build-time values; they are credentials and are not committed.
 */
object DeviceSignIn {
    private const val CODE_URL = "https://www.youtube.com/o/oauth2/device/code"
    private const val TOKEN_URL = "https://www.youtube.com/o/oauth2/token"
    // The scope and model name a TV client sends; anything else is refused by the device endpoint.
    private const val SCOPE = "https://www.googleapis.com/auth/youtube"
    private const val DEVICE_MODEL = "ytlr::"
    private const val TV_UA =
        "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/25.lts.30.1034943-gold (unlike Gecko), " +
            "Unknown_TV_Unknown_0/Unknown (Unknown, Unknown)"
    private const val GRANT_DEVICE = "http://oauth.net/grant_type/device/1.0"
    private const val GRANT_REFRESH = "refresh_token"

    private val json = Json { ignoreUnknownKeys = true }
    private val http = ProxyAwareClient()
    private val mediaType = "application/json".toMediaType()

    val isConfigured: Boolean
        get() = OAuthConfig.isConfigured

    /** Asks YouTube for a code to show the reader. Null when the credentials are not set. */
    fun requestCode(deviceId: String): DeviceCode? {
        if (!isConfigured) return null
        val body =
            """{"client_id":"${OAuthConfig.clientId}",""" +
                """"device_id":"$deviceId",""" +
                """"device_model":"$DEVICE_MODEL","scope":"$SCOPE"}"""
        val request =
            Request
                .Builder()
                .url(CODE_URL)
                .post(body.toRequestBody(mediaType))
                // The TV endpoint answers only a request that looks like the TV app.
                .header("User-Agent", TV_UA)
                .header("Origin", "https://www.youtube.com")
                .header("Referer", "https://www.youtube.com/tv")
                .build()
        val (code, text) =
            runCatching {
                http.get().newCall(request).execute().use { it.code to it.body?.string().orEmpty() }
            }.getOrElse { error ->
                android.util.Log.w("PebbleAuth", "device code request failed: ${error.message}")
                return null
            }
        android.util.Log.w("PebbleAuth", "device code response $code: ${text.take(300)}")
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return null
        return DeviceCode(
            userCode = root.str("user_code") ?: return null,
            deviceCode = root.str("device_code") ?: return null,
            verificationUrl = root.str("verification_url") ?: "https://www.youtube.com/activate",
            intervalSeconds = root.str("interval")?.toIntOrNull() ?: 5,
            expiresInSeconds = root.str("expires_in")?.toIntOrNull() ?: 1800,
        )
    }

    /**
     * One poll. Returns the access token once the code has been approved, null while it is still
     * pending — the caller keeps polling on [DeviceCode.intervalSeconds].
     */
    fun pollToken(deviceCode: String): PollResult {
        if (!isConfigured) return PollResult.Pending
        val body =
            """{"code":"$deviceCode","client_id":"${OAuthConfig.clientId}",""" +
                """"client_secret":"${OAuthConfig.clientSecret}",""" +
                """"grant_type":"$GRANT_DEVICE"}"""
        val request =
            Request
                .Builder()
                .url(TOKEN_URL)
                .post(body.toRequestBody(mediaType))
                .header("User-Agent", TV_UA)
                .header("Origin", "https://www.youtube.com")
                .header("Referer", "https://www.youtube.com/tv")
                .build()
        val text = http.get().newCall(request).execute().use { it.body?.string().orEmpty() }
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return PollResult.Pending
        // The endpoint answers a device that is still waiting with an error *code*, not an HTTP error.
        when (root.str("error")) {
            "authorization_pending" -> return PollResult.Pending
            "slow_down" -> return PollResult.SlowDown
            "expired_token" -> return PollResult.Expired
            "access_denied" -> return PollResult.Denied
        }
        // The device endpoint hands back a refresh token; the access token is a second exchange.
        val refresh = root.str("refresh_token")
        val access = root.str("access_token") ?: refresh?.let { exchangeRefreshToken(it) }
        if (access.isNullOrBlank()) return PollResult.Pending
        return PollResult.Approved(DeviceToken(accessToken = access, refreshToken = refresh))
    }

    /** A stored refresh token traded for a fresh access token: what keeps a TV signed in overnight. */
    fun refresh(refreshToken: String): DeviceToken? {
        if (!isConfigured || refreshToken.isBlank()) return null
        val access = exchangeRefreshToken(refreshToken) ?: return null
        return DeviceToken(accessToken = access, refreshToken = refreshToken)
    }

    /** Trades the refresh token for an access token, the way the TV client does. */
    private fun exchangeRefreshToken(refreshToken: String): String? {
        val body =
            """{"refresh_token":"$refreshToken","client_id":"${OAuthConfig.clientId}",""" +
                """"client_secret":"${OAuthConfig.clientSecret}",""" +
                """"grant_type":"$GRANT_REFRESH"}"""
        val request =
            Request
                .Builder()
                .url(TOKEN_URL)
                .post(body.toRequestBody(mediaType))
                .header("User-Agent", TV_UA)
                .header("Origin", "https://www.youtube.com")
                .header("Referer", "https://www.youtube.com/tv")
                .build()
        val text = http.get().newCall(request).execute().use { it.body?.string().orEmpty() }
        val root = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return null
        return root.str("access_token")
    }

    private fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
}
