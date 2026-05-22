#!/usr/bin/env python3

from __future__ import annotations

import json
import sys
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")

API = "https://kanjiapi.dev/v1/kanji"
ROOT = Path(__file__).resolve().parent.parent
JSON_PATH = ROOT / "scripts" / "kanji-catalog.json"
MIGRATION_PATH = ROOT / "src" / "main" / "resources" / "db" / "migration" / "V12__seed_kanji_catalog.sql"

JLPT_LEVELS = [5, 4, 3, 2, 1]
MAX_WORKERS = 16


_HEADERS = {"User-Agent": "nihongo-trainer-fixed/0.1 (catalog seed; +https://github.com/local)"}


def http_json(url: str) -> object:
    req = urllib.request.Request(url, headers=_HEADERS)
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.loads(r.read().decode("utf-8"))


def fetch_jlpt_chars(level: int) -> list[str]:
    return http_json(f"{API}/jlpt-{level}")  # type: ignore[return-value]


def fetch_kanji(char: str) -> dict:
    return http_json(f"{API}/{urllib.parse.quote(char)}")  # type: ignore[return-value]


def build_records() -> list[dict]:
    if JSON_PATH.exists():
        print(f"[cache] reading {JSON_PATH.relative_to(ROOT)}")
        return json.loads(JSON_PATH.read_text(encoding="utf-8"))

    print("[fetch] downloading JLPT character lists")
    level_chars: dict[str, int] = {}
    for level in JLPT_LEVELS:
        chars = fetch_jlpt_chars(level)
        print(f"        jlpt-{level}: {len(chars)} kanji")
        for c in chars:
            # Lower JLPT number == higher level. If a kanji appears in
            # multiple lists keep the lowest (= hardest) level.
            if c not in level_chars or level < level_chars[c]:
                level_chars[c] = level

    print(f"[fetch] fetching {len(level_chars)} kanji details (workers={MAX_WORKERS})")
    records: dict[str, dict] = {}
    with ThreadPoolExecutor(max_workers=MAX_WORKERS) as pool:
        futures = {pool.submit(fetch_kanji, c): c for c in level_chars}
        done = 0
        for fut in as_completed(futures):
            c = futures[fut]
            try:
                data = fut.result()
            except Exception as e:
                print(f"  ! {c}: {e}")
                continue
            records[c] = data
            done += 1
            if done % 200 == 0:
                print(f"        progress: {done}/{len(level_chars)}")

    items = []
    for c, data in records.items():
        items.append({
            "character": c,
            "jlpt": level_chars.get(c),
            "stroke_count": data.get("stroke_count"),
            "meanings": data.get("meanings", []),
            "on_readings": data.get("on_readings", []),
            "kun_readings": data.get("kun_readings", []),
            "grade": data.get("grade"),
            "frequency": data.get("freq_mainichi_shinbun"),
        })
    items.sort(key=lambda r: (-(r["jlpt"] or 0), r["character"]))

    JSON_PATH.write_text(json.dumps(items, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"[save] {JSON_PATH.relative_to(ROOT)} ({len(items)} rows)")
    return items


def sql_escape(s: str) -> str:
    return s.replace("'", "''")


def sql_list_or_null(items: list[str]) -> str:
    if not items:
        return "NULL"
    joined = "; ".join(items)
    return "'" + sql_escape(joined) + "'"


def sql_int_or_null(n) -> str:
    return "NULL" if n is None else str(int(n))


def write_migration(records: list[dict]) -> None:
    lines = [
        "-- Seed JLPT kanji catalog. Source: kanjiapi.dev (MIT).",
        "-- Regenerated from scripts/kanji-catalog.json via build-kanji-catalog.py.",
        "-- ON CONFLICT DO NOTHING keeps the seed idempotent if partially loaded.",
        "",
    ]
    for r in records:
        char = sql_escape(r["character"])
        meanings = sql_list_or_null(r.get("meanings") or [])
        onyomi = sql_list_or_null(r.get("on_readings") or [])
        kunyomi = sql_list_or_null(r.get("kun_readings") or [])
        lines.append(
            "INSERT INTO kanji (kanji_char, jlpt_level, stroke_count, meanings, onyomi, kunyomi, grade, frequency) "
            f"VALUES ('{char}', {sql_int_or_null(r.get('jlpt'))}, {sql_int_or_null(r.get('stroke_count'))}, "
            f"{meanings}, {onyomi}, {kunyomi}, "
            f"{sql_int_or_null(r.get('grade'))}, {sql_int_or_null(r.get('frequency'))}) "
            "ON CONFLICT (kanji_char) DO NOTHING;"
        )
    MIGRATION_PATH.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"[save] {MIGRATION_PATH.relative_to(ROOT)} ({len(records)} INSERTs)")


def main() -> None:
    records = build_records()
    write_migration(records)
    by_level: dict[int, int] = {}
    for r in records:
        by_level[r["jlpt"]] = by_level.get(r["jlpt"], 0) + 1
    for level in sorted(by_level.keys() or [], reverse=True):
        print(f"  N{level}: {by_level[level]}")


if __name__ == "__main__":
    main()
