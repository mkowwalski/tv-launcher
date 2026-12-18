# tv-launcher

Maciej's own home screen for the Xiaomi TV "Salon" (Google TV / Android 14, `192.168.1.25:5555` over network adb).
Forked from nielsvanvelzen/tv-launcher and cut down hard: no database, channels, inputs or tabs.
The screen is defined by `config/` — `home.json` (apps in order, background interval) and `backgrounds/*.jpg` —
bundled into the APK at build time.

## Contract

- **run** — `scripts/deploy.sh` (builds, installs on the TV, makes it the only home app). Needs JDK 21 (`/opt/homebrew/opt/openjdk@21`) and the Android SDK at `/opt/homebrew/share/android-commandlinetools` (`local.properties`).
- **check** — `JAVA_HOME=/opt/homebrew/opt/openjdk@21 ./gradlew assembleRelease lint` (release = what the TV runs; catches R8 problems)
- **verify** — after deploy: `adb -s 192.168.1.25:5555 exec-out screencap -p > shot.png` shows the screen; `adb shell dumpsys activity activities | grep topResumed` shows `nl.ndat.tvlauncher/.LauncherActivity` after pressing Home from Settings or an app, and after a reboot.
- **deploy** — same as run; commit (stage by name) + push to `origin` (github.com/mkowwalski/tv-launcher) only when Maciej says so. Undo the launcher switch with `scripts/restore-google-home.sh`.

## TV gotchas

- Google's launcher (`launcherx`) and setup app (`setupwraith`) must both be disabled for Home to reach us — **setup app first**. Disabling `launcherx` alone makes setupwraith's RecoveryActivity take Home and crash-loop the TV.
- If the saved Wi-Fi network is owned by setupwraith (`dumpsys wifi | grep cname=`), disabling it deletes the network and the TV goes offline. Fix: forget + rejoin the network in TV Settings. `deploy.sh` refuses to continue in that case.
- Big system updates may re-enable both Google apps: rerun `scripts/deploy.sh`.

## Performance

- The TV runs the **release** build (R8-optimised, debug-signed so it updates in place). `run-as` doesn't work on it; use `adb logcat`.
- The background photo is the **system wallpaper**, not drawn by the app: drawing it ourselves made every frame stutter on this GPU. Don't put full-screen images or effects in the Compose tree.
- Measure smoothness with `dumpsys gfxinfo nl.ndat.tvlauncher` (reset, move focus along the row, read "Janky frames").

## Info card

- Weather and air quality: Open-Meteo, for `location` in `config/home.json`.
- Rooms: the Pi's read-only proxy `http://192.168.1.21:8124` (home-server service `ha-tv`). To add a reading, add the entity to `config/home.json` **and** to home-server's `infra/compose/ha-tv.Caddyfile`.
- Debug: `adb logcat -s HomeAssistant:W Weather:W`; `curl http://192.168.1.21:8124/api/states/<entity>`.
