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
    return grids


if __name__ == "__main__":
    out = {}
    for arg in sys.argv[2:]:
        name, path = arg.split("=", 1)
        out[name] = convert(path)
    json.dump(out, open(sys.argv[1], "w"), indent=0)
    print("styles:", list(out))
