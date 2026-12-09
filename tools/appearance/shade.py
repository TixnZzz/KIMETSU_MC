"""Soft-shading pass for KIMETSU skins (the "soft pastel render" look).

Takes a flat-coloured skin built from kit.py and adds smooth light falloff:
top-lit vertical gradients, darker sides and backs, rounded edges on limbs,
a contact shadow under the head and at the cuffs. Only opaque pixels change;
alpha is kept, so outer layers stay 0/255.

usage: shade.py in.png out.png classic|slim
"""
import glob
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, glob.glob('/root/.claude/plugins/synced/*/minecraft-skin-maker/skills/minecraft-skin-maker/scripts')[0])
from uv import layout  # noqa: E402

SIDE = {"front": 1.0, "back": 0.93, "right": 0.92, "left": 0.95, "top": 1.05, "bottom": 0.78}


def shade(img, model):
    a = np.asarray(img.convert("RGBA")).astype(float)
    out = a.copy()
    for f in layout(model).values():
        x0, y0, w, h = f.x, f.y, f.w, f.h
        if f.part == "head" and f.layer == "base" and f.face == "front":
            # face: keep skin clean, only darken the fringe rows a touch toward its edge
            k = np.ones((h, w)); k[4, :] = 0.94
        elif f.face in ("top", "bottom"):
            k = np.full((h, w), SIDE[f.face])
        else:
            ys = np.linspace(0, 1, h)[:, None]
            if f.part == "head":
                grad = 1.07 - 0.17 * ys            # hair: light crown, darker ends
            else:
                grad = 1.06 - 0.18 * ys            # cloth: top-lit falloff
            k = np.repeat(grad, w, axis=1) * SIDE[f.face]
            if f.part != "head" and w >= 3:        # rounded limbs
                k[:, 0] *= 0.95
                k[:, -1] *= 0.95
            if f.part == "body" and f.layer == "base" and f.face in ("front", "back"):
                k[0, :] *= 0.9                     # contact shadow under the head
        tile = out[y0:y0 + h, x0:x0 + w, :3]
        tile *= k[..., None]
    out[..., :3] = np.clip(out[..., :3], 0, 255)
    return Image.fromarray(out.astype(np.uint8), "RGBA")


if __name__ == "__main__":
    shade(Image.open(sys.argv[1]), sys.argv[3]).save(sys.argv[2])
