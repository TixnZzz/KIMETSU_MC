import glob, sys, os
sys.path.insert(0, glob.glob('/root/.claude/plugins/synced/*/minecraft-skin-maker/skills/minecraft-skin-maker/scripts')[0])
from render import render_view
from PIL import Image, ImageDraw
src, out, prefix = sys.argv[1], sys.argv[2], sys.argv[3]
files = sorted(glob.glob(f"{src}/{prefix}_*.png"))
model = "slim" if prefix.startswith("f") else "classic"
tiles = []
for f in files:
    im = Image.open(f)
    row = Image.new("RGB", (300, 170), (28, 30, 40))
    for j, (yaw, p) in enumerate(((0, 4), (40, 10), (160, 8))):
        v = render_view(im, model, yaw, p, 220, 560, 14)   # big scale, then crop the head
        row.paste(v.crop((40, 40, 180, 190)).resize((100, 107)), (j * 100, 0))
    ImageDraw.Draw(row).text((4, 150), os.path.basename(f)[5:-4], fill=(235, 235, 240))
    tiles.append(row)
cols = 5; rows = (len(tiles) + 4) // 5
S = Image.new("RGB", (300 * cols, 170 * rows), (20, 22, 30))
for i, t in enumerate(tiles): S.paste(t, ((i % cols) * 300, (i // cols) * 170))
S.save(out)
