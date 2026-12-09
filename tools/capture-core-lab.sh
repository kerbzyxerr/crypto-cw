#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
output=app/build/reports/core-lab
remote=/sdcard/Android/data/io.senka.monopop/files
mkdir -p "$output"
adb install -r app/build/outputs/apk/debug/app-debug.apk
: > "$output/captures.tsv"
for widget in clock music calendar screen focus; do
  for background in dark light color checker alpha; do
    name="${widget}-${background}"
    surface=translucent
    if [[ "$background" == alpha ]]; then surface=bare; fi
    adb shell am force-stop io.senka.monopop
    adb shell rm -f "$remote/design-lab.png"
    adb shell am start -W -n io.senka.monopop/.DesignLab --es widget "$widget" --es mode Harmony \
      --es scenario sample --es surface "$surface" --ei opacity 50 --es background "$background" \
      --ez debug_overlay true --ez export true > "$output/$name.log"
    for attempt in {1..30}; do
      if adb pull "$remote/design-lab.png" "$output/$name.png" >/dev/null 2>&1; then break; fi
      sleep 1
    done
    test -s "$output/$name.png"
    for document in render-plan.json tokens.json validation.json; do
      adb pull "$remote/$document" "$output/$name-$document" >/dev/null
    done
    printf '%s\t%s\t%s\n' "$widget" "$background" "$name.png" >> "$output/captures.tsv"
  done
done
java -Djava.awt.headless=true tools/CoreContactSheet.java "$output"
python3 - "$output" <<'PY'
import csv,json,pathlib,struct,sys
p=pathlib.Path(sys.argv[1]);rows=list(csv.reader((p/'captures.tsv').open(),delimiter='\t'))
assert len(rows)==25
for widget,background,file in rows:
    data=(p/file).read_bytes()
    assert data[:8]==b'\x89PNG\r\n\x1a\n' and data[-8:-4]==b'IEND',file
    assert struct.unpack('>II',data[16:24])[1]>=2000,file
    name=file[:-4]
    assert len(json.loads((p/(name+'-render-plan.json')).read_text())['plans'])==9
    json.loads((p/(name+'-tokens.json')).read_text())
    json.loads((p/(name+'-validation.json')).read_text())
assert (p/'core-contact-sheet.png').stat().st_size>10000
print('Validated 25 core galleries, plans, tokens and contact sheet')
PY
