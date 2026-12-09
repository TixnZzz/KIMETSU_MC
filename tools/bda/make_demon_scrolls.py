"""Demon scrolls (คัมภีร์อสูร) of the nine Blood Demon Arts: the Thread demon
scroll recoloured per art (band, highlight, ribbon, core) on dusk-stained
paper so they read apart from the human breath scrolls.

Run: python tools/bda/make_demon_scrolls.py
"""
import json
import os

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'kimetsu-eternal-night')
BASE = os.path.join(ASSETS, 'textures', 'item', 'art_scroll_thread.png')

# outline, band, highlight, core (BreathElement palettes)
ARTS = {
    'compass': (0x0A1430, 0xE0304A, 0xCFE8FF, 0xFFFFFF),
    'cryo': (0x102838, 0x5AA0D0, 0xEAF8FF, 0xFFFFFF),
    'sickle': (0x1A0202, 0xC81414, 0xF07A6A, 0xFFEEEE),
    'obi': (0x1E0A1E, 0xB8689A, 0xE6A6C6, 0xFFF4F8),
    'emotion': (0x1E1208, 0xC08A3A, 0xF4D27A, 0xFFF6E0),
    'spatial': (0x1C0E06, 0xC89A5A, 0xF2E6C8, 0xFFFDF4),
    'bloodfire': (0x2E0410, 0xC8102E, 0xFFB4D8, 0xFFF0F6),
    'vector': (0x24020E, 0xFF3C64, 0xFFD0DA, 0xFFFFFF),
    'dream': (0x2A0A2E, 0xA040A8, 0xF09CE0, 0xFFFFFF),
}
BAND, HIGH, RIBBON, CORE = (179, 36, 58), (244, 238, 242), (58, 10, 18), (255, 255, 255)
PAPER = {(255, 248, 230), (242, 226, 190), (217, 192, 142), (176, 143, 94), (154, 104, 56), (94, 58, 30)}


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255


def dusk(p):
    # Demon paper: a little darker and stained toward old blood.
    r, g, b = p
    return int(r * 0.86 + 12), int(g * 0.74), int(b * 0.76)


def main():
    base = Image.open(BASE).convert('RGBA')
    for art, (outline, band, high, core) in ARTS.items():
        img = base.copy()
        px = img.load()
        for y in range(img.height):
            for x in range(img.width):
                r, g, b, a = px[x, y]
                if a == 0:
                    continue
                c = (r, g, b)
                if c == BAND:
                    c = rgb(band)
                elif c == HIGH:
                    c = rgb(high)
                elif c == RIBBON:
                    c = rgb(outline)
                elif c == CORE:
                    c = rgb(core)
                elif c in PAPER:
                    c = dusk(c)
                px[x, y] = c + (a,)
        name = 'art_scroll_' + art
        img.save(os.path.join(ASSETS, 'textures', 'item', name + '.png'))
        with open(os.path.join(ASSETS, 'items', name + '.json'), 'w', encoding='utf-8', newline='\n') as fh:
            json.dump({'model': {'type': 'minecraft:model', 'model': 'kimetsu-eternal-night:item/' + name}}, fh, indent=2)
            fh.write('\n')
        with open(os.path.join(ASSETS, 'models', 'item', name + '.json'), 'w', encoding='utf-8', newline='\n') as fh:
            json.dump({'parent': 'minecraft:item/generated',
                       'textures': {'layer0': 'kimetsu-eternal-night:item/' + name}}, fh, indent=2)
            fh.write('\n')
        print('wrote', name)


if __name__ == '__main__':
    main()
