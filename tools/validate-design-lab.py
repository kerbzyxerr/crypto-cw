#!/usr/bin/env python3
"""Reject missing, clipped, or repeated Design Lab captures."""
import csv
import hashlib
import pathlib
import struct
import sys

directory = pathlib.Path(sys.argv[1])
with (directory / "captures.tsv").open(newline="") as manifest:
    rows = list(csv.reader(manifest, delimiter="\t"))
assert len(rows) == 16 * 3 * 5, f"Expected 240 captures, got {len(rows)}"
digests = set()
for widget, mode, scenario, filename in rows:
    data = (directory / filename).read_bytes()
    assert data[:16] == b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR", filename
    assert data[-8:-4] == b"IEND", f"Incomplete PNG: {filename}"
    width, height = struct.unpack(">II", data[16:24])
    assert width >= 320 and height >= 2000, f"Clipped gallery: {filename} {width}x{height}"
    digests.add(hashlib.sha256(data).digest())
assert len(digests) >= 48, f"Only {len(digests)} distinct captures; intents may be stale"
print(f"Validated {len(rows)} full-height captures, {len(digests)} distinct images")
