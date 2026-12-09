"""SFX project for the twelve data-driven breathings (sound-effects skill, schema sound-effects/1).

Per breathing:
  <art>_cast      Total Concentration: breath plus the element gathering
  <art>_slash     one stroke (frequent: short)
  <art>_move      the breathing's own flash step / dash
  <art>_impact    a hit landing (material and weight)
  <art>_finisher  the ultimate's heaviest hit
  <art>_form_<n>  signature of each of the 11 forms, shaped from the form's JSON steps
                  (projectiles fly, fields hum, spins turn, lifts rise on the server ticks)

Each element sounds like what it is: thunder cracks and crackles, wind shears, stone grinds
and rattles its chain, mist hushes, the serpent hisses and whips, Sound explodes to taiko,
the insect needles and flutters, flower chimes among petals, love whips a ringing blade,
beast rips with a serrated edge, sun roars with fire and kagura bells, moon rings cold crescents.

Recorded layers are the project's CC0 recordings (design/audio/raw, design/audio/SOURCES.md),
imported into the skill library as pack "kimetsu"; the rest is synthesis.

Run from the repo root:
  python tools/audio/breath/build_breath_sfx.py <sound-effects skill scripts dir>
  python <skill>/scripts/sfx.py render design/audio/breath/project.json --output design/audio/breath/render_1 ...
  python tools/audio/install_sfx.py design/audio/breath/render_1
"""
import json
import os
import random
import sys

sys.path.insert(0, sys.argv[1])
from sfxkit import *  # noqa: F401,F403,E402

K = 'kimetsu'
OUT = os.path.join('design', 'audio', 'breath', 'project.json')
DATA = os.path.join('src', 'main', 'resources', 'kimetsu-eternal-night', 'ability')
ARTS = ['thunder', 'wind', 'stone', 'mist', 'serpent', 'sound', 'insect', 'flower', 'love', 'beast', 'sun', 'moon']

# onset (s) and length (s) of the recordings used (measured with tools/audio/sfxlib).
REC = {
    'bell__131348': (0.0, 7.6), 'bell__148849': (0.0, 2.5), 'body_fall__321810': (0.05, 0.4),
    'body_fall__447922': (0.0, 0.39), 'boom__201571': (0.0, 4.7), 'bowl__202018': (0.06, 11.9),
    'bowl__271370': (0.04, 6.2), 'bowl__82901': (0.0, 9.4), 'breath__151919': (0.0, 1.4),
    'breath__65620': (0.32, 1.3), 'breath__65621': (0.02, 1.27), 'clash__275159': (0.0, 0.55),
    'clash__326868': (0.0, 1.17), 'click__676457': (0.06, 0.14), 'cloth__494797': (0.04, 0.29),
    'cloth__496188': (0.0, 0.52), 'draw__423935': (0.0, 1.6), 'drip__174718': (0.03, 0.44),
    'drip__273870': (0.0, 0.38), 'explosion__47252': (0.0, 1.49), 'fire_crackle__186374': (1.4, 6.0),
    'fire_crackle__462111': (0.21, 7.2), 'fire_whoosh__145729': (0.62, 6.5), 'fire_whoosh__171255': (0.02, 1.6),
    'fire_whoosh__242721': (3.0, 5.4), 'fire_whoosh__260554': (0.01, 3.8), 'fire_whoosh__260555': (0.05, 4.8),
    'fireball__267887': (0.01, 1.18), 'fireball__431174': (0.0, 1.08), 'fireball__539972': (0.0, 0.76),
    'page__457767': (0.0, 0.71), 'reverse__23127': (0.0, 1.9), 'rope__540266': (0.01, 0.88),
    'rope__664929': (0.17, 5.2), 'sheath__449552': (0.0, 1.4), 'squish__411671': (0.08, 0.3),
    'squish__495118': (0.06, 0.6), 'stab__395373': (0.19, 1.6), 'stab__649982': (0.13, 0.86),
    'stick__346373': (0.1, 0.23), 'stick__352719': (0.05, 0.5), 'stick__59988': (0.02, 0.26),
    'stick__60013': (0.02, 0.41), 'stick__72189': (0.06, 0.72), 'stick__72190': (0.01, 0.66),
    'stick__72191': (0.03, 0.39), 'swing__507466': (0.2, 0.72), 'swing__60024': (0.0, 0.56),
    'taiko__486140': (0.0, 1.79), 'water_whoosh__699969': (0.01, 3.6), 'whoosh_heavy__234547': (0.21, 2.3),
    'whoosh_heavy__475135': (0.06, 1.05), 'whoosh_heavy__485279': (0.04, 0.52), 'wire__337668': (2.3, 3.0),
}


def R(key, t, length=None, gain=0.0, cents=0, filt=None, env=None, skip=0.0, reverse=False):
    """A recording starting at its onset (+skip), cut to what the file still holds."""
    onset, total = REC[key]
    have = max(0.05, (total - skip) / speed(cents))
    length = have if length is None else min(length, have)
    offset = 0.0 if reverse else onset + skip
    if env is None:
        env = clip(length, 0.003, min(0.12, length * 0.4))
    return rec(K, key, round(t, 4), round(length, 4), offset=round(offset, 3), cents=cents, gain=gain,
               filt=filt, env=env, reverse=reverse)


def trem(layer, rate, depth):
    layer['tremolo'] = {'rate_hz': rate, 'depth': depth}
    return layer


def swl(length, top=0.6):
    return swell(length, top)


def breath(t=0.0, gain=-16.0, v=0):
    """The quiet intake of Total Concentration."""
    key = ['breath__65620', 'breath__65621'][v % 2]
    return [R(key, t, 0.32, gain=gain, filt=hp(500.0))]


def rng(*seed):
    return random.Random('|'.join(map(str, seed)))


def semi(base, st):
    return round(base * 2 ** (st / 12.0), 2)


PENTA = [0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24]


# --------------------------------------------------------------------------- element materials

class Element:
    """One breathing's sound material. Every method returns a list of layers placed at time t."""

    def gather(self, t, slot): raise NotImplementedError
    def slash(self, t): raise NotImplementedError
    def move(self, t): raise NotImplementedError
    def impact(self, t): raise NotImplementedError
    def finisher(self, t): raise NotImplementedError
    def flight(self, t, d): raise NotImplementedError
    def field(self, t, d): return self.flight(t, d)
    def lift(self, t): return [whoosh(t, 0.45, 300.0, 2600.0, gain=2.0)] + self.move(t)
    def spin(self, t, d):
        out = []
        for i in range(max(2, int(d / 0.16))):
            out.append(whoosh(t + i * 0.16, 0.2, 350.0 + 90 * (i % 3), 1900.0, gain=-2.0))
        return out + self.flight(t, d)
    def quake(self, t): return [rumble(t, 140.0, 0.9, gain=-6.0), thump(t, 95.0, 36.0, 0.35, gain=-6.0)]
    def ward(self, t, d): return self.field(t, d)
    def accent(self, t, slot): return []
    def tick(self, t, i): return self.slash_accent(t, i)
    def slash_accent(self, t, i): return []
    def rise(self, t, d): return [R('reverse__23127', t, d, gain=-8.0, env=swl(d, 0.92), filt=hp(200.0))]


class Thunder(Element):
    def zap(self, t, gain=0.0, top=3400.0, length=0.11):
        return [fm(t, length, [[0, top], [length, 380]], ratio=1.41, index=[[0, 7.0], [length, 1.0]],
                   env=decay(length, 0.001), gain=gain - 4.0),
                crack(t, gain=gain - 2.0, cutoff=6000.0)]

    def crackle(self, t, d, gain=0.0, density=22, seed=0):
        r = rng('crackle', t, d, seed)
        out = []
        for i in range(max(3, int(d * density))):
            at = t + r.random() * d
            out.append(noise(at, 0.006 + r.random() * 0.02, 'white', env=decay(0.02, 0.0005),
                             filt=hp(2200.0 + r.random() * 4200.0), gain=gain - 6.0 - r.random() * 10.0))
        buzz = tone(t, d, [[0, 118], [d, 132]], wave='saw', env=swl(d, 0.3), gain=gain - 17.0, filt=bp(1700.0, 0.8))
        out.append(trem(buzz, 97.0, 0.95))
        return out

    def clap(self, t, gain=0.0, long=1.3):
        return [crack(t, gain=gain, cutoff=5500.0, length=0.012),
                noise(t, 0.16, 'white', env=decay(0.16, 0.001), filt=hp(1700.0), gain=gain),
                noise(t + 0.012, 0.5, 'pink', env=decay(0.5, 0.004), filt=bp(850.0, 0.7), gain=gain + 8.0),
                rumble(t + 0.02, 170.0, long, gain=gain - 3.0),
                R('boom__201571', t, long, gain=gain - 6.0),
                thump(t, 130.0, 38.0, 0.35, gain=gain - 3.0)]

    def chin(self, t, gain=-14.0):
        return [modal(t, 0.35, 2350.0, 420.0, modes=5, hardness=0.95, gain=gain, detune=9.0),
                R('click__676457', t, 0.1, gain=gain)]

    def gather(self, t, slot):
        return self.chin(t) + self.crackle(t + 0.03, 0.32, gain=-5.0, density=18, seed=slot)

    def slash(self, t):
        return [R('swing__507466', t, 0.22, gain=-2.0, filt=hp(500.0), skip=0.03)] + self.zap(t + 0.02, -2.0, 4200.0) + \
            self.crackle(t + 0.04, 0.16, gain=-6.0, density=30)

    def move(self, t):
        return [fm(t, 0.1, [[0, 420], [0.1, 3600]], ratio=2.02, index=4.0, env=swl(0.1, 0.8), gain=-9.0),
                crack(t + 0.085, gain=-2.0, cutoff=5000.0),
                R('whoosh_heavy__485279', t, 0.22, gain=-4.0, cents=500)] + self.crackle(t + 0.09, 0.18, -7.0, 26)

    def impact(self, t):
        return [crack(t, gain=0.0, cutoff=5200.0, length=0.012),
                noise(t, 0.11, 'white', env=decay(0.11, 0.001), filt=hp(2000.0), gain=-1.0),
                thump(t, 120.0, 44.0, 0.28, gain=-3.0),
                R('boom__201571', t + 0.01, 0.55, gain=-10.0)] + self.zap(t + 0.015, -4.0, 2600.0, 0.14) + \
            self.crackle(t + 0.05, 0.32, gain=-4.0, density=24)

    def finisher(self, t):
        return self.clap(t, 0.0, 2.0) + self.clap(t + 0.19, -5.0, 1.5) + self.zap(t, 0.0, 5200.0, 0.2) + \
            [R('fire_whoosh__145729', t + 0.03, 1.5, gain=-6.0, cents=-300, filt=hp(90.0))] + \
            self.crackle(t + 0.1, 1.5, gain=-3.0, density=28)

    def flight(self, t, d):
        return self.crackle(t, d, gain=-4.0, density=30) + \
            [fm(t, d, [[0, 900], [d, 300]], ratio=1.414, index=3.0, env=decay(d, 0.004), gain=-14.0)]

    def lift(self, t):
        return [fm(t, 0.4, [[0, 180], [0.4, 1900]], ratio=1.5, index=3.0, env=swl(0.4, 0.8), gain=-11.0),
                whoosh(t, 0.45, 300.0, 3200.0, gain=2.0)] + self.crackle(t, 0.45, -3.0, 24)

    def quake(self, t):
        return self.clap(t, -7.0, 1.1)

    def accent(self, t, slot):
        return self.zap(t, -8.0, 2400.0 + slot * 220.0, 0.16) + [rumble(t, 150.0, 0.7, gain=-12.0)]

    def slash_accent(self, t, i):
        return self.zap(t, -13.0, 2600.0 + (i % 4) * 500.0, 0.07)

    def rise(self, t, d):
        hum = tone(t, d, [[0, 52], [d, 210]], wave='saw', env=swl(d, 0.92), gain=-8.0, filt=lp(1400.0))
        return [trem(hum, 64.0, 0.7), R('reverse__23127', t, d, gain=-9.0, env=swl(d, 0.95), filt=hp(900.0))] + \
            self.crackle(t + d * 0.35, d * 0.65, -2.0, 34) + self.chin(t + d - 0.05, -8.0)


class Wind(Element):
    def gust(self, t, d, gain=0.0, band=420.0, whistle=0.0, top=0.45):
        w = wind(t, d, band_hz=band, turbulence=0.55, gust_hz=1.8, env=swl(d, top), gain=gain - 2.0)
        if whistle:
            w['source'].update({'whistle_hz': whistle, 'whistle_db': -10.0, 'whistle_q': 24.0})
        return [w]

    def shear(self, t, gain=0.0, length=0.13):
        return [noise(t, length, 'white', env=swl(length, 0.25), filt=bp([[0, 2600], [length, 7600]], 1.4),
                      gain=gain + 3.0),
                whoosh(t, length + 0.05, 1200.0, 6200.0, gain=gain + 2.0, q=2.4)]

    def gather(self, t, slot):
        return self.gust(t, 0.5, -4.0, 300.0, whistle=900.0 + slot * 45.0, top=0.85)

    def slash(self, t):
        return [R('swing__60024', t, 0.32, gain=-2.0, cents=200, filt=hp(350.0))] + self.shear(t + 0.04, -1.0) + \
            self.gust(t, 0.3, -9.0, 700.0)

    def move(self, t):
        return [R('whoosh_heavy__485279', t, 0.28, gain=0.0, cents=200)] + self.gust(t, 0.32, -5.0, 520.0, top=0.35)

    def impact(self, t):
        return self.shear(t, 1.0, 0.07) + self.shear(t + 0.055, -2.0, 0.08) + self.shear(t + 0.12, -5.0, 0.11) + \
            [R('body_fall__447922', t, 0.3, gain=-7.0, filt=lp(3500.0)), thump(t, 105.0, 48.0, 0.18, gain=-6.0)] + \
            self.gust(t + 0.01, 0.42, -5.0, 380.0, top=0.12)

    def finisher(self, t):
        out = self.gust(t, 2.3, 2.0, 330.0, whistle=760.0, top=0.12) + \
            [R('whoosh_heavy__234547', t, 1.8, gain=-2.0), R('boom__201571', t, 1.4, gain=-9.0),
             thump(t, 90.0, 30.0, 0.6, gain=-3.0)]
        for i in range(6):
            out += self.shear(t + i * 0.085, -2.0 - i, 0.12)
        return out

    def flight(self, t, d):
        return self.gust(t, d, 0.0, 480.0, whistle=1300.0, top=0.25) + self.shear(t, -6.0, 0.16)

    def field(self, t, d):
        return [trem(g, 6.5, 0.55) for g in self.gust(t, d, -2.0, 360.0, whistle=820.0, top=0.4)]

    def lift(self, t):
        return [whoosh(t, 0.6, 300.0, 4200.0, gain=6.0, q=1.1, peak=0.7)] + self.gust(t, 0.7, -3.0, 500.0, 1100.0, 0.75)

    def accent(self, t, slot):
        return self.shear(t, -5.0, 0.2) + [R('whoosh_heavy__475135', t, 0.6, gain=-8.0, cents=slot * 40 - 200)]

    def slash_accent(self, t, i):
        return self.shear(t, -14.0, 0.08)

    def rise(self, t, d):
        return self.gust(t, d, 1.0, 260.0, whistle=1050.0, top=0.95) + \
            [R('reverse__23127', t, d, gain=-8.0, env=swl(d, 0.95), cents=-200)]


class Stone(Element):
    def chain(self, t, n=7, gain=0.0, span=0.22, seed=0):
        r = rng('chain', t, n, seed)
        out = []
        for i in range(n):
            at = t + span * i / n + r.random() * 0.018
            out.append(modal(at, 0.11, 1700.0 + r.random() * 2300.0, 130.0, modes=4, hardness=0.92,
                             gain=gain - 6.0 - r.random() * 6.0, detune=40.0))
        out.append(R('clash__275159', t, 0.14, gain=gain - 11.0, filt=hp(900.0)))
        return out

    def rock(self, t, gain=0.0, hz=128.0):
        return [crack(t, gain=gain - 2.0, cutoff=1900.0, length=0.014),
                modal(t, 0.3, hz, 7.0, modes=8, hardness=0.88, gain=gain + 3.0, detune=45.0,
                      ratios=[1.0, 1.47, 2.09, 2.56, 3.39, 4.17, 5.43, 6.8]),
                noise(t, 0.2, 'brown', env=decay(0.2, 0.002), filt=lp(900.0), gain=gain + 4.0),
                noise(t, 0.09, 'pink', env=decay(0.09, 0.001), filt=bp(1500.0, 0.8), gain=gain + 13.0),
                noise(t, 0.05, 'white', env=decay(0.05, 0.001), filt=bp(3200.0, 0.9), gain=gain + 6.0)]

    def debris(self, t, d, gain=0.0, n=14, seed=0):
        r = rng('debris', t, n, seed)
        out = []
        for i in range(n):
            at = t + d * (r.random() ** 1.6)
            out.append(modal(at, 0.09, 260.0 + r.random() * 900.0, 5.0, modes=4, hardness=0.6,
                             gain=gain - 5.0 - r.random() * 9.0, detune=60.0, ratios=[1.0, 1.52, 2.31, 3.4]))
        return out

    def gather(self, t, slot):
        return self.chain(t, 8, -2.0, 0.34, slot) + \
            [noise(t, 0.45, 'brown', env=swl(0.45, 0.85), filt=lp(300.0), gain=-1.0)]

    def slash(self, t):
        return [R('whoosh_heavy__475135', t, 0.45, gain=0.0, cents=-250),
                noise(t, 0.3, 'brown', env=swl(0.3, 0.55), filt=lp(520.0), gain=-2.0),
                whoosh(t, 0.36, 380.0, 1900.0, gain=3.0, q=1.2)] + self.chain(t + 0.03, 4, -3.0, 0.2)

    def move(self, t):
        return [thump(t, 95.0, 40.0, 0.2, gain=-8.0), whoosh(t, 0.26, 350.0, 1500.0, gain=2.0), R('whoosh_heavy__475135', t, 0.3, gain=-7.0, cents=-300)] + \
            self.debris(t + 0.03, 0.22, -2.0, 7)

    def impact(self, t):
        return self.rock(t, 0.0) + [thump(t, 88.0, 31.0, 0.42, gain=-4.0), R('boom__201571', t, 0.65, gain=-13.0, cents=-300)] + \
            self.debris(t + 0.05, 0.4, -1.0, 12)

    def finisher(self, t):
        return self.rock(t, 0.0, 92.0) + self.rock(t + 0.12, -3.0, 140.0) + self.rock(t + 0.27, -7.0, 108.0) + \
            [thump(t, 76.0, 24.0, 1.0, gain=0.0), rumble(t, 130.0, 2.3, gain=-1.0),
             R('boom__201571', t, 2.2, gain=-4.0, cents=-400), R('explosion__47252', t, 1.4, gain=-9.0, cents=-500)] + \
            self.debris(t + 0.1, 1.5, 2.0, 40) + self.chain(t + 0.05, 10, -4.0, 0.5)

    def flight(self, t, d):
        roll = noise(t, d, 'brown', env=swl(d, 0.3), filt=lp(600.0), gain=3.0)
        return [trem(roll, 11.0, 0.7)] + self.debris(t, d, -4.0, int(d * 18)) + self.chain(t, 5, -6.0, min(d, 0.4))

    def field(self, t, d):
        return [noise(t, d, 'brown', env=swl(d, 0.35), filt=lp(420.0), gain=1.0)] + self.debris(t, d, -5.0, int(d * 10))

    def spin(self, t, d):
        out = []
        for i in range(max(2, int(d / 0.22))):
            out.append(R('whoosh_heavy__475135', t + i * 0.22, 0.3, gain=-6.0, cents=-200 + 120 * (i % 3)))
            out += self.chain(t + i * 0.22 + 0.04, 3, -6.0, 0.12, i)
        return out

    def lift(self, t):
        return [whoosh(t, 0.5, 140.0, 900.0, gain=6.0, q=1.0)] + self.chain(t, 9, -3.0, 0.45)

    def quake(self, t):
        return self.rock(t, -5.0, 96.0) + [rumble(t, 120.0, 1.2, gain=-4.0)] + self.debris(t + 0.05, 0.7, -4.0, 16)

    def accent(self, t, slot):
        return self.chain(t, 6, -5.0, 0.18, slot) + [thump(t, 80.0 - slot, 32.0, 0.4, gain=-7.0)]

    def slash_accent(self, t, i):
        return self.chain(t, 3, -9.0, 0.07, i)

    def rise(self, t, d):
        low = noise(t, d, 'brown', env=swl(d, 0.95), filt=lp([[0, 160], [d, 700]]), gain=4.0)
        out = [trem(low, 13.0, 0.5), R('rope__664929', t, d, gain=-11.0, cents=-700)]
        for i in range(int(d / 0.14)):
            out += self.chain(t + i * 0.14, 3, -12.0 + 9.0 * i * 0.14 / d, 0.1, i)
        return out


class Mist(Element):
    def haze(self, t, d, gain=0.0, hi=2600.0, lo=700.0, top=0.45):
        return [noise(t, d, 'pink', env=swl(d, top), filt=lp([[0, hi], [d, lo]]), gain=gain - 2.0),
                noise(t, d, 'white', env=swl(d, top), filt=bp([[0, hi * 2.2], [d, hi]], 0.7), gain=gain - 14.0)]

    def shimmer(self, t, d, gain=0.0, base=1760.0):
        a = tone(t, d, base, env=swl(d, 0.35), gain=gain - 24.0, vibrato={'rate_hz': 4.5, 'depth_cents': 30})
        b = tone(t, d, base * 1.498, env=swl(d, 0.5), gain=gain - 29.0, vibrato={'rate_hz': 3.2, 'depth_cents': 40})
        return [a, b]

    def hush(self, t, d, gain=0.0):
        return [R('reverse__23127', t, d, gain=gain - 9.0, env=swl(d, 0.9), filt=bp(3200.0, 0.6))]

    def gather(self, t, slot):
        return self.hush(t, 0.45, 0.0) + self.haze(t, 0.55, -5.0, top=0.8) + \
            self.shimmer(t + 0.1, 0.5, -2.0, semi(1320.0, PENTA[slot % 11] / 2))

    def slash(self, t):
        return [R('cloth__496188', t, 0.3, gain=-5.0, cents=200, filt=lp(5200.0)),
                R('swing__60024', t, 0.3, gain=-8.0, cents=300, filt=lp(4200.0))] + self.haze(t, 0.36, -3.0, 4200.0, 900.0, 0.22)

    def move(self, t):
        return self.hush(t, 0.2, 2.0) + self.haze(t + 0.12, 0.3, -4.0, 1800.0, 500.0, 0.15)

    def impact(self, t):
        return [R('body_fall__321810', t, 0.3, gain=-4.0, filt=lp(1700.0), skip=0.02), thump(t, 92.0, 46.0, 0.2, gain=-6.0),
                noise(t, 0.5, 'pink', env=decay(0.5, 0.012), filt=bp([[0, 2200], [0.5, 600]], 0.8), gain=5.0)] + \
            self.shimmer(t + 0.02, 0.55, -3.0, 2093.0)

    def finisher(self, t):
        return self.haze(t, 2.4, 3.0, 3200.0, 320.0, 0.1) + \
            [thump(t, 80.0, 30.0, 0.8, gain=-3.0), R('boom__201571', t, 1.8, gain=-10.0, filt=lp(900.0)),
             R('bowl__271370', t, 2.6, gain=-11.0, cents=-200)] + \
            self.shimmer(t + 0.05, 2.0, 2.0, 1174.7) + self.shimmer(t + 0.2, 1.8, -2.0, 1760.0)

    def flight(self, t, d):
        return self.haze(t, d, -1.0, 3400.0, 800.0, 0.3) + self.shimmer(t, d, -4.0, 1568.0)

    def field(self, t, d):
        return [trem(l, 0.9, 0.6) for l in self.haze(t, d, -2.0, 1500.0, 900.0, 0.45)] + self.shimmer(t, d, -3.0, 1318.5)

    def accent(self, t, slot):
        return self.shimmer(t, 0.7, 0.0, semi(880.0, PENTA[slot % 11])) + self.hush(max(0.0, t - 0.25), 0.28, -2.0)

    def slash_accent(self, t, i):
        return self.haze(t, 0.18, -11.0, 5000.0, 1400.0, 0.2)

    def rise(self, t, d):
        return self.hush(t, d, 3.0) + self.haze(t, d, -2.0, 900.0, 3800.0, 0.95) + self.shimmer(t, d, 0.0, 987.8)


class Serpent(Element):
    def hiss(self, t, d, gain=0.0, hz=6400.0, top=0.45, flutter=19.0):
        n = noise(t, d, 'white', env=swl(d, top), filt=bp([[0, hz * 0.8], [d, hz * 1.15]], 1.5), gain=gain - 2.0)
        return [trem(n, flutter, 0.45)]

    def rattle(self, t, d, gain=0.0):
        n = noise(t, d, 'white', env=swl(d, 0.55), filt=bp(3600.0, 2.2), gain=gain + 1.0)
        return [trem(n, 41.0, 1.0)]

    def whip(self, t, gain=0.0, v=0):
        key = ['stick__72189', 'stick__72190', 'stick__72191'][v % 3]
        return [R(key, t, 0.36, gain=gain, filt=hp(280.0))]

    def coil(self, t, d, gain=0.0, base=330.0):
        w = fm(t, d, [[0, base], [d * 0.5, base * 1.7], [d, base * 0.8]], ratio=2.01, index=1.6, env=swl(d, 0.4),
               gain=gain - 17.0)
        w['vibrato'] = {'rate_hz': 8.5, 'depth_cents': 180}
        return [w]

    def gather(self, t, slot):
        return self.rattle(t, 0.3, -6.0) + self.hiss(t + 0.1, 0.45, -4.0, 5600.0, 0.75) + self.coil(t, 0.45, -2.0, 220.0 + slot * 14)

    def slash(self, t):
        return self.whip(t, -1.0) + self.hiss(t + 0.03, 0.24, -4.0, 6800.0, 0.2) + self.coil(t, 0.26, -3.0, 520.0)

    def move(self, t):
        return [R('rope__664929', t, 0.28, gain=-6.0, cents=400, skip=1.9), R('stick__60013', t, 0.26, gain=-5.0)] + \
            self.hiss(t, 0.28, -5.0, 5200.0, 0.4, 26.0)

    def impact(self, t):
        return [crack(t, gain=-3.0, cutoff=3600.0), R('click__676457', t, 0.1, gain=-4.0, cents=-300),
                R('squish__411671', t, 0.26, gain=-5.0), thump(t, 110.0, 52.0, 0.17, gain=-5.0),
                R('rope__540266', t + 0.01, 0.35, gain=-7.0)] + self.hiss(t + 0.02, 0.38, -3.0, 7200.0, 0.15)

    def finisher(self, t):
        out = self.hiss(t, 2.1, 3.0, 4800.0, 0.1, 23.0) + self.rattle(t + 0.1, 1.2, -3.0) + \
            [R('fire_whoosh__145729', t, 1.7, gain=-5.0, cents=500, filt=hp(220.0)),
             R('boom__201571', t, 1.3, gain=-8.0), thump(t, 100.0, 34.0, 0.55, gain=-3.0)]
        for i in range(3):
            out += self.whip(t + i * 0.09, -2.0, i)
        return out

    def flight(self, t, d):
        return self.hiss(t, d, -1.0, 6000.0, 0.3) + self.coil(t, d, 0.0, 300.0)

    def field(self, t, d):
        return self.hiss(t, d, -5.0, 5400.0, 0.5, 9.0) + self.rattle(t, d, -9.0) + self.coil(t, d, -4.0, 180.0)

    def spin(self, t, d):
        out = self.coil(t, d, 1.0, 380.0)
        for i in range(max(2, int(d / 0.17))):
            out += self.whip(t + i * 0.17, -8.0, i)
        return out

    def accent(self, t, slot):
        return self.whip(t, -4.0, slot) + self.hiss(t, 0.5, -6.0, 5600.0 + slot * 220.0, 0.2)

    def slash_accent(self, t, i):
        return self.hiss(t, 0.09, -10.0, 6200.0 + (i % 3) * 900.0, 0.3)

    def rise(self, t, d):
        return self.rattle(t, d, -1.0) + self.hiss(t, d, 0.0, 4200.0, 0.95, 31.0) + self.coil(t, d, 2.0, 130.0) + \
            [R('reverse__23127', t, d, gain=-11.0, env=swl(d, 0.95))]


class Sound(Element):
    def bomb(self, t, gain=0.0, long=1.0, cents=0):
        return [crack(t, gain=gain - 1.0, cutoff=3400.0, length=0.012),
                R('fireball__431174', t, long, gain=gain - 3.0, cents=cents),
                R('explosion__47252', t, long, gain=gain - 8.0, cents=cents),
                thump(t, 118.0, 36.0, 0.4, gain=gain - 2.0)]

    def drum(self, t, gain=0.0, cents=0, length=0.6):
        return [R('taiko__486140', t, length, gain=gain - 2.0, cents=cents)]

    def cleaver(self, t, gain=0.0, v=0):
        r = rng('cleaver', t, v)
        out = [R(['clash__326868', 'clash__275159'][v % 2], t, 0.3, gain=gain - 8.0)]
        for i in range(4):
            out.append(modal(t + 0.02 + i * 0.028, 0.1, 1500.0 + r.random() * 1800.0, 150.0, modes=4, hardness=0.95,
                             gain=gain - 18.0, detune=30.0))
        return out

    def ring(self, t, hz, d, gain=0.0):
        return [tone(t, d, hz, env=decay(d, 0.003), gain=gain - 19.0),
                modal(t, d, hz * 2.02, 210.0, modes=4, hardness=0.8, gain=gain - 17.0, detune=12.0)]

    def gather(self, t, slot):
        return self.drum(t, -4.0, 200, 0.22) + self.drum(t + 0.17, -1.0, slot * 40 - 100, 0.35) + self.cleaver(t + 0.05, -2.0, slot)

    def slash(self, t):
        return [R('whoosh_heavy__485279', t, 0.26, gain=-1.0, cents=150)] + self.cleaver(t + 0.05, 1.0) + \
            [R('fireball__539972', t + 0.08, 0.24, gain=-11.0, cents=500)]

    def move(self, t):
        return self.drum(t, -6.0, 500, 0.18) + [R('whoosh_heavy__485279', t, 0.28, gain=-3.0, cents=350)]

    def impact(self, t):
        return self.bomb(t, 0.0, 0.7, 150) + self.drum(t, -5.0, 100, 0.4) + self.ring(t + 0.02, 932.0, 0.45, -2.0)

    def finisher(self, t):
        return self.bomb(t, 1.0, 1.1, -250) + self.bomb(t + 0.14, -3.0, 1.0, 100) + self.bomb(t + 0.33, -6.0, 0.9, -80) + \
            self.drum(t, 2.0, -500, 1.7) + [rumble(t, 150.0, 2.0, gain=-3.0), R('boom__201571', t, 2.0, gain=-5.0, cents=-200)] + \
            self.ring(t + 0.02, 466.0, 1.8, 2.0) + self.ring(t + 0.02, 698.5, 1.5, -2.0)

    def flight(self, t, d):
        out = [R('fireball__267887', t, d, gain=-8.0, cents=300)]
        for i in range(int(d / 0.12)):
            out.append(noise(t + i * 0.12, 0.03, 'white', env=decay(0.03, 0.001), filt=bp(2400.0 + 300 * (i % 3), 1.4),
                             gain=-5.0))
        return out

    def field(self, t, d):
        out = []
        for i in range(max(2, int(d / 0.2))):
            out += self.drum(t + i * 0.2, -9.0 if i % 2 else -5.0, 300 if i % 2 else -100, 0.18)
        return out

    def spin(self, t, d):
        out = []
        for i in range(max(2, int(d / 0.15))):
            out.append(whoosh(t + i * 0.15, 0.17, 450.0, 2400.0, gain=-2.0))
            out += self.cleaver(t + i * 0.15 + 0.03, -9.0, i)
        return out

    def quake(self, t):
        return self.bomb(t, -6.0, 0.8, -300) + [rumble(t, 140.0, 1.0, gain=-7.0)]

    def accent(self, t, slot):
        return self.drum(t, -3.0, PENTA[slot % 11] * 40 - 300, 0.5) + self.ring(t, semi(523.0, PENTA[slot % 11]), 0.5, -5.0)

    def slash_accent(self, t, i):
        return self.drum(t, -12.0, [400, 150, 600, 250][i % 4], 0.12)

    def rise(self, t, d):
        out = [R('reverse__23127', t, d, gain=-10.0, env=swl(d, 0.95))]
        at, gap, i = 0.0, 0.24, 0
        while at < d - 0.04:
            out += self.drum(t + at, -13.0 + 10.0 * at / d, int(400 * at / d) - 200, min(0.16, gap))
            at += gap
            gap = max(0.055, gap * 0.82)
            i += 1
        return out


class Insect(Element):
    def wing(self, t, d, gain=0.0, hz=186.0, top=0.5):
        buzz = tone(t, d, [[0, hz], [d * 0.5, hz * 1.09], [d, hz * 0.96]], wave='saw', env=swl(d, top),
                    gain=gain - 13.0, filt=bp(1300.0, 0.6))
        flap = noise(t, d, 'white', env=swl(d, top), filt=bp(5200.0, 0.7), gain=gain - 11.0)
        return [trem(buzz, 44.0, 0.8), trem(flap, 27.0, 1.0)]

    def needle(self, t, gain=0.0, hz=5200.0):
        return [fm(t, 0.07, [[0, hz], [0.07, hz * 1.7]], ratio=2.7, index=1.2, env=swl(0.07, 0.75), gain=gain - 13.0),
                R('stick__59988', t, 0.14, gain=gain - 3.0, cents=900, filt=hp(900.0)),
                whoosh(t, 0.12, 900.0, 3600.0, gain=gain - 2.0, q=1.6),
                modal(t + 0.065, 0.14, hz * 0.62, 110.0, modes=4, hardness=0.97, gain=gain - 13.0, detune=8.0)]

    def drop(self, t, gain=0.0, cents=300):
        return [R('drip__174718', t, 0.2, gain=gain - 4.0, cents=cents)]

    def gather(self, t, slot):
        return self.wing(t, 0.5, -1.0, 170.0 + slot * 6, 0.8) + \
            [modal(t + 0.32, 0.3, semi(2093.0, PENTA[slot % 11] / 2), 140.0, modes=4, hardness=0.9, gain=-14.0)]

    def slash(self, t):
        return self.needle(t, 0.0) + self.wing(t + 0.01, 0.2, -6.0, 215.0, 0.3)

    def move(self, t):
        return self.wing(t, 0.26, 1.0, 240.0, 0.45) + [R('stick__346373', t, 0.2, gain=-5.0, cents=600, filt=hp(900.0))]

    def impact(self, t):
        return [crack(t, gain=-5.0, cutoff=6000.0), R('stab__649982', t, 0.26, gain=-3.0, cents=400, skip=0.1),
                thump(t, 130.0, 70.0, 0.11, gain=-8.0),
                modal(t, 0.3, 3320.0, 150.0, modes=4, hardness=0.98, gain=-12.0, detune=11.0)] + \
            self.drop(t + 0.07, -1.0, 200) + self.drop(t + 0.17, -7.0, 600)

    def finisher(self, t):
        out = self.wing(t, 2.0, 3.0, 158.0, 0.18) + self.wing(t + 0.05, 1.7, -2.0, 232.0, 0.3) + \
            [R('boom__201571', t, 1.2, gain=-11.0), thump(t, 110.0, 42.0, 0.45, gain=-4.0),
             R('bowl__271370', t + 0.05, 2.0, gain=-12.0, cents=500)]
        for i in range(10):
            out += self.needle(t + i * 0.052, -4.0 - i * 0.7, 4300.0 + (i % 4) * 700.0)
        for i in range(5):
            out += self.drop(t + 0.5 + i * 0.19, -8.0, 100 + 200 * (i % 3))
        return out

    def flight(self, t, d):
        return self.wing(t, d, 0.0, 205.0, 0.35) + self.needle(t, -7.0)

    def field(self, t, d):
        out = self.wing(t, d, -3.0, 150.0, 0.5)
        for i in range(int(d / 0.3)):
            out += self.drop(t + 0.12 + i * 0.3, -9.0, 150 + 250 * (i % 3))
        return out

    def accent(self, t, slot):
        return self.needle(t, -4.0, 4200.0 + slot * 160.0) + self.drop(t + 0.1, -5.0) + \
            [modal(t, 0.4, semi(1568.0, PENTA[slot % 11] / 2), 140.0, modes=4, hardness=0.9, gain=-13.0)]

    def slash_accent(self, t, i):
        return self.needle(t, -12.0, 4600.0 + (i % 5) * 450.0)

    def rise(self, t, d):
        return self.wing(t, d, 3.0, 130.0, 0.95) + self.wing(t + d * 0.3, d * 0.7, 0.0, 205.0, 0.95) + \
            [R('reverse__23127', t, d, gain=-12.0, env=swl(d, 0.95), cents=500)]


class Flower(Element):
    def chime(self, t, hz, gain=0.0, d=0.7):
        return [modal(t, d, hz, 150.0, modes=4, hardness=0.78, gain=gain - 12.0, detune=7.0),
                tone(t, d * 0.8, hz * 2.0, env=decay(d * 0.8, 0.004), gain=gain - 28.0)]

    def petals(self, t, d, gain=0.0, n=14, seed=0):
        r = rng('petals', t, n, seed)
        out = [R('cloth__494797', t, 0.26, gain=gain - 12.0, cents=600, filt=hp(1500.0))]
        for i in range(n):
            out.append(noise(t + d * r.random(), 0.022 + 0.03 * r.random(), 'pink', env=swl(0.05, 0.3),
                             filt=bp(2600.0 + 4200.0 * r.random(), 1.8), gain=gain - 2.0 - 8.0 * r.random()))
        return out

    def silk(self, t, gain=0.0):
        return [R('cloth__496188', t, 0.3, gain=gain - 3.0, cents=500, filt=hp(700.0)),
                whoosh(t, 0.3, 800.0, 3800.0, gain=gain - 1.0, q=1.8)]

    def bowl(self, t, d, gain=0.0, cents=0):
        return [R('bowl__271370', t, d, gain=gain - 8.0, cents=cents, filt=hp(220.0))]

    def gather(self, t, slot):
        base = semi(880.0, PENTA[slot % 11] / 2)
        return self.petals(t, 0.45, -3.0, 10, slot) + self.chime(t + 0.06, base, -4.0, 0.4) + \
            self.chime(t + 0.2, semi(base, 7), -1.0, 0.55)

    def slash(self, t):
        return self.silk(t, 0.0) + [R('swing__60024', t, 0.3, gain=-5.0, cents=400, filt=hp(500.0))] + \
            self.chime(t + 0.06, 1760.0, -5.0, 0.3) + self.petals(t + 0.05, 0.22, -7.0, 6)

    def move(self, t):
        return self.silk(t, -2.0) + self.petals(t, 0.28, -4.0, 9)

    def impact(self, t):
        return [thump(t, 110.0, 55.0, 0.17, gain=-6.0), R('body_fall__447922', t, 0.28, gain=-9.0, filt=lp(4200.0)),
                R('swing__507466', t, 0.18, gain=-9.0, cents=500, filt=hp(1400.0))] + self.bowl(t, 0.65, -1.0, 700) + \
            self.chime(t + 0.01, 1318.5, -1.0, 0.45) + self.petals(t + 0.03, 0.42, -2.0, 18)

    def finisher(self, t):
        out = self.bowl(t, 2.8, 2.0, 0) + self.petals(t, 1.8, 2.0, 70) + \
            [thump(t, 95.0, 34.0, 0.7, gain=-3.0), R('boom__201571', t, 1.4, gain=-11.0, filt=lp(1500.0))] + \
            self.silk(t, 1.0) + self.silk(t + 0.12, -3.0)
        for i, st in enumerate([0, 4, 7, 12, 16, 19, 24]):
            out += self.chime(t + 0.04 + i * 0.065, semi(659.3, st), 1.0 - i * 0.5, 1.5)
        return out

    def flight(self, t, d):
        return self.petals(t, d, 0.0, int(d * 36)) + [whoosh(t, d, 700.0, 2900.0, gain=-3.0, q=1.5)]

    def field(self, t, d):
        out = self.petals(t, d, -4.0, int(d * 24))
        for i in range(int(d / 0.28)):
            out += self.chime(t + i * 0.28, semi(1046.5, PENTA[(i * 2) % 7]), -10.0, 0.45)
        return out

    def accent(self, t, slot):
        base = semi(659.3, PENTA[slot % 11])
        return self.chime(t, base, -1.0, 0.8) + self.chime(t + 0.075, semi(base, 7), -4.0, 0.7) + self.petals(t, 0.35, -4.0, 12, slot)

    def slash_accent(self, t, i):
        return self.chime(t, semi(1174.7, PENTA[i % 6]), -12.0, 0.22)

    def rise(self, t, d):
        out = self.petals(t, d, 0.0, int(d * 30)) + [R('reverse__23127', t, d, gain=-10.0, env=swl(d, 0.95), cents=300)]
        for i in range(int(d / 0.13)):
            out += self.chime(t + i * 0.13, semi(523.0, PENTA[i % 11]), -11.0, 0.3)
        return out


class Love(Element):
    def whipcrack(self, t, gain=0.0, v=0):
        key = ['stick__72190', 'stick__72189', 'stick__72191'][v % 3]
        return [R(key, t, 0.34, gain=gain - 1.0, cents=200, filt=hp(400.0)),
                R('wire__337668', t, 0.22, gain=gain - 9.0, cents=500, skip=0.12, filt=hp(700.0)),
                crack(t + 0.055, gain=gain - 4.0, cutoff=5500.0, length=0.005)]

    def ribbon(self, t, d, gain=0.0, base=1180.0):
        w = fm(t, d, [[0, base], [d * 0.35, base * 1.33], [d * 0.7, base * 0.88], [d, base * 1.12]], ratio=2.0,
               index=0.8, env=swl(d, 0.35), gain=gain - 18.0)
        w['vibrato'] = {'rate_hz': 10.0, 'depth_cents': 120}
        return [w]

    def bell(self, t, d, gain=0.0, cents=0):
        return [R('bell__148849', t, d, gain=gain - 10.0, cents=cents, filt=hp(700.0))]

    def gather(self, t, slot):
        return self.ribbon(t, 0.45, 0.0, 880.0 + slot * 40.0) + self.bell(t + 0.24, 0.4, -2.0, PENTA[slot % 11] * 50 - 200) + \
            [R('rope__664929', t, 0.34, gain=-13.0, cents=900, skip=1.9)]

    def slash(self, t):
        return self.whipcrack(t, 0.0) + self.ribbon(t + 0.01, 0.3, 0.0, 1400.0)

    def move(self, t):
        return [R('stick__60013', t, 0.28, gain=-3.0, cents=350)] + self.ribbon(t, 0.28, -2.0, 1050.0)

    def impact(self, t):
        return self.whipcrack(t, 0.0, 1) + [thump(t + 0.02, 118.0, 52.0, 0.2, gain=-4.0),
                                             R('stab__395373', t, 0.24, gain=-8.0, cents=200)] + \
            self.bell(t + 0.03, 0.5, -1.0, 400) + self.ribbon(t + 0.04, 0.34, -4.0, 1760.0)

    def finisher(self, t):
        out = [thump(t, 98.0, 32.0, 0.7, gain=-2.0), R('boom__201571', t, 1.7, gain=-7.0),
               R('wire__337668', t, 1.6, gain=-9.0, cents=-100)] + self.bell(t + 0.05, 2.2, 2.0, -500) + \
            self.bell(t + 0.2, 2.0, -1.0, 200) + self.ribbon(t, 1.6, 2.0, 740.0) + self.ribbon(t + 0.06, 1.4, -1.0, 1108.7)
        for i in range(7):
            out += self.whipcrack(t + i * 0.072, -2.0 - i * 0.7, i)
        return out

    def flight(self, t, d):
        return self.ribbon(t, d, 1.0, 960.0) + [whoosh(t, d, 600.0, 2600.0, gain=-2.0, q=2.0)]

    def spin(self, t, d):
        out = self.ribbon(t, d, 0.0, 1040.0)
        for i in range(max(2, int(d / 0.14))):
            out += self.whipcrack(t + i * 0.14, -9.0, i)
        return out

    def field(self, t, d):
        out = self.ribbon(t, d, -3.0, 700.0)
        for i in range(int(d / 0.32)):
            out += self.bell(t + i * 0.32, 0.3, -9.0, PENTA[(i * 3) % 7] * 50)
        return out

    def accent(self, t, slot):
        return self.bell(t, 0.8, -2.0, PENTA[slot % 11] * 70 - 300) + self.whipcrack(t, -7.0, slot)

    def slash_accent(self, t, i):
        return [crack(t, gain=-11.0, cutoff=5200.0, length=0.005)] + self.ribbon(t, 0.1, -9.0, 1300.0 + 220.0 * (i % 4))

    def rise(self, t, d):
        return self.ribbon(t, d, 3.0, 523.0) + self.ribbon(t + d * 0.3, d * 0.7, 0.0, 784.0) + \
            [R('reverse__23127', t, d, gain=-10.0, env=swl(d, 0.95), cents=200), R('rope__664929', t, d, gain=-12.0, cents=500)]


class Beast(Element):
    def saw(self, t, d, gain=0.0, hz=92.0, top=0.35):
        body = tone(t, d, [[0, hz * 1.25], [d, hz]], wave='saw', env=swl(d, top), gain=gain - 13.0, filt=lp(2600.0))
        teeth = noise(t, d, 'white', env=swl(d, top), filt=bp(1900.0, 0.8), gain=gain - 1.0)
        return [trem(body, 68.0, 0.9), trem(teeth, 52.0, 1.0)]

    def roar(self, t, d, gain=0.0, cents=-300):
        return [R('fire_whoosh__145729', t, d, gain=gain - 4.0, cents=cents, filt=hp(80.0))]

    def rip(self, t, gain=0.0):
        return [R('stab__395373', t, 0.28, gain=gain - 2.0, cents=-100),
                R('page__457767', t, 0.22, gain=gain - 4.0, cents=-500, filt=hp(500.0))]

    def gather(self, t, slot):
        return self.roar(t, 0.42, -4.0, slot * 40 - 100) + [R('breath__151919', t, 0.4, gain=-9.0, cents=-700)] + \
            self.saw(t + 0.1, 0.3, -8.0, 74.0, 0.8)

    def slash(self, t):
        return [R('whoosh_heavy__485279', t, 0.24, gain=-2.0)] + self.rip(t + 0.02, -2.0) + self.rip(t + 0.075, -5.0) + \
            self.saw(t, 0.24, -6.0)

    def move(self, t):
        return [R('whoosh_heavy__475135', t, 0.3, gain=-1.0, cents=200), thump(t, 100.0, 55.0, 0.14, gain=-12.0), whoosh(t, 0.28, 500.0, 2600.0, gain=3.0),
                R('breath__65621', t, 0.2, gain=-13.0, cents=-900)] + \
            self.saw(t, 0.26, -5.0, 118.0, 0.4)

    def impact(self, t):
        return self.rip(t, 1.0) + self.rip(t + 0.048, -3.0) + \
            [thump(t, 104.0, 39.0, 0.3, gain=-1.0), R('squish__495118', t + 0.015, 0.3, gain=-7.0),
             crack(t, gain=-4.0, cutoff=2800.0)] + self.saw(t, 0.22, -5.0, 78.0, 0.1)

    def finisher(self, t):
        out = self.roar(t, 2.2, 3.0, -500) + self.roar(t + 0.07, 1.6, -3.0, -100) + \
            [thump(t, 88.0, 28.0, 0.8, gain=-1.0), R('boom__201571', t, 1.8, gain=-5.0)] + self.saw(t, 1.1, 0.0, 66.0, 0.1)
        for i in range(5):
            out += self.rip(t + i * 0.082, -1.0 - i)
        return out

    def flight(self, t, d):
        return self.saw(t, d, -1.0, 100.0, 0.3) + [whoosh(t, d, 300.0, 1700.0, gain=0.0)]

    def field(self, t, d):
        return self.saw(t, d, -6.0, 62.0, 0.5) + self.roar(t, d, -9.0, -700)

    def spin(self, t, d):
        out = self.saw(t, d, -2.0, 105.0, 0.4)
        for i in range(max(2, int(d / 0.15))):
            out += self.rip(t + i * 0.15, -10.0)
        return out

    def ward(self, t, d):
        return [R('breath__151919', t, d, gain=-8.0, cents=-800)] + self.saw(t, d, -12.0, 55.0, 0.5)

    def accent(self, t, slot):
        return self.roar(t, 0.6, -3.0, PENTA[slot % 11] * 30 - 300) + self.saw(t, 0.3, -7.0)

    def slash_accent(self, t, i):
        return self.saw(t, 0.08, -8.0, 90.0 + 14 * (i % 4), 0.2)

    def rise(self, t, d):
        return self.saw(t, d, 1.0, 58.0, 0.95) + self.roar(t, d, -3.0, -700) + \
            [R('reverse__23127', t, d, gain=-11.0, env=swl(d, 0.95), cents=-500)]


class Sun(Element):
    def flare(self, t, d, gain=0.0, cents=0, v=0):
        key = ['fire_whoosh__260554', 'fire_whoosh__260555'][v % 2]
        return [R(key, t, d, gain=gain - 4.0, cents=cents, filt=hp(170.0)),
                noise(t, d, 'pink', env=swl(d, 0.28), filt=bp([[0, 3400], [d, 1500]], 0.7), gain=gain + 4.0),
                R('fire_whoosh__171255', t, min(d, 0.6), gain=gain - 5.0, cents=cents + 200, filt=hp(1200.0))]

    def embers(self, t, d, gain=0.0):
        return [R('fire_crackle__186374', t, d, gain=gain - 9.0, filt=hp(600.0), skip=1.2)]

    def kagura(self, t, d, gain=0.0, cents=0):
        return [R('bell__131348', t, d, gain=gain - 12.0, cents=cents, filt=hp(300.0)),
                modal(t, min(d, 0.9), semi(1046.5, cents / 100.0), 260.0, modes=4, hardness=0.8, gain=gain - 18.0, detune=6.0)]

    def halo(self, t, d, gain=0.0, base=293.7):
        out = []
        for i, mul in enumerate([1.0, 1.5, 2.0, 3.0]):
            out.append(tone(t, d, base * mul, env=swl(d, 0.35 + 0.1 * i), gain=gain - 23.0 - 3.0 * i,
                            vibrato={'rate_hz': 5.0 + i, 'depth_cents': 14}))
        return out

    def gather(self, t, slot):
        return [R('fire_crackle__462111', t, 0.5, gain=-5.0)] + self.flare(t + 0.08, 0.45, -7.0, 200) + \
            self.kagura(t + 0.03, 0.55, -3.0, PENTA[slot % 11] * 50 - 200)

    def slash(self, t):
        return self.flare(t, 0.42, 0.0, 300) + [R('swing__507466', t, 0.26, gain=-4.0, filt=hp(700.0)),
                                                 R('fireball__539972', t + 0.04, 0.22, gain=-11.0, cents=600)] + \
            self.halo(t, 0.26, -5.0, 587.3)

    def move(self, t):
        return self.flare(t, 0.34, -1.0, 500, 1) + self.halo(t, 0.22, -8.0, 784.0)

    def impact(self, t):
        return [crack(t, gain=-4.0, cutoff=3200.0), R('fireball__431174', t, 0.65, gain=-5.0, cents=100, filt=hp(110.0)),
                noise(t, 0.34, 'white', env=decay(0.34, 0.002), filt=bp(2600.0, 0.6), gain=3.0),
                thump(t, 116.0, 42.0, 0.3, gain=-9.0)] + self.kagura(t + 0.01, 0.5, -4.0, 500) + self.embers(t + 0.08, 0.45, -1.0)

    def finisher(self, t):
        return self.flare(t, 2.6, 3.0, -300) + self.flare(t + 0.09, 2.0, -1.0, 100, 1) + \
            [R('fireball__431174', t, 1.1, gain=-2.0, cents=-350), R('explosion__47252', t, 1.4, gain=-9.0, cents=-200),
             thump(t, 90.0, 28.0, 0.9, gain=-1.0), R('boom__201571', t, 2.0, gain=-5.0)] + \
            self.kagura(t + 0.02, 3.0, 4.0, -500) + self.halo(t, 2.2, 3.0, 293.7) + self.embers(t + 0.4, 2.0, 1.0)

    def flight(self, t, d):
        return self.flare(t, d, 0.0, 150) + self.embers(t, d, -3.0)

    def field(self, t, d):
        return self.embers(t, d, 2.0) + self.flare(t, d, -9.0, -400) + self.halo(t, d, -4.0, 220.0)

    def spin(self, t, d):
        out = self.halo(t, d, -3.0, 392.0)
        for i in range(max(2, int(d / 0.19))):
            out += self.flare(t + i * 0.19, 0.28, -6.0, 200 + 120 * (i % 3), i)
        return out

    def ward(self, t, d):
        return self.halo(t, d, 2.0, 440.0) + self.embers(t, d, -4.0)

    def quake(self, t):
        return self.flare(t, 0.9, -5.0, -400) + [thump(t, 95.0, 34.0, 0.45, gain=-5.0)]

    def accent(self, t, slot):
        return self.kagura(t, 1.0, 0.0, PENTA[slot % 11] * 70 - 400) + self.flare(t, 0.6, -6.0, -100, slot)

    def slash_accent(self, t, i):
        return self.kagura(t, 0.16, -10.0, PENTA[i % 7] * 100)

    def rise(self, t, d):
        out = self.halo(t, d, 3.0, 196.0) + [R('reverse__23127', t, d, gain=-11.0, env=swl(d, 0.95)),
                                              R('fire_whoosh__242721', t, d, gain=-5.0, skip=0.5, env=swl(d, 0.95))]
        for i in range(max(2, int(d / 0.22))):
            out += self.kagura(t + i * 0.22, 0.25, -11.0 + 6.0 * i * 0.22 / d, PENTA[i % 9] * 100 - 500)
        return out


class Moon(Element):
    def shing(self, t, hz, gain=0.0, d=0.6):
        return [modal(t, d, hz, 380.0, modes=6, hardness=0.93, gain=gain - 14.0, detune=38.0,
                      ratios=[1.0, 1.41, 2.23, 2.87, 3.91, 5.2]),
                noise(t, 0.09, 'white', env=swl(0.09, 0.25), filt=bp(min(9000.0, hz * 2.4), 2.0), gain=gain - 3.0)]

    def crescents(self, t, d, gain=0.0, n=7, seed=0):
        r = rng('crescents', t, n, seed)
        out = []
        for i in range(n):
            at = t + d * i / n + r.random() * 0.03
            out += self.shing(at, 1500.0 + r.random() * 2700.0, gain - 5.0 - r.random() * 6.0, 0.24)
        return out

    def dread(self, t, d, gain=0.0, hz=55.0, top=0.45):
        a = tone(t, d, hz, wave='saw', env=swl(d, top), gain=gain - 9.0, filt=lp(430.0))
        b = tone(t, d, hz * 1.49, wave='saw', env=swl(d, top), gain=gain - 13.0, filt=lp(620.0))
        return [trem(a, 37.0, 0.45), trem(b, 4.2, 0.5)]

    def gather(self, t, slot):
        return [R('reverse__23127', t, 0.45, gain=-8.0, cents=-500, env=swl(0.45, 0.92))] + self.dread(t, 0.55, -4.0, 49.0, 0.8) + \
            self.shing(t + 0.36, semi(987.8, PENTA[slot % 11] / 2), -3.0, 0.4)

    def slash(self, t):
        return [R('whoosh_heavy__234547', t, 0.4, gain=-1.0, cents=-100, skip=0.18),
                R('swing__60024', t, 0.34, gain=-6.0, cents=-400)] + self.shing(t + 0.05, 1870.0, 0.0, 0.34) + \
            self.crescents(t + 0.09, 0.17, -7.0, 3)

    def move(self, t):
        return [R('whoosh_heavy__475135', t, 0.32, gain=-7.0, cents=-500), whoosh(t, 0.3, 500.0, 2400.0, gain=1.0, q=1.6)] + \
            self.shing(t + 0.08, 2350.0, -1.0, 0.24)

    def impact(self, t):
        return [crack(t, gain=-4.0, cutoff=4200.0), R('stab__395373', t, 0.3, gain=-4.0, cents=-400),
                thump(t, 98.0, 34.0, 0.4, gain=-2.0), R('clash__326868', t, 0.5, gain=-11.0, cents=-700)] + \
            self.shing(t + 0.008, 1245.0, 1.0, 0.6) + self.crescents(t + 0.07, 0.24, -6.0, 4)

    def finisher(self, t):
        return [thump(t, 82.0, 25.0, 1.1, gain=-4.0), R('boom__201571', t, 2.3, gain=-4.0, cents=-500),
                R('whoosh_heavy__234547', t, 1.8, gain=-3.0, cents=-500)] + self.dread(t, 2.5, 3.0, 41.2, 0.08) + \
            self.shing(t, 622.0, 7.0, 2.0) + self.shing(t + 0.03, 933.0, 4.0, 1.7) + self.crescents(t + 0.05, 1.2, 6.0, 26)

    def flight(self, t, d):
        return [R('whoosh_heavy__234547', t, d, gain=-8.0, cents=-300)] + self.crescents(t, d, -3.0, max(3, int(d * 13)))

    def field(self, t, d):
        return self.dread(t, d, -2.0, 46.0) + self.crescents(t, d, -9.0, max(3, int(d * 7)))

    def spin(self, t, d):
        return [whoosh(t + i * 0.17, 0.22, 220.0, 1300.0, gain=1.0) for i in range(max(2, int(d / 0.17)))] + \
            self.crescents(t, d, -3.0, max(4, int(d * 15)))

    def quake(self, t):
        return self.dread(t, 1.0, -2.0, 41.2, 0.1) + [thump(t, 85.0, 30.0, 0.5, gain=-5.0)] + self.crescents(t, 0.35, -6.0, 6)

    def accent(self, t, slot):
        return self.shing(t, semi(740.0, PENTA[slot % 11] / 2), -1.0, 0.9) + self.dread(t, 0.8, -7.0, 55.0, 0.1)

    def slash_accent(self, t, i):
        return self.shing(t, 1700.0 + 330.0 * (i % 5), -9.0, 0.18)

    def rise(self, t, d):
        return self.dread(t, d, 4.0, 36.7, 0.95) + [R('reverse__23127', t, d, gain=-9.0, env=swl(d, 0.96), cents=-700)] + \
            self.crescents(t + d * 0.25, d * 0.7, -8.0, int(d * 12))


ELEMENTS = {'thunder': Thunder(), 'wind': Wind(), 'stone': Stone(), 'mist': Mist(), 'serpent': Serpent(),
            'sound': Sound(), 'insect': Insect(), 'flower': Flower(), 'love': Love(), 'beast': Beast(),
            'sun': Sun(), 'moon': Moon()}

NOTES = {
    'thunder': 'Zenitsu: hilt click, building static, a flash crack and rolling thunder.',
    'wind': 'Sanemi: hard gusts, a whistle and razor shears of air.',
    'stone': 'Gyomei: the flail chain, grinding rock, cracking boulders and falling debris.',
    'mist': 'Muichiro: a hush, soft vapour, faint high shimmer, muffled hits.',
    'serpent': 'Obanai: rattle, hiss, whipping bent blade and a biting snap.',
    'sound': 'Tengen: taiko beats, chained cleavers and exploding beads.',
    'insect': 'Shinobu: wing flutter, needle thrusts and drops of poison.',
    'flower': 'Kanao: petals, silk and clear chimes with a singing bowl.',
    'love': 'Mitsuri: a flexible blade that cracks like a whip and rings, with bright bells.',
    'beast': 'Inosuke: roar, serrated twin blades sawing and ripping.',
    'sun': 'Hinokami Kagura: fire rushing, kagura bells and a bright halo of tone.',
    'moon': 'Kokushibo: low dread, a heavy sweep and showers of cold ringing crescents.',
}

# Form data: step kinds and shapes (BreathData).
MOVE, CAPSULE, SECTOR, SPHERE, PROJECTILE, ZONE, COUNTER, GUARD, BUFF = range(9)
V_RISE, V_SPIN, V_SLAM, V_WAVE, V_ORBIT, V_CRACK = 4, 6, 10, 14, 16, 17


def load(art, slot):
    with open(os.path.join(DATA, art, 'form_%d.json' % slot), encoding='utf-8') as f:
        v = json.load(f)['values']
    steps = []
    for i in range(int(v['steps'])):
        p = 's%d.' % i
        steps.append({k[len(p):]: x for k, x in v.items() if k.startswith(p)})
    return v, steps


def signature(art, slot):
    """The form's own sound: breath and gather on the cast, then what the form does, on its server ticks.
    Hits themselves are played by the engine (slash, move, impact, finisher)."""
    el = ELEMENTS[art]
    values, steps = load(art, slot)
    ult = values.get('ult', 0) != 0
    layers = breath(0.0, -17.0, slot) + el.gather(0.0, slot)
    hits = sorted({int(s['tick']) for s in steps if s.get('coef', 0) > 0})
    peak = max((s for s in steps if s.get('coef', 0) > 0), key=lambda s: (s.get('tier', 0), s.get('coef', 0)),
               default=None)
    if ult and peak is not None and peak['tick'] >= 6:
        d = peak['tick'] / 20.0
        layers += el.rise(0.0, round(max(0.4, d), 3))
    used = {}

    def once(name, t, gap):
        if name in used and t - used[name] < gap:
            return False
        used[name] = t
        return True

    for s in sorted(steps, key=lambda s: s['tick']):
        kind, t, vis = int(s['kind']), int(s['tick']) / 20.0, int(s.get('vis', 0))
        if kind == MOVE:
            if (s.get('up', 0) > 0.05 or s.get('flip', 0)) and once('lift', t, 0.5):
                layers += el.lift(t)
        elif kind == PROJECTILE:
            d = min(1.4, max(0.25, s.get('range', 10) / max(0.3, s.get('speed', 1)) / 20.0))
            if once('flight', t, 0.35):
                layers += el.flight(t, round(d, 3))
        elif kind == ZONE:
            d = min(2.6, max(0.35, (s.get('delay', 0) or s.get('dur', 20)) / 20.0))
            if once('field', t, 0.9):
                layers += el.field(t, round(d, 3))
        elif kind in (COUNTER, GUARD):
            d = min(1.6, max(0.3, s.get('win', 10) / 20.0))
            if once('ward', t, 0.8):
                layers += el.ward(t, round(d, 3))
        elif kind == BUFF:
            if once('aura', t, 1.0):
                layers += el.gather(t + 0.05, slot + 3) + el.ward(t + 0.15, 0.9)
        elif vis in (V_SPIN, V_ORBIT) or (kind == SECTOR and s.get('ang', 0) >= 350 and s.get('coef', 0) > 0):
            if once('spin', t, 0.8):
                span = max([x / 20.0 for x in hits] + [t]) - t
                layers += el.spin(t, round(min(1.4, max(0.35, span + 0.2)), 3))
        elif vis in (V_CRACK, V_SLAM, V_WAVE) and s.get('coef', 0) > 0:
            if once('quake', t, 0.7):
                layers += el.quake(t)
        elif vis == V_RISE and s.get('coef', 0) > 0:
            if once('lift', t, 0.5):
                layers += el.lift(t)
    if len(hits) >= 3:
        # A rhythm of the element riding on the combo, quietly under the engine's strokes.
        for i, tick in enumerate(hits[:12]):
            layers += el.slash_accent(tick / 20.0, i)
    if peak is not None and not ult:
        layers += el.accent(peak['tick'] / 20.0, slot)
    return layers


def sounds_for(art):
    el = ELEMENTS[art]
    note = NOTES[art]
    out = [
        sound(art + '_cast', 'magic', note + ' Cast: Total Concentration breath and the element gathering.',
              breath(0.0, -14.0, 0) + el.gather(0.03, 0), variants=2, vary={'pitch_cents': 40}),
        sound(art + '_slash', 'impact', note + ' One stroke.', el.slash(0.0), variants=3,
              vary={'pitch_cents': 110, 'time_pct': 8, 'gain_db': 1.2}),
        sound(art + '_move', 'impact', note + ' Flash step.', el.move(0.0), variants=2,
              vary={'pitch_cents': 90, 'time_pct': 7, 'gain_db': 1.0}),
        sound(art + '_impact', 'impact', note + ' A hit landing.', el.impact(0.0), variants=3,
              vary={'pitch_cents': 90, 'time_pct': 7, 'gain_db': 1.2},
              chain={'saturation': {'drive': 0.25, 'mix': 0.4}}),
        sound(art + '_finisher', 'impact', note + ' The ultimate lands.', el.finisher(0.0), variants=1,
              chain={'saturation': {'drive': 0.3, 'mix': 0.45}, 'room': {'size': 1.6, 'decay': 1.5, 'mix': 0.16}}),
    ]
    for slot in range(1, 12):
        out.append(sound('%s_form_%d' % (art, slot), 'magic', '%s Form %d signature.' % (note, slot),
                         signature(art, slot), variants=1, crackle=True))
    return out


def main():
    sounds = []
    for art in ARTS:
        sounds += sounds_for(art)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    save(OUT, 'KIMETSU breathing SFX (12 styles)', sounds, variants=3,
         style={'space': {'size': 0.8, 'decay': 0.6, 'mix': 0.1}},
         flows=[{'name': art + ': cast, move, stroke, hit', 'sounds': [art + '_cast', art + '_move', art + '_slash',
                                                                      art + '_impact'], 'gap': -0.1} for art in ARTS])
    print('wrote', OUT, len(sounds), 'sounds')


if __name__ == '__main__':
    main()
