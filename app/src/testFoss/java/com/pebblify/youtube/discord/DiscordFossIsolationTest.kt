package com.pebblify.youtube.discord

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DiscordFossIsolationTest {
    @Test
    fun `foss classpath excludes functional Discord implementation`() {
        val forbiddenClasses = listOf(
            "com.pebblify.youtube.discord.DiscordTokenStore",
            "com.pebblify.youtube.discord.DiscordAuthTokens",
            "com.pebblify.youtube.discord.DiscordPlaybackSource",
            "com.pebblify.youtube.discord.DiscordPresenceCoordinator",
            "com.pebblify.youtube.discord.KizzyDiscordPresenceTransport",
            "com.pebblify.youtube.discord.KizzyGatewayProtocol",
        )

        forbiddenClasses.forEach { className ->
            assertThat(runCatching { Class.forName(className) }.isFailure).isTrue()
        }
    }

    @Test
    fun `foss runtime reports Discord unavailable`() {
        assertThat(DiscordPresenceRuntime.settingsState.value.isAvailable).isFalse()
        assertThat(DiscordPresenceRuntime.settingsState.value.isEnabled).isFalse()
        assertThat(DiscordPresenceRuntime.settingsState.value.summary)
            .isEqualTo(DiscordSettingsSummary.UNAVAILABLE)
    }
}
