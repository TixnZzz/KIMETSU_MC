"""Swatch texture for DemonGearLayer: 5x5 solid 32 px swatches (one colour each).

Index = row * 5 + col, matching DemonGearLayer.C_* constants. Run from repo root.
"""
from PIL import Image

COLORS = [
    0xB5121B, 0x3A0308, 0xFF5A5A, 0xE05A96, 0x4A0C2C,   # blood, blood dark, blood hi, obi, obi dark
    0xF5C542, 0xE9B949, 0x6E4A12, 0xBFEFFF, 0x8A5428,   # obi gold, gold, gold dark, ice, wood
    0x3B2111, 0x6DB24A, 0x2F5E22, 0x2F6BFF, 0xF4F1E8,   # wood dark, bamboo, bamboo dark, akaza blue, white
    0x121018, 0x8A3CC8, 0xD8283A, 0x3E8A3A, 0x1F4A1E,   # black, iris purple, cord red, leaf, leaf dark
    0xE8384A, 0xFFD84A, 0xC8486A, 0x9AA6B8, 0xE0303A,   # temari red, temari yellow, lips, steel, iris red
]

img = Image.new('RGBA', (160, 160), (0, 0, 0, 0))
px = img.load()
for i, c in enumerate(COLORS):
    r, g, b = c >> 16 & 255, c >> 8 & 255, c & 255
    ox, oy = (i % 5) * 32, (i // 5) * 32
    for y in range(32):
        for x in range(32):
            # 1 px darker rim on each swatch edge: cube faces that land on it get a crisp edge.
            k = 0.78 if x in (0, 31) or y in (0, 31) else 1.0
            px[ox + x, oy + y] = (int(r * k), int(g * k), int(b * k), 255)
out = 'src/main/resources/assets/kimetsu-eternal-night/textures/entity/demon_gear.png'
img.save(out)
print('wrote', out)
