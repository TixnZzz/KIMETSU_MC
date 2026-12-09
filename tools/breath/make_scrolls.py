"""Art scrolls for the 12 breaths: recolour the flame scroll with each palette.

Flame scroll accent pixels: (216,56,14) -> dark, (255,179,71) -> mid,
(58,10,5) -> outline, (255,253,240) -> core. Paper/rod pixels stay.
Writes texture, item definition and item model per art. Run from repo root.
"""
import json
import os
from PIL import Image

PAL = {  # outline, dark, mid, light, core (BreathElement)
    "thunder": (0x18203A, 0x6EC8FF, 0xFFD91A, 0xFFF59A, 0xFFFFF4),
    "wind": (0x06140E, 0x2FB884, 0x8CF0C4, 0xE2FFF2, 0xFFFFFF),
    "stone": (0x241A12, 0x6E5A44, 0xA89478, 0xD6CBB8, 0xF4EFE6),
    "mist": (0x0C2E36, 0x3CB8C8, 0x9CEAF0, 0xE0FBFF, 0xFFFFFF),
    "serpent": (0x1A142E, 0x6A5A9A, 0xA898D0, 0xE6E0F4, 0xFFFFFF),
    "sound": (0x2A1A08, 0x2EC8C0, 0xFFB43C, 0xFFE6A0, 0xFFFFFF),
    "insect": (0x140E3C, 0x6858E0, 0xA8B8FF, 0xE8F0FF, 0xFFFFFF),
    "flower": (0x33102A, 0xC8608E, 0xF7A8C8, 0xFFE6F0, 0xFFFFFF),
    "love": (0x3A0A2A, 0xD02E9A, 0xFF7AD0, 0xFFD6F0, 0xFFFFFF),
    "beast": (0x0A0E14, 0x5A8AB8, 0x9CCFF0, 0xDDF2FF, 0xFFFFFF),
    "sun": (0x3A0800, 0xE0300E, 0xFFB43C, 0xFFF0A0, 0xFFFFFF),
    "moon": (0x1E0A36, 0x7A3ACC, 0xC08CFF, 0xF0D9FF, 0xFFFFFF),
}
ROOT = "src/main/resources/assets/kimetsu-eternal-night"


def rgb(v):
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


def main():
    src = Image.open(f"{ROOT}/textures/item/art_scroll_flame.png").convert("RGBA")
    for art, (outline, dark, mid, light, core) in PAL.items():
        swap = {(216, 56, 14): rgb(dark), (255, 179, 71): rgb(mid),
                (58, 10, 5): rgb(outline), (255, 253, 240): rgb(core)}
        im = src.copy()
        px = im.load()
        for y in range(im.height):
            for x in range(im.width):
                r, g, b, a = px[x, y]
                if a and (r, g, b) in swap:
                    px[x, y] = swap[(r, g, b)] + (a,)
        name = f"art_scroll_{art}"
        im.save(f"{ROOT}/textures/item/{name}.png")
        with open(f"{ROOT}/items/{name}.json", "w", encoding="utf-8", newline="\n") as f:
            json.dump({"model": {"type": "minecraft:model", "model": f"kimetsu-eternal-night:item/{name}"}}, f, indent=2)
            f.write("\n")
        with open(f"{ROOT}/models/item/{name}.json", "w", encoding="utf-8", newline="\n") as f:
            json.dump({"parent": "minecraft:item/generated",
                       "textures": {"layer0": f"kimetsu-eternal-night:item/{name}"}}, f, indent=2)
            f.write("\n")
    print("scrolls:", len(PAL))


if __name__ == "__main__":
    main()
