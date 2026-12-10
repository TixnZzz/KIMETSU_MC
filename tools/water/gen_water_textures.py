"""Calmer water textures for KIMETSU (quest Q-20261210-glow-shader, T7).

Reads vanilla water_still/water_flow (+ .mcmeta) straight from the Minecraft client jar,
pulls each pixel toward the texture's mean grey (softer ripples, still greyscale so the
biome tint keeps working) and writes them, unchanged in size/frame layout, to the mod's
minecraft: texture override folder.

Usage: python tools/water/gen_water_textures.py <minecraft-client.jar> [out_dir]
"""
import io
import sys
import zipfile
from pathlib import Path

from PIL import Image

CONTRAST = 0.55  # 1.0 = vanilla ripple contrast
SRC = "assets/minecraft/textures/block/"
DEFAULT_OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/minecraft/textures/block"


def calm(img: Image.Image) -> Image.Image:
    img = img.convert("RGBA")
    px = list(img.getdata())
    mean = sum(p[0] for p in px) / len(px)
    out = []
    for r, g, b, a in px:
        v = round(mean + ((r + g + b) / 3 - mean) * CONTRAST)
        out.append((v, v, v, a))
    res = Image.new("RGBA", img.size)
    res.putdata(out)
    return res


def main() -> None:
    jar = sys.argv[1]
    out = Path(sys.argv[2]) if len(sys.argv) > 2 else DEFAULT_OUT
    out.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(jar) as z:
        for name in ("water_still", "water_flow"):
            src = Image.open(io.BytesIO(z.read(SRC + name + ".png")))
            res = calm(src)
            assert res.size == src.size, "frame layout must match vanilla"
            assert all(p[0] == p[1] == p[2] for p in res.getdata()), "must stay greyscale"
            res.save(out / (name + ".png"))
            (out / (name + ".png.mcmeta")).write_bytes(z.read(SRC + name + ".png.mcmeta"))
            print(name, src.size, "->", out / (name + ".png"))


if __name__ == "__main__":
    main()
