"""Exports the skin kit as a data file for the game (SkinKit.java reads it).

usage: export_kit.py out.json

The file holds, per body (male/female): the face rectangles, the base fills,
the body ops, and the ops of every hairstyle, eye shape and outfit. Colours
stay symbolic; the game builds the palette from the player's Appearance.
"""
import glob
import json
import sys

sys.path.insert(0, glob.glob('/root/.claude/plugins/synced/*/minecraft-skin-maker/skills/minecraft-skin-maker/scripts')[0])
sys.path.insert(0, __file__.rsplit('/', 1)[0] if '/' in __file__ else '.')
from uv import layout  # noqa: E402

import kit  # noqa: E402


def ops(lst):
    out = []
    for o in lst:
        assert o["op"] == "pixels"
        out.append({"t": o["target"], "x": o["at"][0], "y": o["at"][1], "r": o["rows"]})
    return out


data = {"symbols": kit.SYMBOLS, "male": {}, "female": {}, "hair": {}, "eyes": list(kit.EYES), "outfits": list(kit.OUTFITS)}
for female in (False, True):
    key = "female" if female else "male"
    arm_w = 3 if female else 4
    faces = layout("slim" if female else "classic")
    styles = kit.STYLES_F if female else kit.STYLES_M
    data["hair"][key] = list(styles)
    data[key] = {
        "faces": {t: [f.x, f.y, f.w, f.h, f.part, f.layer, f.face] for t, f in faces.items()},
        "base": {"head": "skin", "body": "cloth", "right_arm": "cloth", "left_arm": "cloth",
                 "right_leg": "cloth2", "left_leg": "cloth2"},
        "body": ops(kit.skin_body(arm_w)),
        "styles": [ops(kit.style_ops(n, female)) for n in styles],
        "eyes": [ops(kit.face(e, female)) for e in kit.EYES],
        "outfits": [ops(kit.outfit(o, arm_w, female)) for o in kit.OUTFITS],
    }
json.dump(data, open(sys.argv[1], "w"), separators=(",", ":"), ensure_ascii=False)
print("wrote", sys.argv[1])
