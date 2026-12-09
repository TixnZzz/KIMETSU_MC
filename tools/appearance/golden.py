"""Makes the golden skins the Java test SkinKitTest compares against.

usage: golden.py out_dir   (writes male.png, female.png)
Uses the same colour picks and cloth derivations as SkinKit.palette().
"""
import glob
import sys

sys.path.insert(0, glob.glob('/root/.claude/plugins/synced/*/minecraft-skin-maker/skills/minecraft-skin-maker/scripts')[0])
sys.path.insert(0, __file__.rsplit('/', 1)[0] if '/' in __file__ else '.')
import design as sm  # noqa: E402
import kit  # noqa: E402
from shade import shade  # noqa: E402

SKIN = ["#f6e2d3", "#f0d2bc", "#e8c2a4", "#ddae8c", "#cf9a74"]
HAIR = ["#1a1716", "#3a2620", "#6b4228", "#8e3a22", "#e0602a", "#e8c25c", "#f2eee6", "#a8b0bc", "#e58db0", "#3e7bd8", "#7a4cc8", "#2e9c8e"]
EYE = ["#5a3420", "#8a6a2e", "#c8962e", "#2f8a4a", "#2e6ad0", "#7a8894", "#22222a", "#c0262e", "#8a4cc8", "#2aa8a0"]
CLOTH = ["#2b3a67", "#7a2530", "#2f5a3c", "#3a3a40", "#b8862e", "#8e78c0", "#a8502e", "#e6dcc4"]


def lum(h):
    r, g, b = (int(h[i:i + 2], 16) for i in (1, 3, 5))
    return r * 3 + g * 6 + b


def build(female, style, eyes, outfit, skin, hair, tip, eye, cloth):
    light = lum(CLOTH[cloth]) > 1500
    pal = kit.palette(SKIN[skin], HAIR[hair], HAIR[tip - 1] if tip else None, EYE[eye], CLOTH[cloth],
                      "#4a3442" if light else "#3e3a4c", "#b85a5a" if light else "#d8b060",
                      motif="#4a6ab0" if light else "#f4eee0")
    names = list(kit.STYLES_F if female else kit.STYLES_M)
    d = kit.design("golden", female, names[style], list(kit.EYES)[eyes], list(kit.OUTFITS)[outfit], pal)
    return shade(sm.assemble(d), "slim" if female else "classic")


if __name__ == "__main__":
    out = sys.argv[1]
    build(False, 3, 0, 1, 2, 1, 0, 4, 1).save(out + "/male.png")
    build(True, 7, 2, 2, 1, 9, 5, 1, 7).save(out + "/female.png")
