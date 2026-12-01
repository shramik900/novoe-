#!/usr/bin/env bash
set -uo pipefail

LOG_DIR="maestro-logs"
mkdir -p "$LOG_DIR"
SUMMARY="$LOG_DIR/summary.txt"
: > "$SUMMARY"
failures=0
passes=0

flows=(
  "child-smoke.yaml|ru.znanie.next"
  "parent-smoke.yaml|ru.znanie.parent"
  "chemistry-lab-smoke.yaml|ru.znanie.next"
  "interactive-worlds-smoke.yaml|ru.znanie.next"
  "curriculum-grade-smoke.yaml|ru.znanie.next"
  "curriculum-grade-persistence-lesson-smoke.yaml|ru.znanie.next"
  "grade-one-lesson-smoke.yaml|ru.znanie.next"
  "tatar-program-first-run-smoke.yaml|ru.znanie.next"
  "geometry-lab-smoke.yaml|ru.znanie.next"
  "bot-farmer-smoke.yaml|ru.znanie.next"
  "world3d-smoke.yaml|ru.znanie.next"
  "landscape-navigation-smoke.yaml|ru.znanie.next"
  "olympiad-selection-smoke.yaml|ru.znanie.next"
)

for entry in "${flows[@]}"; do
  flow="${entry%%|*}"
  package="${entry##*|}"
  log="$LOG_DIR/${flow%.yaml}.log"

  echo "===== START $flow ($(date -u +%FT%TZ)) ====="
  echo "Resetting app data for $package"
  if ! adb shell pm clear "$package"; then
    echo "FAIL $flow — could not clear app data for $package" | tee -a "$SUMMARY"
    failures=$((failures + 1))
    continue
  fi

  set +e
  timeout --signal=TERM --kill-after=15s 180s maestro test ".maestro/$flow" 2>&1 | tee "$log"
  statuses=(${PIPESTATUS[@]})
  set -e
  cli_status=${statuses[0]:-1}

  if [ "$cli_status" -ne 0 ] || grep -Eiq '(^|[[:space:]])FAILED|Assertion is false:|Could not find a visible element|Assertion .* failed' "$log"; then
    echo "FAIL $flow — maestro_exit=$cli_status; see $log" | tee -a "$SUMMARY"
    failures=$((failures + 1))
  else
    echo "PASS $flow" | tee -a "$SUMMARY"
    passes=$((passes + 1))
  fi
  echo "===== END $flow ($(date -u +%FT%TZ)) ====="
done

total=${#flows[@]}
echo "Maestro summary: $passes/$total passed, $failures/$total failed"
echo "Maestro summary: $passes/$total passed, $failures/$total failed" >> "$SUMMARY"
adb devices -l > "$LOG_DIR/adb-devices-after-tests.txt" 2>&1 || true
adb logcat -d > "$LOG_DIR/android-logcat.txt" 2>&1 || true

if [ "$failures" -gt 0 ]; then
  exit 1
fi
