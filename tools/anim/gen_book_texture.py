"""Draws the held character book texture (128x64): a Taisho-era Japanese
thread-bound book (indigo cloth cover, cream title slip, stitched spine,
washi pages with vertical brush text). Pure Python, no PIL.

Layout must match BookLayer.build():
  left cover  13x17x1 @ (0,0)    right cover 13x17x1 @ (32,0)
  left pages  12x16x2 @ (0,20)   right pages 12x16x2 @ (32,20)
  flip page   12x16x0 @ (64,0)
"""
import random
import struct
import sys
import zlib
from pathlib import Path

W, H = 128, 64
img = [[(0, 0, 0, 0)] * W for _ in range(H)]
rng = random.Random(1912)


def hexc(s, a=255):
    s = s.lstrip("#")
    return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)


def px(x, y, c):
    if 0 <= x < W and 0 <= y < H:
        img[y][x] = c


def jitter(c, n):
    d = rng.randint(-n, n)
    return tuple(max(0, min(255, v + d)) for v in c[:3]) + (255,)


def rect(x, y, w, h, c, noise=0):
    for j in range(h):
        for i in range(w):
            px(x + i, y + j, jitter(c, noise) if noise else c)


INDIGO = hexc("#26335c")
INDIGO_DARK = hexc("#18213d")
INDIGO_EDGE = hexc("#121a30")
SLIP = hexc("#ece2c8")
INK = hexc("#3b322b")
INK_LIGHT = hexc("#6d6155")
THREAD = hexc("#d9cfb4")
WASHI = hexc("#ebe1c9")
WASHI_SHADE = hexc("#d8ccb0")
EDGE_LINE = hexc("#cdbf9f")
SEAL = hexc("#b0352c")
ENDPAPER = hexc("#c9b98f")


def box_faces(u, v, w, h, d):
    """Face rectangles of a Minecraft box UV: name -> (x, y, w, h)."""
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "side_a": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "side_b": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
    }


def cover(u, v, front):
    f = box_faces(u, v, 13, 17, 1)
    for name, (x, y, w, h) in f.items():
        rect(x, y, w, h, INDIGO_DARK, 4)
    x, y, w, h = f["north"]
    rect(x, y, w, h, INDIGO, 6)
    # darker rim
    for i in range(w):
        px(x + i, y, INDIGO_EDGE)
        px(x + i, y + h - 1, INDIGO_EDGE)
    # Stitched spine (yotsume toji): north face column next to the spine.
    # Left cover: spine is at the face's left edge; right cover: right edge.
    sx = x + 1 if front else x + w - 2
    for j in range(h):
        px(sx, y + j, INDIGO_DARK)
    for hole in (2, 6, 10, 14):
        px(sx, y + hole, THREAD)
        edge = x if front else x + w - 1
        px(edge, y + hole, THREAD)
    if front:
        # Title slip near the fore edge, top: cream strip with brush strokes.
        tx, ty = x + w - 5, y + 2
        rect(tx, ty, 3, 10, SLIP, 3)
        for k in range(ty + 1, ty + 9):
            if rng.random() < 0.75:
                px(tx + 1, k, INK)
        px(tx, ty, INDIGO_EDGE)
    # inside of the cover (endpaper)
    x, y, w, h = f["south"]
    rect(x, y, w, h, ENDPAPER, 4)


def page_text(x, y, w, h, seal=False):
    rect(x, y, w, h, WASHI, 5)
    # faint frame
    for i in range(1, w - 1):
        px(x + i, y + 1, WASHI_SHADE)
        px(x + i, y + h - 2, WASHI_SHADE)
    for j in range(1, h - 1):
        px(x + 1, y + j, WASHI_SHADE)
        px(x + w - 2, y + j, WASHI_SHADE)
    # vertical columns, read right to left
    for col in range(w - 3, 2, -2):
        j = y + 3
        end = y + h - 3
        while j < end:
            run = rng.randint(1, 3)
            for k in range(run):
                if j + k < end:
                    px(x + col, j + k, INK if rng.random() < 0.8 else INK_LIGHT)
            j += run + rng.randint(0, 1)
    if seal:
        rect(x + 2, y + h - 5, 2, 2, SEAL)


def pages(u, v, seal):
    f = box_faces(u, v, 12, 16, 2)
    for name, (x, y, w, h) in f.items():
        rect(x, y, w, h, WASHI_SHADE, 3)
        # page edges: thin lines
        if name in ("up", "down"):
            for i in range(w):
                px(x + i, y + 1, EDGE_LINE)
        elif name in ("side_a", "side_b"):
            for j in range(h):
                px(x + 1, y + j, EDGE_LINE)
    x, y, w, h = f["south"]
    page_text(x, y, w, h, seal)


cover(0, 0, front=True)
cover(32, 0, front=False)
pages(0, 20, seal=False)
pages(32, 20, seal=True)
# flip page: north and south faces of a 12x16x0 box
page_text(64, 0, 12, 16)
page_text(76, 0, 12, 16)


def write_png(path):
    raw = b"".join(b"\x00" + b"".join(struct.pack("BBBB", *p) for p in row) for row in img)

    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0))
    data += chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
    Path(path).write_bytes(data)


root = Path(__file__).resolve().parents[2]
out = root / "src/main/resources/assets/kimetsu-eternal-night/textures/entity/character_book.png"
out.parent.mkdir(parents=True, exist_ok=True)
write_png(out)
print("wrote", out)
