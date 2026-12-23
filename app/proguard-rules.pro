# SPDX-FileCopyrightText: 2025 Flow
# SPDX-License-Identifier: GPL-3.0-or-later
# Based on NewPipe's ProGuard configuration

# https://developer.android.com/build/shrink-code

## Open-source readable stack traces (no de-obfuscation pipeline required)
-dontobfuscate
-keepattributes SourceFile,LineNumberTable

## Strip debug and verbose logging from release binaries
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}

-keepattributes Exceptions, InnerClasses

## Rules for Gson serialization
-keepattributes Signature
-keepattributes *Annotation*
-keep class * implements com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

## Keep data models and serialization structures
-keep class com.pebblify.youtube.data.model.** { *; }
-keep class com.pebblify.youtube.data.local.** { *; }
-keep class com.pebblify.youtube.data.lyrics.** { *; }

## Gson-persisted models that live OUTSIDE the packages above (issue #996): without an
## explicit keep, R8 may strip the generic Signature of MusicTrack.artists, and cached
## history/queues then deserialize artist entries as LinkedTreeMaps that crash the music
## feed with a ClassCastException on first access. Any new Gson-persisted model must be
## added here (or live in a kept package), whatever package it renders from.
-keep class com.pebblify.youtube.data.music.model.MusicTrack { *; }
-keep class com.pebblify.youtube.data.music.model.MusicArtist { *; }
-keep class com.pebblify.youtube.data.music.model.MusicItemType { *; }
-keep class com.pebblify.youtube.data.music.Playlist { *; }
-keep class com.pebblify.youtube.data.music.DownloadedTrack { *; }

## Shazam recognition models + kotlinx serializers
-keepclasseswithmembers class com.pebblify.youtube.data.recognition.shazam.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers class com.pebblify.youtube.data.recognition.shazam.** {
    *** Companion;
}

## Rules for Ktor
-dontwarn io.ktor.**

## Rules for Brotli
-dontwarn org.brotli.**
-dontwarn org.conscrypt.**

## Third-party / Platform warning suppressions
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.slf4j.**
-dontwarn java.beans.**

## DedupingAnalyticsCollector proxies this interface, so it must stay a real interface (#2591)
-keep interface androidx.media3.exoplayer.analytics.AnalyticsCollector

## PebbleTube: the vendored backdrop engine.
## It builds render effects from shader source and caches them behind an object the drawing code
## looks up by type. R8 is free to rename or fold those classes, and the failure mode is a crash on
## the first frame the nav bar draws rather than a build error — which is what a minified build does
## that a debug build does not.
-keep class com.pebblify.youtube.ui.components.backdrop.** { *; }
-keepclassmembers class com.pebblify.youtube.ui.components.backdrop.** { *; }
-dontwarn com.pebblify.youtube.ui.components.backdrop.**

## The icon and palette tables are read through reflection-free lookups today, but they are large
## static objects that R8 likes to fold; keeping them costs nothing and removes a class of failure.
-keep class com.pebblify.youtube.ui.pebble.PebblifyIcons { *; }
-keep class com.pebblify.youtube.ui.pebble.PebblePalette { *; }
