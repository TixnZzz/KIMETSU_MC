"""Big signature textures of the nine Blood Demon Arts (ground sigils and
standing set pieces) drawn by SigilFx: Akaza's 12-point Compass Needle
snowflake, Doma's frost mandala / lotus / Bodhisattva, Gyutaro's sickle wheel,
Daki's obi crest, Hantengu's drum ring, Nakime's shoji floor and doors,
Nezuko's blood flower, Yahaba's palm eye, Enmu's spiral and giant eye.

Style (docs/art/VFX_STYLE_GUIDE.md): crisp pixels, no anti-alias, 5 colours
per element (outline / dark / mid / light / core), dark outline, white core.
Every shape is drawn in five passes, widest outline first, core last.

Run: python tools/bda/make_sigils.py   (writes assets/kimetsu/textures/particle/*_sigil*.png etc.)
"""
import math
import os

from PIL import Image, ImageDraw

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'kimetsu', 'textures', 'particle')

# outline, dark, mid, light, core
PAL = {
    'compass': (0x0A1430, 0x1E64DC, 0x5AC8FA, 0xCDF2FF, 0xFFFFFF),
    'akaza_red': (0x2A0610, 0x8E1028, 0xE0304A, 0xFFB0BC, 0xFFFFFF),
    'cryo': (0x102838, 0x2A6890, 0x5AA0D0, 0xA8DCF4, 0xFFFFFF),
    'sickle': (0x1A0202, 0x6E0606, 0xC81414, 0xF07A6A, 0xFFEEEE),
    'obi': (0x1E0A1E, 0x6A2A5A, 0xB8689A, 0xE6A6C6, 0xFFF4F8),
    'emotion': (0x1E1208, 0x6E4A1E, 0xC08A3A, 0xF4D27A, 0xFFF6E0),
    'spatial': (0x1C0E06, 0x7A4A22, 0xC89A5A, 0xF2E6C8, 0xFFFDF4),
    'bloodfire': (0x2E0410, 0xC8102E, 0xFF4FA0, 0xFFB4D8, 0xFFF0F6),
    'vector': (0x24020E, 0xA8123A, 0xFF3C64, 0xFFD0DA, 0xFFFFFF),
    'dream': (0x2A0A2E, 0xA040A8, 0xF09CE0, 0xFFE0F8, 0xFFFFFF),
}
# extra width per pass: outline, dark, mid, light, core
PASS = (6, 4, 2, 0, -2)


def rgb(c):
    return (c >> 16) & 255, (c >> 8) & 255, c & 255, 255


class Canvas:
    def __init__(self, w, h, pal):
        self.img = Image.new('RGBA', (w, h), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.img)
        self.pal = [rgb(c) for c in pal]
        self.ops = []

    # Shapes are queued, then drawn pass by pass so outlines sit under every core.
    def line(self, pts, w):
        self.ops.append(('line', [tuple(map(round, p)) for p in pts], w))

    def ring(self, c, r, w):
        self.ops.append(('ring', c, r, w))

    def poly(self, pts, w=1):
        self.ops.append(('poly', [tuple(map(round, p)) for p in pts], w))

    def disc(self, c, r):
        self.ops.append(('disc', c, r))

    def dot(self, c, k=0):
        # 1-pass pixel of colour index k (glyphs), drawn after all passes.
        self.ops.append(('dot', c, k))

    def render(self, path, passes=PASS):
        for i, e in enumerate(passes):
            col = self.pal[i]
            for op in self.ops:
                kind = op[0]
                if kind == 'line':
                    w = op[2] + e
                    if w > 0:
                        self.d.line(op[1], fill=col, width=w, joint='curve')
                        for p in (op[1][0], op[1][-1]):
                            self._disc(p, w / 2.0, col)
                elif kind == 'ring':
                    (cx, cy), r, w = op[1], op[2], op[3] + e
                    if w > 0:
                        self.d.ellipse((cx - r - w / 2, cy - r - w / 2, cx + r + w / 2, cy + r + w / 2), outline=col,
                                       width=int(w))
                elif kind == 'poly':
                    pts, w = op[1], op[2]
                    if e >= 0:
                        self.d.polygon(pts, fill=col, outline=col, width=max(1, e + w))
                    else:
                        cx = sum(p[0] for p in pts) / len(pts)
                        cy = sum(p[1] for p in pts) / len(pts)
                        small = [(cx + (x - cx) * 0.45, cy + (y - cy) * 0.45) for x, y in pts]
                        self.d.polygon(small, fill=col)
                elif kind == 'disc':
                    (cx, cy), r = op[1], op[2] + e / 2.0
                    if r > 0:
                        self._disc((cx, cy), r, col)
        for op in self.ops:
            if op[0] == 'dot':
                x, y = op[1]
                if 0 <= x < self.img.width and 0 <= y < self.img.height:
                    self.img.putpixel((int(x), int(y)), self.pal[op[2]])
        os.makedirs(OUT, exist_ok=True)
        self.img.save(os.path.join(OUT, path + '.png'))
        print('wrote', path, self.img.size)

    def _disc(self, c, r, col):
        x, y = c
        self.d.ellipse((x - r, y - r, x + r, y + r), fill=col)


def polar(c, r, a):
    return c[0] + math.cos(a) * r, c[1] + math.sin(a) * r


# 3x5 pixel digits for the compass numbers 1..12
DIGITS = {
    '0': ['111', '101', '101', '101', '111'], '1': ['010', '110', '010', '010', '111'],
    '2': ['111', '001', '111', '100', '111'], '3': ['111', '001', '111', '001', '111'],
    '4': ['101', '101', '111', '001', '001'], '5': ['111', '100', '111', '001', '111'],
    '6': ['111', '100', '111', '101', '111'], '7': ['111', '001', '010', '010', '010'],
    '8': ['111', '101', '111', '101', '111'], '9': ['111', '101', '111', '001', '111'],
}


def number(cv, c, text, k=0):
    w = len(text) * 4 - 1
    x0, y0 = round(c[0] - w / 2), round(c[1] - 2)
    for i, ch in enumerate(text):
        for y, row in enumerate(DIGITS[ch]):
            for x, bit in enumerate(row):
                if bit == '1':
                    cv.dot((x0 + i * 4 + x, y0 + y), k)


# 7x7 kanji numerals for the Compass Needle plates (一 .. 十二), as in the anime.
KANJI = {
    1: ['.......', '.......', '.......', '#######', '.......', '.......', '.......'],
    2: ['.......', '.#####.', '.......', '.......', '.......', '#######', '.......'],
    3: ['.#####.', '.......', '.......', '..###..', '.......', '.......', '#######'],
    4: ['#######', '#.#.#.#', '#.#.#.#', '#.#.#.#', '##...##', '#.....#', '#######'],
    5: ['#######', '...#...', '...#...', '.#####.', '.#...#.', '.#...#.', '#######'],
    6: ['...#...', '...#...', '#######', '.......', '..#.#..', '.#...#.', '#.....#'],
    7: ['...#...', '...#...', '#######', '...#...', '...#...', '...#..#', '....##.'],
    8: ['..#.#..', '..#.#..', '..#.#..', '..#..#.', '.#...#.', '.#....#', '#.....#'],
    9: ['..#....', '#####..', '..#.#..', '..#.#..', '.#..#..', '.#..#.#', '#....##'],
    10: ['...#...', '...#...', '...#...', '#######', '...#...', '...#...', '...#...'],
}


def kanji(cv, c, n, k=0):
    glyphs = [KANJI[n]] if n <= 10 else [KANJI[10], KANJI[n - 10]]
    scale = 1
    w = len(glyphs) * 8 - 1
    x0, y0 = round(c[0] - w / 2), round(c[1] - 3)
    for g, rows in enumerate(glyphs):
        for y, row in enumerate(rows):
            for x, bit in enumerate(row):
                if bit == '#':
                    cv.dot((x0 + g * 8 + x * scale, y0 + y * scale), k)


def hexagon(c, r, a0=0.0):
    return [polar(c, r, a0 + k * math.pi / 3) for k in range(6)]


# ------------------------------------------------------------------ Akaza

def compass_sigil():
    """Compass Needle: 12-spoke snowflake, numbered hex plates 1..12, ring tips, V barbs (ref: user screenshot)."""
    n = 256
    c = (n / 2, n / 2)
    cv = Canvas(n, n, PAL['compass'])
    cv.ring(c, 18, 3)
    cv.poly(hexagon(c, 12, math.pi / 6), 1)
    plates = []
    for k in range(12):
        a = -math.pi / 2 + k * math.pi / 6
        long = k % 2 == 0
        tip = 112 if long else 82
        cv.line([polar(c, 18, a), polar(c, tip, a)], 7 if long else 5)
        cv.ring(polar(c, tip + 7, a), 6 if long else 5, 3)
        for j, at in enumerate((0.38, 0.62) if long else (0.5,)):
            base = polar(c, tip * at, a)
            for s in (-1, 1):
                cv.line([base, polar(base, tip * 0.22, a + s * 0.62)], 4)
        plate = polar(c, tip * 0.82 if long else tip * 0.78, a)
        cv.poly(hexagon(plate, 13 if long else 10, a), 1)
        plates.append((plate, k))
    for plate, k in plates:
        kanji(cv, plate, 12 if k == 0 else k, 0)
    cv.render('compass_sigil')


def compass_shock():
    """Shockwave of a Destructive Death punch: a cracked ring with outward spikes."""
    n = 128
    c = (n / 2, n / 2)
    cv = Canvas(n, n, PAL['compass'])
    cv.ring(c, 44, 4)
    cv.ring(c, 28, 2)
    for k in range(16):
        a = k * math.pi / 8
        r0 = 48
        r1 = 60 if k % 2 == 0 else 54
        cv.poly([polar(c, r0, a - 0.08), polar(c, r1, a), polar(c, r0, a + 0.08)], 1)
    for k in range(8):
        a = k * math.pi / 4 + 0.2
        cv.line([polar(c, 10, a), polar(c, 24, a + 0.15)], 2)
    cv.render('compass_shock')


# ------------------------------------------------------------------ Doma

def cryo_sigil():
    """Frost mandala: hexagonal frost rings, six lotus leaves, icicle points."""
    n = 256
    c = (n / 2, n / 2)
    cv = Canvas(n, n, PAL['cryo'])
    cv.ring(c, 100, 3)
    cv.ring(c, 70, 2)
    cv.poly(hexagon(c, 40, 0), 1)
    for k in range(6):
        a = k * math.pi / 3
        cv.line([polar(c, 40, a), polar(c, 118, a)], 3)
        mid = polar(c, 86, a + math.pi / 6)
        leaf = [polar(mid, 18, a + math.pi / 6 + t) for t in (0, 1.2, 2.2, math.pi, 4.1, 5.1)]
        cv.poly(leaf, 1)
        for s in (-1, 1):
            b = polar(c, 100, a)
            cv.line([b, polar(b, 16, a + s * 0.7)], 2)
    for k in range(24):
        a = k * math.pi / 12
        cv.poly([polar(c, 100, a - 0.05), polar(c, 112 if k % 2 else 108, a), polar(c, 100, a + 0.05)], 1)
    cv.render('cryo_sigil')


def cryo_lotus():
    """Freezing lotus, seen from above: two rings of pointed petals."""
    n = 128
    c = (n / 2, n / 2)
    cv = Canvas(n, n, PAL['cryo'])
    for ring, (r, count, off) in enumerate(((54, 8, 0.0), (34, 8, math.pi / 8))):
        for k in range(count):
            a = off + k * 2 * math.pi / count
            cv.poly([polar(c, 8, a - 0.3), polar(c, r * 0.6, a - 0.32), polar(c, r, a), polar(c, r * 0.6, a + 0.32),
                     polar(c, 8, a + 0.3)], 1)
    cv.disc(c, 10)
    cv.render('cryo_lotus')


def cryo_statue():
    """Hoarfrost Lily Bodhisattva: a towering ice figure, hands pressed, halo, lotus base (standing)."""
    w, h = 128, 192
    cv = Canvas(w, h, PAL['cryo'])
    cx = w / 2
    cv.ring((cx, 34), 26, 3)          # halo
    cv.disc((cx, 38), 13)             # head
    cv.poly([(cx - 10, 44), (cx - 18, 20), (cx, 10), (cx + 18, 20), (cx + 10, 44)], 1)  # crown
    cv.poly([(cx - 22, 56), (cx + 22, 56), (cx + 34, 150), (cx - 34, 150)], 1)  # robe
    for s in (-1, 1):
        cv.line([(cx + s * 22, 60), (cx + s * 50, 92), (cx + s * 8, 104)], 6)   # arms to pressed hands
        cv.line([(cx + s * 30, 70), (cx + s * 58, 120)], 3)                        # sleeve drape
    cv.poly([(cx - 6, 96), (cx, 82), (cx + 6, 96), (cx, 108)], 1)               # hands
    for k in range(7):
        x = cx - 48 + k * 16
        cv.poly([(x - 10, 186), (x, 150), (x + 10, 186)], 1)                       # lotus base
    cv.render('cryo_statue')


# ------------------------------------------------------------------ Gyutaro / Daki

def sickle_sigil():
    """Rotating Circular Slashes: Flying Blood Sickles: a wheel of hooked blood blades."""
    n = 256
    c = (n / 2, n / 2)
    cv = Canvas(n, n, PAL['sickle'])
    cv.ring(c, 24, 3)
    for k in range(8):
        a = k * math.pi / 4
        pts = [polar(c, 30 + 80 * t, a + 1.3 * t) for t in [i / 10 for i in range(11)]]
        cv.line(pts, 7)
        tip = pts[-1]
        cv.poly([tip, polar(tip, 18, a + 1.3 + 2.2), polar(tip, 10, a + 1.3 + 1.2)], 1)
    for k in range(32):
        a = k * math.pi / 16
        if k % 4 == 0:
            cv.disc(polar(c, 120, a), 3)
    cv.render('sickle_sigil')


def sickle_blade():
    """One giant Flying Blood Sickle (standing crescent with a hooked tip)."""
    n = 128
    cv = Canvas(n, n, PAL['sickle'])
    c = (n / 2 + 10, n / 2)
    pts = [polar(c, 52, math.pi * (0.55 + 0.9 * t)) for t in [i / 14 for i in range(15)]]
    inner = [polar((c[0] + 14, c[1]), 42, math.pi * (0.55 + 0.9 * t)) for t in [i / 14 for i in range(15)]]
    cv.poly(pts + inner[::-1], 1)
    cv.line([pts[-1], (pts[-1][0] + 18, pts[-1][1] - 6)], 5)
    cv.line([(c[0] + 6, c[1] + 4), (c[0] + 40, c[1] + 40)], 6)   # handle
    cv.render('sickle_blade')


def obi_sigil():
    """Eight-Layered Obi Slash: eight wavy sashes fanning out of a flower crest."""
    n = 256
    c = (n / 2, n / 2)
    cv = Canvas(n, n, PAL['obi'])
    for k in range(8):
        a = k * math.pi / 4
        pts = []
        for i in range(21):
            t = i / 20
            r = 26 + 92 * t
            pts.append(polar(c, r, a + math.sin(t * math.pi * 2) * 0.22))
        cv.line(pts, 9)
        for i in (6, 12, 18):
            cv.disc(pts[i], 2)
    for k in range(5):
        cv.disc(polar(c, 14, k * 2 * math.pi / 5 - math.pi / 2), 9)
    cv.disc(c, 6)
    cv.render('obi_sigil')


# ------------------------------------------------------------------ Hantengu (emotion)

def emotion_sigil():
    """Zohakuten's drum ring: six taiko with tomoe, joined by a rope circle; shakujo cross at the core."""
    n = 256
    c = (n / 2, n / 2)
    cv = Canvas(n, n, PAL['emotion'])
    cv.ring(c, 92, 4)
    cv.ring(c, 40, 2)
    for k in range(6):
        a = -math.pi / 2 + k * math.pi / 3
        d = polar(c, 92, a)
        cv.ring(d, 18, 4)
        for j in range(3):
            b = j * 2 * math.pi / 3 + a
            cv.line([polar(d, 4, b), polar(d, 12, b + 0.9)], 3)
    for k in range(4):
        a = k * math.pi / 2
        cv.line([polar(c, 8, a), polar(c, 36, a)], 3)
    cv.render('emotion_sigil')


# ------------------------------------------------------------------ Nakime (spatial)

def spatial_sigil():
    """Infinity Castle floor: tatami lattice square in a square, biwa plectrum at the centre."""
    n = 256
    cv = Canvas(n, n, PAL['spatial'])
    for s in (112, 76):
        cv.line([(128 - s, 128 - s), (128 + s, 128 - s), (128 + s, 128 + s), (128 - s, 128 + s), (128 - s, 128 - s)], 3)
    for k in range(-3, 4):
        x = 128 + k * 28
        cv.line([(x, 20), (x, 236)], 2 if k else 3)
        cv.line([(20, x), (236, x)], 2 if k else 3)
    cv.poly([(128, 92), (156, 150), (100, 150)], 1)
    cv.render('spatial_sigil')


def spatial_door():
    """Sliding shoji pair (standing), lattice and pull rings."""
    w, h = 128, 160
    cv = Canvas(w, h, PAL['spatial'])
    for x0 in (8, 66):
        cv.line([(x0, 6), (x0 + 54, 6), (x0 + 54, 154), (x0, 154), (x0, 6)], 4)
        for k in range(1, 4):
            cv.line([(x0 + k * 13.5, 10), (x0 + k * 13.5, 150)], 1)
        for k in range(1, 6):
            cv.line([(x0 + 4, 6 + k * 25), (x0 + 50, 6 + k * 25)], 1)
    cv.ring((56, 84), 4, 2)
    cv.ring((72, 84), 4, 2)
    cv.render('spatial_door')


# ------------------------------------------------------------------ Nezuko (bloodfire)

def bloodfire_sigil():
    """Exploding Blood: a blood flower bursting into pink flame tongues."""
    n = 256
    c = (n / 2, n / 2)
    cv = Canvas(n, n, PAL['bloodfire'])
    for k in range(10):
        a = k * math.pi / 5
        cv.poly([polar(c, 20, a - 0.3), polar(c, 70, a - 0.22), polar(c, 118, a), polar(c, 70, a + 0.22),
                 polar(c, 20, a + 0.3)], 1)
        cv.poly([polar(c, 60, a + math.pi / 10 - 0.12), polar(c, 96, a + math.pi / 10),
                 polar(c, 60, a + math.pi / 10 + 0.12)], 1)
    cv.disc(c, 22)
    for k in range(6):
        cv.disc(polar(c, 10, k * math.pi / 3), 3)
    cv.render('bloodfire_sigil')


# ------------------------------------------------------------------ Yahaba (vector)

def vector_sigil():
    """Yahaba's palm eye with the red arrow compass: eight chevrons pointing out."""
    n = 256
    c = (n / 2, n / 2)
    cv = Canvas(n, n, PAL['vector'])
    eye = [(c[0] + 46 * math.cos(t), c[1] + 26 * math.sin(t) * (1 if t < math.pi else 1)) for t in
           [i * math.pi / 12 for i in range(25)]]
    cv.line(eye, 4)
    cv.disc(c, 12)
    cv.ring(c, 70, 3)
    for k in range(8):
        a = k * math.pi / 4
        tip = polar(c, 118, a)
        cv.line([polar(c, 74, a), tip], 3)
        cv.line([polar(tip, 18, a + math.pi - 0.6), tip, polar(tip, 18, a + math.pi + 0.6)], 4)
    cv.render('vector_sigil')


def vector_arrow():
    """Standing red vector arrow (big chevron head, long shaft, two fletches)."""
    w, h = 64, 160
    cv = Canvas(w, h, PAL['vector'])
    cv.line([(32, 30), (32, 150)], 6)
    cv.poly([(32, 6), (58, 44), (32, 32), (6, 44)], 1)
    for y in (124, 140):
        cv.line([(32, y), (12, y + 14)], 3)
        cv.line([(32, y), (52, y + 14)], 3)
    cv.render('vector_arrow')


# ------------------------------------------------------------------ Enmu (dream)

def dream_sigil():
    """Forced sleep: a hypnotic double spiral with eyes along it."""
    n = 256
    c = (n / 2, n / 2)
    cv = Canvas(n, n, PAL['dream'])
    for s in (0, math.pi):
        pts = [polar(c, 8 + 110 * t, s + t * math.pi * 3.2) for t in [i / 48 for i in range(49)]]
        cv.line(pts, 5)
    for k in range(6):
        p = polar(c, 92, k * math.pi / 3 + 0.3)
        cv.line([(p[0] - 10, p[1]), (p[0], p[1] - 5), (p[0] + 10, p[1]), (p[0], p[1] + 5), (p[0] - 10, p[1])], 2)
        cv.disc(p, 2)
    cv.ring(c, 120, 2)
    cv.render('dream_sigil')


def dream_eye():
    """Enmu's giant eye (standing): almond lids, kanji-ring iris, slit pupil."""
    w, h = 160, 96
    cv = Canvas(w, h, PAL['dream'])
    c = (w / 2, h / 2)
    top = [(c[0] + 70 * math.cos(t), c[1] - 36 * math.sin(t)) for t in [i * math.pi / 16 for i in range(17)]]
    bot = [(c[0] + 70 * math.cos(t), c[1] + 36 * math.sin(t)) for t in [i * math.pi / 16 for i in range(17)]]
    cv.line(top, 5)
    cv.line(bot, 5)
    cv.ring(c, 26, 4)
    cv.ring(c, 16, 2)
    cv.poly([(c[0], c[1] - 18), (c[0] + 5, c[1]), (c[0], c[1] + 18), (c[0] - 5, c[1])], 1)
    for k in range(5):
        x = c[0] - 50 + k * 25
        cv.line([(x, c[1] - 42), (x + (k - 2) * 4, c[1] - 30)], 2)   # lashes
    cv.render('dream_eye')


def main():
    for fn in (compass_sigil, compass_shock, cryo_sigil, cryo_lotus, cryo_statue, sickle_sigil, sickle_blade, obi_sigil,
               emotion_sigil, spatial_sigil, spatial_door, bloodfire_sigil, vector_sigil, vector_arrow, dream_sigil,
               dream_eye):
        fn()


if __name__ == '__main__':
    main()
