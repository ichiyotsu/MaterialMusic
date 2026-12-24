#!/usr/bin/env python3
"""Convert an explicitly supplied MaterialMusic/Toki playlist metadata export to native importable CSV.
SPDX-License-Identifier: GPL-3.0-only
No network, account, token, media URL, lyric, or audio processing.
"""
import argparse
import csv
import json
import re
from pathlib import Path

MAX_BYTES = 20 * 1024 * 1024
MAX_PLAYLISTS = 1000
MAX_TRACKS = 5000
MAX_FIELD = 500

def clean(value):
    if not isinstance(value, str):
        return ""
    return " ".join(value.split())[:MAX_FIELD]

def safe_name(name):
    return re.sub(r'[\\/:*?"<>|\x00-\x1f]', "_", name).strip(" .")[:80] or "Playlist"

def parse(path):
    if path.stat().st_size > MAX_BYTES:
        raise ValueError("Backup exceeds the 20 MB metadata limit")
    obj = json.loads(path.read_text("utf-8-sig"))
    if not isinstance(obj, dict) or obj.get("version") != 1:
        raise ValueError("Expected a version 1 playlist metadata backup")
    items = obj.get("sections", {}).get("playlists", {}).get("data", {}).get("items", [])
    if not isinstance(items, list) or len(items) > MAX_PLAYLISTS:
        raise ValueError("Invalid playlist list or playlist limit exceeded")
    result = []
    for item in items:
        if not isinstance(item, dict):
            raise ValueError("Invalid playlist item")
        name = clean(item.get("name"))
        tracks = item.get("tracks")
        if not name or not isinstance(tracks, list) or len(tracks) > MAX_TRACKS:
            raise ValueError("Invalid playlist name or track list")
        entries = []
        for row in tracks:
            if not isinstance(row, dict):
                raise ValueError("Invalid track")
            title = clean(row.get("title"))
            if not title:
                continue
            entries.append((title, clean(row.get("artist"))))
        result.append((name, entries, len(tracks) - len(entries)))
    return result

def convert(source, output):
    playlists = parse(source)
    if output.exists():
        raise ValueError("Output folder already exists; choose a new folder to avoid overwriting files")
    output.mkdir(parents=True, exist_ok=False)
    report = []
    for idx, (name, entries, skipped) in enumerate(playlists, 1):
        destination = output / f"{idx:04d}-{safe_name(name)}.csv"
        with destination.open("x", encoding="utf-8", newline="") as f:
            writer = csv.writer(f)
            writer.writerow(["title", "artist"])
            writer.writerows(entries)
        report.append({"file": destination.name, "track_metadata": len(entries), "missing_titles": skipped})
    (output / "report.json").write_text(json.dumps(report, ensure_ascii=False, indent=2), "utf-8")
    return report

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("backup", type=Path)
    p.add_argument("new_output_folder", type=Path)
    opts = p.parse_args()
    report = convert(opts.backup, opts.new_output_folder)
    print(f"Converted {len(report)} playlists. No audio or credentials exported.")
if __name__ == "__main__":
    main()
