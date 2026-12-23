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
