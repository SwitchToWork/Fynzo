## PebbleTube 1.0.0 — the television release

Signing in on a TV, working end to end.

### New

- **Sign in on the television.** The button opens Google's sign-in page — the same screen the phone
  opens — and the session it leaves signs the app in.
- **The remote drives the login page.** The view takes focus on open, so the D-pad works.
- **Sign in with a code.** A QR to scan and a code for `youtube.com/activate`, for a TV whose WebView
  Google turns away.
- **Stays signed in.** The refresh token is kept, so the TV does not ask again an hour later.

### Fixed

- **The TV sign-in button did nothing.** No handler was passed to the settings host on TV, so the tap
  ran an empty action.
- **A build with no OAuth client** now says so instead of failing silently.

### Everything else

The phone build is unchanged and ships alongside it: profiles, linked devices, music, downloads, the
Material 3 Expressive TV home, and the Pebble design language throughout.
