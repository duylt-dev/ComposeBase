#!/usr/bin/env bash
# Random taps, swipes and Back presses on the installed debug app; fails on a crash or an ANR.
# Usage: scripts/stress-test.sh [events] [seed]
#   ANDROID_SERIAL=<id>  picks the device when several are connected (see: adb devices)
#   APP_ID=<package>     tests another package
# Monkey can pull down the notification shade and change system settings: prefer an emulator.
set -euo pipefail

EVENTS="${1:-5000}"
SEED="${2:-$RANDOM}"
APP_ID="${APP_ID:-pion.tech.composebase.dev}"
LOG_DIR="build/stress-test"
LOG="$LOG_DIR/monkey-$SEED.log"
ADB="$(command -v adb || echo "${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb")"

cd "$(dirname "$0")/.."
mkdir -p "$LOG_DIR"

if ! "$ADB" shell pm path "$APP_ID" >/dev/null; then
    echo "$APP_ID is not installed, or no single device is selected. Run ./gradlew :app:installDebug first." >&2
    exit 2
fi

echo "Sending $EVENTS events to $APP_ID (seed $SEED)..."
status=0
"$ADB" shell monkey -p "$APP_ID" -s "$SEED" --throttle 50 \
    --pct-touch 60 --pct-motion 15 --pct-nav 5 --pct-majornav 15 --pct-appswitch 5 \
    -v "$EVENTS" >"$LOG" 2>&1 || status=$?

if grep -qE '// CRASH|// NOT RESPONDING' "$LOG"; then
    grep -nE -A 15 '// CRASH|// NOT RESPONDING' "$LOG" | head -40
    echo "FAILED. Replay: scripts/stress-test.sh $EVENTS $SEED. Full log: $LOG" >&2
    exit 1
fi
if [[ $status -ne 0 ]] || ! grep -q 'Monkey finished' "$LOG"; then
    tail -5 "$LOG" >&2
    echo "Monkey did not finish. Full log: $LOG" >&2
    exit 2
fi
echo "PASSED: no crash, no ANR."
