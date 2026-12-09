"""Pixel textures for the demon Thread Blood Art (Rui style).

Run: python tools/vfx/gen_thread_textures.py
Writes into src/main/resources/assets/kimetsu/ (textures/particle + particles/*.json).
Rules: docs/art/VFX_STYLE_GUIDE.md (5-colour palette, crisp pixels, no blur).
Silk  = normal thread.  Blood = cut flash / blood thread.
Glow and spikes are neutral (white/grey): the renderer tints them with the
palette mid / light colour (additive), like the Water glow layers.
"""
import json
import os
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets", "kimetsu")
TEX = os.path.join(ROOT, "textures", "particle")
PJSON = os.path.join(ROOT, "particles")

SILK = ["#FFFFFF", "#F2ECF2", "#C8B4CC", "#7A5A7E", "#1E0E22"]   # core light mid dark outline
BLOOD = ["#FFF0F0", "#FF9AAA", "#E0203C", "#8A0A1E", "#24040A"]


def rgba(hex_):
    hex_ = hex_.lstrip("#")
    return tuple(int(hex_[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def band(pal):
    """32x8 core strip: twisted fibre (diagonal core/light), stair-step outline, a knot every 16 px."""
    core, light, mid, dark, outline = map(rgba, pal)
    im = Image.new("RGBA", (32, 8), (0, 0, 0, 0))
    for x in range(32):
        for y in range(8):
            c = None
            if y in (3, 4):
                c = core if (x + y) % 4 in (0, 1) else light
            elif y in (2, 5):
                c = light if (x + y) % 8 == 0 else mid
            elif y in (1, 6):
                c = dark
            elif y == 0:
                c = outline if (x // 3) % 2 == 0 else None
            elif y == 7:
                c = outline if ((x + 1) // 3) % 2 == 0 else None
            # knot (bead of silk) at x 0-1 and 16-17
            if x % 16 in (0, 1) and 1 <= y <= 6:
                c = core if y in (3, 4) else (light if y in (2, 5) else mid)
            if x % 16 in (0, 1) and y in (0, 7):
                c = outline
            if c:
                im.putpixel((x, y), c)
    return im


def glow():
    """32x8 neutral glow: bright middle, soft stepped edges (tinted at draw time)."""
    im = Image.new("RGBA", (32, 8), (0, 0, 0, 0))
    w, g = (255, 255, 255, 255), (150, 150, 150, 255)
    for x in range(32):
        for y in range(8):
            if 2 <= y <= 5:
                im.putpixel((x, y), w)
            elif y in (1, 6) and (x // 2) % 3 != 2:
                im.putpixel((x, y), g)
            elif y in (0, 7) and x % 8 in (3, 4):
                im.putpixel((x, y), g)
    return im


def spikes():
    """32x16 neutral barbs: thin centre line with short hairs leaning toward the head (+x)."""
    im = Image.new("RGBA", (32, 16), (0, 0, 0, 0))
    w, l, g = (255, 255, 255, 255), (210, 210, 210, 255), (120, 120, 120, 255)
    for x in range(32):
        im.putpixel((x, 7), w)
        im.putpixel((x, 8), w)
    for base in range(0, 32, 6):
        for i, col in enumerate((l, l, g)):
            up = (base + i + 1) % 32, 6 - i
            dn = (base + i + 4) % 32, 9 + i
            im.putpixel(up, col)
            im.putpixel(dn, col)
    return im


def draw_path(im, pts, pal, thick_core=False):
    core, light, mid, dark, outline = map(rgba, pal)
    w, h = im.size
    body = set(pts)
    ring = set()
    for (x, y) in body:
        for dx in (-1, 0, 1):
            for dy in (-1, 0, 1):
                p = (x + dx, y + dy)
                if p not in body and 0 <= p[0] < w and 0 <= p[1] < h:
                    ring.add(p)
    for p in ring:
        im.putpixel(p, outline)
    n = len(pts)
    for i, p in enumerate(pts):
        f = i / max(1, n - 1)
        im.putpixel(p, core if f < 0.3 else light if f < 0.6 else mid if f < 0.85 else dark)


def snip_frames():
    """Snapped thread end: straight -> bending -> hook -> curl breaking up (4 frames)."""
    paths = [
        [(4, 12), (5, 11), (6, 10), (7, 9), (8, 8), (9, 7), (10, 6), (11, 5)],
        [(4, 12), (5, 11), (6, 10), (7, 9), (8, 8), (9, 7), (10, 7), (11, 8)],
        [(5, 11), (6, 10), (7, 9), (8, 8), (9, 8), (10, 9), (10, 10), (9, 11)],
        [(6, 9), (7, 8), (8, 8), (9, 9), (12, 12), (12, 4)],
    ]
    frames = []
    for path in paths:
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        draw_path(im, path, SILK)
        frames.append(im)
    # last frame: one red bead where it snapped (the cut)
    frames[3].putpixel((8, 8), rgba(BLOOD[2]))
    return frames


def fleck():
    im = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    c, l, m = rgba(SILK[0]), rgba(SILK[1]), rgba(SILK[2])
    for p in [(3, 1), (4, 1), (3, 2), (4, 2), (3, 5), (4, 5)]:
        im.putpixel(p, c)
    for p in [(1, 3), (2, 3), (5, 3), (6, 3), (1, 4), (2, 4), (5, 4), (6, 4)]:
        im.putpixel(p, c)
    for p in [(3, 3), (4, 3), (3, 4), (4, 4)]:
        im.putpixel(p, l)
    for p in [(3, 6), (4, 6)]:
        im.putpixel(p, m)
    return im


def bead():
    """8x8 blood drop, same shape as the Water droplet, Blood palette."""
    core, light, mid, dark, outline = map(rgba, BLOOD)
    rows = [
        "..OOOO..",
        ".OCLMMO.",
        "OCLMMMDO",
        "OLMMMMDO",
        "OMMMMDDO",
        "OMMMDDDO",
        ".ODDDDO.",
        "..OOOO..",
    ]
    key = {"O": outline, "C": core, "L": light, "M": mid, "D": dark}
    im = Image.new("RGBA", (8, 8), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in key:
                im.putpixel((x, y), key[ch])
    return im


def main():
    os.makedirs(TEX, exist_ok=True)
    os.makedirs(PJSON, exist_ok=True)
    band(SILK).save(os.path.join(TEX, "thread_band.png"))
    band(BLOOD).save(os.path.join(TEX, "thread_band_blood.png"))
    glow().save(os.path.join(TEX, "thread_band_glow.png"))
    spikes().save(os.path.join(TEX, "thread_band_spikes.png"))
    for i, im in enumerate(snip_frames()):
        im.save(os.path.join(TEX, "thread_snip_%d.png" % i))
    fleck().save(os.path.join(TEX, "silk_fleck.png"))
    bead().save(os.path.join(TEX, "blood_bead.png"))
    defs = {
        "thread_snip": ["kimetsu:thread_snip_%d" % i for i in range(4)],
        "silk_fleck": ["kimetsu:silk_fleck"],
        "blood_bead": ["kimetsu:blood_bead"],
    }
    for name, textures in defs.items():
        with open(os.path.join(PJSON, name + ".json"), "w", encoding="utf-8") as f:
            json.dump({"textures": textures}, f, indent=2)
            f.write("\n")
    print("thread textures written to", os.path.abspath(TEX))


if __name__ == "__main__":
    main()

