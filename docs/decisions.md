# Decisions

## 2026-12-17 — v1 home screen

- **Fork nielsvanvelzen/tv-launcher, then cut it down instead of tracking upstream.** Kotlin + Compose for TV, by the Jellyfin Android TV maintainer. Rejected: Projectivy (dated look, click-only config), FLauncher forks (Flutter, click-only config), writing from scratch. Upstream fixes will not merge cleanly any more; accepted, since little upstream code is left.
- **Screen defined by `config/` bundled into the APK** (`home.json` + `backgrounds/*.jpg`). A change = edit + `scripts/deploy.sh`. Rejected: on-device settings UI (clicking), reading files from TV storage (storage permissions), fetching from the Pi (later layer).
- **No database.** Apps are resolved from the package manager on every return home, in config order; uninstalled ones are skipped. Removed upstream's SQLDelight, Koin, channels, TV inputs, tabs, favourites, default-launcher prompt and package receiver. Rejected: keeping upstream's DB-backed favourites (config replaces them).
- **Own the Home button by disabling Google's setup app, then Google's launcher** (in that order), done by `deploy.sh`. Rejected: an accessibility service that replaces Google's launcher when it appears (tried in v1 — Google's screen still flashed after boot and on reinstall, which Maciej found unacceptable); disabling the launcher alone (crash-loops the TV). Side effects: Settings "Apps & services" and "Apps only mode" show Unavailable; system updates may re-enable both apps.
- **Background photos: 10 Unsplash-licence landscapes at 1920x1080**, crossfading every 10 min. Placeholder set until Maciej picks his own.
- **Deploy switches nothing until the new build is proven running**, then disables setupwraith → verifies → disables launcherx → verifies → checks Home lands on us. Each Google app is reconciled on its own (user 0 only — the TV has a second profile, user 10, where launcherx stays enabled), so a rerun repairs a half-switched state after a system update. Wi-Fi ownership is read in full before matching (a `| grep -q` pipe could silently pass under pipefail). From the two-model review (Claude + Codex), both of which flagged the Wi-Fi check and the partial-state gap.
- **The home screen must never crash, because there is no other home app.** `config/home.json` is validated at build time (Gradle `validateHomeConfig`); at runtime a bad config falls back to an empty home with Settings; apps that vanish mid-lookup or mid-launch are skipped. Rejected: a separate "rescue" launcher APK (Codex's suggestion) — the build-time check + proven-running deploy + network adb recovery (`restore-google-home.sh`) cover it without a second app. Last-resort recovery without adb is a factory reset.
- **Plain scrolling `Row` instead of `LazyRow`** for the ~10 app tiles, so focusing the first tile can never target a tile that doesn't exist yet.

## 2026-12-17 — Smoothness: release build + photos as the system wallpaper

- **Measured, not guessed** (`dumpsys gfxinfo` while moving along the app row): 72% of frames missed their deadline, median 85 ms (≈12 fps).
- **Release build with R8 + baseline profiles** (`profileinstaller`, `compile -m speed-profile` in deploy, run after the first start so the profile exists): 85 → 77 ms (measured before the profile was applied). Google's guidance is to judge Compose performance only in release builds, so this stays, but it wasn't the cause. Signed with the debug key so deploys keep updating the app in place (a key change would mean uninstalling the TV's only home app).
- **The cause was repainting the full-screen photo on every frame**: without it, 0% janky, 7 ms. This TV's GPU (Mali on MediaTek MT5879) is that slow at it; Coil hardware vs software bitmaps made no difference.
- **Fix: the photos are set as the system wallpaper** (with the top/bottom darkening baked in) and the home screen window is transparent (`windowShowWallpaper`). The system composites it as its own layer, so moving focus doesn't repaint it: janky frames 72% → <2%, missed vsyncs 0. The photo changes only while the home screen is visible (lifecycle STARTED, last-change time remembered so short visits still rotate) — never during playback, which would mean decoding + writing a wallpaper to flash every 10 min. Cost: the photo change is an instant switch instead of a 2 s crossfade, and the system crops ~5% off the edges. Rejected: a SurfaceView behind the UI (more code for the same effect).

## 2026-12-18 — Info card: weather and room readings

- **One card top-left, clock and date top-right** (layout approved by Maciej). Weather on two lines, then a table with one column per reading so values line up across rooms; a missing reading shows a dash. CO2 turns amber from 1000 ppm, red from 1400. Not focusable.
- **Readings only, no Home Assistant controls** (Maciej's choice).
- **Weather and air quality come from Open-Meteo**: free, no account or key, independent of Home Assistant. It is sent only the city-level coordinates in `config/home.json`. Rejected: HA's weather entity (no rain chance, high/low or air quality in its state).
- **The TV holds no Home Assistant token.** It reads the rooms through the Pi's LAN-only `ha-tv` proxy (home-server `infra/compose/ha-tv.Caddyfile`), which allows only GET of the listed entities and adds the token itself. HA tokens can't be scoped, and this repo is public.
- **Plain `HttpURLConnection` + kotlinx.serialization** for a handful of small GETs, rather than a new HTTP library. Plain http is allowed for the LAN proxy (`usesCleartextTraffic`).
- **Refreshed on every return home, then every minute (rooms) or 15 minutes (weather), only while home is visible.** On failure that part is left out; never an error on screen.
- **Minimum Android raised from 7 to 8** (API 26) for the built-in date API; the TV runs 14.
- **Jellyfin "Continue watching" row was built and then shelved** (branch `jellyfin-row`, not pushed): Maciej prefers opening the Jellyfin app directly.
