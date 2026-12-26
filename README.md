<div align="center">

<br/>

<img src="Logo.png" alt="PebbleTube app icon" width="160" />

# PebbleTube

### A YouTube client for Android, in the Pebble design language

<br/>

[![Latest release](https://img.shields.io/github/v/release/SwitchToWork/PebbleTube?style=for-the-badge&labelColor=0d1117)](https://github.com/SwitchToWork/PebbleTube/releases)
[![Downloads](https://img.shields.io/github/downloads/SwitchToWork/PebbleTube/total?style=for-the-badge&labelColor=0d1117)](https://github.com/SwitchToWork/PebbleTube/releases)
[![License](https://img.shields.io/github/license/SwitchToWork/PebbleTube?style=for-the-badge&labelColor=0d1117)](https://github.com/SwitchToWork/PebbleTube/blob/main/License)

<br/>

[**About**](#about) · [**Features**](#features) · [**What's new**](#whats-new) · [**Install**](#install) · [**Build**](#build) · [**Credits**](#credits)

---

</div>

## About

**PebbleTube** is a free, open-source YouTube client for Android, built on
[Flow](https://github.com/Flow-Tube/Flow) and dressed in the [Pebble](https://github.com/SwitchToWork/Auris)
design language. No ads, no account needed to start, no tracking of its own.

It is a fork: the client — playback, downloads, profiles, linked devices, scrobbling — is Flow's, and
the design, the identity and the icon set are this fork's own. Both are GPL-3.0, so this is too.

- **Author** — BonkerUnkil (Bonki), owned by MockUpToAlive · [Telegram](https://t.me/WorkFluentlySupport)
- **Original client** — Flow | A-EDev · [Flow-Tube/Flow](https://github.com/Flow-Tube/Flow)
- **Design language** — Convx Project · [SwitchToWork/Auris](https://github.com/SwitchToWork/Auris)
- **Licence** — GPL-3.0 · [License](License) and [NOTICE](NOTICE)

## Features

- **Watch everything** — video, Shorts, music, playlists and downloads, with no account needed to start.
- **Tabs that fit you** — Home, Shorts, Music, Subscriptions and Library, reorderable and switchable.
- **Profiles** — several people, each with their own feed, history and subscriptions.
- **Linked devices** — keep two devices in step over your own Wi-Fi or a WebDAV folder.
- **A real player** — picture-in-picture, background audio, captions, speed, and a mini player that
  docks above the navigation.
- **Small things that matter** — Last.fm scrobbling, lyrics that follow playback, local media, and a
  settings tree you can search.

## What's new

| | |
|---|---|
| **New** | Its own design system — palette, type scale, radii and a 1,114-glyph icon set — applied to every screen, not painted over one |
| | Its own identity: package, label, mark, splash, notification icon, TV banner |
| | Twenty-eight launcher icons — twelve hues in two fields, plus Black, Mono and Mono Dark |
| | Colour from artwork, off by default: the page takes the colour of what is playing |
| | A changelog you can read in the app, under Settings → About |
| **Better** | One travelling highlight in the navigation, hidden on Shorts and on scroll, with a drag to switch tabs — no second bar, no duplicated chrome |
| | Shorts edge to edge, with a rail that folds away and stays folded for the feed |
| | The channel's sections and its sort row use the same chips |
| | Page titles step down in size instead of truncating |
| | Rebranded end to end: strings in 36 locales, the theme name, the bundled changelog, the About page |

## Install

Download the APK from the [releases page](https://github.com/SwitchToWork/PebbleTube/releases) and
open it. Android will ask you to allow installs from this source the first time.

## Build

JDK 17+, the Android SDK, then:

```sh
./gradlew :app:assembleDebug
```

## Credits

**PebbleTube** — by **BonkerUnkil (Bonki)**, age 20. Prompt engineering, Android debugging, UI/UX
design. Owned by **MockUpToAlive**. Telegram: [@WorkFluentlySupport](https://t.me/WorkFluentlySupport).

**Flow** — the client this is forked from, by **Flow | A-EDev**
([Flow-Tube/Flow](https://github.com/Flow-Tube/Flow)). Every feature under the design is theirs; the
app would not exist without it.

**YTXTube** — by **Koustubh** ([Koustubh12345/YTXTube](https://github.com/Koustubh12345/YTXTube)).
The reference for the account work: how a session is held, how a request is signed, and how a
subscription reaches YouTube.

**Auris** — the Pebble design language, by **Convx Project**
([SwitchToWork/Auris](https://github.com/SwitchToWork/Auris)).

**Material Symbols** — the icon set, by **Google LLC**
([material-design-icons](https://github.com/google/material-design-icons)).

**Kyant's backdrop** — the glass engine, by **Kyant0** ([Kyant0/backdrop](https://github.com/Kyant0/backdrop)).

All of it is free software; this is too. See [License](License) and [NOTICE](NOTICE).

---

## Signing in on a television

The TV build signs in the way a television has to: **Google's device flow**, not a WebView.

1. Open **Settings → Account → Sign in** on the TV.
2. The screen shows a **QR code** and a **code**. Scan the QR with a phone, or open
   `youtube.com/activate` and type the code.
3. Approve on the phone. The TV picks up the token on its next poll and closes the screen itself.

The access token is renewed with the refresh token kept on the device, so the TV stays signed in
rather than asking again every hour.

The OAuth client is a credential, so it is not in the tree. Either build with it:

```properties
# local.properties, or the YOUTUBE_OAUTH_CLIENT_ID / YOUTUBE_OAUTH_CLIENT_SECRET repo secrets
youtubeOauthClientId=...
youtubeOauthClientSecret=...
```

…or paste a client id and secret once on the sign-in screen; it is kept on the device only, and a
client that came from the build always takes precedence.

## Building the APK

`.github/workflows/build-apk.yml` builds the release APK on every push to `main` and on demand
(Actions → Build APK → Run workflow). The artifact is `PebbleTube-1.0.4-final`, containing one
universal APK so there is nothing to install twice.


---

## Desktop (Windows and Linux)

The `desktop` branch carries PebbleTube for the desktop, built with Compose Multiplatform.

```bash
./gradlew :desktop:createDistributable   # the app image, in desktop/build/compose/binaries/main/app
./gradlew :desktop:run                   # run it from the tree
```

`.github/workflows/desktop.yml` builds the app image on both Windows and Linux on every push to
`desktop` and uploads `pebbletube-linux` and `pebbletube-windows` as artifacts.

What it does today: search YouTube through its own InnerTube endpoint, in the Pebble language — a
wash behind everything, flat white slabs, one accent, a rail on the left. Picking a result plays the
video **in the app**, in an embedded Chromium (JCEF), with a Back that returns to the results.

The first run downloads the Chromium runtime (~100 MB) into the user's cache — that is JCEF, not the
app. Signing in, subscriptions, history and playlists are not in this cut yet.
