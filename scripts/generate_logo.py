#!/usr/bin/env python3
"""Generate deterministic pixel-art icons (128, 256, 512) from art/logo/icon-128.pixels."""

from __future__ import annotations

import struct
import sys
import zlib
from pathlib import Path

LOGO_DIR = Path(__file__).resolve().parent.parent / "art" / "logo"
SOURCE = LOGO_DIR / "icon-128.pixels"
TARGETS = (
    (1, LOGO_DIR / "icon-128.png"),
    (2, LOGO_DIR / "logo-256.png"),
    (4, LOGO_DIR / "icon-512.png"),
)


def load_source(path: Path) -> list[list[tuple[int, int, int, int]]]:
    lines = [
        line.rstrip("\r\n")
        for line in path.read_text(encoding="utf-8").splitlines()
        if line.strip() and not line.lstrip().startswith("#")
    ]
    if not lines or lines[0] != "size 128 128":
        raise ValueError(f"{path}: expected 'size 128 128'")
    palette_idx = lines.index("palette")
    pixels_idx = lines.index("pixels")
    palette: dict[str, tuple[int, int, int, int]] = {}
    for entry in lines[palette_idx + 1 : pixels_idx]:
        parts = entry.strip().split()
        if len(parts) != 2 or not parts[1].startswith("#") or len(parts[1]) != 9:
            raise ValueError(f"{path}: invalid palette entry {entry!r}")
        hx = parts[1][1:]
        palette[parts[0]] = (
            int(hx[0:2], 16),
            int(hx[2:4], 16),
            int(hx[4:6], 16),
            int(hx[6:8], 16),
        )
    rows = lines[pixels_idx + 1 :]
    if len(rows) != 128 or any(len(r) != 128 for r in rows):
        raise ValueError(f"{path}: expected 128 rows of 128 characters")
    return [[palette[ch] for ch in row] for row in rows]


def encode_png(
    grid: list[list[tuple[int, int, int, int]]],
    scale: int,
) -> bytes:
    size = 128 * scale
    raw = bytearray()
    for row in grid:
        row_bytes = bytearray([0])
        for r, g, b, a in row:
            row_bytes.extend((r, g, b, a) * scale)
        for _ in range(scale):
            raw.extend(row_bytes)

    def chunk(tag: bytes, payload: bytes) -> bytes:
        crc = zlib.crc32(tag + payload) & 0xFFFFFFFF
        return struct.pack(">I", len(payload)) + tag + payload + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0)
    idat = zlib.compress(bytes(raw), level=9)
    return (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", idat)
        + chunk(b"IEND", b"")
    )


def main() -> int:
    grid = load_source(SOURCE)
    check_only = "--check" in sys.argv
    for scale, target in TARGETS:
        png_bytes = encode_png(grid, scale)
        if check_only:
            if not target.is_file():
                print(f"Missing {target}", file=sys.stderr)
                return 1
            if target.read_bytes() != png_bytes:
                print(
                    f"{target} is out of date with scripts/generate_logo.py",
                    file=sys.stderr,
                )
                return 1
        else:
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(png_bytes)
            print(f"Wrote {target} ({len(png_bytes)} bytes)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
