package com.pebblify.youtube.innertube

import com.pebblify.youtube.BuildConfig

/**
 * The OAuth client the device-code sign-in uses, from the build or from the reader.
 *
 * The client id and secret are credentials, so they are not committed: a release build gets them from
 * `local.properties` or a CI secret. That leaves a build made from a plain checkout with no client at
 * all — and until now that showed up as a sign-in button that did nothing. A reader can now paste a
 * client of their own on the sign-in screen, and it is remembered on the device.
 *
 * A build value always wins over a pasted one, so a properly configured release cannot be
 * redirected by whatever was left in storage.
 */
object OAuthConfig {
    @Volatile
    private var storedId: String? = null

    @Volatile
    private var storedSecret: String? = null

    val clientId: String
        get() = BuildConfig.YOUTUBE_OAUTH_CLIENT_ID.ifBlank { storedId.orEmpty() }

    val clientSecret: String
        get() = BuildConfig.YOUTUBE_OAUTH_CLIENT_SECRET.ifBlank { storedSecret.orEmpty() }

    /** Both halves are needed: the device endpoint wants the id, the token endpoint the secret too. */
    val isConfigured: Boolean
        get() = clientId.isNotBlank() && clientSecret.isNotBlank()

    /** True when the client came from the build rather than from the reader. */
    val isFromBuild: Boolean
        get() = BuildConfig.YOUTUBE_OAUTH_CLIENT_ID.isNotBlank()

    fun setRuntime(id: String, secret: String) {
        storedId = id.trim()
        storedSecret = secret.trim()
    }

    fun clearRuntime() {
        storedId = null
        storedSecret = null
    }
}
