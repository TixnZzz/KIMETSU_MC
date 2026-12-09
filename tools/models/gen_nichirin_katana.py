#!/usr/bin/env python3
"""Generates the Nichirin katana item model for KIMETSU: ETERNAL NIGHT (v5, high-detail).

Outputs (paths relative to the repo root):
  design/models/nichirin_katana/nichirin_katana.bbmodel   Blockbench source (Java Block/Item, texture 512x512)
  design/models/nichirin_katana/preview/*.png             software renders (front + 3/4), not the game
  src/main/resources/assets/kimetsu-eternal-night/models/item/nichirin_sword[_<breath>].json
  src/main/resources/assets/kimetsu-eternal-night/textures/item/nichirin_sword[_<breath>].png
  src/main/resources/assets/kimetsu-eternal-night/items/nichirin_sword_<breath>.json   (test-only variants)

One shared katana shape (all Nichirin blades are katana; only the texture changes per breath).
Edge on +X like Tin's original nichirin_sword model (spine -X), blade along +Y, grip centre = origin.
Smooth kissaki and curved boshi are cut with texture alpha (cutout) instead of stair-stepped boxes.
Anime references (2026-12-02): Giyu = blue edge side on black, maroon hex tsuba, white ito + navy diamonds,
kanji 悪鬼滅殺; Rengoku = red-orange flame blade, flame tsuba, white ito + orange/red; Zenitsu = lightning on
the blade, round silver tsuba with yellow triangles + gold rim, golden hilt; Sanemi = jagged green pattern,
8 overlapping polygons tsuba (dark green, silver border), white ito on dark green; Tanjiro (plain/steel) =
black ring tsuba with rods, black ito.
Run:  python tools/models/gen_nichirin_katana.py [repo_root]
"""
import base64, json, math, shutil, struct, sys, uuid, zlib
from pathlib import Path

_ARGS = [a for a in sys.argv[1:] if not a.startswith("--")]
ROOT = Path(_ARGS[0]) if _ARGS else Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/kimetsu-eternal-night"
OUT = ROOT / "design/models/nichirin_katana"
PREV = OUT / "prev"
TEX = 512
TEXEL = 1 / 16          # model units per texel (16 px per unit: 4x the v3 density)
HOLD = 0.8              # held display scale (Tin: 0.5 and 0.7 too small)


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, t):
    t = min(max(t, 0.0), 1.0)
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def ramp(cols, t):
    """Smooth gradient through a list of hex colours, t in 0..1."""
    t = min(max(t, 0.0), 0.9999) * (len(cols) - 1)
    i = int(t)
    return mix(rgb(cols[i]), rgb(cols[i + 1]), t - i)


def hsh(*v):
    h = 2166136261
    for x in v:
        h = ((h ^ (int(round(x * 64)) & 0xFFFFFFFF)) * 16777619) & 0xFFFFFFFF
    return (h % 1000) / 1000.0


def tri(t):
    t = t % 1.0
    return 4 * t - 1 if t < 0.5 else 3 - 4 * t


def saw(t):
    return (t % 1.0) * 2 - 1


# ------------------------------------------------------------------ geometry (edge +X, blade +Y)
E = []


def box(name, group, frm, to, mat, rot=None, **ctx):
    E.append(dict(name=name, group=group, frm=list(frm), to=list(to), rot=rot, mat=mat, ctx=ctx))


XB, XE = -0.75, 0.95            # spine / edge (v6: slimmer, Tin 2026-12-02 "too stubby")
SH = -0.25                      # shinogi (ridge line) x
XBEV = XE - 0.35                # body ends, thin edge plate continues to XE
Y0, YK, YT = 5.6, 27.6, 31.2    # blade start (habaki top), yokote, tip (v6: longer blade)


def edge_x(y):
    if y <= YK:
        return XE
    t = min((y - YK) / (YT - YK), 1.0)
    return XB + (XE - XB) * math.sqrt(max(1 - t * t, 0.0))


def inside(x, y):
    return y <= YT + 1e-6 and x <= edge_x(y) + 1e-6


# hilt (slim, slightly longer tsuka)
box("kashira_cap", "hilt", (-0.52, -4.8, -0.4), (0.52, -4.6, 0.4), "metal", cap=True)
box("kashira", "hilt", (-0.64, -4.6, -0.5), (0.64, -3.9, 0.5), "metal")
box("tsuka", "hilt", (-0.55, -3.9, -0.42), (0.55, 3.0, 0.42), "same")
for k in range(7):
    yc = -3.35 + k * 0.98
    for zs, (z0, z1) in (("n", (-0.52, -0.41)), ("s", (0.41, 0.52))):
        for a in (40, -40):
            box(f"ito_{k}{zs}{'a' if a > 0 else 'b'}", "hilt", (-0.13, yc - 0.66, z0), (0.13, yc + 0.66, z1), "ito",
                rot=("z", a, (0.0, yc, (z0 + z1) / 2)))
    box(f"ito_{k}e", "hilt", (0.53, yc - 0.2, -0.47), (0.62, yc + 0.2, 0.47), "ito_band")
    box(f"ito_{k}w", "hilt", (-0.62, yc - 0.2, -0.47), (-0.53, yc + 0.2, 0.47), "ito_band")
box("fuchi", "hilt", (-0.66, 3.0, -0.52), (0.66, 3.55, 0.52), "metal")
# guard: seppa / 16-gon tsuba from four rotated plates / seppa / habaki
box("seppa_low", "guard", (-0.95, 3.55, -0.65), (0.95, 3.75, 0.65), "seppa")
for a, (r, y0, y1) in zip((0, 22.5, 45, -22.5), ((1.7, 3.75, 4.2), (1.75, 3.8, 4.15), (1.7, 3.75, 4.2), (1.75, 3.8, 4.15))):
    box(f"tsuba_{int(a * 10)}", "guard", (-r, y0, -r), (r, y1, r), "tsuba", rot=("y", a, (0.0, 4.0, 0.0)) if a else None)
box("seppa_high", "guard", (-0.95, 4.2, -0.65), (1.1, 4.4, 0.65), "seppa")
box("habaki_band", "guard", (XB - 0.18, 4.4, -0.36), (XE + 0.14, 4.75, 0.36), "habaki", band=True)
box("habaki", "guard", (XB - 0.14, 4.75, -0.32), (XE + 0.1, Y0, 0.32), "habaki")
# blade: thick spine (mune), body, raised shinogi line, thin edge plate; tip cut by alpha
box("mune", "blade", (XB - 0.05, Y0, -0.24), (XB + 0.25, YT, 0.24), "mune")
box("blade_body", "blade", (XB + 0.23, Y0, -0.17), (XBEV, YT, 0.17), "blade")
box("shinogi", "blade", (SH - 0.06, Y0, -0.2), (SH + 0.06, YK, 0.2), "shinogi")
box("blade_edge", "blade", (XE - 0.5, Y0, -0.08), (XE, YT, 0.08), "blade")

GRIP = (0.0, 0.0, 0.0)
GRIP_OLD = (0.0, -3.0, 0.0)
CENTER_OLD = (0.0, 11.5, 0.0)

# ------------------------------------------------------------------ per-breath looks
KANJI = [[".............", ".###########.", ".....#.#.....", "..#########..", "..#..#.#..#..", "..#########..", ".....#.#.....", ".###########.", "..#.#.#..##..", "..#.#..#.###.", ".#..#....#.#.", "....#####....", "............."], [".............", ".....#.......", "..#########..", "..#...#...#..", "..#########..", "..#...#...#..", "..#########..", "....#..#.....", "....#..##.#..", "....#..#####.", "..##...#...#.", ".##....#####.", "............."], ["........#.#..", ".##.....#..#.", "..#.....####.", "....######...", ".#..######.#.", "..#.#.#..#.#.", "....#######..", "..#.####.##..", "..#.#.#..##..", ".###..##.###.", ".#.#.#..#.##.", ".#.#...#...#.", "............."], [".............", "....#..###...", "..###..#.#...", "...##..#.#.#.", ".##..##..###.", "...#.........", ".##########..", "...#...#..#..", "..###..###...", ".#.#.#..##...", ".#.#...#.###.", "...#.##....#.", "............."]]   # 悪鬼滅殺, 13x13 (IPAGothic raster), top glyph nearest the tip

STEEL_DARK = ["#0D0F13", "#14171C", "#1B1F26", "#262B33"]       # "mostly black" blade body
LOOKS = {
    "": dict(  # plain / Tanjiro: dark steel, pale suguha-notare hamon, black hilt
        body=["#22272E", "#2C323A", "#363D46", "#424A55"], zone=["#5A6472", "#8E9AA8", "#C3CDD8", "#EEF3F8"],
        edge=["#C3CDD8", "#FFFFFF"], kanji="#E6EDF3",
        ito=["#141418", "#22222A", "#33333E", "#4A4A58"], same=["#C4BBA3", "#D8D2C0", "#ECE6D6"],
        metal=["#16161B", "#24242C", "#3A3A45", "#5E5E6B"], hab=["#86601F", "#C99A3E", "#E8C566", "#FFF0B0"],
        seppa=["#86601F", "#C99A3E", "#E8C566", "#FFF0B0"], tsuba="ring"),
    "water": dict(  # Giyu (Tin's photo): black spine side, blue edge side, groove, maroon hex tsuba
        body=STEEL_DARK, zone=["#203A66", "#3E64A0", "#4A72A8", "#6A92C8"], edge=["#8FA9C8", "#E4EEFA"],
        kanji="#F4F7FA",
        ito=["#A8A096", "#D9D2C7", "#EDE7DE", "#FBF8F1"], same=["#152A42", "#1F3C59", "#2A4A70"],
        metal=["#3A1820", "#6C323C", "#8E5560", "#B88A90"], hab=["#A8A8A2", "#D6D6D0", "#F2F2EC", "#FFFFFF"],
        seppa=["#A8A8A2", "#D6D6D0", "#F2F2EC", "#FFFFFF"], tsuba="hex"),
    "flame": dict(  # Rengoku: red-orange flames licking from the edge, flame tsuba, white ito + red
        body=STEEL_DARK, zone=["#4A0A04", "#A8200A", "#E2481A", "#FF9A1F", "#FFE27A"], edge=["#FFC060", "#FFF6DC"],
        kanji="#FFF1D6",
        ito=["#B0A89C", "#DCD5CA", "#F0EBE2", "#FFFDF8"], same=["#6A1206", "#B42A10", "#E2481A"],
        metal=["#3A0804", "#7A1608", "#B4300E", "#E8743A"], hab=["#86601F", "#C99A3E", "#E8C566", "#FFF0B0"],
        seppa=["#86601F", "#C99A3E", "#E8C566", "#FFF0B0"], tsuba="flame"),
    "thunder": dict(  # Zenitsu: yellow lightning through a dark blade, round silver tsuba + yellow triangles
        body=STEEL_DARK, zone=["#3A2400", "#8A5A00", "#E09A00", "#FFD91A"], edge=["#FFF59A", "#FFFFF4"],
        kanji="#FFF8D0", bolt=["#E09A00", "#FFD91A", "#FFF59A", "#FFFFF4"],
        ito=["#7A4E00", "#B8800E", "#E0AC22", "#FFD84A"], same=["#D8D8D0", "#ECECE6", "#FFFFFF"],
        metal=["#86601F", "#C99A3E", "#E8C566", "#FFF0B0"], hab=["#86601F", "#C99A3E", "#E8C566", "#FFF0B0"],
        seppa=["#7D8998", "#B4C0CC", "#E6EDF3", "#FFFFFF"], tsuba="tri"),
    "wind": dict(  # Sanemi: jagged green gusts, 8-polygon tsuba (dark green, silver border)
        body=STEEL_DARK, zone=["#0A3A2A", "#1E7A58", "#2FB884", "#8CF0C4"], edge=["#C8F8E2", "#FFFFFF"],
        kanji="#E8FFF4",
        ito=["#A8A89E", "#D8DAD2", "#EEF0EA", "#FFFFFF"], same=["#0A241A", "#12382A", "#1E5A40"],
        metal=["#08201A", "#12382A", "#2A6A4E", "#5AA080"], hab=["#7D8998", "#B4C0CC", "#E6EDF3", "#FFFFFF"],
        seppa=["#7D8998", "#B4C0CC", "#E6EDF3", "#FFFFFF"], tsuba="star"),
    "stone": dict(  # stone: grey-brown rock hamon with cracks, square iron tsuba, brown ito
        body=STEEL_DARK, zone=["#3A3028", "#6E5A44", "#A89478", "#D6CBB8"], edge=["#D6CBB8", "#F4EFE6"],
        kanji="#F4EFE6",
        ito=["#2A1E14", "#4A3626", "#6A503A", "#8C6E52"], same=["#B8AC92", "#CFC4AC", "#E4DCC8"],
        metal=["#1E1C1A", "#34302C", "#4E4842", "#76706A"], hab=["#5A3A1E", "#8A5E32", "#B4884E", "#D8B47A"],
        seppa=["#34302C", "#4E4842", "#76706A", "#A09A92"], tsuba="square"),
}
L = dict(LOOKS[""])
BREATH = [""]

# ------------------------------------------------------------------ materials (return RGB or None = transparent)


def hamon(y):
    """u (0 = shinogi, 1 = edge) where the coloured zone starts."""
    b = BREATH[0]
    if b == "water":
        return 0.12 + 0.05 * math.sin(y * 0.8)
    if b == "flame":
        ph = (y * 0.95) % 1.0
        return 0.62 - 0.5 * (1 - abs(ph * 2 - 1)) ** 2.2          # tongues reaching to the spine side
    if b == "thunder":
        return 0.5 + 0.28 * tri(y / 1.9)
    if b == "wind":
        return 0.45 + 0.25 * saw(y / 1.15)
    if b == "stone":
        return 0.5 + 0.06 * tri(y / 0.9) + (0.12 if hsh(math.floor(y * 1.4)) > 0.8 else 0)
    return 0.6 + 0.08 * math.sin(y * 1.3) + 0.04 * math.sin(y * 3.7)


def sheen(c, x, y):
    d = (y * 0.45 - x * 1.2) % 9.0
    if d < 0.35:
        return mix(c, (255, 255, 255), 0.22)
    if d < 0.7:
        return mix(c, (255, 255, 255), 0.1)
    return c


def body_steel(x, y):
    g = hsh(round(x * 16)) * 0.6 + 0.4 * (0.5 + 0.5 * math.sin(y * 0.9 + hsh(round(x * 16), 3) * 6.3))
    return ramp(L["body"], 0.15 + 0.7 * g)


def kanji_px(x, y, face):
    x0, ytop = (SH + XBEV) / 2 - 6.5 / 16, 9.6
    gy = (ytop - y) * 16
    if gy < 0:
        return None
    g, r = divmod(int(gy), 14)
    if g >= len(KANJI) or r >= 13:
        return None
    cx = int((x - x0) * 16)
    if not 0 <= cx < 13:
        return None
    c = 12 - cx if face == "north" else cx
    if KANJI[g][r][c] == "#":
        return rgb(L["kanji"])
    c2 = c - 1 if face == "north" else c - 1
    if r > 0 and 0 <= c2 < 13 and KANJI[g][r - 1][c2] == "#":
        return (8, 8, 10)                                           # engraved drop shadow
    return None


def motif(u, y, base):
    """Extra pattern inside the coloured zone (u = 0..1 across the face)."""
    b = BREATH[0]
    if b == "water":   # flowing ripple crests + groove line near the edge (Tin's photo)
        if 0.86 < u < 0.93:
            return (17, 22, 28)
        c = 0.5 + 0.18 * math.sin(y * 1.25) + 0.05 * math.sin(y * 3.1)
        d = abs(u - c)
        if d < 0.025:
            return rgb("#CDE6FF")
        if d < 0.06:
            return rgb("#8DB4E6")
        c2 = 0.3 + 0.1 * math.sin(y * 1.25 + 2.2)
        if abs(u - c2) < 0.03:
            return rgb("#6A92C8")
        if hsh(round(u * 30), round(y * 16)) > 0.993:
            return rgb("#E4EEFA")
        return None
    if b == "flame":   # bright cores inside each tongue
        ph = (y * 0.95) % 1.0
        core = 1 - abs(ph * 2 - 1)
        k = (1 - u) / max(0.05, 0.5 * core ** 2.2 + 0.38)
        if k < 0.35:
            return rgb("#FFF6C8")
        if k < 0.55:
            return rgb("#FFE27A")
        if k < 0.75:
            return rgb("#FFB43A")
        return None
    if b == "thunder":  # main bolt + forks
        c = 0.66 + 0.24 * tri(y / 1.25 + 0.25)
        d = abs(u - c)
        bolt = L["bolt"]
        if d < 0.035:
            return rgb(bolt[3])
        if d < 0.075:
            return rgb(bolt[2])
        ph = (y / 1.25) % 1.0
        if 0.2 < ph < 0.45:
            f = c - (ph - 0.2) * 1.4
            if abs(u - f) < 0.03:
                return rgb(bolt[2])
        return None
    if b == "wind":    # diagonal gust streaks
        t = (y * 0.75 + u * 1.6) % 1.9
        if t < 0.06:
            return rgb("#FFFFFF")
        if t < 0.16:
            return rgb("#C8F8E2")
        if t < 0.24:
            return rgb("#8CF0C4")
        return None
    if b == "stone":   # cracks + speckle
        cy = (y * 1.4 + hsh(math.floor(u * 4)) * 0.6) % 1.0
        if cy < 0.04 or abs((u * 4) % 1 - 0.5 - 0.3 * math.sin(y * 3)) < 0.04:
            return rgb("#241A12")
        if hsh(round(u * 40), round(y * 16)) > 0.96:
            return rgb("#F4EFE6")
        return None
    if hsh(round(u * 40), round(y * 16)) > 0.985:                   # nie sparkle on plain steel
        return rgb("#FFFFFF")
    return None


def blade_face(x, y, face):
    """Colour of the blade's broad face at (x, y)."""
    ex = edge_x(y)
    if x > ex - 0.1:
        return rgb(L["edge"][1])                                    # cutting edge glint
    if x > ex - 0.35:
        t = (x - (ex - 0.35)) / 0.25
        return sheen(ramp(L["edge"], t * 0.85), x, y)               # polished edge bevel
    if y >= YK - 0.04 and y < YK + 0.04 and x > SH:
        return rgb(L["edge"][0])                                    # yokote line
    k = kanji_px(x, y, face)
    if k:
        return k
    if x < SH:
        return sheen(body_steel(x, y), x, y)                        # shinogi-ji: dark brushed steel
    w = max(ex - 0.35 - SH, 0.3)
    u = (x - SH) / w
    hb = hamon(y) if y < YK else 0.35
    if y < 9.9 and BREATH[0] not in ("water",):
        hb = max(hb, 0.72)                                          # quiet zone behind the kanji
    if u < hb - 0.03:
        return sheen(body_steel(x, y), x, y)
    if u < hb:
        return rgb(L["zone"][-1])                                   # bright nioi line on the boundary
    t = (u - hb) / max(1 - hb, 0.05)
    base = ramp(L["zone"], 0.25 + 0.75 * t)
    m = motif(u, y, base) if y > 9.9 or BREATH[0] == "" else None
    return sheen(m if m else base, x, y)


def mat_blade(p, face, ctx):
    x, y, z = p
    if not inside(x, y):
        return None
    if face in ("north", "south"):
        return blade_face(x, y, face)
    if face == "east":
        return rgb(L["edge"][1]) if ctx.get("edge", True) else ramp(L["zone"], 0.8)
    if face == "west":
        return ramp(L["body"], 0.2)
    return ramp(L["edge"], 0.3)


def mat_mune(p, face, ctx):
    x, y, z = p
    if not inside(x, y):
        return None
    if face == "west":
        return rgb("#5A6472") if abs(z) < 0.12 else ramp(L["body"], 0.5)
    if face == "up" or face == "down":
        return ramp(L["body"], 0.6)
    if face in ("north", "south"):
        if x < XB + 0.02:
            return rgb("#7D8998")                                   # rim light on the spine edge
        return sheen(ramp(L["body"], 0.35 + 0.3 * hsh(round(y * 16))), x, y)
    return ramp(L["body"], 0.3)


def mat_shinogi(p, face, ctx):
    x, y, z = p
    if face in ("north", "south"):
        return rgb("#9AA6B4") if x > SH else rgb("#5A6472")
    return rgb("#B4C0CC") if face == "east" else rgb("#3A414B")


def mat_same(p, face, ctx):
    """Rayskin under the ito: pebbly nodules, visible through the diamond windows."""
    x, y, z = p
    if face in ("up", "down"):
        return ramp(L["ito"], 0.3)
    a = z if face in ("east", "west") else x
    n = hsh(round(a * 16), round(y * 16))
    nod = (math.sin(a * 40) + math.sin(y * 40)) > 1.2
    c = ramp(L["same"], 0.85 if nod else 0.35 + 0.3 * n)
    return c


def mat_ito(p, face, ctx):
    """Flat silk braid: dark rim, bright centre fold, fine diagonal twill along its length."""
    x, y, z = p
    if face not in ("north", "south"):
        return ramp(L["ito"], 0.15)
    e = abs(x) / 0.13
    if e > 0.8:
        return ramp(L["ito"], 0.05)
    tw = ((y + x * 0.6) * 16) % 3
    t = 0.75 - 0.35 * e + (0.15 if tw < 1 else 0.0)
    if abs(x) < 0.02:
        t += 0.1
    return ramp(L["ito"], t)


def mat_ito_band(p, face, ctx):
    x, y, z = p
    if face in ("east", "west"):
        tw = ((y + z * (1 if z > 0 else -1)) * 16) % 3
        return ramp(L["ito"], 0.6 + (0.2 if tw < 1 else 0.0) - 0.4 * abs(z) / 0.62)
    return ramp(L["ito"], 0.2)


def mat_metal(p, face, ctx):
    x, y, z = p
    M = L["metal"]
    if face == "down":
        r = math.hypot(x, z)
        return ramp(M, 0.25 if r > 0.45 else 0.55)                  # kashira end: ring + boss
    if face == "up":
        return ramp(M, 0.5)
    a = z if face in ("east", "west") else x
    # engraved band + wave scroll (fittings detail)
    if ctx.get("cap"):
        return ramp(M, 0.7)
    s = math.sin(a * 9 + y * 6)
    t = 0.45 + 0.25 * s
    yr = (y * 16) % 11
    if yr < 1:
        t = 0.9
    return ramp(M, t)


def mat_seppa(p, face, ctx):
    S = L["seppa"]
    if face == "up":
        return ramp(S, 0.85)
    if face == "down":
        return ramp(S, 0.2)
    return ramp(S, 0.6 if hsh(round(p[0] * 16), round(p[2] * 16)) > 0.3 else 0.45)


def mat_habaki(p, face, ctx):
    x, y, z = p
    H = L["hab"]
    if face in ("up", "down"):
        return ramp(H, 0.5)
    a = z if face in ("east", "west") else x
    if ctx.get("band"):
        return ramp(H, 0.35 if (y * 16) % 3 < 1 else 0.55)
    t = 0.55 + (0.25 if ((y - a * 0.6) * 16) % 5 < 2 else 0.0)      # diagonal file marks (neko-gaki)
    if y > Y0 - 0.1:
        t = 0.95
    return ramp(H, t)


def tsuba_top(x, z):
    """Tsuba face design by breath, from the plate's top/bottom coordinates."""
    x, z = x * 1.9 / 1.75, z * 1.9 / 1.75          # designs drawn for r=1.9
    r = math.hypot(x, z)
    th = math.atan2(z, x)
    kind = L["tsuba"]
    if r < 0.95:
        return ramp(L["seppa"], 0.4)                                 # seppa seat
    if kind == "ring":       # Tanjiro: black ring joined by rods, open gaps
        if r > 1.45:
            return rgb("#4A4A55") if r > 1.85 else rgb("#2A2A32")
        sp = abs(((th / (math.pi / 4)) + 0.5) % 1 - 0.5)
        return rgb("#30303A") if sp < 0.09 else rgb("#07070A")
    if kind == "hex":        # Giyu: hexagon, maroon border, brownish base
        hd = max(abs(x * math.cos(k * math.pi / 3) + z * math.sin(k * math.pi / 3)) for k in range(3))
        if hd > 1.68:
            return rgb("#2A1015")
        if hd > 1.3:
            return rgb("#8E5560") if hd > 1.6 else rgb("#6C323C")
        return rgb("#5E3E30") if hsh(round(x * 16), round(z * 16)) > 0.2 else rgb("#4A3024")
    if kind == "flame":      # Rengoku: swirling flame tongues
        ang = (th * 8 / (2 * math.pi) + r * 0.9) % 1.0
        lim = 1.15 + 0.75 * (1 - abs(ang * 2 - 1)) ** 1.5
        if r > lim:
            return rgb("#2A0805")
        t = (r - 0.95) / max(lim - 0.95, 0.1)
        return ramp(["#FFE27A", "#FF9A1F", "#E2481A", "#A8200A"], t)
    if kind == "tri":        # Zenitsu: silver disc, gold rim, yellow triangles
        if r > 1.7:
            return rgb("#E8C566") if r < 1.88 else rgb("#86601F")
        sp = abs(((th / (math.pi / 4)) + 0.5) % 1 - 0.5) * (math.pi / 4)
        lim = 0.32 * (1 - (r - 0.95) / 0.75)
        if sp < lim:
            return rgb("#FFD91A") if sp < lim - 0.06 else rgb("#E09A00")
        return rgb("#C8CCD4") if hsh(round(x * 16), round(z * 16)) > 0.3 else rgb("#B4BAC4")
    if kind == "star":       # Sanemi: two overlapping squares (8 polygons), silver outlines, dark green fill
        s0 = max(abs(x), abs(z))
        s45 = max(abs(x + z), abs(x - z)) / math.sqrt(2)
        if abs(s0 - 1.45) < 0.08 or abs(s45 - 1.45) < 0.08:
            return rgb("#E6EDF3")
        if s0 < 1.45 or s45 < 1.45:
            return rgb("#12382A") if ((x + z) * 16) % 4 > 1 else rgb("#1E5A40")
        return rgb("#7D8998")
    s0 = max(abs(x), abs(z))  # stone: square iron
    if s0 > 1.5:
        return rgb("#1E1C1A")
    return rgb("#4E4842") if hsh(round(x * 16), round(z * 16)) > 0.25 else rgb("#34302C")


def mat_tsuba(p, face, ctx):
    x, y, z = p
    if face in ("up", "down"):
        c = tsuba_top(x, z)
        return c if face == "up" else mix(c, (0, 0, 0), 0.15)
    kind = L["tsuba"]
    rim = {"ring": "#3A3A45", "hex": "#6C323C", "flame": "#C2361A", "tri": "#E8C566", "star": "#B4C0CC",
           "square": "#34302C"}[kind]
    c = rgb(rim)
    if y > 4.15 or y < 3.85:
        c = mix(c, (255, 255, 255), 0.18) if y > 4.0 else mix(c, (0, 0, 0), 0.3)
    return c


MATS = {"blade": mat_blade, "mune": mat_mune, "shinogi": mat_shinogi, "same": mat_same, "ito": mat_ito,
        "ito_band": mat_ito_band, "metal": mat_metal, "seppa": mat_seppa, "habaki": mat_habaki, "tsuba": mat_tsuba}

# ------------------------------------------------------------------ UV layout
FACES = ("north", "south", "east", "west", "up", "down")


def face_axes(e, face):
    return {"north": (0, -1, 1, -1), "south": (0, 1, 1, -1), "east": (2, -1, 1, -1), "west": (2, 1, 1, -1),
            "up": (0, 1, 2, 1), "down": (0, 1, 2, -1)}[face]


def face_size(e, face):
    ua, _, va, _ = face_axes(e, face)
    du = e["to"][ua] - e["frm"][ua]
    dv = e["to"][va] - e["frm"][va]
    return max(1, round(du / TEXEL)), max(1, round(dv / TEXEL))


def layout():
    items = []
    for ei, e in enumerate(E):
        for f in FACES:
            w, h = face_size(e, f)
            items.append((h, w, ei, f))
    items.sort(key=lambda t: (-t[0], -t[1]))
    sky = [0] * TEX                     # skyline packer: tall blade faces leave room beside them
    uv = {}
    for h, w, ei, f in items:
        best = None
        for x in range(0, TEX - w + 1):
            top = max(sky[x:x + w])
            if top + h <= TEX and (best is None or top < best[1]):
                best = (x, top)
                if top == 0:
                    break
        assert best, f"texture too small for face {E[ei]['name']}:{f}"
        x, y = best
        for i in range(x, x + w):
            sky[i] = y + h
        uv[(ei, f)] = (x, y, x + w, y + h)
    return uv


UV = layout()


def face_point(e, f, i, j, w, h):
    ua, ud, va, vd = face_axes(e, f)
    fixed = {"north": (2, e["frm"][2]), "south": (2, e["to"][2]), "east": (0, e["to"][0]),
             "west": (0, e["frm"][0]), "up": (1, e["to"][1]), "down": (1, e["frm"][1])}[f]
    tu, tv = (i + 0.5) / w, (j + 0.5) / h
    p = [0.0, 0.0, 0.0]
    p[fixed[0]] = fixed[1]
    p[ua] = e["frm"][ua] + (e["to"][ua] - e["frm"][ua]) * (tu if ud > 0 else 1 - tu)
    p[va] = e["frm"][va] + (e["to"][va] - e["frm"][va]) * (tv if vd > 0 else 1 - tv)
    return tuple(p)


def paint():
    px = [(0, 0, 0, 0)] * (TEX * TEX)
    for (ei, f), (u1, v1, u2, v2) in UV.items():
        e = E[ei]
        w, h = u2 - u1, v2 - v1
        for j in range(h):
            for i in range(w):
                c = MATS[e["mat"]](face_point(e, f, i, j, w, h), f, e["ctx"])
                px[(v1 + j) * TEX + (u1 + i)] = (0, 0, 0, 0) if c is None else c + (255,)
    return px


FINAL = [dict(name=e["name"], group=e["group"], frm=e["frm"], to=e["to"], rot=e["rot"],
              faces={f: UV[(ei, f)] for f in FACES}) for ei, e in enumerate(E)]
BMIN = [min(e["frm"][i] for e in FINAL) for i in range(3)]
BMAX = [max(e["to"][i] for e in FINAL) for i in range(3)]
CENTER_NEW = [(BMIN[i] + BMAX[i]) / 2 for i in range(3)]


# ------------------------------------------------------------------ output
def png(path, w, h, px):
    raw = b"".join(b"\x00" + bytes(c for p in px[y * w:(y + 1) * w] for c in p) for y in range(h))

    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def r3(v):
    return round(v, 4)


def element_json(e):
    o = {"from": [r3(c) for c in e["frm"]], "to": [r3(c) for c in e["to"]]}
    if e["rot"]:
        axis, ang, org = e["rot"]
        o["rotation"] = {"angle": ang, "axis": axis, "origin": [r3(c) for c in org]}
    o["faces"] = {d: {"uv": [round(c * 16 / TEX, 5) for c in uv], "texture": "#layer0"} for d, uv in e["faces"].items()}
    return o


def rot_vec(v, rot):
    rx, ry, rz = (math.radians(a) for a in rot)
    x, y, z = v
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    return (x, y, z)


def new_display(old):
    """Tin's original display re-anchored on the grip (vanilla: t + R * (S * (v - 8)))."""
    scales = {"thirdperson_righthand": HOLD, "thirdperson_lefthand": HOLD, "firstperson_righthand": HOLD,
              "firstperson_lefthand": HOLD, "ground": 0.5, "gui": 0.47, "fixed": 0.6, "head": 0.5}
    hold = ("thirdperson_righthand", "thirdperson_lefthand", "firstperson_righthand", "firstperson_lefthand")
    out = {}
    for ctx, d in old.items():
        if ctx not in scales:
            out[ctx] = d
            continue
        s_new, s_old = scales[ctx], d.get("scale", [1, 1, 1])[0]
        rot, t = d.get("rotation", [0, 0, 0]), d.get("translation", [0, 0, 0])
        a_old, a_new = (GRIP_OLD, GRIP) if ctx in hold else (CENTER_OLD, CENTER_NEW)
        dv = [s_old * (a_old[i] - 8) - s_new * (a_new[i] - 8) for i in range(3)]
        r = rot_vec(dv, rot)
        nd = {"rotation": rot} if "rotation" in d else {}
        nd["translation"] = [round(t[i] + r[i], 3) for i in range(3)]
        nd["scale"] = [s_new] * 3
        out[ctx] = nd
    return out


def item_json(name, display):
    return {"parent": "item/handheld", "textures": {"layer0": f"kimetsu-eternal-night:item/{name}",
                                                     "particle": f"kimetsu-eternal-night:item/{name}"},
            "elements": [element_json(e) for e in FINAL], "display": display}


def bbmodel(png_bytes, display):
    groups, outliner, kids, gid = [], [], {}, {}
    names = ("__grip", "hilt", "guard", "blade")
    for g in names:
        gid[g] = str(uuid.uuid4())
        kids[g] = []
        groups.append({"name": g, "uuid": gid[g], "export": g != "__grip", "locked": False, "scope": 0,
                       "visibility": True, "origin": list(GRIP), "rotation": [0, 0, 0], "color": 0, "children": [],
                       "reset": False, "shade": True, "mirror_uv": False, "autouv": 0, "isOpen": True})
    elems = []
    for i, e in enumerate(FINAL):
        u = str(uuid.uuid4())
        kids[e["group"]].append(u)
        el = {"name": e["name"], "box_uv": False, "render_order": "default", "rescale": False, "locked": False,
              "shade": True, "light_emission": 0, "export": True, "scope": 0, "from": [r3(c) for c in e["frm"]],
              "to": [r3(c) for c in e["to"]], "autouv": 0, "color": i % 8,
              "faces": {d: {"uv": list(uv), "texture": 0} for d, uv in e["faces"].items()}, "type": "cube", "uuid": u}
        if e["rot"]:
            axis, ang, org = e["rot"]
            el["rotation"] = [ang if axis == a else 0 for a in "xyz"]
            el["origin"] = [r3(c) for c in org]
        else:
            el["origin"] = list(GRIP)
        elems.append(el)
    for g in names:
        outliner.append({"uuid": gid[g], "isOpen": True, "children": kids[g]})
    return {"meta": {"format_version": "5.0", "model_format": "java_block", "box_uv": False},
            "name": "nichirin_katana", "parent": "item/handheld", "java_block_version": "1.21.6",
            "ambientocclusion": True, "front_gui_light": False, "visible_box": [1, 1, 0],
            "resolution": {"width": TEX, "height": TEX}, "elements": elems, "groups": groups, "outliner": outliner,
            "textures": [{"name": "nichirin_sword", "id": "0", "width": TEX, "height": TEX, "uv_width": TEX,
                          "uv_height": TEX, "particle": False, "render_mode": "default", "file_format": "png",
                          "source": "data:image/png;base64," + base64.b64encode(png_bytes).decode()}],
            "display": display}


NORMALS = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0),
           "down": (0, -1, 0)}
SHADE = {"north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6, "up": 1.0, "down": 0.5}


def rot_elem(v, rot):
    if not rot:
        return v
    axis, ang, org = rot
    a = math.radians(ang)
    x, y, z = (v[i] - org[i] for i in range(3))
    c, s = math.cos(a), math.sin(a)
    if axis == "x":
        y, z = y * c - z * s, y * s + z * c
    elif axis == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + org[0], y + org[1], z + org[2])


def preview(path, px, yaw=0.0, pitch=0.0, scale=24, bg=(26, 30, 44)):
    """Software splat render with vanilla face shading: yaw/pitch in degrees, looking from +Z."""
    cy, sy_, cp, sp = math.cos(math.radians(yaw)), math.sin(math.radians(yaw)), math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def view(v):
        x, y, z = v
        x, z = x * cy + z * sy_, -x * sy_ + z * cy
        y, z = y * cp - z * sp, y * sp + z * cp
        return x, y, z
    lo, hi = -5.2, 31.6
    H, W = int((hi - lo) * scale), int(9 * scale)
    img = [bg] * (W * H)
    zb = [-1e9] * (W * H)
    for ei, e in enumerate(E):
        for f in FACES:
            n = view(rot_elem(NORMALS[f], (e["rot"][0], e["rot"][1], (0, 0, 0)) if e["rot"] else None))
            if n[2] <= 0.01:
                continue
            u1, v1, u2, v2 = UV[(ei, f)]
            w, h = u2 - u1, v2 - v1
            sub = 3
            for j in range(h * sub):
                for i in range(w * sub):
                    c = px[(v1 + j // sub) * TEX + u1 + i // sub]
                    if c[3] == 0:
                        continue
                    p = face_point(e, f, i / sub - 0.5 + 0.5 / sub + 0.5 - 0.5, j / sub, w, h) if False else None
                    tu, tv = (i + 0.5) / (w * sub), (j + 0.5) / (h * sub)
                    ua, ud, va, vd = face_axes(e, f)
                    fixed = {"north": (2, e["frm"][2]), "south": (2, e["to"][2]), "east": (0, e["to"][0]),
                             "west": (0, e["frm"][0]), "up": (1, e["to"][1]), "down": (1, e["frm"][1])}[f]
                    q = [0.0, 0.0, 0.0]
                    q[fixed[0]] = fixed[1]
                    q[ua] = e["frm"][ua] + (e["to"][ua] - e["frm"][ua]) * (tu if ud > 0 else 1 - tu)
                    q[va] = e["frm"][va] + (e["to"][va] - e["frm"][va]) * (tv if vd > 0 else 1 - tv)
                    x, y, z = view(rot_elem(tuple(q), e["rot"]))
                    sx, sy = int((x + 4.5) * scale), int((hi - y) * scale)
                    if 0 <= sx < W and 0 <= sy < H and z > zb[sy * W + sx]:
                        zb[sy * W + sx] = z
                        img[sy * W + sx] = tuple(round(ch * SHADE[f]) for ch in c[:3])
    png(path, W, H, [c + (255,) for c in img])


def main():
    PREV.mkdir(parents=True, exist_ok=True)
    for src, dst in ((ASSETS / "models/item/nichirin_sword.json", PREV / "nichirin_sword.json"),
                     (ASSETS / "textures/item/nichirin_sword.png", PREV / "nichirin_sword.png"),
                     (ASSETS / "blockbench/nichirin_sword.bbmodel", PREV / "nichirin_sword.bbmodel")):
        if not dst.exists():
            shutil.copy2(src, dst)
    display = new_display(json.loads((PREV / "nichirin_sword.json").read_text(encoding="utf-8"))["display"])
    assert min(BMIN) >= -16 and max(BMAX) <= 32, (BMIN, BMAX)
    do_preview = "--preview" in sys.argv
    for breath in LOOKS:
        name = "nichirin_sword" + (f"_{breath}" if breath else "")
        BREATH[0] = breath
        L.clear()
        L.update(LOOKS[breath])
        px = paint()
        png(ASSETS / f"textures/item/{name}.png", TEX, TEX, px)
        (ASSETS / f"models/item/{name}.json").write_text(json.dumps(item_json(name, display), indent=1) + "\n", encoding="utf-8")
        if breath:
            (ASSETS / f"items/{name}.json").write_text(json.dumps(
                {"model": {"type": "minecraft:model", "model": f"kimetsu-eternal-night:item/{name}"}}, indent=2) + "\n",
                encoding="utf-8")
        else:
            png_bytes = (ASSETS / f"textures/item/{name}.png").read_bytes()
            (OUT / "nichirin_katana.bbmodel").write_text(json.dumps(bbmodel(png_bytes, display)), encoding="utf-8")
        png(OUT / "preview" / f"texture_{breath or 'steel'}.png", TEX, TEX, px)
        if do_preview:
            preview(OUT / "preview" / f"preview_front_{breath or 'steel'}.png", px)
            preview(OUT / "preview" / f"preview_34_{breath or 'steel'}.png", px, yaw=-35, pitch=15)
    print(f"elements {len(FINAL)}  bounds {BMIN} .. {BMAX}  length {BMAX[1] - BMIN[1]:.1f}u = "
          f"{(BMAX[1] - BMIN[1]) * HOLD / 16:.2f} block held")


if __name__ == "__main__":
    main()
