package com.pebblify.youtube.innertube

import kotlinx.serialization.json.contentOrNull
import android.net.ConnectivityManager
import android.util.Log
import com.pebblify.youtube.PebbleApplication
import com.pebblify.youtube.data.local.PlayerPreferences
import com.pebblify.youtube.innertube.models.Context
import com.pebblify.youtube.innertube.models.MediaInfo
import com.pebblify.youtube.innertube.models.ReturnYouTubeDislikeResponse
import com.pebblify.youtube.innertube.models.YouTubeClient
import com.pebblify.youtube.innertube.models.YouTubeLocale
import com.pebblify.youtube.innertube.models.body.*
import com.pebblify.youtube.innertube.models.normalizeYouTubeHostLanguage
import com.pebblify.youtube.innertube.models.response.NextResponse
import com.pebblify.youtube.innertube.models.response.PlayerResponse
import com.pebblify.youtube.innertube.utils.parseCookieString
import com.pebblify.youtube.innertube.utils.sha1
import com.pebblify.youtube.network.PebbleRequestLog
import com.pebblify.youtube.network.SharedConnectionPool
import io.ktor.client.*
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.*
import io.ktor.client.plugins.*
import io.ktor.client.statement.HttpResponse
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.compression.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.net.Proxy
import java.util.*
import kotlin.io.encoding.Base64

private const val TAG = "InnerTube"

private const val WATCH_OWNER_FIELDS = "contents.twoColumnWatchNextResults.results.results.contents.videoSecondaryInfoRenderer.owner"

private val TIMED_COMMENTS_FILTER =
    buildJsonObject {
        putJsonObject("commentsFilterFormData") {
            putJsonObject("commentsFilter") { put("sortBy", "SORT_BY_TIMED") }
        }
    }

// The identity values youtube.com's own page reports, read as flat strings. A key that moves reads
// as absent, which is the same as not having asked.
private val CONFIG_LOGGED_IN = Regex("\"LOGGED_IN\"\\s*:\\s*(true|false)")
private val CONFIG_SESSION_INDEX = Regex("\"SESSION_INDEX\"\\s*:\\s*\"?(\\d+)")
private val CONFIG_DELEGATED_SESSION_ID = Regex("\"DELEGATED_SESSION_ID\"\\s*:\\s*\"([^\"]+)\"")
private val CONFIG_CHANNEL_ID = Regex("\"CHANNEL_ID\"\\s*:\\s*\"([^\"]+)\"")

// The web client's own numbers. An authenticated session belongs to the client the cookie was made
// for: YouTube answers a version it did not hand out with the guest page, however good the cookie.
private val CONFIG_CLIENT_VERSION = Regex("\"INNERTUBE_CLIENT_VERSION\"\\s*:\\s*\"([^\"]+)\"")
private val CONFIG_API_KEY = Regex("\"INNERTUBE_API_KEY\"\\s*:\\s*\"([^\"]+)\"")
private val CONFIG_VISITOR_DATA = Regex("\"VISITOR_DATA\"\\s*:\\s*\"([^\"]+)\"")

/**
 * Provide access to InnerTube endpoints.
 * For making HTTP requests, not parsing response.
 */
class InnerTube {
    private var httpClient = createClient()

    var locale =
        sanitizeLocale(
            YouTubeLocale(
                gl = Locale.getDefault().country,
                hl = Locale.getDefault().toLanguageTag(),
            ),
        )
        set(value) {
            field = sanitizeLocale(value)
        }
    var visitorData: String? = null
        set(value) {
            if (field == value) return
            field = value
            onVisitorDataChanged?.invoke(value)
        }

    /** Every change of identity, including a refused one dropped to null, so it can be persisted. */
    var onVisitorDataChanged: ((String?) -> Unit)? = null
    var dataSyncId: String? = null

    /**
     * The client version the signed-in session claims, when the page has told us one. A session
     * pinned to a version it does not match is treated as a different client and answers as guest.
     */
    var clientVersionOverride: String? = null

    /** The device-authorisation token. A second credential beside the cookie; either can be null. */
    var accessToken: String? = null

    /** Which Google login this is: u/0, u/1, ... A jar can hold several. */
    var authUser: String? = null

    /** The brand channel, when the account has one. */
    var pageId: String? = null

    /** The cookie [ensureSessionScope] has already read, whatever the answer was. */
    @Volatile
    private var sessionScopeCookie: String? = null

    private val sessionScopeLock = Mutex()

    var cookie: String? = null
        set(value) {
            field = value
            cookieMap = if (value == null) emptyMap() else parseCookieString(value)
            // A new cookie is a new identity: the old answer must not be reused.
            sessionScopeCookie = null
        }
    private var cookieMap = emptyMap<String, String>()

    var proxy: Proxy? = null
        set(value) {
            if (field == value) return
            field = value
            httpClient.close()
            httpClient = createClient()
        }

    var proxyAuth: String? = null
        set(value) {
            if (field == value) return
            field = value
            httpClient.close()
            httpClient = createClient()
        }

    var useLoginForBrowse: Boolean = false

    /**
     * Which login of the cookie jar, and which channel, the stored session acts as.
     *
     * A cookie is not an account. One Google login carries every account the browser has ever
     * signed into, plus every brand channel under them, and nothing in the cookie says which one
     * is meant. youtube.com's own page says so in its `ytcfg`, and the app has to send that answer
     * back as `X-Goog-AuthUser` and `X-Goog-PageId`. An app that skips this step does not make an
     * ambiguous request; it makes one about u/0, whoever that is, which YouTube answers as a guest.
     */
    private class SessionScope(
        val loggedIn: Boolean,
        val authUser: String,
        val pageId: String?,
        val channelId: String?,
        val clientVersion: String? = null,
        val apiKey: String? = null,
        val visitorData: String? = null,
    )

    /** The web client the session was made for, as the account pages must ask it. */
    @Volatile
    private var accountClientVersion: String? = null

    @Volatile
    private var accountApiKey: String? = null

    @Volatile
    private var accountVisitorData: String? = null

    /**
     * Reads the session's identity, once per cookie, before a signed request goes out.
     *
     * Fails open: an unreadable page leaves every request exactly as it was. What it must never do
     * is invent a channel id, because Google answers an identity it cannot tie to the session with
     * a guest response.
     */
    suspend fun ensureSessionScope() {
        val session = cookie ?: return
        if (sessionScopeCookie == session) return
        sessionScopeLock.withLock {
            if (sessionScopeCookie == session) return
            val scope =
                runCatching { fetchSessionScope(session) }
                    .onFailure { Log.w(TAG, "could not read the session scope: ${it.message}") }
                    .getOrNull()
            // A login can change while the page is in flight; never install the old answer.
            if (cookie != session) return
            // Once per cookie even when the read fails, or a dead cookie would be re-read on every
            // request the app makes.
            sessionScopeCookie = session
            if (scope == null || !scope.loggedIn) {
                if (scope != null) Log.w(TAG, "the page served a signed-out shell; not scoping requests")
                return
            }
            // Only what the sign-in screen could not read: it saw the page the login landed on,
            // which is more specific than this fetch.
            val unreadLogin = dataSyncId.isNullOrBlank()
            if (authUser.isNullOrBlank() || (authUser == "0" && unreadLogin && scope.authUser != "0")) {
                // Its "0" beside no channel is a default, not an answer: the page carries the
                // login that the jar opened at. On a jar with more than one login, u/0 is how
                // every request quietly became a guest request.
                authUser = scope.authUser
            }
            if (pageId.isNullOrBlank()) pageId = scope.pageId
            // dataSyncId becomes `onBehalfOfUser`, which wants a UC channel id. The delegated page
            // id is a bare number, and a number there makes YouTube answer as a guest — which is
            // what silently dropped every write.
            if (unreadLogin) dataSyncId = scope.channelId ?: scope.pageId
            // The client version, key and visitor the page reported: the account pages ask with
            // those, so their answers can never depend on a version this app made up.
            accountClientVersion = scope.clientVersion
            accountApiKey = scope.apiKey
            accountVisitorData = scope.visitorData
            Log.w(
                "PebbleAuth",
                "scope: authUser=$authUser page=${pageId ?: "none"} " +
                    "channel=${dataSyncId?.take(6) ?: "none"}",
            )
        }
    }

    /** The homepage's `ytcfg`, fetched with the session, for its identity values. */
    private suspend fun fetchSessionScope(session: String): SessionScope {
        val webScope = fetchSessionScopeFrom(session, YouTubeClient.ORIGIN_YOUTUBE, YouTubeClient.USER_AGENT_WEB)
        if (webScope.loggedIn) return webScope
        val mobileScope =
            runCatching {
                fetchSessionScopeFrom(session, "https://m.youtube.com", YouTubeClient.USER_AGENT_MWEB)
            }.getOrNull()
        return if (mobileScope?.loggedIn == true) mobileScope else webScope
    }

    private suspend fun fetchSessionScopeFrom(
        session: String,
        origin: String,
        userAgent: String,
    ): SessionScope {
        val html =
            httpClient
                .get("$origin/") {
                    header(HttpHeaders.UserAgent, userAgent)
                    header(HttpHeaders.AcceptLanguage, acceptLanguage(locale.hl))
                    header(HttpHeaders.Origin, origin)
                    header(HttpHeaders.Cookie, session)
                    sapisidAuthorizationHeader(parseCookieString(session), origin)?.let { auth ->
                        header("Authorization", auth)
                    }
                    authUser?.let { header("X-Goog-AuthUser", it) }
                    pageId?.takeIf { it.startsWith("UC") }?.let { header("X-Goog-PageId", it) }
                }.bodyAsText()
        return SessionScope(
            loggedIn = CONFIG_LOGGED_IN.find(html)?.groupValues?.get(1) == "true",
            authUser = CONFIG_SESSION_INDEX.find(html)?.groupValues?.get(1).orEmpty().ifBlank { "0" },
            // A brand channel's delegated id is a number, not a UC id: `102756761179`, not `UC...`.
            // Rejecting it left every request about the personal account instead of the channel.
            pageId =
                CONFIG_DELEGATED_SESSION_ID.find(html)?.groupValues?.get(1)
                    ?.takeIf { it.isNotBlank() && it != "null" },
            channelId = CONFIG_CHANNEL_ID.find(html)?.groupValues?.get(1)?.takeIf { it.startsWith("UC") },
            clientVersion = CONFIG_CLIENT_VERSION.find(html)?.groupValues?.get(1),
            apiKey = CONFIG_API_KEY.find(html)?.groupValues?.get(1),
            visitorData = CONFIG_VISITOR_DATA.find(html)?.groupValues?.get(1),
        )
    }

    fun authDiagSummary(): String {
        val keys = cookieMap.keys.sorted().joinToString(",")
        val auth = sapisidAuthorizationHeader(cookieMap, YouTubeClient.ORIGIN_YOUTUBE)
        val authTag = auth?.substringBefore('_') ?: "none"
        return "keys=[$keys] auth=$authTag page=${pageId ?: "none"} u=${authUser ?: "none"} ver=${accountClientVersion ?: "default"}"
    }

    /** The cookie's signing secret under any of the three names Google uses. */
    private fun sapisidOf(session: String): String? {
        val jar = parseCookieString(session)
        return jar["SAPISID"] ?: jar["__Secure-3PAPISID"] ?: jar["__Secure-1PAPISID"]
    }

    /**
     * Builds YouTube's Authorization header carrying SAPISIDHASH, SAPISID1PHASH, and SAPISID3PHASH
     * for whichever signing cookies are present. Modern logins often omit SAPISID and set only
     * __Secure-1PAPISID / __Secure-3PAPISID, which require SAPISID1PHASH / SAPISID3PHASH.
     */
    private fun sapisidAuthorizationHeader(
        jar: Map<String, String>,
        origin: String,
        userSessionId: String? = null,
        multiScheme: Boolean = true,
    ): String? {
        val now = System.currentTimeMillis() / 1000
        val cleanUser = userSessionId?.substringBefore("||")?.trim()?.takeIf { it.isNotEmpty() }
        fun hash(sid: String): String =
            if (cleanUser != null) {
                "${now}_${sha1("$cleanUser $now $sid $origin")}_u"
            } else {
                "${now}_${sha1("$now $sid $origin")}"
            }
        if (multiScheme) {
            val parts =
                buildList {
                    jar["SAPISID"]?.takeIf { it.isNotEmpty() }?.let { add("SAPISIDHASH ${hash(it)}") }
                    jar["__Secure-1PAPISID"]?.takeIf { it.isNotEmpty() }?.let { add("SAPISID1PHASH ${hash(it)}") }
                    jar["__Secure-3PAPISID"]?.takeIf { it.isNotEmpty() }?.let { add("SAPISID3PHASH ${hash(it)}") }
                }
            return parts.takeIf { it.isNotEmpty() }?.joinToString(" ")
        }
        jar["SAPISID"]?.takeIf { it.isNotEmpty() }?.let { return "SAPISIDHASH ${hash(it)}" }
        jar["__Secure-3PAPISID"]?.takeIf { it.isNotEmpty() }?.let { return "SAPISIDHASH ${hash(it)}" }
        jar["__Secure-1PAPISID"]?.takeIf { it.isNotEmpty() }?.let { return "SAPISID1PHASH ${hash(it)}" }
        return null
    }

    /**
     * The stored session on a main-site request: the cookie, its signature, and which login and
     * channel it acts as. Without it every `/browse` on www.youtube.com went out as a guest.
     */
    private fun HttpRequestBuilder.loginHeaders(origin: String) {
        val session = cookie ?: return
        header(HttpHeaders.Cookie, session)
        sapisidAuthorizationHeader(parseCookieString(session), origin)?.let { auth ->
            header("Authorization", auth)
        }
        authUser?.let { header("X-Goog-AuthUser", it) }
        pageId?.let { header("X-Goog-PageId", it) }
    }

    internal var webClients = WebClients(fetchServiceWorker = ::getServiceWorker)

    private fun sanitizeLocale(value: YouTubeLocale): YouTubeLocale =
        YouTubeLocale(
            gl = sanitizeCountryCode(value.gl),
            hl = sanitizeLanguageCode(value.hl),
        )

    private fun sanitizeCountryCode(value: String): String {
        val normalized = value.trim().uppercase(Locale.US)
        return if (normalized.matches(Regex("[A-Z]{2}"))) {
            normalized
        } else {
            Locale
                .getDefault()
                .country
                .trim()
                .uppercase(Locale.US)
                .takeIf { it.matches(Regex("[A-Z]{2}")) }
                ?: "US"
        }
    }

    private fun sanitizeLanguageCode(value: String): String = normalizeYouTubeHostLanguage(value)

    @OptIn(ExperimentalSerializationApi::class)
    /** Merges any refreshed cookies into the session, the way a browser would. */
    private fun absorbSetCookies(response: HttpResponse) {
        val fresh = response.headers.getAll("Set-Cookie").orEmpty()
        if (fresh.isEmpty() || cookie == null) return
        val merged = LinkedHashMap(cookieMap)
        for (entry in fresh) {
            val pair = entry.substringBefore(';')
            val name = pair.substringBefore('=').trim()
            val value = pair.substringAfter('=', "").trim()
            if (name.isNotEmpty() && value.isNotEmpty()) merged[name] = value
        }
        val rebuilt = merged.entries.joinToString("; ") { "${it.key}=${it.value}" }
        if (rebuilt != cookie) cookie = rebuilt
    }

    private fun createClient() =
        HttpClient(OkHttp) {
            expectSuccess = true

            HttpResponseValidator {
                validateResponse { response ->
                    runCatching { absorbSetCookies(response) }
                }
            }

            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        explicitNulls = false
                        encodeDefaults = true
                    },
                )
            }

            install(ContentEncoding) {
                gzip(0.9F)
                deflate(0.8F)
            }

            // PERFORMANCE OPTIMIZED: Enhanced network configuration
            engine {
                config {
                    PebbleRequestLog.install(this)
                    connectionPool(SharedConnectionPool.pool)

                    // Faster timeout configurations - fail fast, retry smart
                    connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
                    readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                    callTimeout(45, java.util.concurrent.TimeUnit.SECONDS)

                    // Enable HTTP/2 for multiplexing (parallel streams on single connection)
                    protocols(listOf(okhttp3.Protocol.HTTP_2, okhttp3.Protocol.HTTP_1_1))

                    // Retry on connection failure
                    retryOnConnectionFailure(true)

                    // High concurrency dispatcher
                    dispatcher(
                        okhttp3.Dispatcher().apply {
                            maxRequests = 48
                            maxRequestsPerHost = 8
                        },
                    )
                }

                // Qualified: a bare `proxy` here is the engine config's own, which starts null.
                this@InnerTube.proxy?.let { proxy = it }

                // Fix proxy auth
                proxyAuth?.let { auth ->
                    config {
                        proxyAuthenticator { _, response ->
                            response.request
                                .newBuilder()
                                .header("Proxy-Authorization", auth)
                                .build()
                        }
                    }
                }
            }

            install(HttpTimeout) {
                requestTimeoutMillis = 45000
                connectTimeoutMillis = 15000
                socketTimeoutMillis = 30000
            }

            defaultRequest {
                url(YouTubeClient.API_URL_YOUTUBE_MUSIC)
                // Add common headers for better compatibility
                header("Accept", "application/json")
                header(HttpHeaders.AcceptLanguage, acceptLanguage(locale.hl))
                header("Cache-Control", "no-cache")
            }
        }

    private val retry = InnerTubeRetry(hasActiveNetwork = ::hasActiveNetwork)

    private suspend fun <T : Any> withRetry(block: suspend () -> T): T = retry.run(block)

    private fun hasActiveNetwork(): Boolean =
        runCatching {
            PebbleApplication.appContext.getSystemService(ConnectivityManager::class.java)?.activeNetwork != null
        }.getOrDefault(true)

    private fun HttpRequestBuilder.ytClient(
        client: YouTubeClient,
        setLogin: Boolean = false,
        apiUrl: String? = null,
    ) {
        val useMobileSite = url.host == "m.youtube.com" || apiUrl?.startsWith("https://m.youtube.com") == true
        val useMainSite =
            !useMobileSite && (
                (apiUrl != null && apiUrl != YouTubeClient.API_URL_YOUTUBE_MUSIC) ||
                    url.host == "www.youtube.com"
            )
        val origin =
            when {
                useMobileSite -> "https://m.youtube.com"
                useMainSite -> YouTubeClient.ORIGIN_YOUTUBE
                else -> YouTubeClient.ORIGIN_YOUTUBE_MUSIC
            }
        val referer =
            when {
                useMobileSite -> "https://m.youtube.com/"
                useMainSite -> YouTubeClient.REFERER_YOUTUBE
                else -> YouTubeClient.REFERER_YOUTUBE_MUSIC
            }
        contentType(ContentType.Application.Json)
        headers {
            append("X-Goog-Api-Format-Version", "1")
            append("X-YouTube-Client-Name", client.clientId)
            val effectiveClientVersion =
                if (client.clientName == "WEB" || client.clientName == "MWEB") {
                    client.clientVersion
                } else {
                    clientVersionOverride ?: client.clientVersion
                }
            append("X-YouTube-Client-Version", effectiveClientVersion)
            append(HttpHeaders.Origin, origin)
            append("X-Origin", origin)
            append("Referer", referer)
            visitorData?.let { append("X-Goog-Visitor-Id", it) }
            // A signed-in reader gets the credential whatever client this request uses. The
            // loginSupported flag was dropping it silently on the browse clients, which is why a
            // stored session produced a guest feed.
            if (setLogin || accessToken != null || cookie != null) {
                // A token signs the request on its own; a cookie signs it with SAPISIDHASH. One or
                // the other, never both — a request carrying two credentials is a request Google
                // refuses.
                accessToken?.let { token ->
                    append("Authorization", "Bearer $token")
                    return@let
                }
                android.util.Log.w(
                    "PebbleAuth",
                    "signed request: client=${client.clientId} cookie=${cookie?.length ?: 0}",
                )
                cookie?.let { cookie ->
                    append(HttpHeaders.Cookie, cookie)
                    // Modern logins often carry only the __Secure variants, so the secret is taken
                    // from whichever name is present rather than SAPISID alone.
                    val authHeader = sapisidAuthorizationHeader(cookieMap, origin) ?: return@let
                    append("Authorization", authHeader)
                    // Which login, and which channel of it. Without these YouTube resolves the
                    // session to whichever account sits at index 0 and answers as a guest.
                    authUser?.let { append("X-Goog-AuthUser", it) }
                    pageId?.let { append("X-Goog-PageId", it) }
                }
            }
        }
        userAgent(client.userAgent)
        parameter("prettyPrint", false)
    }

    /**
     * The channels this login carries, straight from YouTube's own switcher endpoint.
     *
     * This is the only call that authoritatively says which channels exist and which one the
     * session currently acts as — a cookie does not say that. Returns the raw body; the caller
     * picks out the page ids.
     */
    suspend fun accountMenuWeb(): io.ktor.client.statement.HttpResponse {
        ensureSessionScope()
        val webClient = accountClientVersion?.let { YouTubeClient.WEB.copy(clientVersion = it) } ?: YouTubeClient.WEB
        val webResp = postAccountMenuHost("https://www.youtube.com", YouTubeClient.API_URL_YOUTUBE, webClient)
        if (webResp.status.isSuccess()) return webResp
        val mobileClient = accountClientVersion?.let { YouTubeClient.MWEB.copy(clientVersion = it) } ?: YouTubeClient.MWEB
        val mobileResp = postAccountMenuHost("https://m.youtube.com", "https://m.youtube.com/youtubei/v1/", mobileClient)
        return if (mobileResp.status.isSuccess()) mobileResp else webResp
    }

    private suspend fun postAccountMenuHost(
        hostOrigin: String,
        apiUrl: String,
        client: YouTubeClient,
    ): io.ktor.client.statement.HttpResponse {
        val cleanSyncId = dataSyncId?.substringBefore("||")?.trim()?.ifEmpty { null }
        val brandOrChannel = pageId?.takeIf { it.isNotBlank() }
        suspend fun send(authOverride: String? = null): io.ktor.client.statement.HttpResponse =
            httpClient.post("$hostOrigin/youtubei/v1/account/account_menu") {
                expectSuccess = false
                ytClient(client, setLogin = true, apiUrl = apiUrl)
                authOverride?.let {
                    headers.remove("Authorization")
                    header("Authorization", it)
                }
                accountVisitorData?.let { headers.remove("X-Goog-Visitor-Id"); header("X-Goog-Visitor-Id", it) }
                header("X-Youtube-Bootstrap-Logged-In", "true")
                setBody(
                    AccountMenuBody(
                        (if (brandOrChannel != null) client.copy(loginSupported = true) else client).toContext(
                            locale,
                            accountVisitorData ?: visitorData,
                            brandOrChannel,
                        ),
                    ),
                )
                parameter("prettyPrint", false)
                accountApiKey?.let { parameter("key", it) }
            }
        val first = send()
        if (first.status.value != 401) return first
        sapisidAuthorizationHeader(cookieMap, hostOrigin, userSessionId = null, multiScheme = false)?.let { auth ->
            val retrySingle = send(auth)
            if (retrySingle.status.isSuccess()) return retrySingle
        }
        if (cleanSyncId != null) {
            sapisidAuthorizationHeader(cookieMap, hostOrigin, userSessionId = cleanSyncId, multiScheme = true)?.let { auth ->
                val retryMultiU = send(auth)
                if (retryMultiU.status.isSuccess()) return retryMultiU
            }
            sapisidAuthorizationHeader(cookieMap, hostOrigin, userSessionId = cleanSyncId, multiScheme = false)?.let { auth ->
                val retrySingleU = send(auth)
                if (retrySingleU.status.isSuccess()) return retrySingleU
            }
        }
        return first
    }

    suspend fun accountSwitcher(): String = accountMenuWeb().bodyAsText()

    suspend fun search(
        client: YouTubeClient,
        query: String? = null,
        params: String? = null,
        continuation: String? = null,
    ) = withRetry {
        httpClient.post("search") {
            ytClient(client, setLogin = useLoginForBrowse)
            setBody(
                SearchBody(
                    context =
                        client.toContext(
                            locale,
                            visitorData,
                            if (useLoginForBrowse) dataSyncId else null,
                        ),
                    query = query,
                    params = params,
                ),
            )
            parameter("continuation", continuation)
            parameter("ctoken", continuation)
        }
    }

    /**
     * Search the main YouTube site (www.youtube.com), not the music endpoint. Needed to
     * reach renderers the music search omits, e.g. the Shorts shelf.
     */
    suspend fun webSearch(
        client: YouTubeClient,
        query: String? = null,
        params: String? = null,
        continuation: String? = null,
        anonymous: Boolean = false,
        includeVisitorData: Boolean = !anonymous,
    ) = withRetry {
        withVisitorDataFallback(includeVisitorData) { requestVisitorData ->
            httpClient.post("https://www.youtube.com/youtubei/v1/search") {
                headers {
                    append("X-YouTube-Client-Name", client.clientId)
                    val effectiveClientVersion =
                if (client.clientName == "WEB" || client.clientName == "MWEB") {
                    client.clientVersion
                } else {
                    clientVersionOverride ?: client.clientVersion
                }
            append("X-YouTube-Client-Version", effectiveClientVersion)
                    if (anonymous) {
                        append(HttpHeaders.Origin, YouTubeClient.ORIGIN_YOUTUBE)
                        append("Referer", YouTubeClient.ORIGIN_YOUTUBE)
                        append(HttpHeaders.Cookie, "SOCS=CAE=")
                    } else if (useLoginForBrowse && cookie != null) {
                        // The web search endpoint has its own header block, so the session has to be
                        // added here too or Search stays a guest while every other tab is signed in.
                        append(HttpHeaders.Origin, YouTubeClient.ORIGIN_YOUTUBE)
                        append("Referer", YouTubeClient.ORIGIN_YOUTUBE)
                        append(HttpHeaders.Cookie, cookie!!)
                        sapisidAuthorizationHeader(cookieMap, YouTubeClient.ORIGIN_YOUTUBE)?.let { auth ->
                            append("Authorization", auth)
                        }
                        authUser?.let { append("X-Goog-AuthUser", it) }
                    } else {
                        append("X-Origin", YouTubeClient.ORIGIN_YOUTUBE)
                        append("Referer", YouTubeClient.REFERER_YOUTUBE)
                    }
                    requestVisitorData?.let { append("X-Goog-Visitor-Id", it) }
                }
                contentType(io.ktor.http.ContentType.Application.Json)
                userAgent(client.userAgent)
                parameter("prettyPrint", false)
                setBody(
                    SearchBody(
                        context = client.toContext(locale, requestVisitorData, null),
                        query = query,
                        params = params,
                        continuation = continuation,
                    ),
                )
            }
        }
    }

    /**
     * Typeahead suggestions. Not an InnerTube endpoint — a JSONP array from the suggest host — but
     * it rides the same client so it honours the app's locale, proxy and connection pool. It never
     * retries: a suggestion the user has typed past is worth nothing, and the next keystroke asks again.
     */
    suspend fun searchSuggestions(query: String) =
        httpClient.get("https://suggestqueries-clients6.youtube.com/complete/search") {
            parameter("client", "youtube")
            parameter("ds", "yt")
            parameter("hl", locale.hl)
            parameter("gl", locale.gl)
            parameter("q", query)
            userAgent(YouTubeClient.WEB.userAgent)
        }

    private suspend fun webBrowse(
        client: YouTubeClient,
        body: (String?) -> BrowseBody,
    ) = mainSitePost(client, "browse", body)

    private suspend inline fun <reified T> mainSitePost(
        client: YouTubeClient,
        path: String,
        crossinline body: (String?) -> T,
    ) = withRetry {
        withVisitorDataFallback { requestVisitorData ->
            httpClient.post("https://www.youtube.com/youtubei/v1/$path") {
                headers {
                    append("X-YouTube-Client-Name", client.clientId)
                    val effectiveClientVersion =
                if (client.clientName == "WEB" || client.clientName == "MWEB") {
                    client.clientVersion
                } else {
                    clientVersionOverride ?: client.clientVersion
                }
            append("X-YouTube-Client-Version", effectiveClientVersion)
                    append("X-Origin", YouTubeClient.ORIGIN_YOUTUBE)
                    append("Referer", YouTubeClient.REFERER_YOUTUBE)
                    requestVisitorData?.let { append("X-Goog-Visitor-Id", it) }
                }
                // A channel tab, a comment section and a reel are all asked here. Signed, the
                // answer is the account's own: watch progress, the channels it follows, the feed
                // it sees. Unsigned, every one of them was a guest's page.
                loginHeaders(YouTubeClient.ORIGIN_YOUTUBE)
                contentType(ContentType.Application.Json)
                userAgent(client.userAgent)
                parameter("prettyPrint", false)
                setBody(body(requestVisitorData))
            }
        }
    }

    /**
     * Search for videos within a specific YouTube channel using the /browse endpoint.
     * Uses the channel's Search Tab (params = "EgZzZWFyY2jyBgQKAloA") with the query as a
     * top-level body field.
     *
     * @param channelId  The channel's browse ID, e.g. "UCxxxxxxxxxxxxxxxxxx"
     * @param query      The search term
     * @param continuation  Pagination token returned from a previous search call
     */
    suspend fun channelSearch(
        client: YouTubeClient,
        channelId: String,
        query: String,
        continuation: String? = null,
        searchLocale: YouTubeLocale = locale,
    ) = webBrowse(client) { requestVisitorData ->
        BrowseBody(
            context = client.toContext(searchLocale, requestVisitorData, null),
            browseId = if (continuation == null) channelId else null,
            params = if (continuation == null) "EgZzZWFyY2jyBgQKAloA" else null,
            query = if (continuation == null) query else null,
            continuation = continuation,
        )
    }

    /**
     * Browse a YouTube channel tab through the YouTube.com WEB /browse endpoint.
     *
     * Initial calls pass [channelId] and [params]; continuation calls pass only
     * [continuation].
     */
    suspend fun channelBrowse(
        client: YouTubeClient,
        channelId: String? = null,
        params: String? = null,
        continuation: String? = null,
    ) = webBrowse(client) { requestVisitorData ->
        BrowseBody(
            context = client.toContext(locale, requestVisitorData, null),
            browseId = if (continuation == null) channelId else null,
            params = if (continuation == null) params else null,
            continuation = continuation,
        )
    }

    /** What a youtube.com link points at, as the endpoint the site would follow for it. */
    suspend fun resolveUrl(
        client: YouTubeClient,
        url: String,
    ) = mainSitePost(client, "navigation/resolve_url") { requestVisitorData ->
        ResolveUrlBody(context = client.toContext(locale, requestVisitorData, null), url = url)
    }

    /** [resolveUrl] asked of YouTube Music, which alone follows a song re-released under a new id (#2306). */
    suspend fun musicResolveUrl(
        client: YouTubeClient,
        url: String,
    ) = withRetry {
        httpClient.post("navigation/resolve_url") {
            ytClient(client)
            setBody(ResolveUrlBody(context = client.toContext(locale, visitorData, null), url = url))
        }
    }

    private suspend fun <T> withVisitorDataFallback(
        includeVisitorData: Boolean = true,
        block: suspend (String?) -> T,
    ): T {
        val requestVisitorData =
            visitorData?.takeIf { includeVisitorData && it.isNotBlank() }
                ?: return block(null)
        return try {
            block(requestVisitorData)
        } catch (error: ClientRequestException) {
            if (error.response.status != HttpStatusCode.BadRequest) throw error
            val response = block(null)
            if (visitorData == requestVisitorData) {
                visitorData = null
            }
            Log.w(TAG, "InnerTube rejected visitor data; request succeeded without it")
            response
        }
    }

    /** The next page of a main-site panel whose continuation service is `/browse`. */
    suspend fun webBrowseContinuation(
        client: YouTubeClient,
        continuation: String,
    ) = webBrowse(client) { requestVisitorData ->
        BrowseBody(
            context = client.toContext(locale, requestVisitorData, null),
            browseId = null,
            params = null,
            continuation = continuation,
        )
    }

    suspend fun postCommentsBrowse(
        client: YouTubeClient,
        postId: String? = null,
        params: String? = null,
        continuation: String? = null,
    ) = postAccountAction("browse") { context ->
        // Read as the account: the reply box's params live in this response, and a guest browse
        // does not carry them, so a reply had nothing to post with.
        BrowseBody(
            context = context,
            browseId = if (continuation == null) "FEpost_detail" else null,
            params = if (continuation == null) params else null,
            continuation = continuation,
            canonicalBaseUrl =
                if (continuation == null && params == null) {
                    postId?.let { "/post/$it" }
                } else {
                    null
                },
        )
    }

    /** A player request for the paid promotion label alone: a few hundred bytes, not the whole response. */
    suspend fun paidPromotion(videoId: String) =
        withRetry {
            httpClient.post("${YouTubeClient.API_URL_YOUTUBE}player") {
                ytClient(YouTubeClient.IOS, apiUrl = YouTubeClient.API_URL_YOUTUBE)
                header("X-Goog-FieldMask", "miniPlayerByline,playabilityStatus.status")
                setBody(
                    PlayerBody(
                        context = YouTubeClient.IOS.toContext(locale, visitorData, dataSyncId),
                        videoId = videoId,
                        playlistId = null,
                    ),
                )
            }
        }

    suspend fun player(
        client: YouTubeClient,
        videoId: String,
        playlistId: String?,
        signatureTimestamp: Int?,
        poToken: String? = null,
        localeOverride: YouTubeLocale? = null,
        apiUrl: String? = null,
        fieldMask: String? = null,
    ) = withRetry {
        httpClient.post(apiUrl?.let { "${it}player" } ?: "player") {
            ytClient(client, setLogin = true, apiUrl = apiUrl)
            fieldMask?.let { header("X-Goog-FieldMask", it) }
            setBody(
                PlayerBody(
                    context =
                        client.toContext(localeOverride ?: locale, visitorData, dataSyncId).let {
                            if (client.isEmbedded) {
                                it.copy(
                                    thirdParty =
                                        Context.ThirdParty(
                                            embedUrl = "https://www.youtube.com/watch?v=$videoId",
                                        ),
                                )
                            } else {
                                it
                            }
                        },
                    videoId = videoId,
                    playlistId = playlistId,
                    playbackContext =
                        if (client.useSignatureTimestamp && signatureTimestamp != null) {
                            PlayerBody.PlaybackContext(
                                PlayerBody.PlaybackContext.ContentPlaybackContext(
                                    signatureTimestamp,
                                ),
                            )
                        } else {
                            null
                        },
                    serviceIntegrityDimensions = poToken?.let { PlayerBody.ServiceIntegrityDimensions(it) },
                ),
            )
        }
    }

    /**
     * The attested main-site player request behind the SABR path.
     *
     * [client] must be a web-like client served from `www.youtube.com/youtubei/v1` — WEB or MWEB.
     * The Android/iOS clients live on the gapis host with a different header set and do not belong
     * here.
     */
    suspend fun playerWeb(
        videoId: String,
        signatureTimestamp: Int?,
        poToken: String?,
        visitorData: String?,
        locale: YouTubeLocale,
        cpn: String?,
        reloadToken: String? = null,
        client: YouTubeClient = YouTubeClient.WEB,
    ) = withRetry {
        httpClient.post("https://www.youtube.com/youtubei/v1/player") {
            headers {
                append("X-Goog-Api-Format-Version", "1")
                append("X-YouTube-Client-Name", client.clientId)
                val effectiveClientVersion =
                if (client.clientName == "WEB" || client.clientName == "MWEB") {
                    client.clientVersion
                } else {
                    clientVersionOverride ?: client.clientVersion
                }
            append("X-YouTube-Client-Version", effectiveClientVersion)
                append("X-Origin", "https://www.youtube.com")
                append("Referer", "https://www.youtube.com/")
                visitorData?.let { append("X-Goog-Visitor-Id", it) }
            }
            contentType(ContentType.Application.Json)
            userAgent(client.userAgent)
            parameter("prettyPrint", false)
            setBody(
                PlayerBody(
                    context = client.toContext(locale, visitorData, null),
                    videoId = videoId,
                    playlistId = null,
                    playbackContext =
                        if (signatureTimestamp != null || reloadToken != null) {
                            PlayerBody.PlaybackContext(
                                contentPlaybackContext =
                                    signatureTimestamp?.let {
                                        PlayerBody.PlaybackContext.ContentPlaybackContext(
                                            signatureTimestamp = it,
                                            referer = "https://www.youtube.com/watch?v=$videoId",
                                            vis = 0,
                                            splay = false,
                                            lactMilliseconds = "-1",
                                            html5Preference = "HTML5_PREF_WANTS",
                                        )
                                    },
                                reloadPlaybackContext =
                                    reloadToken?.let {
                                        PlayerBody.PlaybackContext.ReloadPlaybackContext(
                                            PlayerBody.PlaybackContext.ReloadPlaybackContext.ReloadPlaybackParams(it),
                                        )
                                    },
                            )
                        } else {
                            null
                        },
                    serviceIntegrityDimensions = poToken?.let { PlayerBody.ServiceIntegrityDimensions(it) },
                    contentCheckOk = true,
                    racyCheckOk = true,
                    cpn = cpn,
                ),
            )
        }
    }

    suspend fun registerPlayback(
        url: String,
        cpn: String,
        playlistId: String?,
        client: YouTubeClient = YouTubeClient.WEB_REMIX,
    ) = httpClient.get(url) {
        ytClient(client, true)
        parameter("ver", "2")
        parameter("c", client.clientName)
        parameter("cpn", cpn)

        if (playlistId != null) {
            parameter("list", playlistId)
            parameter("referrer", "https://music.youtube.com/playlist?list=$playlistId")
        }
    }

    /**
     * The account's own home feed. `FEwhat_to_watch` is the id the web client asks for; without it
     * the response is the generic shelf, signed in or not.
     */
    suspend fun accountHomeFeed(): String = accountFeed("FEwhat_to_watch")

    /** The account's subscription videos. */
    suspend fun accountSubscriptionsFeed(): String = accountFeed("FEsubscriptions")

    /** The channels the account subscribes to. */
    suspend fun accountChannelsFeed(): String = accountFeed("FEchannels")

    /** The account's own and saved playlists. */
    suspend fun accountPlaylistsFeed(): String = accountFeed("FEplaylist_aggregation")

    /** The account's music library: the playlists that only YouTube Music shows. */
    suspend fun accountMusicPlaylistsFeed(): String = accountFeed("FEmusic_liked_playlists")

    /** One playlist, by its PL id, asked the way the account feed is asked. */
    suspend fun accountPlaylistFeed(playlistId: String): String = accountFeed("VL$playlistId")

    /** The next page of the library: the first one is often a single section. */
    suspend fun accountLibraryContinuation(continuation: String): String =
        postAccountBrowse(YouTubeClient.WEB, "FElibrary", continuation)

    /** The library page: watch later, liked, and the playlists beside them. */
    suspend fun accountLibraryFeed(): String = accountFeed("FElibrary")

    /** The account's watch history, newest first. */
    suspend fun accountHistoryFeed(): String = accountFeed("FEhistory")

    /** The account's liked videos: the `LL` playlist, which the web client browses as `VLLL`. */
    suspend fun accountLikedVideosFeed(): String = accountFeed("VLLL")

    private suspend fun accountFeed(browseId: String): String {
        // The account these feeds belong to, read from the page first: an unread login is u/0, and
        // a brand channel's channels and subscriptions live under its own page id.
        ensureSessionScope()
        val web = postAccountBrowse(YouTubeClient.WEB, browseId)
        if (web.listsRows()) return web
        // A signed WEB page that lists no row at all is an answer about the client, not about the
        // account: the same cookie on the mobile web client returns the rows. The first body is
        // kept as the result when neither answers, so a caller never loses the error it carried.
        val mobile = postAccountBrowse(YouTubeClient.MWEB, browseId)
        return if (mobile.listsRows()) mobile else web
    }

    /** One browse of an account page, with the status and the start of the body logged when it is bare. */
    /**
     * The account's own menu: display name, handle, email and avatar.
     *
     * A different path from browse, so it gets its own post rather than a parameter on accountFeed.
     */
    suspend fun accountMenuFeed(): String {
        ensureSessionScope()
        val effective =
            if (accountClientVersion != null) {
                YouTubeClient.WEB.copy(clientVersion = accountClientVersion!!)
            } else {
                YouTubeClient.WEB
            }
        return httpClient
            .post("https://www.youtube.com/youtubei/v1/account/account_menu") {
                expectSuccess = false
                ytClient(effective, setLogin = true, apiUrl = YouTubeClient.API_URL_YOUTUBE)
                accountVisitorData?.let {
                    headers.remove("X-Goog-Visitor-Id")
                    header("X-Goog-Visitor-Id", it)
                }
                header("X-Youtube-Bootstrap-Logged-In", "true")
                setBody(
                    BrowseBody(
                        context =
                            effective.copy(loginSupported = true).toContext(
                                locale,
                                accountVisitorData ?: visitorData,
                                pageId?.takeIf { it.isNotBlank() },
                            ),
                        browseId = "",
                        params = null,
                        continuation = null,
                    ),
                )
                parameter("prettyPrint", false)
            }.body<String>()
    }

    /**
     * The account's own search history.
     *
     * Not an InnerTube call: the web box reads it from `complete/search`, authenticated by the
     * session cookies alone, with a `tok` taken from a signed-in page's `PSUGGEST_TOKEN`.
     */
    suspend fun accountSearchHistory(): List<String> {
        ensureSessionScope()
        val page =
            runCatching {
                httpClient.get("https://www.youtube.com/account") {
                    cookie?.let { header(HttpHeaders.Cookie, it) }
                }.body<String>()
            }.getOrNull() ?: return emptyList()
        val token =
            Regex("\"PSUGGEST_TOKEN\"\\s*:\\s*\"([^\"]+)\"").find(page)?.groupValues?.get(1)
                ?: return emptyList()
        val body =
            runCatching {
                httpClient.get(
                    "https://www.youtube.com/complete/search" +
                        "?ds=yt&hl=en&client=youtube&gs_ri=youtube&tok=$token&q=&cp=0",
                ) {
                    cookie?.let { header(HttpHeaders.Cookie, it) }
                }.body<String>()
            }.getOrNull() ?: return emptyList()
        // Each item is [query, type, [subtypes], extras]; history is type 35 with subtype 39, and
        // plain suggestions are type 0, so the subtype is what separates them.
        return Regex("\\[\"([^\"]+)\",\\s*35,\\s*\\[([0-9,]+)\\]")
            .findAll(body)
            .filter { match -> "39" in match.groupValues[2].split(',') }
            .map { it.groupValues[1] }
            .distinct()
            .toList()
    }

    /**
     * A write to the account, built exactly like the account's own reads.
     *
     * The page's client version, its visitor id, and the bootstrap header are what separate a signed
     * request from a guest one; without them YouTube answers success and changes nothing.
     */
    /**
     * The headers that make a request come from the account rather than a guest.
     *
     * Shared by [postAccountAction] and by the uploads, which cannot use it: they are multipart
     * requests on the music origin, so they build their own body and only need these.
     */
    private suspend fun HttpRequestBuilder.applyAccountHeaders() {
        val effective =
            if (accountClientVersion != null) {
                YouTubeClient.WEB.copy(clientVersion = accountClientVersion!!)
            } else {
                YouTubeClient.WEB
            }
        ytClient(effective, setLogin = true, apiUrl = YouTubeClient.API_URL_YOUTUBE)
        accountVisitorData?.let {
            headers.remove("X-Goog-Visitor-Id")
            header("X-Goog-Visitor-Id", it)
        }
        header("X-Youtube-Bootstrap-Logged-In", "true")
        accountApiKey?.let { parameter("key", it) }
    }

    private suspend fun postAccountAction(
        path: String,
        build: (com.pebblify.youtube.innertube.models.Context) -> Any,
    ) = httpClient.post("https://www.youtube.com/youtubei/v1/$path") {
        expectSuccess = false
        // One place for the account headers, so a write here and an upload cannot drift apart.
        applyAccountHeaders()
        val effective =
            if (accountClientVersion != null) {
                YouTubeClient.WEB.copy(clientVersion = accountClientVersion!!)
            } else {
                YouTubeClient.WEB
            }
        setBody(
            build(
                effective.copy(loginSupported = true).toContext(
                    locale,
                    accountVisitorData ?: visitorData,
                    pageId?.takeIf { it.isNotBlank() },
                ),
            ),
        )
        parameter("prettyPrint", false)
    }.also { response ->
        if (!response.status.isSuccess()) {
            val body = runCatching { response.bodyAsText().take(300) }.getOrDefault("")
            android.util.Log.w("PebbleTube", "account write $path failed: ${response.status} $body")
        }
    }

    private suspend fun postAccountBrowse(
        client: YouTubeClient,
        browseId: String,
        continuation: String? = null,
    ): String {
        // The page's own version, not the app's pinned one: an authenticated session belongs to the
        // client the cookie was made for, and a version YouTube never handed out is answered guest.
        val effective =
            if (client == YouTubeClient.WEB && accountClientVersion != null) {
                client.copy(clientVersion = accountClientVersion!!)
            } else {
                client
            }
        val response =
            httpClient.post("https://www.youtube.com/youtubei/v1/browse") {
                expectSuccess = false
                // The origin has to match the host, or YouTube answers 400 "Origin doesn't match Host".
                ytClient(effective, setLogin = true, apiUrl = YouTubeClient.API_URL_YOUTUBE)
                accountVisitorData?.let { headers.remove("X-Goog-Visitor-Id"); header("X-Goog-Visitor-Id", it) }
                // What the site sends about its own session. Without it the rows come back in the
                // guest state even when the account is named correctly.
                header("X-Youtube-Bootstrap-Logged-In", "true")
                setBody(
                    BrowseBody(
                        context =
                            effective.copy(loginSupported = true).toContext(
                                locale,
                                accountVisitorData ?: visitorData,
                                pageId?.takeIf { it.isNotBlank() },
                            ),
                        browseId = if (continuation == null) browseId else null,
                        params = null,
                        continuation = continuation,
                    ),
                )
                parameter("prettyPrint", false)
                accountApiKey?.let { parameter("key", it) }
            }
        val body = response.bodyAsText()
        if (!response.status.isSuccess() || !body.listsRows()) {
            Log.w(
                "PebbleAuth",
                "browse $browseId via ${client.clientName} -> ${response.status.value}, " +
                    "${body.length} chars: ${body.take(280)}",
            )
        }
        return body
    }

    /** True when a body carries at least one row the account parsers can read. */
    private fun String.listsRows(): Boolean =
        "videoRenderer" in this ||
            "gridVideoRenderer" in this ||
            "lockupViewModel" in this ||
            "channelRenderer" in this ||
            "compactChannelRenderer" in this ||
            "playlistRenderer" in this

    suspend fun browse(
        client: YouTubeClient,
        browseId: String? = null,
        params: String? = null,
        continuation: String? = null,
        setLogin: Boolean = false,
        formData: BrowseBody.FormData? = null,
    ) = withRetry {
        // A signed request keeps the client the caller asked for. WEB_REMIX and WEB both accept a
        // login, and the signing below adds the cookie to either. Replacing the client with WEB was
        // what emptied every music page for a signed-in reader: WEB answers with video renderers
        // (shelfRenderer, videoRenderer), and the music pages only parse music ones.
        val signed = setLogin || useLoginForBrowse
        if (signed) ensureSessionScope()
        httpClient.post("browse") {
            ytClient(client, setLogin = signed)
            setBody(
                BrowseBody(
                    context =
                        client.toContext(
                            locale,
                            visitorData,
                            // A channel id, or nothing. An account number here is what a music
                            // client accepts; the video clients refuse it and answer as a guest.
                            if (signed && dataSyncId?.startsWith("UC") == true) dataSyncId else null,
                        ),
                    browseId = browseId,
                    params = params,
                    continuation = continuation,
                    formData = formData,
                ),
            )
        }
    }

    suspend fun reel(
        client: YouTubeClient,
        sequenceParams: String,
    ) = mainSitePost(client, "reel/reel_watch_sequence") { requestVisitorData ->
        ReelBody(
            context = client.toContext(locale, requestVisitorData, null),
            sequenceParams = sequenceParams,
        )
    }

    /**
     * One reel's overlay. Only the id is required: the WEB overlay is complete without a signature
     * timestamp or the reel's own `playerParams`, which matter only to the inline player response
     * this never asks for.
     */
    suspend fun reelItemWatch(
        client: YouTubeClient,
        videoId: String,
        playerParams: String? = null,
        disablePlayerResponse: Boolean = true,
    ) = mainSitePost(client, "reel/reel_item_watch") { requestVisitorData ->
        ReelItemWatchBody(
            context = client.toContext(locale, requestVisitorData, null),
            playerRequest = ReelItemWatchBody.PlayerRequest(videoId = videoId, params = playerParams),
            disablePlayerResponse = disablePlayerResponse,
        )
    }

    suspend fun next(
        client: YouTubeClient,
        videoId: String?,
        playlistId: String?,
        playlistSetVideoId: String?,
        index: Int?,
        params: String?,
        continuation: String? = null,
    ) = withRetry {
        httpClient.post("next") {
            ytClient(client, setLogin = true)
            setBody(
                NextBody(
                    context = client.toContext(locale, visitorData, dataSyncId),
                    videoId = videoId,
                    playlistId = playlistId,
                    playlistSetVideoId = playlistSetVideoId,
                    index = index,
                    params = params,
                    continuation = continuation,
                ),
            )
        }
    }

    private fun HttpRequestBuilder.webYouTubeHeaders(
        client: YouTubeClient,
        visitor: String? = visitorData,
        signed: Boolean = true,
    ) {
        headers {
            append("X-Goog-Api-Format-Version", "1")
            append("X-YouTube-Client-Name", client.clientId)
            val effectiveClientVersion =
                if (client.clientName == "WEB" || client.clientName == "MWEB") {
                    client.clientVersion
                } else {
                    clientVersionOverride ?: client.clientVersion
                }
            append("X-YouTube-Client-Version", effectiveClientVersion)
            append("X-Origin", "https://www.youtube.com")
            append("Referer", "https://www.youtube.com/")
            visitor?.let { append("X-Goog-Visitor-Id", it) }
        }
        // The watch page is where the session shows: the like state, the account's own sidebar.
        // A guest sends nothing here because there is no cookie to send.
        if (signed) loginHeaders(YouTubeClient.ORIGIN_YOUTUBE)
        contentType(ContentType.Application.Json)
        userAgent(client.userAgent)
        parameter("prettyPrint", false)
    }

    /**
     * The watch page for [videoId] or one of its continuations, on the main site.
     *
     * The comment section and the chat seed only exist on the web watch response, so this posts to
     * the main site rather than the music API the default request points at.
     */
    suspend fun nextWatch(
        videoId: String? = null,
        continuation: String? = null,
        playlistId: String? = null,
    ) = withRetry {
        val client = webClients.live(YouTubeClient.WEB)
        httpClient.post("https://www.youtube.com/youtubei/v1/next") {
            webYouTubeHeaders(client)
            setBody(
                NextBody(
                    context = client.toContext(locale, visitorData, null),
                    videoId = videoId,
                    playlistId = playlistId,
                    playlistSetVideoId = null,
                    index = null,
                    params = null,
                    continuation = continuation,
                ),
            )
        }
    }

    /**
     * The watch page's owner row alone, which is where a collaboration lists its channels and
     * avatar stack: a couple of kilobytes instead of the whole page.
     */
    suspend fun watchOwner(videoId: String) =
        withRetry {
            val client = webClients.live(YouTubeClient.WEB)
            httpClient.post("https://www.youtube.com/youtubei/v1/next") {
                webYouTubeHeaders(client)
                header("X-Goog-FieldMask", WATCH_OWNER_FIELDS)
                setBody(
                    NextBody(
                        context = client.toContext(locale, visitorData, null),
                        videoId = videoId,
                        playlistId = null,
                        playlistSetVideoId = null,
                        index = null,
                        params = null,
                        continuation = null,
                    ),
                )
            }
        }

    /** The watch page's refreshed counts and date, on the same host and headers as [nextWatch]. */
    suspend fun updatedMetadata(
        videoId: String? = null,
        continuation: String? = null,
    ) = withRetry {
        val client = webClients.live(YouTubeClient.WEB)
        httpClient.post("https://www.youtube.com/youtubei/v1/updated_metadata") {
            webYouTubeHeaders(client)
            setBody(
                UpdatedMetadataBody(
                    context = client.toContext(locale, visitorData, null),
                    videoId = videoId,
                    continuation = continuation,
                ),
            )
        }
    }

    /**
     * YouTube's Timed comments for the comment section [continuation] opens. Only the iOS client
     * accepts the Timed filter without a login; Android answers it with HTTP 400 and the web has no
     * Timed order at all. The web section's token works here as it is. The comments and their times
     * are all in the entity mutations; asking for those alone takes about 0.7 s and 18 KB, against
     * 15 s and 600 KB for the server-drawn rows Flow doesn't read.
     */
    suspend fun timedComments(continuation: String) =
        withRetry {
            val client = YouTubeClient.IOS
            httpClient.post("${YouTubeClient.API_URL_YOUTUBE}next") {
                ytClient(client, apiUrl = YouTubeClient.API_URL_YOUTUBE)
                header("X-Goog-FieldMask", "frameworkUpdates.entityBatchUpdate.mutations")
                setBody(
                    NextBody(
                        context = client.toContext(locale, visitorData, null),
                        videoId = null,
                        playlistId = null,
                        playlistSetVideoId = null,
                        index = null,
                        params = null,
                        continuation = continuation,
                        formData = TIMED_COMMENTS_FILTER,
                    ),
                )
            }
        }

    /**
     * A mix's queue on the main site. Sent without the visitor id: with it, YouTube answers with a
     * queue personalised for this visitor that leaves out the video the mix is named after.
     */
    suspend fun nextMix(
        videoId: String?,
        playlistId: String,
    ) = withRetry {
        val client = webClients.live(YouTubeClient.WEB)
        httpClient.post("https://www.youtube.com/youtubei/v1/next") {
            // Unsigned on purpose, like the missing visitor id: a mix personalised for the account
            // can leave out the video the mix is named after.
            webYouTubeHeaders(client, visitor = null, signed = false)
            setBody(
                NextBody(
                    context = client.toContext(locale, null, null),
                    videoId = videoId,
                    playlistId = playlistId,
                    playlistSetVideoId = null,
                    index = null,
                    params = null,
                    continuation = null,
                ),
            )
        }
    }

    suspend fun getLiveChat(
        continuation: String,
        offsetMs: Long? = null,
        replay: Boolean = false,
    ) = withRetry {
        val client = webClients.live(YouTubeClient.WEB)
        val endpoint = if (replay) "get_live_chat_replay" else "get_live_chat"
        // Read as the account: a guest chat carries no send params, so a message typed into it had
        // nothing to post with and the send was dropped.
        postAccountAction("live_chat/$endpoint") { context ->
            GetLiveChatBody(
                context = context,
                continuation = continuation,
                currentPlayerState =
                    offsetMs?.let {
                        GetLiveChatBody.CurrentPlayerState(playerOffsetMs = it.toString())
                    },
            )
        }
    }

    suspend fun getSearchSuggestions(
        client: YouTubeClient,
        input: String,
    ) = httpClient.post("music/get_search_suggestions") {
        ytClient(client)
        setBody(
            GetSearchSuggestionsBody(
                context = client.toContext(locale, visitorData, null),
                input = input,
            ),
        )
    }

    suspend fun getQueue(
        client: YouTubeClient,
        videoIds: List<String>?,
        playlistId: String?,
    ) = withRetry {
        httpClient.post("music/get_queue") {
            ytClient(client)
            setBody(
                GetQueueBody(
                    context = client.toContext(locale, visitorData, null),
                    videoIds = videoIds,
                    playlistId = playlistId,
                ),
            )
        }
    }

    suspend fun getTranscript(
        client: YouTubeClient,
        videoId: String,
    ) = httpClient.post("https://music.youtube.com/youtubei/v1/get_transcript") {
        parameter("key", "AIzaSyC9XL3ZjWddXya6X74dJoCTL-WEYFDNX3")
        headers {
            append("Content-Type", "application/json")
        }
        setBody(
            GetTranscriptBody(
                context = client.toContext(locale, null, null),
                params = Base64.Default.encode("\n${11.toChar()}$videoId".toByteArray()),
            ),
        )
    }

    suspend fun getSwJsData() = httpClient.get("https://music.youtube.com/sw.js_data")

    /** Mints a new visitor: no visitorData goes out, so the answer is not the one in use. */
    suspend fun visitorId(client: YouTubeClient) =
        withRetry {
            httpClient.post("https://www.youtube.com/youtubei/v1/visitor_id") {
                webYouTubeHeaders(client, visitor = null)
                setBody(VisitorIdBody(context = client.toContext(locale, null, null)))
            }
        }

    /** The service worker [origin] serves to [userAgent]; it carries that site's client version. */
    suspend fun getServiceWorker(
        origin: String,
        userAgent: String,
    ): String =
        httpClient
            .get("$origin/sw.js") {
                header("Origin", origin)
                header("Referer", origin)
                userAgent(userAgent)
            }.bodyAsText()

    suspend fun accountMenu(client: YouTubeClient) =
        httpClient.post("account/account_menu") {
            ytClient(client, setLogin = true)
            setBody(AccountMenuBody(client.toContext(locale, visitorData, dataSyncId)))
        }

    suspend fun likeVideo(
        client: YouTubeClient,
        videoId: String,
    ) = postAccountAction("like/like") { context ->
        LikeBody(
            context = context,
            target = LikeBody.Target.VideoTarget(videoId),
        )
    }

    suspend fun unlikeVideo(
        client: YouTubeClient,
        videoId: String,
    ) = postAccountAction("like/removelike") { context ->
        LikeBody(
            context = context,
            target = LikeBody.Target.VideoTarget(videoId),
        )
    }

    /**
     * The video's own `createCommentParams`, taken from its watch page.
     *
     * Read off the raw body rather than through the model: the value sits deep in the watch-next
     * tree and moves between builds, but the key is stable.
     */
    suspend fun commentParams(
        client: YouTubeClient,
        videoId: String,
    ): String? {
        val body =
            runCatching {
                // Asked as the account: a guest `next` carries no comment box, so the params that
                // let a comment be posted are only present on the signed-in response.
                postAccountAction("next") { context ->
                    NextBody(
                        context = context,
                        videoId = videoId,
                        playlistId = null,
                        playlistSetVideoId = null,
                        index = null,
                        params = null,
                        continuation = null,
                    )
                }.body<String>()
            }.getOrNull() ?: return null
        // Walked rather than matched: the key can appear inside a string value elsewhere in the
        // tree, and a pattern cannot tell the field from its mention.
        val found =
            commentParamsIn(runCatching { kotlinx.serialization.json.Json.parseToJsonElement(body) }.getOrNull())
        if (found == null) {
            // A response with no comment box is the reason a post has nothing to send, so it says so
            // rather than leaving the caller to guess at an empty result.
            android.util.Log.w("InnerTube", "no createCommentParams in a ${body.length}-char next response")
        }
        return found
    }

    /** The first `createCommentParams` in the tree, or null. */
    private fun commentParamsIn(
        element: kotlinx.serialization.json.JsonElement?,
    ): String? =
        when (element) {
            is kotlinx.serialization.json.JsonObject ->
                (element["createCommentParams"] as? kotlinx.serialization.json.JsonPrimitive)
                    ?.contentOrNull
                    ?: element.values.firstNotNullOfOrNull { commentParamsIn(it) }

            is kotlinx.serialization.json.JsonArray ->
                element.firstNotNullOfOrNull { commentParamsIn(it) }

            else -> null
        }

    /** Posts [text] on a video, with that video's own createCommentParams. */
    suspend fun createComment(
        client: YouTubeClient,
        params: String,
        text: String,
    ) = postAccountAction("comment/create_comment") { context ->
        com.pebblify.youtube.innertube.models.body.CreateCommentBody(
            context = context,
            commentText = text,
            createCommentParams = params,
        )
    }

    /** Answers a comment, given that comment's own createReplyParams. */
    suspend fun createCommentReply(
        client: YouTubeClient,
        params: String,
        text: String,
    ) = postAccountAction("comment/create_comment_reply") { context ->
        com.pebblify.youtube.innertube.models.body.CreateCommentReplyBody(
            context = context,
            commentText = text,
            createReplyParams = params,
        )
    }

    /** Likes, unlikes or removes a comment, with that comment's own action params. */
    suspend fun performCommentAction(
        client: YouTubeClient,
        commentId: String,
        params: String,
        action: String,
    ) = postAccountAction("comment/perform_comment_action") { context ->
        com.pebblify.youtube.innertube.models.body.CommentActionBody(
                context = context,
                actions =
                    listOf(
                        com.pebblify.youtube.innertube.models.body.CommentActionBody.Action(
                            action = action,
                            commentActionParams =
                                com.pebblify.youtube.innertube.models.body.CommentActionBody.CommentActionParams(
                                    commentId = commentId,
                                    params = params,
                                ),
                        ),
                    ),
            )
    }

    /** Sends one message into a live chat, with that stream's own send params. */
    suspend fun sendLiveChatMessage(
        client: YouTubeClient,
        params: String,
        text: String,
    ) = postAccountAction("live_chat/send_message") { context ->
        // The account action supplies the context, so the body carries the params and the message.
        kotlinx.serialization.json.buildJsonObject {
            put(
                "context",
                kotlinx.serialization.json.Json.encodeToJsonElement(
                    com.pebblify.youtube.innertube.models.Context.serializer(),
                    context,
                ),
            )
            put("params", kotlinx.serialization.json.JsonPrimitive(params))
            put(
                "richMessage",
                kotlinx.serialization.json.buildJsonObject {
                    put("text", kotlinx.serialization.json.JsonPrimitive(text))
                },
            )
        }
    }

    suspend fun subscribeChannel(
        client: YouTubeClient,
        channelId: String,
    ) = postAccountAction("subscription/subscribe") { context ->
        SubscribeBody(context = context, channelIds = listOf(channelId))
    }

    suspend fun unsubscribeChannel(
        client: YouTubeClient,
        channelId: String,
    ) = postAccountAction("subscription/unsubscribe") { context ->
        SubscribeBody(context = context, channelIds = listOf(channelId))
    }

    suspend fun likePlaylist(
        client: YouTubeClient,
        playlistId: String,
    ) = postAccountAction("like/like") { context ->
        LikeBody(
            context = context,
            target = LikeBody.Target.PlaylistTarget(playlistId),
        )
    }

    suspend fun unlikePlaylist(
        client: YouTubeClient,
        playlistId: String,
    ) = postAccountAction("like/removelike") { context ->
        LikeBody(
            context = context,
            target = LikeBody.Target.PlaylistTarget(playlistId),
        )
    }

    suspend fun addToPlaylist(
        client: YouTubeClient,
        playlistId: String,
        videoId: String,
    ) = postAccountAction("browse/edit_playlist") { context ->
        EditPlaylistBody(
            context = context,
            playlistId = playlistId.removePrefix("VL"),
            actions =
                listOf(
                    Action.AddVideoAction(addedVideoId = videoId),
                ),
        )
    }

    suspend fun addPlaylistToPlaylist(
        client: YouTubeClient,
        playlistId: String,
        addPlaylistId: String,
    ) = postAccountAction("browse/edit_playlist") { context ->
        EditPlaylistBody(
            context = context,
            playlistId = playlistId.removePrefix("VL"),
            actions =
                listOf(
                    Action.AddPlaylistAction(addedFullListId = addPlaylistId),
                ),
        )
    }

    suspend fun removeFromPlaylist(
        client: YouTubeClient,
        playlistId: String,
        videoId: String,
        setVideoId: String,
    ) = postAccountAction("browse/edit_playlist") { context ->
        EditPlaylistBody(
            context = context,
            playlistId = playlistId.removePrefix("VL"),
            actions =
                listOf(
                    Action.RemoveVideoAction(
                        removedVideoId = videoId,
                        setVideoId = setVideoId,
                    ),
            ),
        )
    }

    suspend fun moveSongPlaylist(
        client: YouTubeClient,
        playlistId: String,
        setVideoId: String,
        successorSetVideoId: String?,
    ) = postAccountAction("browse/edit_playlist") { context ->
        EditPlaylistBody(
            context = context,
            playlistId = playlistId,
            actions =
                listOf(
                    Action.MoveVideoAction(
                        movedSetVideoIdSuccessor = successorSetVideoId,
                        setVideoId = setVideoId,
                    ),
            ),
        )
    }

    suspend fun createPlaylist(
        client: YouTubeClient,
        title: String,
    ) = postAccountAction("playlist/create") { context ->
        CreatePlaylistBody(
            context = context,
            title = title,
        )
    }

    suspend fun renamePlaylist(
        client: YouTubeClient,
        playlistId: String,
        name: String,
    ) = postAccountAction("browse/edit_playlist") { context ->
        EditPlaylistBody(
            context = context,
            playlistId = playlistId,
            actions =
                listOf(
                    Action.RenamePlaylistAction(
                        playlistName = name,
                    ),
            ),
        )
    }

    suspend fun getUploadCustomThumbnailLink(
        client: YouTubeClient,
        contentLength: Int,
    ) = httpClient.post("https://music.youtube.com/playlist_image_upload/playlist_custom_thumbnail") {
        applyAccountHeaders()
        headers {
            append("X-Goog-Upload-Command", "start")
            append("X-Goog-Upload-Protocol", "resumable")
            append("X-Goog-Upload-Header-Content-Length", contentLength.toString())
        }
    }

    suspend fun uploadCustomThumbnail(
        client: YouTubeClient,
        uploadId: String,
        image: ByteArray,
    ) = httpClient.post("https://music.youtube.com/playlist_image_upload/playlist_custom_thumbnail") {
        applyAccountHeaders()
        parameter("upload_id", uploadId)
        parameter("upload_protocol", "resumable")
        headers {
            append("X-Goog-Upload-Command", "upload, finalize")
            append("X-Goog-Upload-Offset", "0")
        }
        setBody(image)
    }

    suspend fun setThumbnailPlaylist(
        client: YouTubeClient,
        playlistId: String,
        blobId: String,
    ) = postAccountAction("browse/edit_playlist") { context ->
        EditPlaylistBody(
            context = context,
            playlistId = playlistId,
            actions =
                listOf(
                    Action.SetCustomThumbnailAction(
                        addedCustomThumbnail =
                            Action.SetCustomThumbnailAction.AddedCustomThumbnail(
                                playlistScottyEncryptedBlobId = blobId,
                        ),
                    ),
            ),
        )
    }

    suspend fun removeThumbnailPlaylist(
        client: YouTubeClient,
        playlistId: String,
    ) = postAccountAction("browse/edit_playlist") { context ->
        EditPlaylistBody(
            context = context,
            playlistId = playlistId,
            actions =
                listOf(
                    Action.RemoveCustomThumbnailAction(),
            ),
        )
    }

    suspend fun deletePlaylist(
        client: YouTubeClient,
        playlistId: String,
    ) = postAccountAction("playlist/delete") { context ->
        PlaylistDeleteBody(
            context = context,
            playlistId = playlistId,
        )
    }

    suspend fun returnYouTubeDislike(videoId: String) =
        httpClient.get("https://returnyoutubedislikeapi.com/Votes?videoId=$videoId") {
            contentType(ContentType.Application.Json)
        }

    suspend fun getMediaInfo(videoId: String): Result<MediaInfo> =
        runCatching {
            val response = next(client = webClients.live(YouTubeClient.WEB), videoId, null, null, null, null, null).body<NextResponse>()
            val playerResponse =
                player(
                    client = YouTubeClient.ANDROID,
                    videoId = videoId,
                    playlistId = null,
                    signatureTimestamp = null,
                ).body<PlayerResponse>()

            val baseForInfo =
                response.contents.twoColumnWatchNextResults
                    ?.results
                    ?.results
                    ?.content
                    ?.find {
                        it?.videoSecondaryInfoRenderer != null
                    }?.videoSecondaryInfoRenderer

            val baseForTitle =
                response.contents.twoColumnWatchNextResults
                    ?.results
                    ?.results
                    ?.content
                    ?.find {
                        it?.videoPrimaryInfoRenderer != null
                    }?.videoPrimaryInfoRenderer

            val rytdEnabled = PlayerPreferences(PebbleApplication.appContext).rytdEnabled.first()
            val returnYouTubeDislikeResponse =
                if (rytdEnabled) {
                    returnYouTubeDislike(videoId).body<ReturnYouTubeDislikeResponse>()
                } else {
                    null
                }

            val bestAudio =
                playerResponse.streamingData
                    ?.adaptiveFormats
                    ?.filter { it.isAudio }
                    ?.maxByOrNull { it.bitrate }
                    ?: playerResponse.streamingData
                        ?.formats
                        ?.filter { it.isAudio }
                        ?.maxByOrNull { it.bitrate }

            return@runCatching MediaInfo(
                videoId = videoId,
                title =
                    baseForTitle
                        ?.title
                        ?.runs
                        ?.firstOrNull()
                        ?.text,
                author =
                    baseForInfo
                        ?.owner
                        ?.videoOwnerRenderer
                        ?.title
                        ?.runs
                        ?.firstOrNull()
                        ?.text,
                authorId =
                    baseForInfo
                        ?.owner
                        ?.videoOwnerRenderer
                        ?.navigationEndpoint
                        ?.browseEndpoint
                        ?.browseId,
                authorThumbnail =
                    baseForInfo
                        ?.owner
                        ?.videoOwnerRenderer
                        ?.thumbnail
                        ?.thumbnails
                        ?.find {
                            it.height == 48
                        }?.url
                        ?.replace("s48", "s960"),
                description = baseForInfo?.attributedDescription?.content,
                subscribers =
                    baseForInfo
                        ?.owner
                        ?.videoOwnerRenderer
                        ?.subscriberCountText
                        ?.simpleText
                        ?.trim(),
                uploadDate = baseForTitle?.dateText?.simpleText,
                viewCount = returnYouTubeDislikeResponse?.viewCount,
                like = returnYouTubeDislikeResponse?.likes,
                dislike = returnYouTubeDislikeResponse?.dislikes,
                durationSeconds =
                    playerResponse.videoDetails?.lengthSeconds?.toIntOrNull()
                        ?: bestAudio
                            ?.approxDurationMs
                            ?.toLongOrNull()
                            ?.div(1000L)
                            ?.toInt(),
                mimeType = bestAudio?.mimeType,
                bitrate = bestAudio?.bitrate?.toLong(),
                sampleRate = bestAudio?.audioSampleRate,
                frameRate = bestAudio?.fps,
                width = bestAudio?.width,
                height = bestAudio?.height,
                contentLength = bestAudio?.contentLength.toString(),
                qualityLabel = bestAudio?.qualityLabel,
                videoId_tag = bestAudio?.itag,
            )
        }
}
