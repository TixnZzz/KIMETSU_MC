"""Material textures for BDA VFX (MatFx): pixel flames and drops per art, tintable grain/ice/solid faces.

Run: python tools/bda/make_mat_textures.py  (writes assets/kimetsu/textures/particle/mat_*.png)
Palettes mirror BreathElement (outline, dark, mid, light, core).
"""
import math
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'kimetsu', 'textures',
                   'particle')
ARTS = dict(
    compass=(0x0A1430, 0x2A5AB0, 0x4FA8FF, 0xCFE8FF, 0xFFFFFF),
    cryo=(0x102838, 0x5AA0D0, 0xA8DCF4, 0xEAF8FF, 0xFFFFFF),
    sickle=(0x1A0202, 0x6E0606, 0xC81414, 0xF07A6A, 0xFFEEEE),
    obi=(0x1E0A1E, 0x6A2A5A, 0xB8689A, 0xE6A6C6, 0xFFF4F8),
    emotion=(0x1E1208, 0x6E4A1E, 0xC08A3A, 0xF4D27A, 0xFFF6E0),
    spatial=(0x1C0E06, 0x7A4A22, 0xC89A5A, 0xF2E6C8, 0xFFFDF4),
    bloodfire=(0x2E0410, 0xC8102E, 0xFF4FA0, 0xFFB4D8, 0xFFF0F6),
    vector=(0x24020E, 0xA8123A, 0xFF3C64, 0xFFD0DA, 0xFFFFFF),
    dream=(0x2A0A2E, 0xA040A8, 0xF09CE0, 0xFFE0F8, 0xFFFFFF),
)


def rgb(c, a=255):
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255, a)


def flame(pal, frame):
    W, H = 16, 24
    im = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    px = im.load()
    layers = [(1.00, pal[0]), (0.86, pal[1]), (0.66, pal[2]), (0.44, pal[3]), (0.22, pal[4])]
    for y in range(H):
        u = y / (H - 1)                      # 0 tip .. 1 base
        body = math.sin(min(1.0, u * 1.3) * math.pi * 0.5) ** 0.9
        if u > 0.72:
            body *= math.sqrt(max(0.0, 1.0 - ((u - 0.72) / 0.28) ** 2))
        sway = math.sin(u * 5.0 + frame * 1.6) * (1.0 - u) * 2.4
        for x in range(W):
            d = abs(x + 0.5 - (W / 2 + sway))
            for k, (scale, col) in enumerate(layers):
                half = 7.2 * body * scale + (1.1 * math.sin(y * 1.9 + frame * 2.3 + k) * (1.0 - u) if k < 3 else 0.0)
                lift = k * 0.08
                if u > lift and d <= half:
                    px[x, y] = rgb(col)
    # flicker pixels near the tip
    for i, (x, y) in enumerate(((5, 2), (10, 1), (7, 0), (11, 4))):
        if (i + frame) % 2 == 0:
            px[x, y] = rgb(pal[2])
    return im


def fire(pal, frame):
    """16x32 fire sheet for crossed planes: three licking tongues on a hot base, palette layered."""
    W, H = 16, 32
    im = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    px = im.load()
    tongues = [(8.0, 1.00, 0.0), (4.0, 0.68, 1.7), (12.0, 0.76, 3.1)]   # centre x, height, phase
    def height(x, k):
        best = 0.0
        for cx, h, ph in tongues:
            sway = math.sin(frame * 1.57 + ph) * 1.2
            d = abs(x + 0.5 - (cx + sway))
            hh = h * (1.0 - (d / 4.2) ** 1.6) if d < 4.2 else 0.0
            best = max(best, hh)
        return best * (1.0 - 0.17 * k)
    scales = [1.0, 0.8, 0.58, 0.36]          # dark, mid, light, core
    cols = [pal[1], pal[2], pal[3], pal[4]]
    mask = [[False] * W for _ in range(H)]
    for x in range(W):
        for k, (sc, col) in enumerate(zip(scales, cols)):
            inset = k * 1.3
            if x < 1 + inset or x > W - 2 - inset:
                continue
            top = height(x, 0) * (H - 3) * sc
            for y in range(H - 1):
                if H - 2 - y < top:
                    px[x, y] = rgb(col)
                    if k == 0:
                        mask[y][x] = True
    for y in range(H):
        for x in range(W):
            if mask[y][x]:
                continue
            if any(0 <= y + dy < H and 0 <= x + dx < W and mask[y + dy][x + dx]
                   for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = rgb(pal[0])
    # detached flicker bits above the tongues
    for i, (x, y) in enumerate(((7, 1), (3, 9), (12, 6), (9, 3))):
        if (i + frame) % 2 == 0 and px[x, y][3] == 0:
            px[x, y] = rgb(pal[2])
    return im


def drop(pal):
    im = Image.new('RGBA', (8, 8), (0, 0, 0, 0))
    px = im.load()
    for y in range(8):
        for x in range(8):
            d = math.hypot(x - 3.5, (y - 4.2) * 1.1)
            top = y < 3 and abs(x - 3.5) < (3 - y) * 0.9
            if d < 3.4 or top:
                px[x, y] = rgb(pal[0] if d > 2.6 and not top else pal[2])
    px[2, 3] = rgb(pal[4]); px[2, 4] = rgb(pal[3]); px[3, 3] = rgb(pal[3])
    return im


def face(kind):
    im = Image.new('RGBA', (16, 16), (255, 255, 255, 255))
    px = im.load()
    for y in range(16):
        for x in range(16):
            v = 235
            if kind == 'wood':
                v = 205 + int(25 * math.sin(x * 1.3 + math.sin(y * 0.4) * 2.0)) - (30 if (x + y * 3) % 23 == 0 else 0)
            elif kind == 'ice':
                v = 238 + (17 if abs(x - y) <= 1 or abs(x - y - 7) == 0 else 0) - (14 if (x * 7 + y * 3) % 11 == 0 else 0)
            elif kind == 'flesh':
                v = 210 + int(20 * math.sin(x * 0.9) * math.cos(y * 0.7)) - (35 if y % 5 == 0 else 0)
            else:
                v = 240 - (25 if (x * 5 + y * 3) % 13 == 0 else 0)
            if x in (0, 15) or y in (0, 15):
                v -= 30 if kind == 'ice' else 70
            v = max(0, min(255, v))
            px[x, y] = (v, v, v, 255)
    return im


def temari():
    """Susamaru's temari, mapped round a sphere (u = longitude, v = pole to pole).

    Navy pole caps, zigzag kiku bands in red / yellow / white pointing at each pole, and a
    navy-white checker band round the equator, like the anime ball. 1 px navy lines between bands.
    """
    W, H = 64, 64
    navy, red, yellow, white = 0x1C2A6E, 0xD8283C, 0xF4C430, 0xF6F2E8
    bands = [red, yellow, white, red, yellow]
    im = Image.new('RGBA', (W, H))
    px = im.load()

    def band(x, y):
        v = (y + 0.5) / H
        u = (x + 0.5) / W
        d = v * 2.0 if v < 0.5 else (1.0 - v) * 2.0     # 0 at a pole .. 1 at the equator
        if d > 0.78:                                    # equator checker
            col = int(u * 16) % 2
            row = 0 if v < 0.5 else 1
            return 100 + ((col + row) % 2)
        z = abs((u * 8.0) % 1.0 - 0.5) * 2.0            # zigzag 0..1, 8 points round
        k = d - z * 0.3
        if k < 0.08:
            return -1                                   # pole cap
        return min(len(bands) - 1, int((k - 0.08) / 0.12))

    ids = [[band(x, y) for x in range(W)] for y in range(H)]
    for y in range(H):
        for x in range(W):
            i = ids[y][x]
            # A 1 px line on the pole side of every band boundary.
            ny = y - 1 if y < H // 2 else y + 1
            edge = 0 <= ny < H and ids[ny][x] != i
            if i == -1:
                c = navy
            elif i >= 100:
                c = navy if i == 100 else white
            else:
                c = bands[i]
            if edge and i != -1 and i < 100:
                c = navy
            px[x, y] = rgb(c)
    return im


def main():
    os.makedirs(OUT, exist_ok=True)
    for art, pal in ARTS.items():
        for f in range(4):
            flame(pal, f).save(os.path.join(OUT, 'mat_%s_flame_%d.png' % (art, f)))
        for f in range(4):
            fire(pal, f).save(os.path.join(OUT, 'mat_%s_fire_%d.png' % (art, f)))
        drop(pal).save(os.path.join(OUT, 'mat_%s_drop.png' % art))
    for kind in ('solid', 'wood', 'ice', 'flesh'):
        face(kind).save(os.path.join(OUT, 'mat_%s.png' % kind))
    temari().save(os.path.join(OUT, 'mat_temari.png'))
    print('ok')


if __name__ == '__main__':
    main()
