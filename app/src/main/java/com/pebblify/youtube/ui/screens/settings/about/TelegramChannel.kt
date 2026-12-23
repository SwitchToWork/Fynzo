package com.pebblify.youtube.ui.screens.settings.about

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** The support channel, as Telegram's own preview page describes it. */
internal data class TelegramChannel(
    val title: String,
    val photoUrl: String?,
    val members: String?,
)

internal const val TELEGRAM_CHANNEL = "MockUpToAlive"
internal const val TELEGRAM_CHANNEL_URL = "https://t.me/$TELEGRAM_CHANNEL"

/** The group that was here first, shown under the newer channel. */
internal const val TELEGRAM_GROUP = "WorkFluentlySupport"
internal const val TELEGRAM_GROUP_URL = "https://t.me/$TELEGRAM_GROUP"

private val client: OkHttpClient by lazy {
    OkHttpClient
        .Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
}

private val Title = Regex("""<meta property="og:title" content="([^"]+)"""")
private val Photo = Regex("""<meta property="og:image" content="([^"]+)"""")
private val Members = Regex("""tgme_page_extra">([^<]+)<""")

/**
 * Reads the channel's public preview page.
 *
 * Telegram does not offer an open API for a channel's member count, so the page it serves to a
 * browser is the source: it carries the title, the picture and the member line. A failure returns
 * null and the card falls back to the name and handle, which never need the network.
 */
internal suspend fun fetchTelegramChannel(handle: String = TELEGRAM_CHANNEL): TelegramChannel? =
    withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder().url("https://t.me/$handle").header("Accept-Language", "en").build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val html = response.body.string()
                val title = Title.find(html)?.groupValues?.get(1)?.trim() ?: return@use null
                TelegramChannel(
                    title = title,
                    photoUrl = Photo.find(html)?.groupValues?.get(1),
                    members = Members.find(html)?.groupValues?.get(1)?.trim(),
                )
            }
        }.getOrNull()
    }
