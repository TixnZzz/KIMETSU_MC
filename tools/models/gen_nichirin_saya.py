#!/usr/bin/env python3
"""Generates the Nichirin saya (scabbard) model for KIMETSU: ETERNAL NIGHT.

Same house style and the SAME model frame as tools/models/gen_nichirin_katana.py
(grip centre = origin, blade along +Y, edge on +X, 512 px texture at 16 px per
unit), so the katana model drawn with the same transform sits inside the saya:
the blade (x -0.93..1.09, z +-0.36, y 4.4..31.2) is hidden, the tsuba and tsuka
stick out above the koiguchi. Used by client/sheath/SheathLayer (worn at the
left hip) through an item_model, not a real item.

Look (anime refs: Demon Slayer Corps saya are plain black urushi with a horn
koiguchi / kojiri, a kurikata knob and a sageo cord): glossy black lacquer with
a soft vertical sheen and fine ishime sparkle, buffalo-horn fittings, navy
sageo with white diamonds (matches Giyu's ito palette #1F3C59 / white).

Outputs:
  src/main/resources/assets/kimetsu-eternal-night/models/item/nichirin_saya.json
  src/main/resources/assets/kimetsu-eternal-night/textures/item/nichirin_saya.png
  src/main/resources/assets/kimetsu-eternal-night/items/nichirin_saya.json
  design/models/nichirin_saya/preview/*.png   (with --preview)
Run:  python tools/models/gen_nichirin_saya.py [repo_root] [--preview]
"""
import json, math, struct, sys, zlib
from pathlib import Path

_ARGS = [a for a in sys.argv[1:] if not a.startswith("--")]
ROOT = Path(_ARGS[0]) if _ARGS else Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/kimetsu-eternal-night"
OUT = ROOT / "design/models/nichirin_saya"
TEX = 512
TEXEL = 1 / 16


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, t):
    t = min(max(t, 0.0), 1.0)
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def ramp(cols, t):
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


# ------------------------------------------------------------------ geometry
E = []


def box(name, frm, to, mat, rot=None, **ctx):
    E.append(dict(name=name, frm=list(frm), to=list(to), rot=rot, mat=mat, ctx=ctx))


Y_MOUTH, Y_BODY, Y_END, Y_TIP = 4.42, 5.05, 30.5, 31.95
XL, XR, ZT = -1.12, 1.32, 0.56          # body: spine side, edge side, half thickness
# Koiguchi (mouth fitting), horn.
box("koiguchi", (XL - 0.12, Y_MOUTH, -ZT - 0.1), (XR + 0.12, Y_BODY, ZT + 0.1), "horn", mouth=True)
# Body: a core plus bevel strips, so the cross-section reads as a rounded oval.
box("body_core", (XL + 0.16, Y_BODY, -ZT), (XR - 0.16, Y_END, ZT), "lacquer")
box("body_spine", (XL, Y_BODY, -ZT + 0.16), (XL + 0.18, Y_END, ZT - 0.16), "lacquer", side=True)
box("body_edge", (XR - 0.18, Y_BODY, -ZT + 0.16), (XR, Y_END, ZT - 0.16), "lacquer", side=True)
# Kurikata (cord knob) on the outer face, toward the edge, and the sageo wrapped below it.
box("kurikata", (0.25, 7.1, ZT - 0.02), (0.95, 8.05, ZT + 0.34), "horn", knob=True)
box("sageo_band", (XL - 0.06, 8.55, -ZT - 0.06), (XR + 0.06, 9.35, ZT + 0.06), "sageo")
box("sageo_tail", (0.42, 8.0, ZT + 0.02), (0.78, 8.6, ZT + 0.2), "sageo")
# Kojiri (end cap), horn, rounded by alpha.
box("kojiri", (XL - 0.1, Y_END, -ZT - 0.08), (XR + 0.1, Y_TIP, ZT + 0.08), "horn", end=True)

LACQUER = ["#060608", "#0C0C11", "#14131B", "#1E1C27", "#2C2938"]
HORN = ["#0E0806", "#1A100B", "#2A1A12", "#3D281C", "#56392A"]
SAGEO = ["#13263A", "#1F3C59", "#2C5175"]
WHITE = ["#C9CCD2", "#E8EAEE", "#FFFFFF"]


def sheen(c, x, y):
    """Soft vertical urushi sheen band plus a diagonal anime glint near the mouth."""
    band = max(0.0, 1 - abs(x - 0.05) / 0.32)
    glint = max(0.0, 1 - abs((y - 0.9 * x) - 12.0) / 0.9)
    return mix(c, (255, 255, 255), 0.10 * band + 0.16 * glint * band)


def mat_lacquer(p, face, ctx):
    x, y, z = p
    if face in ("up", "down"):
        return ramp(LACQUER, 0.15)
    grain = 0.08 * math.sin(y * 0.9 + x * 3.0)
    if face in ("east", "west") or ctx.get("side"):
        c = ramp(LACQUER, 0.18 + grain + 0.1 * hsh(round(y * 16), 7))
    else:
        c = ramp(LACQUER, 0.32 + grain)
        c = sheen(c, x, y)
    if hsh(round(x * 16), round(y * 16), face == "north") > 0.996:
        c = mix(c, (150, 140, 170), 0.35)          # ishime fleck
    return c


def mat_horn(p, face, ctx):
    x, y, z = p
    streak = 0.5 + 0.35 * math.sin(y * 7.0 + 2.0 * math.sin(x * 4.0)) + 0.15 * hsh(round(x * 16), 3)
    c = ramp(HORN, 0.15 + 0.5 * streak)
    if ctx.get("end") and face in ("north", "south"):
        # Rounded kojiri: cut the two outer corners with alpha.
        r = 0.85
        for cx in (XL - 0.1 + r, XR + 0.1 - r):
            dx = x - cx
            dy = y - (Y_TIP - r)
            if dy > 0 and ((dx < 0 and cx < 0) or (dx > 0 and cx > 0)) and dx * dx + dy * dy > r * r:
                return None
    if ctx.get("mouth") and face == "up":
        # The opening the blade goes into.
        if XL + 0.05 < x < XR - 0.05 and abs(z) < 0.42:
            return rgb("#020203")
        return ramp(HORN, 0.8)
    if ctx.get("mouth") and face in ("north", "south", "east", "west") and y > Y_BODY - 0.12:
        c = mix(c, rgb("#7A5A3A"), 0.35)           # polished rim line
    if ctx.get("knob") and face == "south":
        # Cord hole through the kurikata.
        if (x - 0.6) ** 2 / 0.04 + (y - 7.62) ** 2 / 0.05 < 1:
            return rgb("#050302")
    return sheen(c, x, y) if face in ("north", "south") else c


def mat_sageo(p, face, ctx):
    x, y, z = p
    u = x if face in ("north", "south", "up", "down") else z
    t = tri(u * 1.6 + y * 1.6)
    s = tri(u * 1.6 - y * 1.6)
    if t > 0.55 and s > 0.55:
        return ramp(WHITE, 0.4 + 0.4 * hsh(round(u * 16), round(y * 16)))
    cord = 0.5 + 0.4 * math.sin((u + y) * 26.0)
    return ramp(SAGEO, cord)


MATS = {"lacquer": mat_lacquer, "horn": mat_horn, "sageo": mat_sageo}
FACES = ("north", "south", "east", "west", "up", "down")


def face_axes(face):
    return {"north": (0, -1, 1, -1), "south": (0, 1, 1, -1), "east": (2, -1, 1, -1), "west": (2, 1, 1, -1),
            "up": (0, 1, 2, 1), "down": (0, 1, 2, -1)}[face]


def face_size(e, face):
    ua, _, va, _ = face_axes(face)
    return (max(1, round((e["to"][ua] - e["frm"][ua]) / TEXEL)),
            max(1, round((e["to"][va] - e["frm"][va]) / TEXEL)))


def layout():
    items = []
    for ei, e in enumerate(E):
        for f in FACES:
            w, h = face_size(e, f)
            items.append((h, w, ei, f))
    items.sort(key=lambda t: (-t[0], -t[1]))
    sky = [0] * TEX
    uv = {}
    for h, w, ei, f in items:
        best = None
        for x in range(0, TEX - w + 1):
            top = max(sky[x:x + w])
            if top + h <= TEX and (best is None or top < best[1]):
                best = (x, top)
                if top == 0:
                    break
        assert best, f"texture too small for {E[ei]['name']}:{f}"
        x, y = best
        for i in range(x, x + w):
            sky[i] = y + h
        uv[(ei, f)] = (x, y, x + w, y + h)
    return uv


UV = layout()


def face_point(e, f, tu, tv):
    ua, ud, va, vd = face_axes(f)
    fixed = {"north": (2, e["frm"][2]), "south": (2, e["to"][2]), "east": (0, e["to"][0]),
             "west": (0, e["frm"][0]), "up": (1, e["to"][1]), "down": (1, e["frm"][1])}[f]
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
                c = MATS[e["mat"]](face_point(e, f, (i + 0.5) / w, (j + 0.5) / h), f, e["ctx"])
                px[(v1 + j) * TEX + (u1 + i)] = (0, 0, 0, 0) if c is None else c + (255,)
    return px


def png(path, w, h, px):
    raw = b"".join(b"\x00" + bytes(c for p in px[y * w:(y + 1) * w] for c in p) for y in range(h))

    def chunk(t, d):
        c = struct.pack(">I", len(d)) + t + d
        return c + struct.pack(">I", zlib.crc32(t + d) & 0xFFFFFFFF)

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b""))


def element_json(ei, e):
    o = {"from": [round(c, 4) for c in e["frm"]], "to": [round(c, 4) for c in e["to"]]}
    if e["rot"]:
        axis, ang, org = e["rot"]
        o["rotation"] = {"angle": ang, "axis": axis, "origin": list(org)}
    o["faces"] = {f: {"uv": [round(c * 16 / TEX, 5) for c in UV[(ei, f)]], "texture": "#layer0"} for f in FACES}
    return o


SHADE = {"north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6, "up": 1.0, "down": 0.5}
NORMALS = {"north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0), "up": (0, 1, 0),
           "down": (0, -1, 0)}


def preview(path, px, yaw=0.0, pitch=0.0, scale=24, bg=(26, 30, 44)):
    cy, sy_ = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def view(v):
        x, y, z = v
        x, z = x * cy + z * sy_, -x * sy_ + z * cy
        y, z = y * cp - z * sp, y * sp + z * cp
        return x, y, z
    lo, hi = 3.0, 33.0
    H, W = int((hi - lo) * scale), int(6 * scale)
    img = [bg] * (W * H)
    zb = [-1e9] * (W * H)
    for ei, e in enumerate(E):
        for f in FACES:
            if view(NORMALS[f])[2] <= 0.01:
                continue
            u1, v1, u2, v2 = UV[(ei, f)]
            w, h = u2 - u1, v2 - v1
            sub = 3
            for j in range(h * sub):
                for i in range(w * sub):
                    c = px[(v1 + j // sub) * TEX + u1 + i // sub]
                    if c[3] == 0:
                        continue
                    x, y, z = view(face_point(e, f, (i + 0.5) / (w * sub), (j + 0.5) / (h * sub)))
                    sx, sy = int((x + 3.0) * scale), int((hi - y) * scale)
                    if 0 <= sx < W and 0 <= sy < H and z > zb[sy * W + sx]:
                        zb[sy * W + sx] = z
                        img[sy * W + sx] = tuple(round(ch * SHADE[f]) for ch in c[:3])
    png(path, W, H, [c + (255,) for c in img])


def main():
    px = paint()
    png(ASSETS / "textures/item/nichirin_saya.png", TEX, TEX, px)
    sword = json.loads((ASSETS / "models/item/nichirin_sword.json").read_text(encoding="utf-8"))
    model = {"parent": "item/handheld",
             "textures": {"layer0": "kimetsu-eternal-night:item/nichirin_saya",
                          "particle": "kimetsu-eternal-night:item/nichirin_saya"},
             "elements": [element_json(i, e) for i, e in enumerate(E)],
             "display": sword["display"]}
    (ASSETS / "models/item/nichirin_saya.json").write_text(json.dumps(model, indent=1) + "\n", encoding="utf-8")
    (ASSETS / "items/nichirin_saya.json").write_text(json.dumps(
        {"model": {"type": "minecraft:model", "model": "kimetsu-eternal-night:item/nichirin_saya"}}, indent=2) + "\n",
        encoding="utf-8")
    if "--preview" in sys.argv:
        OUT.mkdir(parents=True, exist_ok=True)
        png(OUT / "preview" / "texture.png", TEX, TEX, px)
        preview(OUT / "preview" / "preview_front.png", px)
        preview(OUT / "preview" / "preview_34.png", px, yaw=-35, pitch=15)
    print(f"elements {len(E)}")


if __name__ == "__main__":
    main()
