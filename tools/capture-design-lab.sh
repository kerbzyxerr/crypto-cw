#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
output=app/build/reports/design-lab
mkdir -p "$output"
adb install -r app/build/outputs/apk/debug/app-debug.apk
: > "$output/captures.tsv"
remote=/sdcard/Android/data/io.senka.monopop/files/design-lab.png
for widget in music clock date battery storage network calendar tasks note focus counter countdown shortcut screen water weather; do
  for mode in Graphite Tonal Pop; do
    for scenario in sample empty long boundary light; do
      name="${widget}-${mode}-${scenario}"
      adb shell am force-stop io.senka.monopop
      adb shell rm -f "$remote"
      adb shell am start -W -n io.senka.monopop/.DesignLab --es widget "$widget" --es mode "$mode" --es scenario "$scenario" --ez export true > "$output/$name.log"
      for attempt in {1..30}; do
        if adb pull "$remote" "$output/$name.png" >/dev/null 2>&1; then break; fi
        sleep 1
      done
      if [[ ! -s "$output/$name.png" ]]; then
        adb logcat -d -t 300 > "$output/$name-logcat.txt"
        echo "Failed to export $name; see $name-logcat.txt" >&2
        exit 1
      fi
      test "$(wc -c < "$output/$name.png")" -gt 1000
      printf '%s\t%s\t%s\t%s\n' "$widget" "$mode" "$scenario" "$name.png" >> "$output/captures.tsv"
    done
  done
done
python3 tools/validate-design-lab.py "$output"
