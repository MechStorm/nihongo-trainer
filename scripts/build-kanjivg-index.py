
from __future__ import annotations

import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SVG_DIR = ROOT / "src" / "main" / "resources" / "static" / "kanjivg"
OUT = SVG_DIR / "index.json"

NAME_RE = re.compile(r"^([0-9a-f]{5})\.svg$", re.IGNORECASE)
PATH_RE = re.compile(r"<path\b")


def main() -> int:
    if not SVG_DIR.is_dir():
        print(f"error: {SVG_DIR} does not exist", file=sys.stderr)
        return 1

    index: dict[str, int] = {}
    skipped: list[str] = []

    for svg in SVG_DIR.iterdir():
        if svg.suffix != ".svg":
            continue
        m = NAME_RE.match(svg.name)
        if not m:
            skipped.append(svg.name)
            continue
        cp = int(m.group(1), 16)
        try:
            char = chr(cp)
        except ValueError:
            skipped.append(svg.name)
            continue
        text = svg.read_text(encoding="utf-8")
        count = len(PATH_RE.findall(text))
        if count > 0:
            index[char] = count

    ordered = dict(sorted(index.items(), key=lambda kv: ord(kv[0])))
    OUT.write_text(
        json.dumps(ordered, ensure_ascii=False, separators=(",", ":")),
        encoding="utf-8",
    )

    print(f"Wrote {OUT} with {len(ordered)} entries ({OUT.stat().st_size} bytes)")
    if skipped:
        print(f"Skipped {len(skipped)} non-conforming filenames "
              f"(e.g. {skipped[:3]})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
