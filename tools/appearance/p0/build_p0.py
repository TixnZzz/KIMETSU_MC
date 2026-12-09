"""P0 prototype skins for the character rework.

Writes skin-maker design JSON for one male (Messy Short, Kimono & Hakama)
and one female (Hime Cut, Yukata). Palette keys double as the runtime
"marker" names: skin*, hair*, eye*, cloth*, so the same art can be
recoloured later.

Coordinates are face-local (see skin-maker design-format.md). On the
front face x=0 is the wearer's right (viewer's left).
"""
import json
import sys
from pathlib import Path

OUT = Path(sys.argv[1] if len(sys.argv) > 1 else ".")

SYMBOLS = {
    "s": "skin", "z": "skin_shadow", "y": "skin_light", "b": "blush", "m": "mouth",
    "H": "hair", "D": "hair_dark", "L": "hair_light", "S": "hair_shine",
    "K": "lash", "W": "eye_white", "I": "eye", "i": "eye_light",
    "x": "transparent",
}


def px(target, rows, at=(0, 0)):
    return {"target": target, "op": "pixels", "at": list(at), "rows": rows}


def fill(target, color):
    return {"target": target, "op": "fill", "color": color}


def rect(target, box, color):
    return {"target": target, "op": "rect", "box": list(box), "color": color}


def stamp(rows, flowers):
    """Stamp 5-pixel asagao flowers (petals A, light centre a) onto rows; clips at edges."""
    grid = [list(r) for r in rows]
    for cx, cy in flowers:
        for dx, dy, ch in ((0, 0, "a"), (-1, 0, "A"), (1, 0, "A"), (0, -1, "A"), (0, 1, "A")):
            x, y = cx + dx, cy + dy
            if 0 <= y < len(grid) and 0 <= x < len(grid[y]) and grid[y][x] in "Cc":
                grid[y][x] = ch
    return ["".join(r) for r in grid]


# ---------------------------------------------------------------- shared body

def skin_base():
    return {"id": "skin-shading", "paint": [
        fill("head.base.bottom", "skin_shadow"),
        px("head.base.right", ["s" * 8] * 6 + ["zsssssss", "zzssssss"]),
        px("head.base.left", ["s" * 8] * 6 + ["sssssssz", "sssssszz"]),
        px("head.base.back", ["s" * 8] * 7 + ["zzzzzzzz"]),
    ]}


def hands(arm_w):
    ops = []
    for side in ("right_arm", "left_arm"):
        for face, w in (("front", arm_w), ("back", arm_w), ("right", 4), ("left", 4)):
            ops.append(rect(f"{side}.base.{face}", (0, 9, w, 3), "skin"))
            ops.append(rect(f"{side}.base.{face}", (0, 11, w, 1), "skin_shadow"))
        ops.append(fill(f"{side}.base.bottom", "skin_shadow"))
    return {"id": "hands", "paint": ops}


# ---------------------------------------------------------------- male

def male():
    palette = {
        "skin": "#e8c2a4", "skin_shadow": "#c99a7e", "skin_light": "#f4d8c0",
        "blush": "#e0a090", "mouth": "#b07868",
        "hair": "#2a2430", "hair_dark": "#16121c", "hair_light": "#3e3850",
        "hair_shine": "#5c5878",
        "lash": "#120e14", "eye_white": "#f2efe8", "eye": "#6a4028", "eye_light": "#a0683c",
        # Kimono & Hakama: cloth = kimono, cloth2 = hakama
        "cloth": "#2b3a67", "cloth_dark": "#1c2648", "cloth_light": "#3e5088",
        "cloth2": "#3a3a40", "cloth2_dark": "#26262c", "cloth2_light": "#54545c",
        "juban": "#ece6d6", "juban_shadow": "#c8c0ae",
        "obi": "#6a2a24", "obi_dark": "#4a1a18",
        "tabi": "#f0ece2", "tabi_shadow": "#cfc8b8", "zori": "#5a3a24",
    }
    sym = dict(SYMBOLS, **{
        "C": "cloth", "c": "cloth_dark", "l": "cloth_light",
        "P": "cloth2", "p": "cloth2_dark", "q": "cloth2_light",
        "J": "juban", "j": "juban_shadow", "O": "obi", "o": "obi_dark",
        "T": "tabi", "t": "tabi_shadow", "Z": "zori",
    })
    hair = {"id": "hair-messy-short", "paint": [
        # top: crown whorl, light from the front-left
        px("head.base.top", [
            "DHHHHHHD",
            "HHDHHDHH",
            "HDHHHHDH",
            "HHHHHHHH",
            "HHHHHHHH",
            "HHLLLLHH",
            "HLHHHHLH",
            "HHHHHHHH",
        ]),
        px("head.base.front", [
            "HHHHHHHH",
            "HSLHHSLH",
            "HHsHHHsH",
            "Hzsszssz",
            "HKKssKKH",
            "sWIssIWs",
            "ssssssss",
            "ssssmsss",
        ]),
        # wearer right side: column 7 meets the front
        px("head.base.right", [
            "HHHHHHHH",
            "HHHLLHHH",
            "DHHHHHHH",
            "DHHHzsHH",
            "DDHzszsH",
            "DDHzzsss",
            "DDDsssss",
            "zzzsssss",
        ]),
        px("head.base.left", [
            "HHHHHHHH",
            "HHHLLHHH",
            "HHHHHHHD",
            "HHszHHHD",
            "HszszHDD",
            "ssszzHDD",
            "sssssDDD",
            "ssssszzz",
        ]),
        px("head.base.back", [
            "HHHHHHHH",
            "HLLLLLLH",
            "HHHHHHHH",
            "HDHHDHHD",
            "DHHDHHDH",
            "DDHDDHDD",
            "DDDzDDDD",
            "zzzzzzzz",
        ]),
        # outer layer: messy fringe and tufts that stand off the head
        px("head.outer.front", [
            "HLHHLHHH",
            "SLxxSLxH",
            "Hxxxxxxx",
            "xxxxxxxx",
            "xxxxxxxx",
            "xxxxxxxx",
            "xxxxxxxx",
            "xxxxxxxx",
        ]),
        px("head.outer.top", [
            "xxDHHDxx",
            "xHHHHHHx",
            "DHxHHxHD",
            "HHxxxxHH",
            "HxxxxxxH",
            "HLxxxxLH",
            "HxxLLxxH",
            "xLHHHHLx",
        ]),
        px("head.outer.right", [
            "HHHHLHHH",
            "xHxHHxHx",
            "xxxxxxxx",
            "Dxxxxxxx",
            "xxxxxxxx",
            "xxxxxxxx",
            "xxxxxxxx",
            "xxxxxxxx",
        ]),
        px("head.outer.left", [
            "HHHLHHHH",
            "xHxHHxHx",
            "xxxxxxxx",
            "xxxxxxxD",
            "xxxxxxxx",
            "xxxxxxxx",
            "xxxxxxxx",
            "xxxxxxxx",
        ]),
        px("head.outer.back", [
            "HHLHHLHH",
            "xHHxHHxH",
            "xDxxDxxD",
            "xxxxxxxx",
            "xDxxxDxx",
            "xxxxxxxx",
            "xxxxxxxx",
            "xxxxxxxx",
        ]),
    ]}
    kimono = {"id": "kimono-hakama", "paint": [
        fill("body.base.top", "cloth"),
        px("body.base.front", [
            "lcJjJJcC",
            "CCcJjcCC",
            "CCCcjcCC",
            "CCCCcCCC",
            "CCCcCCCC",
            "OOOOOOOO",
            "PPPTTPPP",
            "PPpPPpPP",
            "PPpPPpPP",
            "PqpPPpqP",
            "PPpPPpPP",
            "PPpPPpPP",
        ]),
        px("body.base.back", [
            "CCCccCCC",
            "CCCCCCCC",
            "CCCCCCCC",
            "CCCCCCCC",
            "cCCCCCCc",
            "OOOOOOOO",
            "PPPPPPPP",
            "PpPPPPpP",
            "PpPPPPpP",
            "PpPPPPpP",
            "PpPPPPpP",
            "PpPPPPpP",
        ]),
        px("body.base.right", ["CCCC"] * 5 + ["OOOO", "PPPP"] + ["PpPP"] * 5),
        px("body.base.left", ["CCCC"] * 5 + ["OOOO", "PPPP"] + ["PPpP"] * 5),
        fill("body.base.bottom", "cloth2_dark"),
        # obi knot peeks above the hakama at the back
        px("body.outer.back", ["xxxxxxxx"] * 5 + ["xxxooxxx", "xxxOOxxx"] + ["xxxxxxxx"] * 5),
    ]}
    legs = {"id": "hakama-legs", "paint": []}
    for side in ("right_leg", "left_leg"):
        for face in ("front", "back", "right", "left"):
            legs["paint"].append(px(f"{side}.base.{face}", [
                "PPPP", "PpPP", "PpPP", "PpPP", "PpPq", "PpPP", "PpPP",
                "PpPP", "PpPP", "PppP", "TTTT", "ZZZZ",
            ]))
        legs["paint"].append(fill(f"{side}.base.top", "cloth2"))
        legs["paint"].append(fill(f"{side}.base.bottom", "zori"))
        # flared hakama hem on the outer layer
        legs["paint"].append(px(f"{side}.outer.front", ["xxxx"] * 7 + ["PxxP", "PpPP", "pPpP", "xxxx", "xxxx"]))
        legs["paint"].append(px(f"{side}.outer.back", ["xxxx"] * 7 + ["PxxP", "PpPP", "pPpP", "xxxx", "xxxx"]))
    arms = {"id": "kimono-sleeves", "paint": []}
    for side in ("right_arm", "left_arm"):
        for face in ("front", "back", "right", "left"):
            arms["paint"].append(px(f"{side}.base.{face}", [
                "CCCC", "CCCC", "CCcC", "CCCC", "CcCC", "CCCC", "CCCC", "CCCC", "JJJJ",
            ]))
        arms["paint"].append(fill(f"{side}.base.top", "cloth"))
        # wide sode on the outer layer: hangs to the wrist with a dark hem
        for face in ("front", "back", "right", "left"):
            arms["paint"].append(px(f"{side}.outer.{face}", [
                "lCCC", "CCCC", "CCCC", "CCCC", "CCCC", "CCCC", "CCcC", "cccc", "xxxx", "xxxx", "xxxx", "xxxx",
            ]))
    return {
        "schema_version": 1, "name": "KEN P0 male", "model": "classic", "canvas_model": "classic",
        "palette": palette, "symbols": sym,
        "base": {"head": "skin", "body": "cloth", "right_arm": "cloth", "left_arm": "cloth",
                 "right_leg": "cloth2", "left_leg": "cloth2"},
        "components": [skin_base(), hands(4), hair, kimono, legs, arms],
        "notes": ["P0 prototype: Messy Short hair, Round eyes, Kimono & Hakama (Taisho)."],
    }


# ---------------------------------------------------------------- female

def female():
    palette = {
        "skin": "#f0d2bc", "skin_shadow": "#d8ae96", "skin_light": "#fae4d4",
        "blush": "#eca8a0", "mouth": "#c47c78",
        "hair": "#2c2230", "hair_dark": "#180f1c", "hair_light": "#4a3650",
        "hair_shine": "#6c5478",
        "lash": "#140c14", "eye_white": "#f4f0ea", "eye": "#8a3a5a", "eye_light": "#c4607e",
        # Yukata: cloth = yukata ground, cloth2 = obi, accent = asagao print
        "cloth": "#e6dcc4", "cloth_dark": "#c4b8a0", "cloth_light": "#f4ecda",
        "accent": "#3e5aa8", "accent_light": "#7890d0",
        "cloth2": "#a8303a", "cloth2_dark": "#781c26", "cloth2_light": "#cc5058",
        "cord": "#e8b84c", "geta": "#8a6440", "geta_dark": "#5e4028", "hanao": "#a8303a",
    }
    sym = dict(SYMBOLS, **{
        "C": "cloth", "c": "cloth_dark", "l": "cloth_light", "A": "accent", "a": "accent_light",
        "O": "cloth2", "o": "cloth2_dark", "Q": "cloth2_light", "R": "cord",
        "G": "geta", "g": "geta_dark", "h": "hanao",
    })
    hair = {"id": "hair-hime-cut", "paint": [
        px("head.base.top", [
            "HHHHHHHH",
            "HHHHHHHH",
            "HHHHHHHH",
            "HHHHHHHH",
            "HLLLLLLH",
            "HHHHHHHH",
            "HHHHHHHH",
            "HHHHHHHH",
        ]),
        # blunt fringe at row 2, hime sidelocks down both cheeks
        px("head.base.front", [
            "HHHHHHHH",
            "HSLLSLLH",
            "DHHHHHHD",
            "HzsssszH",
            "HKKssKKH",
            "HIWssWIH",
            "HbssssbH",
            "DsssmssD",
        ]),
        px("head.base.right", [
            "HHHHHHHH",
            "HHHLLHHH",
            "HHHHHHHH",
            "HHHHHHHH",
            "HHHHHHHD",
            "HHHHHHHD",
            "HHHHHHDD",
            "DHHHHHDD",
        ]),
        px("head.base.left", [
            "HHHHHHHH",
            "HHHLLHHH",
            "HHHHHHHH",
            "HHHHHHHH",
            "DHHHHHHH",
            "DHHHHHHH",
            "DDHHHHHH",
            "DDHHHHHD",
        ]),
        px("head.base.back", [
            "HHHHHHHH",
            "HHLLLLHH",
            "HHHHHHHH",
            "HHHHHHHH",
            "HDHHHHDH",
            "HDHHHHDH",
            "DDHHHHDD",
            "DDHDDHDD",
        ]),
        # outer: blunt fringe edge + sidelocks standing proud of the face
        px("head.outer.front", [
            "HHHHHHHH",
            "HSLxxSLH",
            "DHHHHHHD",
            "HxxxxxxH",
            "DxxxxxxD",
            "HxxxxxxH",
            "HxxxxxxH",
            "DxxxxxxD",
        ]),
        px("head.outer.top", [
            "HHHHHHHH",
            "HxxxxxxH",
            "HxxxxxxH",
            "HxxxxxxH",
            "HLLLLLLH",
            "HxxxxxxH",
            "HxxxxxxH",
            "HHHHHHHH",
        ]),
        px("head.outer.right", [
            "HHHHHHHH",
            "HxxxxxxH",
            "HxxxxxxH",
            "HxxxxxxH",
            "HxxxxxxD",
            "HxxxxxxD",
            "HxxxxxDD",
            "DHHHHHDD",
        ]),
        px("head.outer.left", [
            "HHHHHHHH",
            "HxxxxxxH",
            "HxxxxxxH",
            "HxxxxxxH",
            "DxxxxxxH",
            "DxxxxxxH",
            "DDxxxxxH",
            "DDHHHHHD",
        ]),
        px("head.outer.back", [
            "HHHHHHHH",
            "HLLxxLLH",
            "HxxxxxxH",
            "HxxxxxxH",
            "HxxxxxxH",
            "HxxxxxxH",
            "DxxxxxxD",
            "DHHDDHHD",
        ]),
        # long straight hair down the back (body outer back)
        px("body.outer.back", [
            "HHHHHHHH",
            "HHHHHHHH",
            "HDHHHHDH",
            "HDHHHHDH",
            "HDHLLHDH",
            "HDHHHHDH",
            "DDHHHHDD",
            "DHDHHDHD",
            "xDxDDxDx",
            "xxxxxxxx",
            "xxxxxxxx",
            "xxxxxxxx",
        ]),
    ]}
    yukata = {"id": "yukata", "paint": [
        fill("body.base.top", "cloth"),
        # left-over-right collar, asagao (morning glory) print, red obi + gold obijime
        px("body.base.front", stamp([
            "CCcsscCC",
            "CCCcscCC",
            "CCCCcCCC",
            "CCCcCCCC",
            "OOOOOOOO",
            "QOOOOOOQ",
            "RRRRRRRR",
            "OOOOOOOO",
            "CCCCcCCC",
            "CCCCcCCC",
            "CCCCcCCC",
            "CCCCcCCC",
        ], [(6, 1), (2, 9), (6, 11)])),
        px("body.base.back", stamp(["cCCCCCCc"] + ["CCCCCCCC"] * 3 + ["OOOOOOOO"] * 4 + ["CCCCCCCC"] * 4,
                                   [(2, 1), (5, 10)])),
        px("body.base.right", stamp(["CCCC"] * 4 + ["OOOO", "OOOO", "RRRR", "OOOO"] + ["CCCC"] * 4, [(1, 9)])),
        px("body.base.left", stamp(["CCCC"] * 4 + ["OOOO", "OOOO", "RRRR", "OOOO"] + ["CCCC"] * 4, [(2, 1)])),
        fill("body.base.bottom", "cloth_dark"),
        # bunko bow (obi knot) standing off the back
        px("body.outer.back", ["........"] * 4 + [".QOOOOQ.", "QOoOOoOQ", ".OoOOoO.", "..OxxO.."] + ["........"] * 4),
    ]}
    legs = {"id": "yukata-legs", "paint": []}
    hem = ["cccc", "sshs", "gGGg"]
    spots = {"right_leg": {"front": [(1, 3), (2, 8)], "back": [(2, 5)], "right": [(1, 2), (2, 7)], "left": [(2, 4)]},
             "left_leg": {"front": [(2, 1), (1, 6)], "back": [(1, 2), (2, 8)], "right": [(1, 5)], "left": [(2, 2), (1, 7)]}}
    for side in ("right_leg", "left_leg"):
        for face in ("front", "back", "right", "left"):
            legs["paint"].append(px(f"{side}.base.{face}", stamp(["CCCC"] * 9, spots[side][face]) + hem))
        legs["paint"].append(fill(f"{side}.base.top", "cloth"))
        legs["paint"].append(fill(f"{side}.base.bottom", "geta_dark"))
    arms = {"id": "yukata-sleeves", "paint": []}
    for side in ("right_arm", "left_arm"):
        for face, w in (("front", 3), ("back", 3), ("right", 4), ("left", 4)):
            arms["paint"].append(px(f"{side}.base.{face}", ["C" * w] * 8 + ["c" * w]))
            sleeve = stamp(["C" * w] * 7, [(1, 3)] if face in ("right", "left") else []) + ["c" * w] + ["x" * w] * 4
            arms["paint"].append(px(f"{side}.outer.{face}", sleeve))
        arms["paint"].append(fill(f"{side}.base.top", "cloth"))
    return {
        "schema_version": 1, "name": "KEN P0 female", "model": "slim", "canvas_model": "slim",
        "palette": palette, "symbols": sym,
        "base": {"head": "skin", "body": "cloth", "right_arm": "cloth", "left_arm": "cloth",
                 "right_leg": "cloth", "left_leg": "cloth"},
        "components": [skin_base(), hands(3), hair, yukata, legs, arms],
        "notes": ["P0 prototype: Hime Cut hair, Gentle eyes, Yukata with asagao print and red obi (Taisho)."],
    }


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    for name, design in (("male", male()), ("female", female())):
        (OUT / f"{name}.json").write_text(json.dumps(design, indent=1))
        print("wrote", OUT / f"{name}.json")
