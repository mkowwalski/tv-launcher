#!/usr/bin/env bash
# Build the home screen from config/, install it on the TV and make it the only home app.
# Nothing on the TV is switched off until the new build is confirmed running.
set -euo pipefail

TV="${TV:-192.168.1.25:5555}"
APP="nl.ndat.tvlauncher"
HOME_ACTIVITY="$APP/.LauncherActivity"
GOOGLE_HOME="com.google.android.apps.tv.launcherx"
GOOGLE_SETUP="com.google.android.tungsten.setupwraith"
cd "$(dirname "$0")/.."

export JAVA_HOME="${JAVA_HOME:-/opt/homebrew/opt/openjdk@21}"
export ANDROID_SERIAL="$TV"   # gradle installRelease and adb both target the TV

fail() { echo "deploy: $*" >&2; exit 1; }
is_enabled() { adb shell pm list packages -e --user 0 "$1" | tr -d '\r' | grep -qx "package:$1"; }
top_activity() { adb shell dumpsys activity activities | tr -d '\r' | grep -m1 topResumedActivity || true; }

# 1. Reach the TV (adb connect exits 0 even when it fails, so check its output)
connect_out=$(adb connect "$TV" 2>&1) || true
grep -qE "connected to|already connected" <<<"$connect_out" || fail "cannot reach $TV: $connect_out"
[ "$(adb get-state 2>/dev/null)" = "device" ] || fail "$TV is not ready (offline or not authorized)"

# 2. Build the optimised release APK (validates config/home.json) and install
./gradlew --quiet installRelease

adb logcat -c   # so the config check below only sees this start
# 3. Prove the new build starts and stays up before touching any system app
adb shell am start -W -n "$HOME_ACTIVITY" >/dev/null
sleep 3
top_activity | grep -q "$HOME_ACTIVITY" || fail "new build did not come up (top: $(top_activity)). Google apps left untouched."
adb logcat -d -s HomeConfig:E | grep -q "Could not read" && fail "home.json could not be read on the TV (see adb logcat -s HomeConfig)"

# Precompile with the baseline profile the app just installed on its first start (otherwise the TV
# only does this overnight). Best effort: a failure here must not stop the deploy.
adb shell cmd package compile -m speed-profile -f "$APP" >/dev/null || echo "deploy: warning: precompile failed (the TV will do it later)" >&2

# 4. Make it the only home app. Google TV sends Home to its own launcher while that is enabled.
#    Order matters on this Xiaomi: with the launcher disabled but its setup app enabled, the setup app's
#    RecoveryActivity takes Home and crash-loops the system. So: setup app first, and check it really went.
#    Each package is checked on its own, so a rerun also repairs a half-switched state (e.g. after a system update).
if is_enabled "$GOOGLE_SETUP"; then
	# If the saved Wi-Fi network belongs to the setup app, disabling it deletes the network and the TV drops offline.
	wifi=$(adb shell dumpsys wifi) || fail "could not read Wi-Fi state; not switching"
	grep -q "cname=" <<<"$wifi" || fail "Wi-Fi network owner unknown; not switching"
	if grep -qF "cname=$GOOGLE_SETUP" <<<"$wifi"; then
		fail "Wi-Fi network is owned by $GOOGLE_SETUP: forget and rejoin it in TV Settings, then rerun."
	fi
	adb shell pm disable-user --user 0 "$GOOGLE_SETUP"
	! is_enabled "$GOOGLE_SETUP" || fail "$GOOGLE_SETUP is still enabled; not disabling $GOOGLE_HOME"
fi
if is_enabled "$GOOGLE_HOME"; then
	adb shell pm disable-user --user 0 "$GOOGLE_HOME"
	! is_enabled "$GOOGLE_HOME" || fail "$GOOGLE_HOME is still enabled"
fi
adb shell cmd package set-home-activity --user 0 "$HOME_ACTIVITY" >/dev/null

# 5. Home must now land on us
adb shell input keyevent KEYCODE_HOME
sleep 2
top_activity | grep -q "$HOME_ACTIVITY" || fail "Home did not land on the new home screen (top: $(top_activity))"
echo "Deployed to $TV"
