#!/usr/bin/env python3
"""Generate deterministic 256x256 pixel-art logo for Cobblemon Ball Launcher."""

from __future__ import annotations

import math
import struct
import sys
import zlib
from pathlib import Path

GRID = 32
SCALE = 8
SIZE = GRID * SCALE
TARGET = Path(__file__).resolve().parent.parent / "art" / "logo" / "logo-256.png"

BG_DARK = (20, 24, 38, 255)
BG_INNER = (28, 35, 56, 255)
BORDER_OUTER = (15, 18, 28, 255)
BORDER_GOLD = (214, 168, 74, 255)
WOOD_DARK = (86, 50, 26, 255)
WOOD_MID = (138, 84, 41, 255)
WOOD_LIGHT = (186, 122, 64, 255)
STRING_COL = (212, 224, 240, 255)
TRAIL_CYAN = (108, 224, 255, 255)
ORB_RED = (218, 56, 62, 255)
ORB_RED_HI = (248, 108, 104, 255)
ORB_WHITE = (238, 242, 248, 255)
ORB_SHADE = (190, 198, 214, 255)
ORB_BAND = (34, 38, 52, 255)
ORB_CORE = (255, 246, 196, 255)


def encode_png(pixels: list[list[tuple[int, int, int, int]]]) -> bytes:
    raw = bytearray()
    for row in pixels:
        raw.append(0)
        for r, g, b, a in row:
            raw.extend((r, g, b, a))

    def chunk(tag: bytes, payload: bytes) -> bytes:
        crc = zlib.crc32(tag + payload) & 0xFFFFFFFF
        return struct.pack(">I", len(payload)) + tag + payload + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", SIZE, SIZE, 8, 6, 0, 0, 0)
    idat = zlib.compress(bytes(raw), level=9)
    return (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", idat)
        + chunk(b"IEND", b"")
    )


def render_grid() -> list[list[tuple[int, int, int, int]]]:
    grid = [[BG_DARK for _ in range(GRID)] for _ in range(GRID)]

    for y in range(GRID):
        for x in range(GRID):
            if x in (0, GRID - 1) or y in (0, GRID - 1):
                grid[y][x] = BORDER_OUTER
            elif x in (1, GRID - 2) or y in (1, GRID - 2):
                grid[y][x] = BORDER_GOLD if (x + y) % 2 == 0 else WOOD_MID
            elif 3 <= x <= GRID - 4 and 3 <= y <= GRID - 4:
                grid[y][x] = BG_INNER

    string_pull = (7, 24)
    tip_top = (10, 5)
    tip_bot = (26, 21)

    for step in range(32):
        t = step / 31.0
        sx1 = round(tip_top[0] * (1 - t) + string_pull[0] * t)
        sy1 = round(tip_top[1] * (1 - t) + string_pull[1] * t)
        sx2 = round(tip_bot[0] * (1 - t) + string_pull[0] * t)
        sy2 = round(tip_bot[1] * (1 - t) + string_pull[1] * t)
        grid[sy1][sx1] = STRING_COL
        grid[sy2][sx2] = STRING_COL

    bow_points = [
        (10, 5),
        (12, 5),
        (14, 6),
        (16, 7),
        (18, 8),
        (20, 10),
        (22, 12),
        (23, 14),
        (24, 16),
        (25, 18),
        (26, 20),
        (26, 21),
    ]
    for bx, by in bow_points:
        grid[by][bx] = WOOD_LIGHT
        if bx - 1 >= 2:
            grid[by][bx - 1] = WOOD_MID
        if by + 1 < GRID - 2:
            grid[by + 1][bx] = WOOD_DARK

    grid[5][10] = BORDER_GOLD
    grid[21][26] = BORDER_GOLD
    grid[11][19] = BORDER_GOLD
    grid[12][20] = BORDER_GOLD

    for i in range(10):
        tx = 8 + i
        ty = 23 - i
        grid[ty][tx] = TRAIL_CYAN
        if i % 2 == 0 and ty + 1 < GRID - 2:
            grid[ty + 1][tx] = STRING_COL

    cx, cy = 20.5, 11.5
    radius = 4.6
    for y in range(5, 19):
        for x in range(14, 28):
            dx = x - cx
            dy = y - cy
            dist = math.hypot(dx, dy)
            if dist <= radius + 0.45:
                if dist >= radius - 0.55 or abs(dx + dy) <= 0.75:
                    grid[y][x] = ORB_BAND
                elif dx + dy < 0:
                    grid[y][x] = ORB_RED_HI if (dx < -1.0 and dy < -1.0) else ORB_RED
                else:
                    grid[y][x] = ORB_SHADE if dist > radius - 1.6 else ORB_WHITE

    for oy in (11, 12):
        for ox in (20, 21):
            grid[oy][ox] = ORB_CORE
    grid[10][20] = ORB_BAND
    grid[13][21] = ORB_BAND
    grid[11][19] = ORB_BAND
    grid[12][22] = ORB_BAND

    scaled: list[list[tuple[int, int, int, int]]] = []
    for row in grid:
        expanded_row: list[tuple[int, int, int, int]] = []
        for col in row:
            expanded_row.extend([col] * SCALE)
        for _ in range(SCALE):
            scaled.append(list(expanded_row))
    return scaled


def main() -> int:
    png_bytes = encode_png(render_grid())
    if "--check" in sys.argv:
        if not TARGET.is_file():
            print(f"Missing {TARGET}", file=sys.stderr)
            return 1
        if TARGET.read_bytes() != png_bytes:
            print(
                f"{TARGET} is out of date with scripts/generate_logo.py",
                file=sys.stderr,
            )
            return 1
        return 0

    TARGET.parent.mkdir(parents=True, exist_ok=True)
    TARGET.write_bytes(png_bytes)
    print(f"Wrote {TARGET} ({len(png_bytes)} bytes)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
