package com.pebblify.youtube.ui.screens.settings.about

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Hall of Fame: the people who helped build PebbleTube.
 *
 * Ported from the browser app's `HallOfFame.kt`, which is itself a port of PackageMe's sync.
 *
 *   - The list is one small JSON message on a public ntfy.sh topic. No account, no key, no server of
 *     ours. The owner publishes; every device reads the newest message, keeps a cached copy, and a
 *     fresh install starts from [DEFAULT].
 *   - A member only needs a GitHub or Telegram handle. Name, bio and picture are read from the public
 *     pages — GitHub's API first, then its og tags; Telegram's og tags — and pictures are cached in
 *     the app's own folder so they show offline.
 *   - Admin is a tap counter on the version line, then a code name and password. Those are compiled
 *     into the app: they keep casual users out of the editor, and they are not a secret. Anyone who
 *     learns [TOPIC] can publish a list, so keep it unlisted.
 *   - ntfy keeps a message for about 12 hours, so the admin's phone republishes when the list is
 *     older than five hours.
 */
class HallOfFame(private val context: Context) {
    companion object {
        const val BASE = "https://ntfy.sh/"

        /**
         * The shared channel. This one is PebbleTube's own — the browser app has a different topic,
         * and publishing to that would put both apps' lists in one place.
         */
        const val TOPIC = "pebbletube_hof_7c41b8e2a9"

        /**
         * The editor's sign-in, the same pair the browser app uses.
         *
         * Checked on the phone, so it keeps casual users out of the editor — it is not a secret, and
         * it is in a public repository. The list itself is protected only by [TOPIC] being unlisted.
         */
        const val ADMIN_USER = "SwitchToMonk"
        const val ADMIN_PASS = "BonkerUnkilBonki"

        const val UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/124.0 Mobile Safari/537.36"
        private const val MAX_BYTES = 3900
    }

    private val prefs = context.getSharedPreferences("pebbletube_hof", Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())
    private val dir = File(context.filesDir, "hof").apply { mkdirs() }

    var members by mutableStateOf(listOf<JSONObject>()); private set
    var admin by mutableStateOf(prefs.getBoolean("admin", false)); private set
    var syncing by mutableStateOf(false); private set

    /** Admin-only progress line ("Sending to the server…"), null when idle. */
    var upload by mutableStateOf<String?>(null); private set
    private var dirty = false
    private var taps = 0
    private var tapAt = 0L

    init { members = loadCached() }

    // ---------------------------------------------------------------- data
    private fun default(): List<JSONObject> =
        listOf(
            JSONObject()
                .put("login", "SwitchToWork")
                .put("name", "")
                .put("helped", "Built PebbleTube and the design language it uses."),
        )

    private fun loadCached(): List<JSONObject> =
        runCatching {
            val a = JSONArray(prefs.getString("list", null) ?: return@runCatching default())
            (0 until a.length()).map { a.getJSONObject(it) }.ifEmpty { default() }
        }.getOrDefault(default())

    private fun saveList(list: List<JSONObject>) {
        members = list
        prefs.edit().putString("list", JSONArray(list).toString()).apply()
    }

    fun clean(value: String?): String =
        (value ?: "")
            .replace(Regex("^https?://(www\\.)?(github\\.com|t\\.me|telegram\\.me)/"), "")
            .removePrefix("@")
            .trimEnd('/')
            .split(Regex("[/?#]"))[0]
            .trim()

    fun key(m: JSONObject): String =
        clean(m.optString("login"))
            .ifBlank { clean(m.optString("telegram")) }
            .ifBlank { m.optString("name") }
            .lowercase()

    fun handle(m: JSONObject): String =
        clean(m.optString("login")).ifBlank { clean(m.optString("telegram")) }

    /** The name once one is known, else the handle. */
    fun label(m: JSONObject): String {
        val name = str(m, "name")
        val h = handle(m)
        return when {
            name.isNotBlank() && !name.equals(h, true) && !name.equals("@$h", true) -> name
            h.isNotBlank() -> "@$h"
            else -> "Someone"
        }
    }

    /** A JSON null reads back as the word "null", so it is treated as empty everywhere. */
    private fun str(m: JSONObject, key: String): String =
        m.optString(key).takeIf { it.isNotBlank() && it != "null" }.orEmpty()

    fun about(m: JSONObject): String = str(m, "bio")

    fun contribution(m: JSONObject): String = str(m, "helped")

    // ---------------------------------------------------------------- admin
    fun versionTap(): String? {
        val now = System.currentTimeMillis()
        if (now - tapAt > 2500) taps = 0
        tapAt = now
        taps++
        if (taps < 7) return if (taps >= 4) "${7 - taps} more taps" else null
        taps = 0
        return if (admin) "Admin access is already on" else "login"
    }

    fun signIn(user: String, pass: String): Boolean {
        if (user.trim().equals(ADMIN_USER, true) && pass.trim() == ADMIN_PASS) {
            admin = true
            prefs.edit().putBoolean("admin", true).apply()
            return true
        }
        return false
    }

    fun signOut() {
        admin = false
        prefs.edit().putBoolean("admin", false).apply()
    }

    // ---------------------------------------------------------------- network
    private fun text(url: String, max: Int = 2 * 1024 * 1024): String {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15000
            c.readTimeout = 20000
            c.setRequestProperty("User-Agent", UA)
            c.setRequestProperty("Accept", "text/html,application/json;q=0.9,*/*;q=0.8")
            if (c.responseCode !in 200..299) throw IllegalStateException("HTTP ${c.responseCode}")
            return c.inputStream.use { it.readBytes() }
                .let { if (it.size > max) it.copyOf(max) else it }
                .toString(Charsets.UTF_8)
        } finally {
            c.disconnect()
        }
    }

    private fun pullOnce(path: String): String {
        val c = URL(BASE + TOPIC + path).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15000
            c.readTimeout = 20000
            c.setRequestProperty("Accept", "text/plain")
            if (c.responseCode !in 200..299) throw IllegalStateException("Server answered ${c.responseCode}")
            return c.inputStream.bufferedReader().readText()
        } finally {
            c.disconnect()
        }
    }

    /** The newest message on the topic, or "" when there is none. */
    private fun pull(): String {
        var body = ""
        for (path in listOf("/raw?poll=1&since=24h", "/raw?poll=1&since=all", "/raw?poll=1")) {
            if (body.isEmpty()) body = runCatching { pullOnce(path) }.getOrDefault("")
        }
        var last = ""
        body.split("\n").forEach { line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("{")) last = trimmed
        }
        return last
    }

    /** Publishes the list. [done] gets null on success, or a short reason. Only typed fields travel. */
    fun publish(done: (String?) -> Unit = {}) {
        if (!admin) { done("Admin access is off"); return }
        upload = "Preparing the list…"
        Thread {
            val error =
                try {
                    fun strip(drop: Set<String>) =
                        JSONObject().put(
                            "members",
                            JSONArray(
                                members.map { m ->
                                    JSONObject().also { out ->
                                        m.keys().forEach { k ->
                                            if (k !in drop && m.optString(k).isNotEmpty() || (k == "links" && m.has(k))) {
                                                out.put(k, m.get(k))
                                            }
                                        }
                                    }
                                },
                            ),
                        )
                    var drop = setOf("picLocal", "fetchedAt", "ghAvatar", "tgAvatar")
                    var body = strip(drop).toString()
                    if (body.toByteArray().size > MAX_BYTES) {
                        drop = drop + "bio"
                        body = strip(drop).toString()
                    }
                    if (body.toByteArray().size > MAX_BYTES) {
                        throw IllegalStateException(
                            "The list is too long for the channel (4 KB). Remove someone or shorten the text.",
                        )
                    }
                    main.post { upload = "Sending to the server…" }
                    val c = URL(BASE + TOPIC).openConnection() as HttpURLConnection
                    try {
                        c.requestMethod = "POST"
                        c.doOutput = true
                        c.connectTimeout = 15000
                        c.readTimeout = 20000
                        c.setRequestProperty("Content-Type", "text/plain; charset=utf-8")
                        c.setRequestProperty("X-Cache", "yes")
                        c.setRequestProperty("X-Title", "PebbleTube")
                        c.outputStream.use { it.write(body.toByteArray()) }
                        if (c.responseCode !in 200..299) throw IllegalStateException("Server answered ${c.responseCode}")
                    } finally {
                        c.disconnect()
                    }
                    null
                } catch (e: Exception) {
                    e.message ?: "no answer"
                }
            main.post {
                if (error == null) {
                    dirty = false
                    prefs.edit().putLong("pushedAt", System.currentTimeMillis()).apply()
                    upload = "Published to every device"
                } else {
                    upload = "Could not publish: $error"
                }
                main.postDelayed({ upload = null }, if (error == null) 1500 else 3500)
                done(error)
            }
        }.start()
    }

    /** The admin's phone republishes before ntfy forgets the message, at about 12 hours. */
    fun keepAlive() {
        if (admin && System.currentTimeMillis() - prefs.getLong("pushedAt", 0) > 5 * 3600_000L) publish()
    }

    // ---------------------------------------------------------------- profiles
    private fun meta(html: String, property: String): String {
        val tag =
            Regex("<meta[^>]*?(?:property|name)=[\"']" + Regex.escape(property) + "[\"'][^>]*?>", RegexOption.IGNORE_CASE)
                .find(html) ?: return ""
        return Regex("content=[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
            .find(tag.value)?.groupValues?.get(1)?.let(::decode) ?: ""
    }

    fun decode(s: String): String =
        s.replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
            .replace("&#x27;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&#064;", "@")

    private fun fillGithub(m: JSONObject, login: String): Boolean =
        try {
            val u = JSONObject(text("https://api.github.com/users/$login", 512 * 1024))
            val name = u.optString("name", "")
            val bio = u.optString("bio", "")
            val avatar = u.optString("avatar_url", "")
            val current = m.optString("name", "")
            if (name.isNotEmpty() && (current.isEmpty() || current.equals(login, true) || current.equals("@$login", true))) {
                m.put("name", name)
            }
            if (bio.isNotEmpty() && m.optString("bio").isEmpty()) m.put("bio", bio)
            if (avatar.isNotEmpty()) m.put("ghAvatar", avatar)
            name.isNotEmpty() || avatar.isNotEmpty()
        } catch (e: Exception) {
            false
        }

    private fun fill(m: JSONObject, url: String, picKey: String, handle: String) {
        try {
            val html = text(url)
            val title = meta(html, "og:title")
            val desc = meta(html, "og:description")
            val image = meta(html, "og:image")
            if (title.isNotEmpty()) {
                val name =
                    title.replace(Regex("\\s*[\u00b7|]\\s*GitHub.*$"), "")
                        .replace(Regex("^GitHub\\s*[-\u2013]\\s*"), "")
                        .replace(Regex("\\s*[\u00b7|]\\s*Telegram.*$"), "")
                        .replace(Regex("^Telegram\\s*[-\u2013:]\\s*(Contact\\s*)?"), "")
                        .trim()
                val current = m.optString("name", "")
                if (name.isNotEmpty() && (current.isEmpty() || current.equals(handle, true) || current.equals("@$handle", true))) {
                    m.put("name", name)
                }
            }
            if (desc.isNotEmpty() && m.optString("bio").isEmpty()) {
                m.put("bio", desc.replace(Regex("\\s+"), " ").trim())
            }
            if (image.isNotEmpty() && !image.contains("telegram.org/img/")) m.put(picKey, image)
        } catch (e: Exception) {
            // The handle may be private or the page unreachable: the row falls back to a letter.
        }
    }

    private fun small(url: String): String =
        when {
            url.contains("avatars.githubusercontent.com") ->
                url + (if (url.contains("?")) "&" else "?") + "s=120"
            url.contains("t.me/i/userpic/") -> url.replace("/userpic/320/", "/userpic/160/")
            else -> url
        }

    private fun cachePicture(url: String): String {
        val file =
            File(dir, "hof-" + Integer.toHexString(url.hashCode()) + if (url.lowercase().endsWith(".png")) ".png" else ".jpg")
        if (file.exists() && file.length() > 0) return file.path
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15000
            c.readTimeout = 20000
            c.setRequestProperty("User-Agent", UA)
            c.setRequestProperty("Accept", "image/avif,image/webp,image/*,*/*;q=0.8")
            c.setRequestProperty("Referer", "https://t.me/")
            if (c.responseCode != 200) throw IllegalStateException("picture refused")
            c.inputStream.use { input -> file.outputStream().use { output -> input.copyTo(output) } }
        } finally {
            c.disconnect()
        }
        return file.path
    }

    private fun enrich(m: JSONObject, force: Boolean) {
        try {
            val login = clean(m.optString("login"))
            val telegram = clean(m.optString("telegram"))
            val fetched = m.optLong("fetchedAt", 0)
            val complete =
                m.optString("name").isNotEmpty() &&
                    m.optString("bio").isNotEmpty() &&
                    m.optString("picLocal").isNotEmpty() &&
                    fetched > 0
            if (!force && complete && System.currentTimeMillis() - fetched < 24 * 3600_000L) return
            if (force) m.put("picLocal", "")
            if (login.isNotEmpty() && !fillGithub(m, login)) fill(m, "https://github.com/$login", "ghAvatar", login)
            if (telegram.isNotEmpty()) fill(m, "https://t.me/$telegram", "tgAvatar", telegram)
            val picture = m.optString("ghAvatar").ifEmpty { m.optString("tgAvatar") }
            if (picture.isNotEmpty() && m.optString("picLocal").isEmpty()) m.put("picLocal", cachePicture(small(picture)))
            val done =
                m.optString("name").isNotEmpty() &&
                    (m.optString("picLocal").isNotEmpty() || m.optString("ghAvatar").isNotEmpty() || m.optString("tgAvatar").isNotEmpty())
            m.put("fetchedAt", if (done) System.currentTimeMillis() else 0)
        } catch (e: Exception) {
            // Leave the member as it is.
        }
    }

    /** The shared list, then every member's profile and picture — four at a time. */
    fun refresh(force: Boolean = false) {
        if (syncing) return
        syncing = true
        Thread {
            try {
                val body = runCatching { pull() }.getOrDefault("")
                val local = members
                val remote =
                    if (body.isNotEmpty() && !(admin && dirty)) {
                        runCatching { JSONObject(body).optJSONArray("members") }.getOrNull()
                    } else {
                        null
                    }
                val base = if (remote != null) (0 until remote.length()).map { remote.getJSONObject(it) } else local
                // Keep what this phone already fetched for people who are still in the list.
                val cached = local.associateBy { key(it) }
                val list =
                    base.map { row ->
                        val m = JSONObject(row.toString())
                        cached[key(m)]?.let { c ->
                            listOf("picLocal", "fetchedAt", "ghAvatar", "tgAvatar", "bio", "name").forEach { k ->
                                if (m.optString(k).isEmpty() && c.optString(k).isNotEmpty()) m.put(k, c.get(k))
                            }
                        }
                        m
                    }
                val pool = Executors.newFixedThreadPool(4)
                try {
                    list.map { m -> pool.submit { enrich(m, force) } }
                        .forEach { runCatching { it.get(25, TimeUnit.SECONDS) } }
                } finally {
                    pool.shutdownNow()
                }
                main.post {
                    saveList(list)
                    syncing = false
                }
            } catch (e: Exception) {
                main.post { syncing = false }
            }
        }.start()
    }

    // ---------------------------------------------------------------- edits
    fun upsert(old: JSONObject?, m: JSONObject) {
        val list = members.toMutableList()
        val index = if (old != null) list.indexOfFirst { key(it) == key(old) } else -1
        if (index >= 0) list[index] = m else list.add(m)
        dirty = true
        saveList(list)
        // Not followed by a refresh: the publish is acknowledged before the new message is the one a
        // poll returns, so pulling straight away read the old list back and the edit disappeared.
        publish()
    }

    fun remove(m: JSONObject) {
        dirty = true
        saveList(members.filter { key(it) != key(m) })
        publish()
    }
}
