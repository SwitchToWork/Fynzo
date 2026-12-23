# PebbleTube — changelog

Everything that has shipped in PebbleTube. The app reads the same notes from
`app/src/main/assets/changelog/`, under Settings → About → Changelog.

## 1.0.0 — 2026-12-23

The television release: signing in on a TV, working end to end.

### Signing in on a TV

- **The button opens Google's page**, the same `YoutubeLoginScreen` the phone opens — Google's real
  login in a WebView, and the session it leaves signs the app in. Nothing to configure first.
- **The remote drives the page**: the WebView takes focus on open, so the D-pad moves through the
  form instead of being swallowed.
- **A code path for a stubborn WebView**: a QR to scan and a code to enter at `youtube.com/activate`,
  set in the largest type on the screen.
- **The account stays signed in.** The refresh token is stored on the device and used to renew the
  access token, so a TV does not ask for a code every hour.
- **Every state is reported** — asking, waiting, slow down, expired, declined, signed in — instead of
  a silent `null`.

### Fixed

- **The TV sign-in button did nothing at all.** `TvSettings` passed neither `onOpenSignIn` nor
  `onOpenDeviceSignIn` to `SettingsHost`, and both default to an empty lambda. Both are wired now:
  "Sign in" opens the WebView page, the code entry opens the device flow.
- **A build without an OAuth client** failed silently; the screen now says so and still offers the
  WebView path, which needs nothing from the build.

### Housekeeping

- **Dependabot is off** for this repository: its PR builds were filling the runner queue and cancelling
  the builds that mattered.

## 1.0.4.1 — 2026-12-16

The account working in both directions, and the player tidied.

### Changes reach YouTube

- Subscribing, unsubscribing, liking and unliking now reach your account, sent from the repository so
  every screen is covered rather than one button.
- Watch Later and playlists: adding and removing a video is sent to YouTube.
- Comments can be posted, answered, liked and removed; live chat can be written in.

### Your library arrives

- Subscriptions, Watch Later, liked videos, history and playlists are imported on sign-in and
  re-read when the app opens, returns to the foreground, or moves between screens.

### Signing in

- A card on Home offers the sign-in where the app is opened, with a short button and a dismiss cross.
- The deprecated code sign-in is gone from the account page.

### The player

- The video keeps all four rounded corners; a gap now separates it from the block below, which used
  to sit on the curve and hide the bottom two.
- The Description, Comments, sleep timer and download sheets are rounded at the top.

## 1.0.4 — 2026-12-15

The release where the account actually works.

### Your account, connected

- **Sign in holds.** The session is captured from every YouTube origin, signed with the secure
  hashes, and refreshed from the cookies YouTube hands back — so it no longer expires quietly.
- **Subscriptions arrive.** The channels you follow are imported, and the Subscriptions tab fills
  from them.
- **Your library is here.** Watch Later, liked videos, watch history and your own playlists are
  imported on sign-in and on every launch.
- **Your avatar shows.** The account picture replaces the initial in the profile chip.
- **Search history comes with it.** What you searched on youtube.com appears in the search box,
  newest first.

### Changes reach YouTube

- Subscribing, unsubscribing, liking and unliking now reach your account, not just this device.
- Adding a video to a playlist, and editing a playlist, is sent to YouTube.
- Comments can be posted, answered, liked and removed.
- Live chat can be read and written in while you watch.

### Fixes

- The playlists shelf in the Library no longer hides itself when empty, so an empty shelf and an
  unwired one are no longer indistinguishable.
- Signing in clears the guest feed the app had already fetched.
- A slow sign-in closes after 25 seconds instead of waiting forever.

## 1.0.3 — 2026-12-13

Everything since 1.0.1, plus a first pass at signing in.

### New

- **Sign in to YouTube.** Settings -> System -> Account opens Google's own login and keeps the
  session it leaves behind; sign out from the same page.
- **What's New, once per build.** The first launch after an update opens a page with the real
  switches for what changed, not a list of them.
- **Classic design** in Appearance: one switch puts the app back in 1.0.1's language.
- **Google Sans Flex** joins the font choices.
- **Adaptive player size** is a switch again, off by default.

### Better

- Every chip row sits in the same card at the same gutter: Home, Search, Channel, Library, History,
  Explore, Music and Subscriptions.
- The watch page's sections stack in order again, and the comments have their own container.
- Each comment is its own slab with a seam.
- Shorts grids take the page gutter; Shorts posters take the card corner.
- The channel's two chip rows have air between them and inside their cards.
- The seek bar stops inside the player's corners.

### Fixed

- The comment preview drew outside its card.
- The Subscriptions tab icon was drawn outside its own box.
- The channel card lost its picture when it scrolled out of view and back.

## 1.0.1 — 2026-12-12

The first update since release: everything below arrived after 1.0.0.

### New

- **An update panel.** When a build is waiting, a sheet rises over the feed with the version, three
  lines of what changed, and three answers: What's new, Remind me, Download and install.
- **The support channel, in the app.** About and the last setup step show the Telegram channel's own
  picture, its name and its live member count, with a Join button.
- **The developer, in the setup.** Portrait, name, age and role, what they build with, and Star,
  Follow and Join — collapsed behind a "More details" arrow so it never blocks the finish button.
- **Pebble Mono Dark.** The white mark on the ink field, alongside the other launcher icons.

### Better

- **Search suggestions are slabs.** They were bare list rows, edge to edge and touching; each is a
  rounded card with page showing between rows.
- **The search field is a pill.** It was a 28dp corner, which at that height reads as a rectangle.
- **Shorts runs edge to edge**, under the gesture bar, with no band of empty page below it.
- **Hiding the Shorts rail lasts** for the rest of the feed instead of returning on every swipe.
- **The minimise chevron** comes from the app's own icon set and sits on the video with nothing behind it.
- **The channel's sections** use the same chips as the sort row beneath them.

### Fixed

- **The channel card kept losing its picture** when it scrolled out of view and back.
- **Page titles step down in size** rather than truncating to "Subscriptio…".
- **Reddit removed** from About: there is no account behind it.
- **Support and donations removed** from Settings.

## 1.0.0 — 2026-12-12

The first release.

### What it is

A YouTube client for Android: video, Shorts, music, playlists, downloads and local media, with no
account needed to start.

### Watching

- Watch, search, subscribe, and save to playlists.
- Shorts with a rail that folds away, and stays folded for the rest of the feed.
- Picture-in-picture, background audio, and a mini player that docks above the navigation.
- Captions, playback speed, quality and codec selection, gesture seeking.

### The app

- Home, Shorts, Music, Subscriptions and Library as tabs you can reorder and switch off.
- Profiles: several people, each with their own feed, history and subscriptions.
- Linked devices over your own Wi-Fi or a WebDAV folder.
- Last.fm scrobbling, lyrics that follow playback, and a settings tree you can search.

### The design

- **One palette.** A washed page, flat slabs with a wide radius and no shadow, ink and muted ink, and
  an accent used only as a fill. Light, dark and pitch black.
- **One icon set.** 1,114 glyphs, at one weight throughout.
- **One font.** OneGit Sans, in five weights.
- **Twenty-eight launcher icons.** Twelve hues in two fields, plus Pebble Black, Pebble Mono and
  Pebble Mono Dark.
- **Glass.** The navigation slab, sheets and the mini player blur the page behind them.
- **Colour from artwork**, off by default: the page takes the colour of what is playing.

### First-release fixes

- The launcher icon, splash, notification icon and TV banner all draw the same mark.
- The navigation is one travelling highlight — no second bar, no duplicated chrome.
- Shorts runs edge to edge, with no band of empty page below it.
- The channel's sections and its sort row use the same chips.
- Page titles step down in size rather than truncating.
