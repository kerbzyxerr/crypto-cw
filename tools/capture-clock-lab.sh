#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
output=app/build/reports/clock-lab
remote=/sdcard/Android/data/io.senka.monopop/files/design-lab.png
mkdir -p "$output"
adb install -r app/build/outputs/apk/debug/app-debug.apk
: > "$output/captures.tsv"
for mode in Graphite Harmony; do
  tiles=()
  for style in {0..11}; do
    name="${mode}-${style}"
    adb shell am force-stop io.senka.monopop
    adb shell rm -f "$remote"
    adb shell am start -W -n io.senka.monopop/.DesignLab --es widget clock --es mode "$mode" --es scenario sample --ei style "$style" --ez export true > "$output/$name.log"
    for attempt in {1..30}; do
      if adb pull "$remote" "$output/$name.png" >/dev/null 2>&1; then break; fi
      sleep 1
    done
    test -s "$output/$name.png"
    convert "$output/$name.png" -resize 300x "$output/$name-tile.png"
    tiles+=("$output/$name-tile.png")
    printf '%s\t%s\t%s\n' "$mode" "$style" "$name.png" >> "$output/captures.tsv"
  done
  montage "${tiles[@]}" -tile 4x3 -geometry +8+8 -background '#151517' "$output/${mode}-contact-sheet.png"
done
python3 - "$output" <<'PY'
import csv, pathlib, struct, sys
p=pathlib.Path(sys.argv[1])
rows=list(csv.reader((p/'captures.tsv').open(),delimiter='\t'))
assert len(rows)==24
for mode,style,file in rows:
    data=(p/file).read_bytes()
    assert data[:8]==b'\x89PNG\r\n\x1a\n' and data[-8:-4]==b'IEND',file
    assert struct.unpack('>II',data[16:24])[1]>=2000,file
for mode in ('Graphite','Harmony'):
    assert (p/(mode+'-contact-sheet.png')).stat().st_size>10000
print('Validated 24 clock galleries and two contact sheets')
PY
