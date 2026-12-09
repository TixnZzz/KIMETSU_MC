"""Stroke textures of the twelve breathings in the Water/Flame pixel style.

Band, glow and shard use the exact pixel maps of water_* / flame_* (same art, own
5 colours); the spike fringe keeps Flame's look (dithered columns, core at the centre
line, dark tips) with a height profile per element. Motif, spark and bit stay as they are.

  python tools/vfx/gen_breath_textures.py
"""
import math
import os
import random

from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources', 'assets', 'kimetsu', 'textures',
                   'particle')

# outline, dark, mid, light, core (BreathElement)
PAL = {
    'thunder': (0x18203A, 0x6EC8FF, 0xFFD91A, 0xFFF59A, 0xFFFFF4),
    'wind': (0x06140E, 0x2FB884, 0x8CF0C4, 0xE2FFF2, 0xFFFFFF),
    'stone': (0x241A12, 0x6E5A44, 0xA89478, 0xD6CBB8, 0xF4EFE6),
    'mist': (0x0C2E36, 0x3CB8C8, 0x9CEAF0, 0xE0FBFF, 0xFFFFFF),
    'serpent': (0x1A142E, 0x6A5A9A, 0xA898D0, 0xE6E0F4, 0xFFFFFF),
    'sound': (0x2A1A08, 0x2EC8C0, 0xFFB43C, 0xFFE6A0, 0xFFFFFF),
    'insect': (0x140E3C, 0x6858E0, 0xA8B8FF, 0xE8F0FF, 0xFFFFFF),
    'flower': (0x33102A, 0xC8608E, 0xF7A8C8, 0xFFE6F0, 0xFFFFFF),
    'love': (0x3A0A2A, 0xD02E9A, 0xFF7AD0, 0xFFD6F0, 0xFFFFFF),
    'beast': (0x0A0E14, 0x5A8AB8, 0x9CCFF0, 0xDDF2FF, 0xFFFFFF),
    'sun': (0x3A0800, 0xE0300E, 0xFFB43C, 0xFFF0A0, 0xFFFFFF),
    'moon': (0x1E0A36, 0x7A3ACC, 0xC08CFF, 0xF0D9FF, 0xFFFFFF),
}
O, D, M, L, W = range(5)

# water_band.png / flame_band.png: a=outline b=dark c=mid d=light e=core
BAND = """aa...aaa..aaaa....aa.aaa...aa..a
bbaaabbbaabbbbaaaabbabbbaaabbaab
ccbbbdccbbccccbbbbccbccdbbbccbbc
eecdcdeecceeeecccceeceeecccdecde
cdedecceeeecccdeccceeeccedecdeec
bbcccbbcdccbbbccbbbcccbbccdbbccb
aabbbaabbbbaaabbaaabbbaabbbaabba
..aaa..aaaa...aa...aaa..aaa..aa."""
# flame_band_glow.png: a=mid b=light
GLOW = """.....aa.....aa....aa.....aa.....
aa..aaaa..aaaaa..aaaaa..aaaaa.aa
aaaaabbaaaaabbaaaabbaaaaabbaaaaa
bbaabbbbaabbbbbaabbbbbaabbbbbabb
bbaabbbbbaabbbbbabbbbaabbbbaabbb
baaaabbaaaaabbaaaaaaaaaabbaaaaab
aa..aaaaa..aaaaa.aaaa..aaaa..aaa
a....aa.....aa..........aa.....a"""
# water_shard_0..3.png: a=outline b=mid c=light d=core
SHARDS = [
"""................
................
................
................
................
.........aaa....
........abcca...
........adbba...
......aadbaa....
.....abdba......
...aaddba.......
..abdbba........
..adbaa.........
..aba...........
...a............
................""",
"""................
................
.............a..
............ada.
...........abca.
.........aaacba.
........abddba..
........adbba...
......aadbaa....
.....abdba......
...aaddba.......
..abdbba........
..adbaa.........
..aba...........
.aba............
..a.............""",
"""................
................
.............a..
......a.....ada.
.....aba.....a..
......a..aa.....
........abca....
........acba....
......aadba.a...
.....abdba.ada..
...aaddba...a...
..abdbba........
..adbaa.........
..aba...........
.aba............
..a.............""",
"""................
................
.............a..
............ada.
.............a..
................
................
................
.......a........
.....aaca.......
....adaba.......
...aabaa........
..adaa..........
..aba...........
.aba............
..a.............""",
]


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255, 255


def paint(rows, keys, pal):
    rows = rows.split('\n')
    im = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                im.putpixel((x, y), rgb(pal[keys[ch]]))
    return im


def shards(pal):
    return [paint(f, {'a': O, 'b': M, 'c': L, 'd': W}, pal) for f in SHARDS]


def profile(art, x, side):
    """Fringe height (1..7) at column x, up (side 0) or down (side 1)."""
    j = random.Random('%s%d%d' % (art, x, side)).randint(-1, 1)
    p = (x + side * 5) % 32
    if art == 'thunder':
        h = [7, 2, 5, 1, 6, 3, 2, 7][p % 8]
    elif art == 'wind':
        h = 1 + p % 8 * 6 / 7
    elif art == 'stone':
        h, j = [5, 5, 5, 2, 2, 6, 6, 6, 3, 3, 4, 4][p % 12], 0
    elif art == 'mist':
        h = 3.5 + 1.5 * math.sin(p / 32 * math.pi * 6)
    elif art == 'serpent':
        h = 4 + 3 * math.sin(p / 32 * math.pi * 4)
    elif art == 'sound':
        h, j = [7, 7, 2, 2, 5, 5, 1, 1][p % 8], 0
    elif art == 'insect':
        h, j = (7 if p % 8 == 3 else 3 if p % 8 in (2, 4) else 1), 0
    elif art == 'flower':
        h = 6 - abs(p % 8 - 3.5) * 1.3
    elif art == 'love':
        h = 1 + abs(math.sin(p / 32 * math.pi * 6)) * 5.5
    elif art == 'beast':
        h = 1 + p % 6 * 1.2
    elif art == 'sun':
        h = [5, 3, 7, 4, 2, 6, 3, 5][p % 8]
    else:  # moon: tall hooked tips, spaced out
        q = p % 11
        h, j = (7 if q == 5 else 5 if q in (4, 6) else 2), 0
    return max(2, min(7, int(round(h + j * 0.6))))


def lean(art, d, side):
    """Column offset at distance d from the centre line (slant like Water's fringe)."""
    if art in ('wind', 'beast'):
        return d // 2 if side == 0 else -(d // 3)
    if art == 'thunder':
        return [0, 0, 1, 1, 0, -1, -1, 0][d]
    if art in ('serpent', 'love'):
        return int(round(math.sin(d * 0.9)))
    if art == 'moon':
        return d // 3
    return 0


def spikes(art, pal):
    im = Image.new('RGBA', (32, 16), (0, 0, 0, 0))
    for x in range(32):
        for side in (0, 1):
            h = profile(art, x, side)
            if (x + side) % 2:
                h = max(1, h - 3)  # Flame's gaps: every other column is shorter
            for d in range(h + 1):
                c = W if d <= 1 else L if d <= 3 else M if d < h or h < 4 else D
                im.putpixel(((x + lean(art, d, side)) % 32, 7 - d if side == 0 else 8 + d), rgb(pal[c]))
    return im


def main():
    for art, pal in PAL.items():
        paint(BAND, {'a': O, 'b': D, 'c': M, 'd': L, 'e': W}, pal).save(os.path.join(OUT, art + '_band.png'))
        paint(GLOW, {'a': M, 'b': L}, pal).save(os.path.join(OUT, art + '_band_glow.png'))
        spikes(art, pal).save(os.path.join(OUT, art + '_band_spikes.png'))
        for f, im in enumerate(shards(pal)):
            im.save(os.path.join(OUT, '%s_shard_%d.png' % (art, f)))
    print('wrote', len(PAL), 'breathings')


if __name__ == '__main__':
    main()
