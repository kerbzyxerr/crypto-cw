#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
output=app/build/reports/design-lab
mkdir -p "$output"
adb install -r app/build/outputs/apk/debug/app-debug.apk
: > "$output/captures.tsv"
for widget in music clock date battery storage network calendar tasks note focus counter countdown shortcut screen water weather; do
  for mode in Graphite Tonal Pop; do
    for scenario in sample empty long boundary light; do
      name="${widget}-${mode}-${scenario}"
      adb shell am start -W -n io.senka.monopop/.DesignLab --es widget "$widget" --es mode "$mode" --es scenario "$scenario" > "$output/$name.log"
      sleep 1
      adb exec-out screencap -p > "$output/$name.png"
      test "$(wc -c < "$output/$name.png")" -gt 1000
      printf '%s\t%s\t%s\t%s\n' "$widget" "$mode" "$scenario" "$name.png" >> "$output/captures.tsv"
    done
  done
done
