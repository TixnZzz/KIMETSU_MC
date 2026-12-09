"""Builds every KIMETSU hairstyle / eye / outfit with kit.py, shades it, and
renders contact sheets. usage: gallery.py OUT_DIR"""
import glob
import os
import sys

from PIL import Image, ImageDraw

sys.path.insert(0, glob.glob('/root/.claude/plugins/synced/*/minecraft-skin-maker/skills/minecraft-skin-maker/scripts')[0])
sys.path.insert(0, os.path.dirname(__file__))
import design as sm  # noqa: E402
from render import render_view  # noqa: E402
import kit  # noqa: E402
from shade import shade  # noqa: E402

OUT = sys.argv[1] if len(sys.argv) > 1 else "/tmp/gallery"
os.makedirs(OUT + "/skins", exist_ok=True)

# Pastel, soft palettes (one per row of the sheet so neighbours differ).
HAIR = ["#5a4636", "#2e2a3a", "#e8a05a", "#c9d4e0", "#d9879a", "#7a5aa8", "#4a6a9a", "#a83a3a", "#e8d08a", "#3a5a4a"]
TIPS = ["#c8906a", "#7a6ab8", "#f4d090", "#9ab8e8", "#f0c0c8", "#e0a0d0", "#8ac0e0", "#f0b040", "#f8f0c0", "#90c890"]
EYE = ["#4a6ad0", "#c05030", "#3a9a6a", "#8a4ac0", "#c08a2a"]
CLOTH = [("#8fb4d8", "#4a4450", "#b85a5a"), ("#9cc8ac", "#5a4038", "#d8b860"), ("#f0e6d2", "#5a3048", "#c8485a"),
         ("#d4b4d8", "#3e3a48", "#e8c070"), ("#e8c49a", "#3a4a44", "#8a3a3a"), ("#b4c4e0", "#4a3442", "#d8a048")]
SKIN = ["#f6dcc8", "#efcdb4", "#e6bf9e", "#d8aa86", "#c89470"]


def build(name, female, hair, eyes, outfit, i):
    hc = HAIR[i % len(HAIR)]
    c = CLOTH[i % len(CLOTH)]
    pal = kit.palette(SKIN[i % len(SKIN)], hc, TIPS[i % len(TIPS)], EYE[i % len(EYE)], c[0], c[1], c[2],
                      motif="#f4eee0" if c[0] != "#e8dcc4" else "#4a6ab0")
    d = kit.design(name, female, hair, eyes, outfit, pal)
    img = shade(sm.assemble(d), "slim" if female else "classic")
    problems = sm.validate_image(img, "slim" if female else "classic")
    return img, problems


def tile(img, model, label, views=((0, 6), (35, 12), (180, 6))):
    t = Image.new("RGB", (150 * len(views), 222), (28, 30, 40))
    for j, (yaw, pitch) in enumerate(views):
        v = render_view(img, model, yaw, pitch, 150, 200, 5.6)
        t.paste(v, (j * 150, 0))
    ImageDraw.Draw(t).text((6, 205), label, fill=(235, 235, 240))
    return t


def sheet(tiles, cols, path, title):
    w, h = tiles[0].size
    rows = (len(tiles) + cols - 1) // cols
    S = Image.new("RGB", (w * cols, h * rows + 34), (20, 22, 30))
    ImageDraw.Draw(S).text((10, 10), title, fill=(240, 240, 245))
    for i, t in enumerate(tiles):
        S.paste(t, ((i % cols) * w, 34 + (i // cols) * h))
    S.save(path)


bad = []
for female, styles, outfit in ((False, kit.STYLES_M, "Kimono & Hakama"), (True, kit.STYLES_F, "Yukata")):
    tiles = []
    model = "slim" if female else "classic"
    for i, name in enumerate(styles):
        img, problems = build(name, female, name, "Gentle" if female else "Round", "Haori" if (not female and i % 3 == 1) else outfit, i)
        if problems.get("errors"):
            bad.append((name, problems))
        img.save(f"{OUT}/skins/{'f' if female else 'm'}_{i:02d}_{name.replace(' ', '_').replace('&', 'and')}.png")
        tiles.append(tile(img, model, f"{i + 1}. {name}"))
    sheet(tiles, 5, f"{OUT}/hair_{'female' if female else 'male'}.png", f"KIMETSU hairstyles - {'female' if female else 'male'} (skin-only, base + hat layer)")

# eyes
tiles = []
for female in (False, True):
    for j, e in enumerate(kit.EYES):
        img, _ = build("eyes", female, "Messy Curtain" if not female else "Long Straight", e, "Kimono & Hakama", j + 3)
        model = "slim" if female else "classic"
        t = Image.new("RGB", (150, 170), (28, 30, 40))
        v = render_view(img, model, 15, 4, 400, 900, 26).convert("RGBA")
        top = v.getbbox()[1] if v.mode == "RGBA" and v.getbbox() else 0
        bb = v.split()[-1].getbbox() or (0, 0, 400, 900)
        cx = (bb[0] + bb[2]) // 2
        t.paste(v.crop((cx - 130, bb[1] + 40, cx + 130, bb[1] + 300)).resize((150, 150)), (0, 0))
        ImageDraw.Draw(t).text((6, 152), e, fill=(235, 235, 240))
        tiles.append(t)
sheet(tiles, 5, f"{OUT}/eyes.png", "Eyes: Round, Sharp, Gentle, Wide, Demon Slit (male / female)")

# outfits
tiles = []
for female in (False, True):
    for j, o in enumerate(kit.OUTFITS):
        img, problems = build(o, female, "Middle Part" if not female else "Short Bob", "Round", o, j)
        if problems.get("errors"):
            bad.append((o, problems))
        img.save(f"{OUT}/skins/outfit_{'f' if female else 'm'}_{o.replace(' ', '_').replace('&', 'and')}.png")
        tiles.append(tile(img, "slim" if female else "classic", o))
sheet(tiles, 3, f"{OUT}/outfits.png", "Taisho outfits (male top rows, female bottom rows)")
print("problems:", bad[:5])
