#!/usr/bin/env bash
set -uo pipefail

APP_ID="com.am.arafat.browserhunter"
ACTIVITY="com.am.arafat.browserhunter/.MainActivity"
DIAG_DIR="app/build/diagnostics"
mkdir -p "$DIAG_DIR"

normalize_emulator() {
  echo "===== Normalize Android 16 emulator UI state ====="
  adb wait-for-device
  adb shell settings put global window_animation_scale 0 || true
  adb shell settings put global transition_animation_scale 0 || true
  adb shell settings put global animator_duration_scale 0 || true
  adb shell wm dismiss-keyguard || true
  adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true
}

capture_diagnostics() {
  local suffix="$1"
  echo "===== Capture Android 16 diagnostics: $suffix ====="
  adb logcat -d -v threadtime > "$DIAG_DIR/logcat-$suffix.txt" 2>&1 || true
  adb shell dumpsys window windows > "$DIAG_DIR/window-$suffix.txt" 2>&1 || true
  adb shell dumpsys activity activities > "$DIAG_DIR/activity-$suffix.txt" 2>&1 || true
  adb shell dumpsys input > "$DIAG_DIR/input-$suffix.txt" 2>&1 || true
  adb shell uiautomator dump "/sdcard/browser-hunter-$suffix.xml" > "$DIAG_DIR/uiautomator-$suffix-command.txt" 2>&1 || true
  adb shell cat "/sdcard/browser-hunter-$suffix.xml" > "$DIAG_DIR/hierarchy-$suffix.xml" 2>&1 || true
}

normalize_emulator
adb shell input keyevent 3 || true
adb shell am force-stop "$APP_ID" || true
adb logcat -c || true

for attempt in 1 2; do
  echo "===== Android 16 instrumentation attempt $attempt of 2 ====="
  normalize_emulator
  if timeout --signal=TERM --kill-after=60s 30m gradle --no-daemon connectedDebugAndroidTest 2>&1 | tee "$DIAG_DIR/instrumentation-attempt-$attempt.log"; then
    echo "PASS: Android 16 instrumentation suite passed on attempt $attempt."
    exit 0
  else
    test_status=$?
    if [ "$test_status" -eq 124 ] || [ "$test_status" -eq 137 ]; then
      echo "TIMEOUT: Android 16 instrumentation suite exceeded the 30-minute attempt limit."
    fi
    echo "FAIL: Android 16 instrumentation suite failed on attempt $attempt (exit $test_status)."
    capture_diagnostics "attempt-$attempt"

    # A deterministic test assertion is a code defect, not an emulator glitch.
    # Do not rerun the same failing suite and burn another several minutes.
    if grep -Eq 'Tests on emulator.*failed: There was [1-9][0-9]* failure|BrowserHunterDeviceTest.*FAILED' "$DIAG_DIR/instrumentation-attempt-$attempt.log" 2>/dev/null; then
      echo "ERROR: Instrumentation reported a test failure; skipping the infrastructure retry."
      exit "$test_status"
    fi
  fi

  if [ "$attempt" -eq 1 ]; then
    echo "===== Recover emulator foreground state before one full-suite retry ====="
    adb shell input keyevent 3 || true
    adb shell am force-stop "$APP_ID" || true
    adb shell wm dismiss-keyguard || true
    adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS || true
    adb shell am start -W -n "$ACTIVITY" || true
    for check in $(seq 1 20); do
      focused_window="$(adb shell dumpsys window windows 2>/dev/null | grep -m1 'mCurrentFocus' || true)"
      if printf '%s' "$focused_window" | grep -q "$APP_ID"; then
        echo "PASS: Browser Hunter regained foreground window focus."
        break
      fi
      sleep 1
    done
    adb shell am force-stop "$APP_ID" || true
    adb logcat -c || true
  else
    echo "ERROR: Android 16 UI suite failed after the full retry."
    exit "$test_status"
  fi
done

exit 1
