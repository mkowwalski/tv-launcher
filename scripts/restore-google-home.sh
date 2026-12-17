#!/usr/bin/env bash
# Give the TV back to Google's home screen (undo of deploy.sh's switch). Our app stays installed.
set -euo pipefail

TV="${TV:-192.168.1.25:5555}"
export ANDROID_SERIAL="$TV"
GOOGLE_HOME="com.google.android.apps.tv.launcherx"
GOOGLE_SETUP="com.google.android.tungsten.setupwraith"

connect_out=$(adb connect "$TV" 2>&1) || true
grep -qE "connected to|already connected" <<<"$connect_out" || { echo "cannot reach $TV: $connect_out" >&2; exit 1; }

# Reverse order of deploy.sh: launcher back first, so the setup app never runs without it
adb shell pm enable --user 0 "$GOOGLE_HOME"
adb shell pm enable --user 0 "$GOOGLE_SETUP"
adb shell cmd package set-home-activity --user 0 "$GOOGLE_HOME/.home.HomeActivity" >/dev/null
adb shell input keyevent KEYCODE_HOME
echo "Google home screen restored on $TV"
