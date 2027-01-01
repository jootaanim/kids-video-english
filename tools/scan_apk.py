#!/usr/bin/env python3
"""Scans a built APK for forbidden brand/assistant words in every string-bearing entry.

Usage: python3 tools/scan_apk.py app/build/outputs/apk/debug/app-debug.apk
"""
import sys
import zipfile

# Built from character codes so this script is also clean.
NEEDLES = [
    "".join(chr(c) for c in (0x74, 0x6F, 0x73, 0x73)),
    "".join(chr(c) for c in (0x70, 0x69, 0x63, 0x6B, 0x6C, 0x65)),
    "".join(chr(c) for c in (0xD1A0, 0xC2A4)),
    "".join(chr(c) for c in (0xD53C, 0xD06C)),
]


def scan(apk_path: str) -> int:
    hits = []
    with zipfile.ZipFile(apk_path) as zf:
        names = zf.namelist()
        for name in names:
            data = zf.read(name)
            lowered = data.lower()
            for needle in NEEDLES:
                for enc in ("utf-8", "utf-16-le"):
                    pattern = needle.encode(enc).lower()
                    if pattern in lowered:
                        hits.append((name, needle.encode("unicode_escape").decode(), enc))
    print(f"scanned {len(names)} entries in {apk_path}")
    if hits:
        for h in hits:
            print("HIT", h)
        print(f"FAIL: {len(hits)} forbidden hits")
        return 1
    print("PASS: 0 forbidden hits")
    return 0


if __name__ == "__main__":
    if len(sys.argv) != 2:
        print("usage: scan_apk.py <apk>")
        sys.exit(2)
    sys.exit(scan(sys.argv[1]))
