package com.pebblify.youtube.data.account

import android.content.Context
import com.pebblify.youtube.innertube.OAuthConfig

/**
 * A pasted OAuth client, kept on the device.
 *
 * Deliberately plain SharedPreferences rather than the settings DataStore: it is read once during
 * `Application.onCreate` before anything else is built, and a synchronous read of two strings is the
 * cheapest way to have it in place before the first screen asks whether sign-in is configured.
 */
object OAuthStore {
    private const val FILE = "pebble_oauth"
    private const val KEY_ID = "clientId"
    private const val KEY_SECRET = "clientSecret"

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val id = prefs.getString(KEY_ID, null).orEmpty()
        val secret = prefs.getString(KEY_SECRET, null).orEmpty()
        if (id.isNotBlank() && secret.isNotBlank()) OAuthConfig.setRuntime(id, secret)
    }

    fun save(context: Context, id: String, secret: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ID, id.trim())
            .putString(KEY_SECRET, secret.trim())
            .apply()
        OAuthConfig.setRuntime(id, secret)
    }

    fun clear(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().apply()
        OAuthConfig.clearRuntime()
    }

    fun hasStored(context: Context): Boolean =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY_ID, null).isNullOrBlank().not()
}
