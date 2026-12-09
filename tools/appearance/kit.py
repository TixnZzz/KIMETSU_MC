"""KIMETSU appearance kit: builds skin-maker design JSON from parts.

Everything is drawn on the standard 64x64 skin (base + hat/jacket layers);
there is no extra geometry. Rules come from KIMETSU_SKIN_REFERENCE/FINDINGS.md:
deep fringe (rows 0-4), eyes on rows 5-6, face-framing locks, low-contrast
hair ramps, long hair on the body jacket layer.

Face-local coordinates (skin-maker): head front x0 = wearer's right; the
left face's column 0 meets the front; right faces are mirrored.
"""
from copy import deepcopy

# --------------------------------------------------------------------------- colour

def _hex(c):
    c = c.lstrip("#")
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4))


def _out(rgb):
    return "#%02x%02x%02x" % tuple(max(0, min(255, round(v))) for v in rgb)


def ramp(base):
    """Hair/cloth ramp with hue shift: shadows cooler, lights warmer."""
    r, g, b = _hex(base)
    dark = (r * 0.74, g * 0.72, b * 0.8 + 6)
    deep = (r * 0.42, g * 0.4, b * 0.52 + 6)
    light = (r + (255 - r) * 0.14 + 4, g + (255 - g) * 0.12 + 3, b + (255 - b) * 0.08)
    shine = (r + (255 - r) * 0.3 + 6, g + (255 - g) * 0.28 + 4, b + (255 - b) * 0.2)
    return {"": base, "_dark": _out(dark), "_deep": _out(deep), "_light": _out(light), "_shine": _out(shine)}


SYMBOLS = {
    # skin and face
    "s": "skin", "z": "skin_shadow", "y": "skin_light", "B": "blush", "m": "mouth",
    "K": "lash", "W": "eye_white", "I": "eye", "V": "eye_dark", "i": "eye_light", "G": "eye_glow",
    # hair
    "H": "hair", "D": "hair_dark", "E": "hair_deep", "L": "hair_light", "S": "hair_shine",
    "Y": "tip", "T": "tip_dark",
    "A": "accent", "a": "accent_dark", "n": "gold",
    # cloth: C main, c dark, l light; P second piece, p dark, q light; O obi/belt, o dark;
    # J under-collar, j shadow; R cord; F footwear, f dark; U tabi/socks; M motif
    "C": "cloth", "c": "cloth_dark", "l": "cloth_light",
    "P": "cloth2", "p": "cloth2_dark", "q": "cloth2_light",
    "O": "obi", "o": "obi_dark", "J": "juban", "j": "juban_shadow", "R": "cord",
    "F": "shoe", "f": "shoe_dark", "U": "tabi", "M": "motif", "N": "motif2",
    "x": "transparent",
}


def palette(skin, hair, tip, eye, cloth, cloth2, obi, motif="#e8e0d0", accent="#c8283a"):
    p = {}
    s = _hex(skin)
    p.update({"skin": skin, "skin_shadow": _out((s[0] * .86, s[1] * .8, s[2] * .8)),
              "skin_light": _out((s[0] + (255 - s[0]) * .3, s[1] + (255 - s[1]) * .3, s[2] + (255 - s[2]) * .3)),
              "blush": _out((s[0] * .98, s[1] * .72, s[2] * .7)), "mouth": _out((s[0] * .78, s[1] * .55, s[2] * .52))})
    for k, v in ramp(hair).items():
        p["hair" + k] = v
    t = ramp(hair)                                   # one hair colour only (tips = hair)
    p["tip"], p["tip_dark"] = t[""], t["_dark"]
    e = ramp(eye)
    p.update({"eye": e[""], "eye_dark": e["_deep"], "eye_light": e["_shine"], "eye_glow": e["_light"],
              "eye_white": "#f4f1ea", "lash": _out(tuple(v * .25 for v in _hex(hair)))})
    for name, base in (("cloth", cloth), ("cloth2", cloth2)):
        r = ramp(base)
        p[name], p[name + "_dark"], p[name + "_light"] = base, r["_dark"], r["_light"]
    o = ramp(obi)
    p.update({"obi": obi, "obi_dark": o["_dark"], "juban": "#ece6d6", "juban_shadow": "#c9c0ae",
              "cord": "#e2b04a", "shoe": "#5a3a24", "shoe_dark": "#3a2416", "tabi": "#f0ece2",
              "motif": motif, "motif2": _out(tuple(v * .8 for v in _hex(motif))),
              "accent": accent, "accent_dark": _out(tuple(v * .65 for v in _hex(accent))), "gold": "#e2b04a"})
    return p


# --------------------------------------------------------------------------- ops

def px(target, rows, at=(0, 0)):
    return {"target": target, "op": "pixels", "at": list(at), "rows": rows}


def mirror(rows):
    return [r[::-1] for r in rows]


def sides(left_rows, layer="base"):
    """Left face rows (col 0 = front) -> ops for both sides."""
    return [px(f"head.{layer}.left", left_rows), px(f"head.{layer}.right", mirror(left_rows))]


def body_sides(left_rows, layer="outer"):
    return [px(f"body.{layer}.left", left_rows), px(f"body.{layer}.right", mirror(left_rows))]


BLANK8 = ["x" * 8] * 8
DOTS8 = ["." * 8] * 8

# --------------------------------------------------------------------------- eyes (rows 5-6, x1-2 / x5-6)
# '.' keeps whatever the fringe drew (framing locks at x0/x7).
# Eyes: each eye is 2 px wide = 1 white (outer) + 1 iris (inner),
# either 1 row or 2 rows tall. Rows 4-7 of the head front; row 4 stays hair
# unless a lash line is drawn. Right eye x1-2, left eye x5-6.
EYES = {
    # 1D-style: lash row over 2 px, then white (outer) + iris (inner)
    "Round":      [".KKssKK.", ".WIssIW.", "...m...."],
    # 2B-style: long flat lash past the eye, narrow look
    "Sharp":      ["KKKssKKK", ".WIssIW.", "...m...."],
    # 3E-style: lash with drooping outer corners (tareme)
    "Gentle":     [".KKssKK.", ".WIssIW.", "K..m...K"],
    # 1A-style: lash with an outer wing that flicks up
    "Wide":       ["KKKssKKK", "KWIssIWK", "...m...."],
    # demon: glowing iris, red-dark lid
    "Demon Slit": [".KKssKK.", ".WGssGW.", "..zmmz.."],
}
EYES["Wide"] = [".KKssKK.", "KWIssIWK", "...m...."]


def face(eyes, female):
    rows = deepcopy(EYES[eyes])
    if female:
        r2 = list(rows[2])
        if r2[1] == ".":
            r2[1] = r2[6] = "B"                      # blush under the eyes
        rows[2] = "".join(r2)
    return [px("head.base.front", rows, at=(0, 4))]


# --------------------------------------------------------------------------- hair parts
# Base cap shared by every style.
CAP_TOP = ["HHHHHHHH"] * 8
CAP_BACK = ["HHHHHHHH", "HLLHHLLH", "HHHHHHHH", "HHDHHHDH", "HHDHHHDH", "DHDHHDHD", "DDHDDHDD", "DDDDDDDD"]

# Fringes: base front rows 0-4 (+ optional x0/x7 framing on rows 5-7) and hat front rows.
FRINGE = {
    "messy": (["HHHHHHHH", "HHLHHHLH", "HHHHHHHH", "HHDHHHDH", "HDsHDsDH"],
              ["HHHHHHHH", "HLHHHLHH", "HHxHHxHH", "HxxHxxxH", "HxxxxxxH", "DxxxxxxD"]),
    "spiky": (["HHHHHHHH", "HLHHLHHL", "HHHHHHHH", "HDsHDsHD", "DssDssDs"],
              ["HxHxxHxH", "HHHHHHHH", "HLHHLHHH", "HxxHxxHx", "Dxxxxxxx"]),
    "wolf": (["HHHHHHHH", "HHLHHLHH", "HHHHHHHH", "HHHDHHHH", "DsHDsHsD"],
             ["HHHHHHHH", "HLHHHLHH", "HHHxHHHH", "HxHxxHxH", "DxxxxxxD", "DxxxxxxD", "xxxxxxxD"]),
    "straight": (["HHHHHHHH", "HHLLLLHH", "HHHHHHHH", "HHHHHHHH", "DDDDDDDD"],
                 ["HHHHHHHH", "HHLLLLHH", "HHHHHHHH", "HHHxxHHH", "DHDDHDDD"]),
    "hime": (["HHHHHHHH", "HHLLLLHH", "HHHHHHHH", "HHHHHHHH", "HDDDDDDH"],
             ["HHHHHHHH", "HHLLLLHH", "HHHHHHHH", "HHHxxHHH", "DHDDHDDD", "HxxxxxxH", "HxxxxxxH", "YxxxxxxY"]),
    "curtain": (["HHHHHHHH", "HHLHHLHH", "HHHssHHH", "HHsssDHH", "HDssssDH"],
                ["HHHHHHHH", "HLHHHHLH", "HHHxxHHH", "HHxxxxHH", "HDxxxxDH", "HxxxxxxH"]),
    "middle": (["HHHHHHHH", "HHHDHHHH", "HHHDHHHH", "HHDssDHH", "HDssssDH"],
               ["HHHHHHHH", "HLHxHLHH", "HHxxxHHH", "HDxxxxDH", "HxxxxxxH"]),
    "swept": (["HHHHHHHH", "HHHLLLHH", "HHHHHHHH", "HHHHHDss", "HHHDsssD"],
              ["HHHHHHHH", "HHLLLHHH", "HHHHHHxx", "HHHDxxxx", "HHxxxxxx", "Hxxxxxxx"]),
    "slick": (["HHHHHHHH", "HLLHHLLH", "HHHHHHHH", "HzsssszH", "HssssssH"],
              ["HHHHHHHH", "HLHHLHHL", "DxxxxxxD"]),
    "bowl": (["HHHHHHHH", "HLLLLLLH", "HHHHHHHH", "HHHHHHHH", "DDDDDDDD"],
             ["HHHHHHHH", "HLLLLLLH", "HHHHHHHH", "DDDDDDDD", "xxxxxxxx", "HxxxxxxH"]),
    "asym": (["HHHHHHHH", "HHLHHHLH", "HHHHHHHH", "HHHHDHsH", "HHHDssDs"],
             ["HHHHHHHH", "HLHHHLHH", "HHHHHxHx", "HHHxxxxx", "HHxxxxxx", "Hxxxxxxx", "Hxxxxxxx", "Dxxxxxxx"]),
    "parted_top": (["HHHHHHHH", "HHHHHHHH", "zzzzzzzz", "ssssssss", "ssssssss"],
                   ["HHHHHHHH", "HLHHLHHL", "xxxxxxxx"]),
    "wispy": (["HHHHHHHH", "HHLLLLHH", "HHHHHHHH", "HsHHsHHs", "sDssDssD"],
              ["HHHHHHHH", "HHLLLLHH", "HHHHHHHH", "xHxxHxxH", "xxxxxxxx", "HxxxxxxH", "HxxxxxxH"]),
    "pixie": (["HHHHHHHH", "HHLHHLHH", "HHHHHHHH", "HDHHDHHD", "HsDssDsH"],
              ["HHHHHHHH", "HLHHLHHH", "HHHxHHxH", "HxxxxxxH", "DxxxxxxD"]),
    "flame": (["HHHHHHHH", "HLHHLHHL", "HHYHHYHH", "HYsHYsYH", "YssYssYs"],
              ["HxYxHxYx", "HHHHHHHH", "HYHHYHHY", "YxxYxxYx", "Yxxxxxxx"]),
    "curly": (["HHHHHHHH", "HLDHLDHL", "DHLDHLDH", "HDHHDHHD", "DsHDsHDs"],
              ["HLDHLDHL", "LDHLDHLD", "HxLDxHLx", "DxxHxxDx", "HxxxxxxH"]),
}
for k, (b, o) in FRINGE.items():
    assert all(len(r) == 8 for r in b + o), k


def fringe(kind):
    base, outer = FRINGE[kind]
    return [px("head.base.front", base), px("head.outer.front", outer + ["x" * 8] * (8 - len(outer)))]


# Sides (left face, col 0 meets the front).
SIDE = {
    "short": (["HHHHHHHH", "HHHLHHHH", "HHHHHHHH", "HHHHHHHH", "HHHHHHHD", "HHzsyHDD", "HzsszsDD", "sssssszz"],
              ["HHHHHHHH", "HHHHLHHH", "HxxxxxxH", "HxxxxxxH", "DxxxxxHD", "xxxxxxDD", "xxxxxxxD", BLANK8[0]]),
    "shaved": (["HHHHHHHH", "HHHLHHHH", "HHHHHHHH", "DDDDDDDD", "zzzzzzzz", "zzzsyzzz", "zzsszszz", "ssssssss"],
               ["HHHHHHHH", "HHHHLHHH", "DDDDDDDD", BLANK8[0], BLANK8[0], BLANK8[0], BLANK8[0], BLANK8[0]]),
    "chin": (["HHHHHHHH", "HHHLHHHH", "HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHHHHHHD", "HHHHHHDD", "DHHHHHDD"],
             ["HHHHHHHH", "HHHHLHHH", "HxxxxxxH", "HxxxxxxH", "HxxxxxxH", "HxxxxxxD", "HxxxxxDD", "DHHHHHDD"]),
    "long": (["HHHHHHHH", "HHHLHHHH", "HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HHHHHHHH", "HDHHHHDH", "HDHHHHDH"],
             ["HHHHHHHH", "HHHHLHHH", "HxxxxxxH", "HxxxxxxH", "HxxxxxxH", "HxxxxxxH", "HxxxxxxH", "HxxxxxxH"]),
    "tied": (["HHHHHHHH", "HHHLHHHH", "HHHHHHHH", "HHHHHHHH", "HHzsyHHH", "HzsszsHH", "zsssssDH", "ssssssss"],
             ["HHHHHHHH", "HHHHLHHH", "HxxxxxxH", "xxxxxxxH", BLANK8[0], BLANK8[0], BLANK8[0], BLANK8[0]]),
}


def side(kind, asym_long=False):
    base, outer = SIDE[kind]
    ops = sides(base) + sides(outer, "outer")
    if asym_long:  # wearer's left side long
        ops += [px("head.base.left", SIDE["long"][0]), px("head.outer.left", SIDE["long"][1])]
    return ops


# Backs: head back (base/hat) and hair on the body jacket layer.
def back(kind):
    ops = [px("head.base.back", CAP_BACK)]
    hat = ["HHHHHHHH", "HHHHHHHH"] + ["x" * 8] * 6
    if kind == "short":
        ops[0] = px("head.base.back", CAP_BACK[:7] + ["DzDDzDzD"])
        hat = ["HHHHHHHH", "HHHHHHHH", BLANK8[0], BLANK8[0], BLANK8[0], "xDxxxxDx", "xDxDxxDx", "xxxDxxxx"]
    elif kind == "shaved":
        ops[0] = px("head.base.back", CAP_BACK[:4] + ["DDDDDDDD", "zzzzzzzz", "zzzzzzzz", "ssssssss"])
    elif kind == "chin":
        hat = ["HHHHHHHH", "HHHHHHHH", "HxxxxxxH", "HxxxxxxH", "HxxxxxxH", "HxxxxxxH", "DxxxxxxD", "DHDDHDDH"]
    ops.append(px("head.outer.back", hat))
    return ops


def long_body(length=12, tips=True, front=True, ragged=False):
    """Long hair down the back (and over the shoulders in front)."""
    rows = []
    pat = ["HHHHHHHH", "HHHHHHHH", "HHDHHDHH", "HHDHHDHH", "HHDHHDHH", "HDHHHHDH", "HDHHHHDH",
           "HDHHHHDH", "HHDHHDHH", "HHDHHDHH", "HDHHHHDH", "HDHHHHDH"]
    for y in range(12):
        rows.append(pat[y] if y < length else "x" * 8)
    if tips and length >= 3:
        rows[length - 3] = rows[length - 3].replace("H", "Y", 2)
        rows[length - 2] = "YYYHHYYY"
        rows[length - 1] = "xYxYYxYx" if not ragged else "YxYxxYxY"
    elif length >= 1:
        rows[length - 1] = "xHxHHxHx" if not ragged else "HxHxxHxH"
    ops = [px("body.outer.back", rows)]
    side_rows = [("H" if y < length - 1 else "x") + "xxx" for y in range(12)]
    ops += body_sides([r[::-1] for r in side_rows])  # left face: col 3 meets the back
    if front:
        n = min(length, 7)
        f = ["HHxxxxHH", "HDxxxxDH", "HDxxxxDH", "HHxxxxHH", "DHxxxxHD", "YDxxxxDY", "xYxxxxYx"][:n]
        if not tips:
            f = [r.replace("Y", "H") for r in f]
        ops.append(px("body.outer.front", f + ["x" * 8] * (12 - n)))
    return ops


def tail(cx, width, top, length, tie=True, braid=False, face_="body.outer.back"):
    """A ponytail/braid strip on a body face (8 wide)."""
    rows = []
    for y in range(12):
        if top <= y < top + length:
            seg = ("HD" * 4)[: width] if braid and y % 2 else ("DH" * 4)[:width] if braid else ("D" + "H" * (width - 2) + "D")[:width]
            if y == top + length - 1:
                seg = "Y" * width
            if tie and y == top:
                seg = "A" * width
            rows.append("." * cx + seg + "." * (8 - cx - width))
        else:
            rows.append("." * 8)
    return px(face_, rows)


# --------------------------------------------------------------------------- styles
# Each style: fringe, side kind, back kind, extra ops builder, female?
def style_ops(name, female):
    S = STYLES_F if female else STYLES_M
    f, sd, bk, extra = S[name]
    ops = [px("head.base.top", CAP_TOP), px("head.outer.top", ["HHHHHHHH"] + ["HxxxxxxH"] * 6 + ["HLLHHLLH"])]
    ops += fringe(f) + side(sd, asym_long=(f == "asym")) + back(bk)
    ops += extra() if extra else []
    return _layer(ops, name)


def _seed(name):
    return sum(ord(c) * (i + 1) for i, c in enumerate(name))


def _texture(op, name):
    """Strand pass: break flat H/L fills into locks, an angel-ring shine and a
    per-style second-colour pattern (ombre, streak or inner colour)."""
    t = op["target"]
    if not t.startswith("head.") or op.get("op") != "pixels":
        return op
    sd = _seed(name)
    o, mode = sd % 3, (sd // 3) % 3
    face = t.split(".")[2]
    rows = []
    for y, r in enumerate(op["rows"]):
        out = []
        for x, ch in enumerate(r):
            if ch not in "HL":
                out.append(ch)
                continue
            xx = x if face != "right" else 7 - x
            k = (xx + o) % 4
            if face == "top":
                c = "L" if (y == 4 and k in (1, 2)) else ("D" if (k == 0 and y >= 6) else "H")
            elif face == "bottom":
                c = "D"
            else:
                if y == 2 and k != 0:
                    c = "S" if (k == 2 and face == "front") else "L"
                elif k == 0 and y >= 4:
                    c = "D"
                else:
                    c = "H"
                if mode == 0 and y >= 6 and c != "S":            # ombre ends
                    c = "Y" if c == "H" else ("T" if c == "D" else c)
                elif mode == 1 and face == "front" and x == (1 + o) % 8 and y >= 2:  # streak
                    c = "Y"
                elif mode == 2 and face in ("left", "right") and y >= 4 and k == 1:  # inner colour
                    c = "Y"
            out.append(c)
        rows.append("".join(out))
    op = dict(op)
    op["rows"] = rows
    return op


HAIRSET = set("HDELSYT")
FACES8 = ("top", "front", "left", "right", "back")


def _grid(ops, target):
    g = [["." for _ in range(8)] for _ in range(8)]
    for o in ops:
        if o["target"] != target:
            continue
        ax, ay = o["at"]
        for y, r in enumerate(o["rows"]):
            for x, ch in enumerate(r):
                if ch != "." and 0 <= ax + x < 8 and 0 <= ay + y < 8:
                    g[ay + y][ax + x] = ch
    return g


def _tone(face, x, y, o, outer):
    """Single-colour ramp: light crown, mid body, dark ends, dark lock lines."""
    xx = x if face != "right" else 7 - x
    k = (xx + o) % 4
    if face == "top":
        return "L" if (3 <= y <= 4 and k in (1, 2)) else ("D" if k == 0 and y >= 6 else "H")
    if not outer:                                   # the base shows only through gaps: keep it deep
        return "E" if y >= 5 or k == 0 else "D"
    if y <= 1 and k in (1, 2):
        return "L"
    if k == 0 and y >= 3:
        return "E" if y >= 6 else "D"
    return "D" if y >= 6 else "H"


def _layer(ops, name):
    """Hair in two layers like hand-made anime skins: the head base holds a deep
    undercoat, the hat layer holds the lit hair plus ragged locks that hang past
    the hairline. One hair colour, shaded light to dark."""
    o = _seed(name) % 4
    head = [op for op in ops if op["target"].startswith("head.")]
    rest = [op for op in ops if not op["target"].startswith("head.")]
    out = []
    for face in FACES8 + ("bottom",):
        b = _grid(head, f"head.base.{face}")
        u = _grid(head, f"head.outer.{face}")
        if face == "bottom":
            out.append(px("head.base.bottom", ["".join("D" if c in HAIRSET else c for c in r) for r in b]))
            continue
        hair = [[b[y][x] in HAIRSET or u[y][x] in HAIRSET for x in range(8)] for y in range(8)]
        if face == "front":                               # face starts at row 4 (lashes)
            for y in range(4, 8):
                for x in range(1, 7):
                    hair[y][x] = False
        ext = [[False] * 8 for _ in range(8)]
        if face != "top":
            for x in range(8):
                col = [hair[y][x] for y in range(8)]
                if not col[0]:
                    continue
                end = col.index(False) if False in col else 8
                if end >= 8:
                    continue
                n = (0, 1, 2, 1)[(x + o) % 4]
                if face == "front":
                    limit = 7 if x in (0, 7) else 4            # never over the eyes (lash row 4)
                    n = min(n, max(0, limit - end))
                    if x in (0, 7) and end <= 6:
                        n = max(n, 1)
                for y in range(end, min(8, end + n)):
                    if b[y][x] not in HAIRSET:
                        ext[y][x] = True
        base_rows, outer_rows = [], []
        for y in range(8):
            br, ur = [], []
            for x in range(8):
                bc, uc = b[y][x], u[y][x]
                if face == "front" and y >= 4 and 1 <= x <= 6 and bc in HAIRSET:
                    bc = "s"                                # face starts at row 4
                if face == "front" and y >= 4 and 1 <= x <= 6 and uc in HAIRSET:
                    uc = "x"
                if bc in HAIRSET:
                    br.append(_tone(face, x, y, o, False))
                else:
                    br.append(bc)
                if uc not in HAIRSET and uc not in ".x":
                    ur.append(uc)                          # accessories stay on top
                elif hair[y][x] or ext[y][x]:
                    tip = ext[y][x] or (y + 1 < 8 and not hair[y + 1][x])
                    gap = (not ext[y][x] and bc in HAIRSET and face != "top" and y >= 3
                           and (x + o + y) % 5 == 0)
                    ur.append("x" if gap else ("E" if ext[y][x] and (x + o) % 2 else
                                               ("D" if tip else _tone(face, x, y, o, True))))
                else:
                    ur.append("x")
            base_rows.append("".join(br))
            outer_rows.append("".join(ur))
        out.append(px(f"head.base.{face}", base_rows))
        out.append(px(f"head.outer.{face}", outer_rows))
    for op in rest:
        if op["target"].startswith("body.") or op["target"].endswith("arm.outer.front"):
            op = dict(op)
            n = len(op["rows"])
            op["rows"] = ["".join(("E" if (x + o) % 4 == 0 or y >= n - 2 else ("L" if y == 0 else "H"))
                                  if c in HAIRSET else c for x, c in enumerate(r)) for y, r in enumerate(op["rows"])]
        out.append(op)
    return out


def _none():
    return []


def _topknot():
    return [px("head.outer.top", ["xxxDDxxx", "xxxDDxxx", "xxDHHDxx", "xxDHHDxx", "xxxDDxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx"]),
            px("head.outer.back", ["xxDHHDxx", "xxxAAxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx"])]


def _bun(row=1):
    rows = ["x" * 8] * 8
    rows = rows[:row] + ["xxDHHDxx", "xDHLLHDx", "xDHHHHDx", "xxDHHDxx", "xxxAAxxx"] + rows[row + 5:]
    return [px("head.outer.back", rows[:8])]


def _odango():
    top = ["HxxxxxxH"] * 8
    top[0], top[1] = "DHxxxxHD", "HLxxxxLH"
    return [px("head.outer.top", top),
            px("head.outer.left", ["xxxxDHHD", "xxxxHLLH", "xxxxDHHD", "xxxxxAAx"] + ["xxxxxxxx"] * 4),
            px("head.outer.right", mirror(["xxxxDHHD", "xxxxHLLH", "xxxxDHHD", "xxxxxAAx"] + ["xxxxxxxx"] * 4))]


def _twin_tails():
    t = ["xxxxxAAx", "xxxxxHHx", "xxxxxHDx", "xxxxxHDx", "xxxxxHDx", "xxxxxHDx", "xxxxxHHx", "xxxxxHDx"]
    tails = ["xHHx", "xHDx", "HHDx", "HHDx", "HDHx", "HDHx", "HHDx", "HHDx", "HDHx", "YHYx", "YYYx", "xYxx"]
    return [px("head.outer.left", t), px("head.outer.right", mirror(t))] + body_sides(tails) + \
        [px("body.outer.back", ["HxxxxxxH"] * 9 + ["YxxxxxxY", "YxxxxxxY", "xxxxxxxx"])]


def _side_pony():
    t = ["xxxxxAAx", "xxxxxHHx", "xxxxxHDx", "xxxxxHDx", "xxxxxHDx", "xxxxxHDx", "xxxxxHHx", "xxxxxHDx"]
    return [px("head.outer.left", t),
            px("body.outer.left", ["xHHx", "xHDx", "HHDx", "HHDx", "HDHx", "HDHx", "HHDx", "YHYx", "YYYx", "xYxx", "xxxx", "xxxx"])]


def _twin_braids():
    braid = ["HD", "DH"]
    rows = []
    for y in range(12):
        if y < 9:
            b = braid[y % 2]
            rows.append(b + "xxxx" + b[::-1])
        elif y == 9:
            rows.append("AAxxxxAA")
        elif y == 10:
            rows.append("YYxxxxYY")
        else:
            rows.append("xxxxxxxx")
    return [px("body.outer.front", rows)]


def _ribbon():
    return [px("head.outer.back", ["xxxxxxxx", "xAAxxAAx", "xAaAAaAx", "xxxAAxxx"] + ["xxxxxxxx"] * 4)]


def _kanzashi():
    return [px("head.outer.right", ["........", "........", ".An.....", "nAA.....", ".n......", "........", "........", "........"])]


def _updo():
    return _bun(0) + _kanzashi() + [px("head.base.back", CAP_BACK[:6] + ["zDzzDzzD", "ssssssss"])]


STYLES_M = {
    "Messy Short": ("messy", "short", "short", _none),
    "Spiky Hair": ("spiky", "short", "short", lambda: [px("head.outer.top", ["HxHxxHxH", "xHxHHxHx", "HxxHxxxH", "HxxxxxxH", "HxxxxxxH", "HxxxxxxH", "HxxxxxxH", "HxHxHxHx"])]),
    "Wolf Cut": ("wolf", "chin", "chin", lambda: [px("body.outer.back", ["xDHHHHDx", "xxDHHDxx", "xxxDDxxx"] + ["........"] * 9)]),
    "Two Block": ("straight", "shaved", "shaved", _none),
    "Curtain Hair": ("curtain", "short", "short", _none),
    "Side Swept": ("swept", "short", "short", _none),
    "Middle Part": ("middle", "short", "short", _none),
    "Undercut": ("swept", "shaved", "shaved", _none),
    "Samurai Topknot": ("parted_top", "tied", "short", _topknot),
    "Low Ponytail": ("messy", "tied", "short", lambda: [tail(3, 2, 0, 9)]),
    "High Ponytail": ("wolf", "tied", "short", lambda: [px("head.outer.back", ["xxxxxxxx", "xxxAAxxx", "xxxHDxxx", "xxxHDxxx", "xxxHDxxx", "xxxDHxxx", "xxxHDxxx", "xxxHDxxx"]), tail(3, 2, 0, 8, tie=False)]),
    "Long Straight": ("straight", "long", "chin", lambda: long_body(10, tips=False)),
    "Long Messy": ("messy", "long", "chin", lambda: long_body(9, tips=False, ragged=True)),
    "Short Bob": ("bowl", "chin", "chin", _none),
    "Layered Hair": ("wispy", "chin", "chin", lambda: [px("body.outer.back", ["HDHHDHHD", "xHxDxHxD", "xxxxxxxx"] + ["........"] * 9)]),
    "Slicked Back": ("slick", "short", "short", _none),
    "Spiky Fringe": ("spiky", "shaved", "short", _none),
    "Asymmetrical": ("asym", "short", "short", _none),
    "Bowl Cut": ("bowl", "short", "short", _none),
    "Short Curly": ("curly", "short", "short", _none),
    "Shaggy Hair": ("wolf", "chin", "short", lambda: [px("head.outer.back", ["HHHHHHHH", "HHHHHHHH", "HxxHxxHx", "xHxxHxxH", "HxxHxxHx", "xDxxDxxD", "DxDxxDxx", "xxxxxxxx"])]),
    "Braided Hair": ("messy", "tied", "short", lambda: [tail(3, 2, 0, 10, braid=True)]),
    "Half Up": ("curtain", "chin", "chin", lambda: _bun(1) + long_body(5, tips=False, front=False)),
    "Side Undercut": ("asym", "shaved", "short", _none),
    "Flame Layer": ("flame", "short", "short", lambda: [px("head.outer.back", ["HYHHYHHY", "YxYxYxYx", "xxxxxxxx", "xxxxxxxx", "xxxxxxxx", "xYxxYxxY", "YxYxxYxx", "xxxxxxxx"])]),
}

STYLES_F = {
    "Long Straight": ("straight", "long", "chin", lambda: long_body(12)),
    "Long Wavy": ("wispy", "long", "chin", lambda: long_body(12, ragged=True)),
    "Short Bob": ("straight", "chin", "chin", _none),
    "Hime Cut": ("hime", "long", "chin", lambda: long_body(12, front=False)),
    "Wolf Cut": ("wolf", "chin", "chin", lambda: long_body(4, tips=True, front=True)),
    "Twin Tails": ("straight", "tied", "short", _twin_tails),
    "High Ponytail": ("curtain", "tied", "short", lambda: [px("head.outer.back", ["xxxxxxxx", "xxxAAxxx", "xxHHDHxx", "xxHDHHxx", "xxHHDHxx", "xxHDHHxx", "xxHHDHxx", "xxHDHHxx"]), tail(2, 4, 0, 10, tie=False)]),
    "Low Ponytail": ("wispy", "tied", "short", lambda: [tail(2, 4, 0, 10)]),
    "Side Ponytail": ("swept", "tied", "short", _side_pony),
    "Twin Braids": ("straight", "tied", "short", _twin_braids),
    "Single Braid": ("curtain", "tied", "short", lambda: [tail(3, 2, 0, 11, braid=True)]),
    "French Braid": ("middle", "tied", "short", lambda: [px("head.outer.back", ["xxxxxxxx", "xxxHDxxx", "xxxDHxxx", "xxxHDxxx", "xxxDHxxx", "xxxHDxxx", "xxxDHxxx", "xxxHDxxx"]), tail(3, 2, 0, 9, braid=True, tie=False)]),
    "Half Up": ("wispy", "long", "chin", lambda: _ribbon() + long_body(9)),
    "Bun Hair": ("straight", "tied", "short", lambda: _bun(1)),
    "Japanese Updo": ("parted_top", "tied", "short", _updo),
    "Messy Bun": ("messy", "tied", "short", lambda: _bun(0) + [px("head.outer.front", ["xxxxxxxx"] * 5 + ["HxxxxxxH", "HxxxxxxH", "xxxxxxxx"])]),
    "Short Pixie": ("pixie", "short", "short", _none),
    "Side Swept": ("swept", "long", "chin", lambda: long_body(8)),
    "Curtain Bangs": ("curtain", "long", "chin", lambda: long_body(10)),
    "Straight Bangs": ("bowl", "long", "chin", lambda: long_body(10, front=False)),
    "Wispy Bangs": ("wispy", "chin", "chin", lambda: long_body(3, tips=False, front=False)),
    "Shaggy Hair": ("wolf", "chin", "chin", lambda: long_body(5, ragged=True)),
    "Curly Bob": ("curly", "chin", "chin", _none),
    "Long Layered": ("asym", "long", "chin", lambda: long_body(11, ragged=True)),
    "Odango": ("straight", "tied", "short", _odango),
}


# --------------------------------------------------------------------------- body / outfits

def skin_body(arm_w):
    ops = [px("head.base.bottom", ["z" * 8] * 8)]
    for side_ in ("right_arm", "left_arm"):
        for f, w in (("front", arm_w), ("back", arm_w), ("right", 4), ("left", 4)):
            ops.append(px(f"{side_}.base.{f}", ["s" * w] * 10 + ["s" * w, "z" * w], at=(0, 0)))
        ops.append(px(f"{side_}.base.bottom", ["z" * arm_w] * 4))
    return ops


def _w(rows, w):
    """Fit 4-wide arm rows to width w (slim front/back are 3 wide)."""
    return [r[:w] for r in rows]


def checker(w, h, a="M", b="C", size=2):
    return ["".join(a if ((x // size) + (y // size)) % 2 else b for x in range(w)) for y in range(h)]


def limbs(arm_w, sleeve, sleeve_outer, leg, leg_outer=None, leg_top="P", foot="f", arm_top="C"):
    """sleeve/leg: 4-wide x N rows (front pattern reused on all sides)."""
    ops = []
    for a in ("right_arm", "left_arm"):
        for f in ("front", "back", "right", "left"):
            w = arm_w if f in ("front", "back") else 4
            ops.append(px(f"{a}.base.{f}", _w(sleeve, w)))
            if sleeve_outer:
                ops.append(px(f"{a}.outer.{f}", _w(sleeve_outer, w) + ["x" * w] * (12 - len(sleeve_outer))))
        ops.append(px(f"{a}.base.top", [arm_top * arm_w] * 4))
    for l in ("right_leg", "left_leg"):
        for f in ("front", "back", "right", "left"):
            ops.append(px(f"{l}.base.{f}", leg))
            if leg_outer:
                ops.append(px(f"{l}.outer.{f}", leg_outer))
        ops.append(px(f"{l}.base.top", [leg_top * 4] * 4))
        ops.append(px(f"{l}.base.bottom", [foot * 4] * 4))
    return ops


KIMONO_TOP = ["CcJjJJcC", "CCcJjcCC", "CCCcjcCC", "CCCCcCCC", "CCCcCCCC"]
HAKAMA_LEG = ["PPPP", "PpPP", "PpPP", "PpPq", "PpPP", "PpPP", "PpPP", "PpPP", "PpPP", "PppP", "UUUU", "FFFF"]
HAKAMA_FLARE = ["xxxx"] * 7 + ["PxxP", "PpPP", "pPpP", "xxxx", "xxxx"]
SODE = ["lCCC", "CCCC", "CCCC", "CCCC", "CCCC", "CCCC", "CCcC", "cccc"]
SLEEVE_K = ["CCCC", "CCCC", "CCcC", "CCCC", "CcCC", "CCCC", "CCCC", "CCCC", "JJJJ", "ssss", "ssss", "zzzz"]


def outfit(name, arm_w, female):
    o = OUTFITS[name]
    return o(arm_w, female)


def _kimono_hakama(arm_w, female):
    hak_row = 4 if female else 5   # women's hakama sits higher
    front = KIMONO_TOP[:hak_row] + ["OOOOOOOO"] * (1 if not female else 0) + ["PPPRRPPP"] + ["PPpPPpPP"] * (12 - hak_row - (2 if not female else 1))
    front = front[:12]
    back = ["CCCccCCC"] + ["CCCCCCCC"] * (hak_row - 1) + (["OOOOOOOO"] if not female else []) + ["PPPqqPPP"] + ["PpPPPPpP"] * 12
    side = ["CCCC"] * hak_row + (["OOOO"] if not female else []) + ["PPPP"] + ["PpPP"] * 12
    ops = [px("body.base.top", ["CCCCCCCC"] * 4), px("body.base.front", front),
           px("body.base.back", back[:12])] + body_sides(side[:12], "base")
    ops += [px("body.base.bottom", ["pppppppp"] * 4)]
    leg_boot = HAKAMA_LEG if not female else HAKAMA_LEG[:10] + ["ffff", "FFFF"]
    return ops + limbs(arm_w, SLEEVE_K, SODE, leg_boot, HAKAMA_FLARE)


def _haori(arm_w, female):
    # dark kimono (P) + hakama (p/P) under a patterned haori (C/M) on the jacket layer
    front = ["PpJjJJpP", "PPpJjpPP", "PPPpjpPP", "PPPPpPPP", "PPPpPPPP", "OOOOOOOO", "pppRRppp"] + ["ppPppPpp"] * 5
    ops = [px("body.base.top", ["PPPPPPPP"] * 4), px("body.base.front", front),
           px("body.base.back", ["PPPppPPP"] + ["PPPPPPPP"] * 4 + ["OOOOOOOO"] + ["pppppppp"] * 6)]
    ops += body_sides(["PPPP"] * 5 + ["OOOO"] + ["pppp"] * 6, "base")
    ck = checker(8, 11)
    hf = []
    for y in range(12):
        if y < 11:
            row = ck[y][:2] + "xxxx" + ck[y][6:]
            row = row[:1] + "c" + row[2:6] + "c" + row[7:] if y < 2 else row
            if y == 5:
                row = row[:3] + "RR" + row[5:]
            hf.append(row)
        else:
            hf.append("xxxxxxxx")
    ops += [px("body.outer.front", hf), px("body.outer.back", ck[:10] + ["cccccccc", "xxxxxxxx"])]
    ops += body_sides(checker(4, 10) + ["cccc", "xxxx"])
    sleeve_o = checker(4, 9) + ["cccc"]
    sleeve_b = ["PPPP"] * 8 + ["JJJJ", "ssss", "ssss", "zzzz"]
    leg = ["pppp", "pPpp", "pPpp", "pPpp", "pPpp", "pPpp", "pPpp", "pPpp", "pPpp", "pPPp", "UUUU", "FFFF"]
    return ops + limbs(arm_w, sleeve_b, sleeve_o, leg, ["xxxx"] * 7 + ["pxxp", "pPpp", "PpPp", "xxxx", "xxxx"], leg_top="p", arm_top="C")


def _motif(w, h, spots, a="M", base="C"):
    g = [[base] * w for _ in range(h)]
    for cx, cy in spots:
        for dx, dy, ch in ((0, 0, "N"), (-1, 0, a), (1, 0, a), (0, -1, a), (0, 1, a)):
            x, y = cx + dx, cy + dy
            if 0 <= x < w and 0 <= y < h and g[y][x] in "Cc":
                g[y][x] = ch
    return ["".join(r) for r in g]


def _yukata(arm_w, female):
    if female:
        front = _motif(8, 12, [(6, 1), (2, 9), (6, 11)])
        top = ["CCcsscCC", "CCCcscCC", "CCCCcCCC", "CCCcCCCC"]
        front = [t if i < 4 else front[i] for i, t in enumerate(top + front[4:])]
        front[1] = front[1][:6] + "M" + front[1][7:]
        front[4:8] = ["OOOOOOOO", "ooOOOOoo", "RRRRRRRR", "OOOOOOOO"]
        for y in range(8, 12):
            front[y] = front[y][:4] + "c" + front[y][5:]
        back = _motif(8, 12, [(2, 1), (5, 10)])
        back[4:8] = ["OOOOOOOO"] * 4
        side = _motif(4, 12, [(1, 9)])
        side[4:8] = ["OOOO", "OOOO", "RRRR", "OOOO"]
        leg = _motif(4, 9, [(1, 3), (2, 7)]) + ["cccc", "ssAs", "fFFf"]
        bow = ["........"] * 4 + [".OOOOOO.", "OOoOOoOO", ".OoOOoO.", "..OxxO.."] + ["........"] * 4
        sleeve = ["CCCC"] * 8 + ["cccc", "ssss", "ssss", "zzzz"]
        sleeve_o = _motif(4, 7, [(1, 3)]) + ["cccc"]
        ops = [px("body.base.top", ["CCCCCCCC"] * 4), px("body.base.front", front), px("body.base.back", back),
               px("body.outer.back", bow)] + body_sides(side, "base")
        return ops + limbs(arm_w, sleeve, sleeve_o, leg, leg_top="C", foot="f")
    # men's yukata: thin stripes, narrow kaku-obi low on the hips
    stripe = lambda w: "".join("M" if x % 3 == 0 else "C" for x in range(w))
    front = ["CCcsscCC", "CCCcscCC", "CCCCcCCC", "CCCcCCCC", "CCCCCCCC", "CCCCCCCC", "OOOOOOOO", "ooOOOOoo"] + [stripe(8)] * 4
    front = [r if i < 6 or i > 7 else r for i, r in enumerate(front)]
    front = [stripe(8) if i in (2, 3, 4, 5) and False else r for i, r in enumerate(front)]
    for y in (1, 2, 3, 4, 5, 8, 9, 10, 11):
        front[y] = "".join("M" if (x % 3 == 0 and front[y][x] == "C") else front[y][x] for x in range(8))
    back = [stripe(8)] * 6 + ["OOOOOOOO", "OOOOOOOO"] + [stripe(8)] * 4
    side = [stripe(4)] * 6 + ["OOOO", "OOOO"] + [stripe(4)] * 4
    leg = [stripe(4)] * 9 + ["cccc", "ssss", "fFFf"]
    sleeve = [stripe(4)] * 8 + ["cccc", "ssss", "ssss", "zzzz"]
    sleeve_o = [stripe(4)] * 7 + ["cccc"]
    ops = [px("body.base.top", ["CCCCCCCC"] * 4), px("body.base.front", front), px("body.base.back", back)] + body_sides(side, "base")
    return ops + limbs(arm_w, sleeve, sleeve_o, leg, leg_top="C")


def _shosei(arm_w, female):
    # kasuri-dot kimono over a white stand-collar shirt, hakama, geta
    kas = lambda w, h: ["".join("M" if (x * 3 + y * 5) % 7 == 0 else "C" for x in range(w)) for y in range(h)]
    top = ["CcJJJJcC", "CCcJJcCC", "CCCcjcCC"] + kas(8, 2)
    top[3] = top[3][:4] + "c" + top[3][5:]
    front = top + ["PPPRRPPP"] + ["PPpPPpPP"] * 6
    front = front[:12]
    back = ["CCJJJJCC"] + kas(8, 4) + ["PPPqqPPP"] + ["PpPPPPpP"] * 6
    side = kas(4, 5) + ["PPPP"] + ["PpPP"] * 6
    sleeve = kas(4, 8) + ["JJJJ", "ssss", "ssss", "zzzz"]
    leg = ["PPPP", "PpPP", "PpPP", "PpPq", "PpPP", "PpPP", "PpPP", "PpPP", "PppP", "ssss", "sFss", "ffff"]
    ops = [px("body.base.top", ["CCCCCCCC"] * 4), px("body.base.front", front), px("body.base.back", back)] + body_sides(side, "base")
    ops.append(px("body.outer.front", ["xJxxxxJx"] + ["x" * 8] * 11))   # stand collar
    return ops + limbs(arm_w, sleeve, kas(4, 7) + ["cccc"], leg, HAKAMA_FLARE)


def _haikara(arm_w, female):
    if female:
        # yagasuri (arrow-feather) kimono, high maroon hakama, lace-up boots
        ya = lambda w, h: ["".join("M" if ((x % 4) in (0, 3) if (y % 4) < 2 else (x % 4) in (1, 2)) else "C" for x in range(w)) for y in range(h)]
        top = ya(8, 4)
        top[0] = "CcJJJJcC"
        top[1] = top[1][:2] + "cJJc" + top[1][6:]
        front = top + ["PPPPPPPP", "PPPRRPPP"] + ["PPpPPpPP"] * 6
        back = ["CCCccCCC"] + ya(8, 3) + ["PPPqqPPP"] + ["PpPPPPpP"] * 7
        side = ya(4, 4) + ["PPPP"] + ["PpPP"] * 7
        sleeve = ya(4, 8) + ["cccc", "ssss", "ssss", "zzzz"]
        leg = ["PPPP", "PpPP", "PpPP", "PpPq", "PpPP", "PpPP", "PppP", "FFFF", "FfFF", "FFFF", "FfFF", "ffff"]
        ops = [px("body.base.top", ["CCCCCCCC"] * 4), px("body.base.front", front), px("body.base.back", back)] + body_sides(side, "base")
        return ops + limbs(arm_w, sleeve, ya(4, 9) + ["cccc"], leg, ["xxxx"] * 5 + ["PxxP", "PpPP", "xxxx", "xxxx", "xxxx", "xxxx", "xxxx"])
    # men's haikara: white shirt, waistcoat, slacks, boater-free modern look
    front = ["JJjJJjJJ", "CJJnJJJC", "CCJJJJCC", "CCJnJJCC", "CCJJJJCC", "CCJnJJCC", "CCCJJCCC", "OOOnOOOO",
             "PPPPPPPP", "PPPpPPPP", "PPPpPPPP", "PPPpPPPP"]
    back = ["JJJJJJJJ"] + ["cccccccc"] * 6 + ["OOOOOOOO"] + ["PPPPPPPP"] * 4
    side = ["JJJJ"] + ["CCCC"] * 6 + ["OOOO"] + ["PPPP"] * 4
    sleeve = ["JJJJ", "JJJJ", "JjJJ", "JJJJ", "JJJJ", "JjJJ", "JJJJ", "JJJJ", "jjjj", "ssss", "ssss", "zzzz"]
    leg = ["PPPP", "PPpP", "PPpP", "PPpP", "PPpP", "PPpP", "PPpP", "PPpP", "PPpP", "PPpP", "FFFF", "ffff"]
    ops = [px("body.base.top", ["JJJJJJJJ"] * 4), px("body.base.front", front), px("body.base.back", back)] + body_sides(side, "base")
    return ops + limbs(arm_w, sleeve, None, leg, leg_top="P", foot="f", arm_top="J")


def _suit(arm_w, female):
    front = ["CCjJJjCC", "CcJAAJcC", "CCcAAcCC", "CCcAAcCC", "CCCccCCC", "CCCnCCCC", "CCCCCCCC", "CCCnCCCC",
             "cCCCCCCc", "CCCCCCCC", "CCCCCCCC", "CCCCCCCC"]
    if female:
        front[1:4] = ["CcJJJJcC", "CCcJJcCC", "CCcAAcCC"]
    back = ["CCCJJCCC"] + ["CCCCCCCC"] * 9 + ["CCCcCCCC", "CCCcCCCC"]
    side = ["CCCC"] * 12
    sleeve = ["CCCC"] * 8 + ["cJJc", "ssss", "ssss", "zzzz"]
    leg = ["CCCC", "CCcC", "CCcC", "CCcC", "CCcC", "CCcC", "CCcC", "CCcC", "CCcC", "CCcC", "FFFF", "ffff"]
    if female:
        leg = ["CCCC", "CCCC", "CCCC", "cccc", "ssss", "ssss", "ssss", "ssss", "ssss", "zszs", "FFFF", "ffff"]
    ops = [px("body.base.top", ["CCCCCCCC"] * 4), px("body.base.front", front), px("body.base.back", back)] + body_sides(side, "base")
    ops.append(px("body.outer.front", ["xcxxxxcx", "xcxxxxcx"] + ["x" * 8] * 6 + ["cxxxxxxc", "cxxxxxxc", "xxxxxxxx", "xxxxxxxx"]))
    return ops + limbs(arm_w, sleeve, None, leg, leg_top="C", foot="f")


OUTFITS = {
    "Kimono & Hakama": _kimono_hakama, "Haori": _haori, "Yukata": _yukata,
    "Shosei": _shosei, "Haikara": _haikara, "Western Suit": _suit,
}


# --------------------------------------------------------------------------- whole character

def design(name, female, hair, eyes, outfit_name, pal):
    arm_w = 3 if female else 4
    comps = [
        {"id": "body", "paint": skin_body(arm_w)},
        {"id": "outfit", "paint": outfit(outfit_name, arm_w, female)},
        {"id": "hair", "paint": style_ops(hair, female)},
        {"id": "face", "paint": face(eyes, female)},
    ]
    return {"schema_version": 1, "name": name, "model": "slim" if female else "classic",
            "canvas_model": "slim" if female else "classic", "palette": pal, "symbols": SYMBOLS,
            "base": {"head": "skin", "body": "cloth", "right_arm": "cloth", "left_arm": "cloth",
                     "right_leg": "cloth2", "left_leg": "cloth2"},
            "components": comps,
            "notes": [f"hair={hair}; eyes={eyes}; outfit={outfit_name}"]}
