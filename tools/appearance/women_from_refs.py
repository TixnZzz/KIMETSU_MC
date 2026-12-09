"""Turns hair-only skins (Tin's picks) into recolourable female hairstyles.

usage: women_from_refs.py out.json name1=skin1.png name2=skin2.png ...

Every opaque pixel is hair. Its brightness, relative to the darkest and
lightest hair in that skin, picks one of five tones (E D H L S), so the game
can paint the style in any hair colour. Hair on the body or arm base layers
moves to the matching outer layer so long hair lies over the clothes.
Only the tone grids are written; the source PNGs are not kept.
"""
import glob
import json
import sys

sys.path.insert(0, glob.glob('/root/.claude/plugins/synced/*/minecraft-skin-maker/skills/minecraft-skin-maker/scripts')[0])
from PIL import Image  # noqa: E402
from uv import layout  # noqa: E402

TONES = "EDHLS"


def lum(c):
    return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2]


def convert(path):
    im = Image.open(path).convert("RGBA")
    faces = layout("slim")
    px = im.load()
    values = [lum(px[x, y]) for f in faces.values() for y in range(f.y, f.y + f.h)
              for x in range(f.x, f.x + f.w) if px[x, y][3] > 0]
    values.sort()
    lo, hi = values[len(values) // 50], values[-1 - len(values) // 50]   # ignore stray extremes
    span = max(1.0, hi - lo)
    grids = {}
    for target, f in faces.items():
        rows, any_hair = [], False
        for y in range(f.y, f.y + f.h):
            r = ""
            for x in range(f.x, f.x + f.w):
                c = px[x, y]
                if c[3] == 0:
                    r += "."
                else:
                    t = min(4, max(0, int((lum(c) - lo) / span * 5)))
                    r += TONES[t]
                    any_hair = True
            rows.append(r)
        if any_hair:
            part, layer, face = target.split(".")
            if part != "head" and layer == "base":
                target = f"{part}.outer.{face}"
            old = grids.get(target)
            if old:                                  # outer pixels win over moved base pixels
                rows = ["".join(o if o != "." else n for o, n in zip(orow, nrow)) for orow, nrow in zip(old, rows)]
            grids[target] = rows
    for target, rows in grids.items():
        grids[target] = fill_holes(target, rows)
    return grids


def fill_holes(target, rows):
    """Fill only real holes: an empty pixel inside the hair (hair on 3+ of its 4
    sides; all 4 on the face front, where open skin is meant to be). The hat
    layer keeps its gaps, they show the hair underneath. Nothing else is drawn."""
    part, layer, face = target.split(".")
    if part == "head" and layer == "outer":
        return rows
    need = 4 if (part == "head" and face == "front") else 3
    g = [list(r) for r in rows]
    h, w = len(g), len(g[0])
    for _ in range(2):
        add = []
        for y in range(h):
            for x in range(w):
                if g[y][x] != ".":
                    continue
                nb = [g[yy][xx] for yy, xx in ((y - 1, x), (y + 1, x), (y, x - 1), (y, x + 1))
                      if 0 <= yy < h and 0 <= xx < w]
                hair = [c for c in nb if c != "."]
                edge = 4 - len(nb)                   # face border counts as hair only on head base
                if len(hair) + (edge if part == "head" else 0) >= need and hair:
                    add.append((y, x, max(set(hair), key=hair.count)))
        for y, x, c in add:
            g[y][x] = c
    return ["".join(r) for r in g]


if __name__ == "__main__":
    out = {}
    for arg in sys.argv[2:]:
        name, path = arg.split("=", 1)
        out[name] = convert(path)
    json.dump(out, open(sys.argv[1], "w"), indent=0)
    print("styles:", list(out))
