"""KIMETSU SFX builder v2: real CC0 recordings, layered and levelled by role.

Sources: design/audio/raw/<group>__<freesoundId>.ogg (CC0 1.0, listed in design/audio/SOURCES.md).
Run:   python tools/audio/build_sfx.py [--raw design/audio/raw] [--out src/main/resources/assets/kimetsu-eternal-night] [--wav]
Needs: numpy, scipy, ffmpeg (libvorbis).

Mix rule (docs/audio/SOUND_STYLE_GUIDE.md): every file is levelled to a momentary
loudness by ROLE, so the files are the mix. config/kimetsu-eternal-night/sfx.json only trims.
"""
import argparse
import json
import os
import sys
import zlib

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sfxlib as L  # noqa: E402

RAW = 'design/audio/raw'
USED = set()
_CACHE = {}

# Momentary loudness targets (dB, K-weighted, 400 ms). Lower = quieter.
ROLE = {
    'ultimate': -10.0,   # flame 9, thread 11, water 10
    'form': -12.5,       # form signatures (cast tick)
    'hit': -13.0,        # blade lands
    'crit': -11.5,
    'impact': -12.5,     # heavy layer impacts, parry
    'block': -14.0,
    'layer': -16.0,      # per-step layers inside forms
    'swing': -18.0,      # air only
    'swing_heavy': -16.5,
    'move': -19.0,       # dash, evade
    'bed': -21.0,        # swells, rain, crackle, tension
    'foley': -20.0,      # sheath, guard raise, scroll
    'charge': -19.0,
    'cue': -17.0,        # charge full, learn
    'ui': -26.0,
    'ui_soft': -28.0,
    'ui_cue': -22.0,
    'levelup': -18.0,
}


def S(key):
    """Load a raw source by '<group>__<id>'."""
    if key not in _CACHE:
        _CACHE[key] = L.load(os.path.join(RAW, key + '.ogg'))
    USED.add(key)
    return _CACHE[key]


def cut(key, start, length, fin=0.002, fout=0.04):
    return L.segment(S(key), start, length, fin, fout)


def around_peak(key, before=0.05, after=0.5, fout=0.06):
    x = S(key)
    p = L.peak_time(x)
    return L.segment(x, max(0.0, p - before), before + after, 0.002, fout)


def head(key, length, fout=0.05, start_db=-30):
    x = L.trim(S(key), start_db)
    return L.fade(x[:L.N(length)], 0.001, fout)


def mix(d, *layers):
    out = L.canvas(d)
    for x, at, g in layers:
        L.place(out, x, at, L.db(g))
    return out


# ----------------------------------------------------------------------------- sword

SWINGS = ['stick__60013', 'stick__352719', 'swing__60024', 'stick__59988']


def blade_air(key, pitch=2.0, d=None):
    """Stick/blade swish, thinned: hp, slight pitch up = thinner blade, tight tail."""
    x = L.trim(S(key), -36)
    x = L.semis(x, pitch)
    x = L.hp(x, 260)
    x = L.eq(x, ('peak', 3500, 3.0, 0.9), ('peak', 450, -3.0, 1.0))
    x = L.decay_tail(x, L.peak_time(x) + 0.04, 0.06)
    return L.fade(x[:L.N(d or 0.45)], 0.001, 0.05)


def swing(v):
    return L.room(blade_air(SWINGS[v], [1.5, 2.5, 1.0, 2.0][v]), 0.5, 0.05), 'swing'


def swing_heavy(v):
    x = blade_air(['whoosh_heavy__475135', 'whoosh_heavy__485279'][v], [-1.0, -2.0][v], 0.6)
    body = L.lp(L.trim(S('cloth__496188')), 900)
    out = mix(0.7, (x, 0, 0), (body, 0.02, -8))
    return L.room(out, 0.6, 0.06), 'swing_heavy'


def flesh_cut(v):
    """Blade into body: sharp slice + wet tear + chest thump. No ring."""
    slice_src = [('stab__395373', 0.0), ('squish__385966', 0.0), ('stab__649982', 0.0), ('stab__395373', 0.25)][v]
    x = L.trim(S(slice_src[0]), -30)
    if slice_src[1] > 0:
        x = cut(slice_src[0], L.peak_time(S(slice_src[0])) + 0.25, 0.5)
        x = L.trim(x, -30)
    x = L.transient(L.hp(x[:L.N(0.35)], 180), 2.0)
    wet = L.hp(L.trim(S('squish__411671')), 300)[:L.N(0.3)]
    thump = L.lp(L.trim(S('body_fall__447922')), 1400)[:L.N(0.3)]
    out = mix(0.55, (x, 0, 0), (wet, 0.006, -9 + v), (thump, 0.0, -5), (L.sub_drop(0.25, 90, 45, 0.07), 0.0, -14))
    return L.fade(out, 0.0005, 0.08)


def hit(v):
    return L.room(flesh_cut(v), 0.5, 0.05), 'hit'


def hit_crit(v):
    base = flesh_cut(v + 1)
    ring = L.hp(around_peak('clash__275159', 0.005, 0.35), 1500)
    ring = L.decay_tail(ring, 0.03, 0.09)
    out = mix(0.8, (base, 0, 0), (ring, 0.004, -10), (L.sub_drop(0.5, 70, 32, 0.16), 0, -6))
    return L.room(out, 0.8, 0.07), 'crit'


def hit_light(v):
    x = L.trim(S(['squish__411671', 'flesh__321810'][v]), -30)[:L.N(0.25)]
    x = L.hp(x, 250)
    return L.fade(x, 0.0005, 0.05), 'block'


# ----------------------------------------------------------------------------- sheath

def draw(v):
    key = ['draw__320521', 'sheath__449552'][v]
    x = L.trim(S(key), -30)
    x = L.decay_tail(x, L.peak_time(x) + 0.35, 0.25)[:L.N(1.1)]
    return L.room(L.hp(x, 200), 0.6, 0.05), 'foley'


def sheathe(v):
    # Blade slides home (a draw, reversed and slowed), ends on the tsuba click.
    src = L.trim(S(['draw__423935', 'sheath__175957'][v]), -30)
    slide = L.reverse(src[:L.N(0.45)])
    slide = L.semis(slide, -2)
    slide = L.lp(L.hp(slide, 400), 7000)
    slide = L.envelope(slide, 0, [(0, 0.2), (0.7, 0.8), (1, 1.0)])
    click = L.hp(L.trim(S('click__321083')), 900)[:L.N(0.08)]
    tick = L.hp(around_peak('clash__334169', 0.002, 0.05), 3000)
    d = L.dur(slide)
    out = mix(d + 0.4, (slide, 0, -3), (click, d - 0.01, 0), (tick, d - 0.008, -10))
    return L.room(out, 0.5, 0.05), 'foley'


# ----------------------------------------------------------------------------- move / guard

def dash(v):
    cloth = L.trim(S('cloth__496188'), -30)
    cloth = L.semis(cloth, [0, -1.5, 1.0][v])
    step = L.lp(L.trim(S('footstep_dash__504204')), 3500)[:L.N(0.2)]
    air = L.hp(blade_air('stick__346373', -3.0 + v, 0.4), 150)
    out = mix(0.6, (cloth, 0, 0), (step, 0, -6), (air, 0.02, -7))
    return out, 'move'


def evade(v):
    x = blade_air('swing__507466', [3.0, 4.5][v], 0.4)
    cloth = L.hp(L.trim(S('cloth__494797')), 800)[:L.N(0.2)]
    return mix(0.5, (x, 0, 0), (cloth, 0.03, -10)), 'move'


def guard_raise(v):
    cloth = L.trim(S('cloth__494797'), -30)[:L.N(0.3)]
    tick = L.hp(around_peak(['clash__334169', 'clash__275159'][v], 0.002, 0.08), 2500)
    tick = L.decay_tail(tick, 0.01, 0.03)
    return mix(0.35, (cloth, 0, 0), (tick, 0.09, -14)), 'foley'


def block(v):
    key = ['clash__275159', 'clash__334169', 'clash__326868'][v]
    x = around_peak(key, 0.004, 0.45)
    x = L.decay_tail(x, 0.06, 0.12)
    x = L.transient(x, 1.8)
    thump = L.lp(L.trim(S('body_fall__321810')), 1200)[:L.N(0.2)]
    return L.room(mix(0.6, (x, 0, 0), (thump, 0, -8)), 0.6, 0.06), 'block'


def block_fist(v):
    x = L.trim(S('flesh__321810'), -30)[:L.N(0.25)]
    x = L.semis(x, [-1.0, -2.5][v])
    thud = L.lp(L.trim(S('body_fall__447922')), 900)[:L.N(0.25)]
    return mix(0.35, (x, 0, 0), (thud, 0, -6)), 'block'


def parry(v):
    clang = around_peak(['clash__326868', 'clash__275159'][v], 0.004, 1.0)
    clang = L.transient(clang, 2.0)
    ring = L.hp(around_peak('bell__148849', 0.002, 1.2), 1800)
    out = mix(1.4, (clang, 0, 0), (ring, 0.01, -16), (L.sub_drop(0.5, 80, 38, 0.12), 0, -9))
    return L.room(out, 1.2, 0.1), 'impact'


# ----------------------------------------------------------------------------- charge

def inhale(v=0, d=0.7):
    x = L.trim(S(['breath__151919', 'breath__65620', 'breath__65621'][v % 3]), -32)[:L.N(d)]
    return L.eq(L.hp(x, 180), ('peak', 3000, 2.0, 1.0))


def charge_water(v):
    bed = L.lp(cut('waterfall__523022', 1.0 + v, 1.2), 2500)
    bed = L.envelope(bed, 0, [(0, 0.0), (0.7, 1.0), (1, 0.0)])
    return mix(1.3, (inhale(v), 0, 0), (bed, 0.05, -9)), 'charge'


def charge_flame(v):
    fire = L.lp(cut('fire_whoosh__260554', 0.1, 1.2), 3000)
    fire = L.envelope(fire, 0, [(0, 0.0), (0.6, 1.0), (1, 0.0)])
    return mix(1.3, (inhale(v + 1), 0, 0), (fire, 0.1, -7)), 'charge'


def charge_thread(v):
    creak = L.hp(cut('rope__664929', 1.5 + v, 1.1), 300)
    return mix(1.3, (inhale(v + 2), 0, -2), (creak, 0.1, -6)), 'charge'


def charge_full(v):
    bowl = around_peak('bowl__271370', 0.003, 1.6, 0.4)
    bowl = L.hp(bowl, 300)
    return L.room(bowl, 1.0, 0.08), 'cue'


def charge_release(v):
    big = blade_air(['whoosh_heavy__234547', 'whoosh_heavy__475135'][v], -1.0, 0.9)
    return mix(1.0, (big, 0, 0), (L.sub_drop(0.8, 65, 30, 0.22), 0.05, -5)), 'hit'


# ----------------------------------------------------------------------------- water

SPLASHES = ['splash__398032', 'splash__212143', 'splash__9508']


def splash_src(v, length=0.8):
    x = L.trim(S(SPLASHES[v % 3]), -30)[:L.N(length)]
    return L.fade(L.hp(x, 120), 0.001, 0.15)


def water_slash(v):
    air = blade_air(SWINGS[v], 1.0, 0.4)
    wet = L.lp(splash_src(v, 0.5), 5000)
    return L.room(mix(0.7, (air, 0, 0), (wet, 0.06, -6)), 0.6, 0.06), 'layer'


def water_splash(v):
    return L.room(splash_src(v, 0.9), 0.6, 0.06), 'layer'


def water_impact(v):
    big = L.trim(S('splash__442773'), -30)[:L.N(1.6)]
    boom = L.lp(L.trim(S('boom__201571'), -30), 300)[:L.N(1.4)]
    out = mix(1.8, (big, 0, 0), (boom, 0, -6), (L.sub_drop(0.9, 60, 28, 0.3), 0, -6))
    return L.room(out, 1.0, 0.07), 'impact'


def water_swell(v):
    x = cut('waterfall__523022', 3.0 + 2 * v, 1.4)
    x = L.envelope(L.lp(x, 4000), 0, [(0, 0), (0.55, 1), (1, 0)])
    return x, 'bed'


def water_rain(v):
    x = cut('drip__396484', 2.0, 2.0)
    return L.envelope(x, 0, [(0, 0.2), (0.15, 1), (0.8, 0.8), (1, 0)]), 'bed'


def water_thrust(v):
    air = blade_air('stick__346373', 3.0 + v, 0.35)
    drop = L.trim(S('drip__174718'), -30)[:L.N(0.4)]
    return L.room(mix(0.8, (air, 0, 0), (drop, 0.12, -6)), 0.7, 0.07), 'layer'


def water_ripple(v):
    drop = L.trim(S(['drip__174718', 'drip__273870'][v]), -30)[:L.N(0.5)]
    return L.room(drop, 1.6, 0.25, 3500), 'bed'


# ----------------------------------------------------------------------------- flame

FIREBALLS = ['fireball__267887', 'fireball__431174', 'fireball__539972']


def fire_src(v, length=1.0):
    x = L.trim(S(FIREBALLS[v % 3]), -30)[:L.N(length)]
    return L.fade(x, 0.001, 0.15)


def flame_slash(v):
    air = blade_air(SWINGS[v], 0.5, 0.4)
    fire = L.semis(fire_src(v, 0.7), 1.0)
    return L.room(mix(0.8, (air, 0, 0), (fire, 0.02, -4)), 0.6, 0.06), 'layer'


def flame_burst(v):
    fire = fire_src(v, 1.0)
    low = L.lp(L.trim(S('fire_whoosh__260554')), 600)[:L.N(0.8)]
    return mix(1.1, (fire, 0, 0), (low, 0, -6)), 'layer'


def flame_impact(v):
    ex = L.trim(S(['fireball__186932', 'explosion__47252'][v]), -30)[:L.N(1.8)]
    ex = L.transient(ex, 1.6)
    out = mix(2.0, (ex, 0, 0), (L.sub_drop(1.0, 60, 26, 0.35), 0, -5))
    return L.room(out, 1.0, 0.06), 'impact'


def flame_roar(v):
    roar = cut('fire_whoosh__145729', 0.62, 1.7, 0.01, 0.4)
    roar = L.semis(roar, [-3.0, -5.0][v])
    fire = L.lp(cut('fire_whoosh__260555', 0.1, 1.6), 2500)
    return mix(2.0, (roar, 0, 0), (fire, 0.05, -5)), 'impact'


def flame_crackle(v):
    x = cut('fire_crackle__186374', 2.0 + 2 * v, 1.5)
    return L.envelope(x, 0, [(0, 0.3), (0.2, 1), (1, 0)]), 'bed'


def flame_ignite(v):
    x = L.trim(S('fire_crackle__462111'), -30)[:L.N(0.9)]
    x = L.semis(x, -3)
    return x, 'layer'


# ----------------------------------------------------------------------------- thread / blood

def thread_cast(v):
    whip = L.trim(S(['stick__72189', 'stick__72190', 'stick__72191'][v]), -32)[:L.N(0.5)]
    whip = L.hp(L.semis(whip, 4.0), 500)
    return L.room(whip, 0.5, 0.05), 'layer'


def thread_cut(v):
    snip = L.trim(S('rope__540266'), -30)
    snip = snip[L.N(0.0 + 0.12 * v):][:L.N(0.3)]
    snip = L.transient(L.hp(L.fade(snip, 0.001, 0.08), 300), 2.0)
    return snip, 'layer'


def wire_whip(i):
    x = S('wire__337668')
    t = [2.05, 2.48][i]
    return L.segment(x, t - 0.03, 0.5, 0.003, 0.1)


def thread_cage_rise(v):
    creak = cut('rope__664929', 0.5 + 1.5 * v, 1.4)
    tight = L.hp(cut('wire__337668', 0.35, 1.2), 200)
    out = mix(1.5, (creak, 0, 0), (tight, 0.1, -4))
    return L.envelope(out, 0, [(0, 0), (0.3, 1), (1, 0.3)]), 'bed'


def thread_cage_snap(v):
    out = mix(1.2, (wire_whip(v), 0, 0), (thread_cut(v)[0], 0.02, -3), (L.sub_drop(0.6, 75, 32, 0.15), 0.02, -6))
    return L.room(out, 0.8, 0.06), 'impact'


def thread_hiss(v):
    x = L.trim(S('breath__146769'), -30)[:L.N(1.2)]
    x = L.semis(L.hp(x, 1500), [-4.0, -6.0][v])
    return L.envelope(x, 0, [(0, 0), (0.2, 1), (1, 0)]), 'bed'


def blood_burst(v):
    x = L.trim(S(['squish__495118', 'squish__411671'][v]), -30)[:L.N(0.5)]
    return L.room(L.hp(x, 120), 0.4, 0.05), 'layer'


def blood_cast(v):
    wet = L.trim(S('squish__159669'), -30)[:L.N(0.7)]
    pl = L.trim(S('string__449267'), -30)[:L.N(0.8)]
    return mix(1.0, (wet, 0, 0), (L.semis(pl, -3), 0.03, -6)), 'layer'


# ----------------------------------------------------------------------------- scroll / art

def scroll_open(v):
    x = L.trim(S('paper_scroll__185051'), -30)
    x = x[L.N(0.4 * v):][:L.N(1.0)]
    return L.room(L.fade(x, 0.002, 0.2), 0.5, 0.05), 'foley'


def scroll_gather(v):
    b = around_peak('bowl__82901', 0.003, 1.6, 0.5)
    return L.room(L.hp(b, 400), 1.0, 0.08), 'cue'


def art_learn(kind):
    def fn(v):
        bowl = around_peak('bowl__271370', 0.003, 1.8, 0.6)
        if kind == 'water':
            el = L.envelope(cut('waterfall__523022', 5.0, 1.6), 0, [(0, 0), (0.4, 1), (1, 0)])
            el = mix(1.8, (el, 0, -3), (splash_src(0, 0.9), 0.45, -4))
        elif kind == 'flame':
            el = mix(1.8, (L.trim(S('fire_whoosh__260555'))[:L.N(1.6)], 0, 0))
        else:
            el = mix(1.8, (thread_cage_rise(0)[0], 0, -2), (wire_whip(0), 1.0, -3))
        return L.room(mix(2.0, (el, 0, 0), (bowl, 0.3, -6)), 1.0, 0.07), 'cue'
    return fn


def art_forget(v):
    x = L.reverse(around_peak('bowl__271370', 0.003, 1.2, 0.3))
    ex = L.hp(L.trim(S('breath__146769'), -30), 300)[:L.N(1.4)]
    return mix(1.8, (x, 0, -4), (ex, 0.6, -6)), 'cue'


# ----------------------------------------------------------------------------- ui

def ui_book_open(v):
    x = L.trim(S('book__614081'), -30)[:L.N(0.7)]
    return L.fade(x, 0.001, 0.1), 'ui_cue'


def ui_book_close(v):
    x = L.trim(S('book__393844'), -30)
    p = L.peak_time(x)
    return L.segment(x, max(0, p - 0.15), 0.45, 0.01, 0.1), 'ui_cue'


def ui_page(v):
    x = L.trim(S(['page__397548', 'page__457767', 'page__346835'][v]), -30)[:L.N(0.6)]
    return L.fade(L.hp(x, 250), 0.001, 0.1), 'ui'


def ui_click(v):
    x = L.trim(S(['click__321083', 'click__840321'][v]), -30)[:L.N(0.12)]
    return L.fade(x, 0.0005, 0.03), 'ui'


def ui_deny(v):
    x = L.trim(S('click__676457'), -30)[:L.N(0.2)]
    return L.lp(L.semis(x, -5), 2500), 'ui_soft'


def ui_select(v):
    x = L.trim(S('click__692828'), -30)[:L.N(0.25)]
    b = L.hp(around_peak('bowl__271370', 0.003, 0.8, 0.3), 600)
    return mix(0.9, (x, 0, 0), (b, 0.01, -14)), 'ui'


def ui_charge_tick(v):
    x = L.trim(S('click__321083'), -30)[:L.N(0.1)]
    return L.semis(x, 3), 'ui_soft'


def ui_charge_full(v):
    b = L.hp(around_peak('bowl__271370', 0.003, 1.2, 0.4), 400)
    return b, 'ui_cue'


def ui_slot_pick(v):
    x = L.trim(S('cloth__494797'), -30)[:L.N(0.15)]
    return L.fade(L.hp(L.semis(x, [2, 4][v]), 600), 0.001, 0.04), 'ui_soft'


def ui_slot_place(v):
    x = L.trim(S('click__220200'), -30)[:L.N(0.15)]
    return L.fade(L.semis(x, [-3, -5][v]), 0.0005, 0.04), 'ui_soft'


def ui_level_up(v):
    bell = L.trim(S('bell__131348'), -30)[:L.N(3.2)]
    bell = L.decay_tail(bell, 1.6, 0.6)
    return L.fade(bell, 0.001, 0.4), 'levelup'


# ----------------------------------------------------------------------------- form signatures
# Cast tick. Short breath (Total Concentration) under the first cut, then the form.

def breath_in(v=0):
    return L.hp(inhale(v, 0.35), 400)


def wform(slot):
    def fn(v):
        if slot == 1:
            return mix(1.1, (breath_in(0), 0, -12), (blade_air('stick__352719', 0.0, 0.5), 0.02, 0),
                       (L.lp(splash_src(0, 0.7), 5000), 0.18, -5)), 'form'
        if slot == 2:
            a = blade_air('swing__60024', 0.0, 0.45)
            return mix(1.3, (a, 0, 0), (blade_air('stick__60013', -1.0, 0.45), 0.22, -2),
                       (splash_src(1, 0.8), 0.4, -4)), 'form'
        if slot == 3:
            flow = L.envelope(cut('waterfall__523022', 2.0, 1.5), 0, [(0, 0), (0.3, 1), (1, 0)])
            return mix(1.6, (flow, 0, -8), (blade_air(SWINGS[0], 1.0), 0.05, -2),
                       (blade_air(SWINGS[1], 0.5), 0.45, -3), (blade_air(SWINGS[2], 0.0), 0.85, -4)), 'form'
        if slot == 4:
            out = L.canvas(1.2)
            for i in range(4):
                L.place(out, blade_air(SWINGS[i % 4], 3.0, 0.3), i * 0.13, L.db(-1))
                L.place(out, splash_src(i, 0.3), i * 0.13 + 0.08, L.db(-9))
            return out, 'form'
        if slot == 5:
            rain = L.envelope(cut('drip__396484', 4.0, 1.6), 0, [(0, 0), (0.3, 1), (1, 0)])
            bowl = L.hp(around_peak('bowl__82901', 0.003, 1.4, 0.5), 400)
            return mix(1.8, (blade_air('stick__60013', -2.0, 0.6), 0, -2), (rain, 0.1, -10), (bowl, 0.08, -12)), 'form'
        if slot == 6:
            whirl = L.envelope(L.lp(cut('water_whoosh__699969', 0.2, 1.6), 3000), 0, [(0, 0), (0.4, 1), (1, 0)])
            return mix(1.8, (whirl, 0, 0), (cut('waterfall__523022', 6.0, 1.4), 0.1, -9)), 'form'
        if slot == 7:
            drop = L.room(L.trim(S('drip__174718'), -30)[:L.N(0.5)], 1.4, 0.2, 3500)
            return mix(1.4, (breath_in(1), 0, -12), (blade_air('stick__346373', 3.0, 0.35), 0.03, 0),
                       (drop, 0.16, -4)), 'form'
        if slot == 8:
            rise = L.envelope(cut('waterfall__44880', 7.0, 0.6), 0, [(0, 0), (1, 1)])
            out = mix(2.0, (rise, 0, -6), (water_impact(0)[0], 0.5, 0))
            return out, 'form'
        if slot == 9:
            out = L.canvas(1.4)
            for i in range(5):
                L.place(out, splash_src(i, 0.35), i * 0.17, L.db(-3))
                L.place(out, L.lp(L.trim(S('footstep_dash__504204')), 3000)[:L.N(0.15)], i * 0.17, L.db(-9))
            return out, 'form'
        if slot == 10:
            flow = L.envelope(cut('waterfall__523022', 1.0, 2.2), 0, [(0, 0), (0.6, 1), (1, 0)])
            roar = L.lp(L.semis(cut('fire_whoosh__145729', 0.62, 1.6, 0.05, 0.4), -7), 1500)
            out = mix(2.6, (flow, 0, 0), (roar, 0.35, -8), (L.trim(S('splash__442773'))[:L.N(1.2)], 1.3, -2),
                      (L.sub_drop(1.0, 55, 26, 0.35), 1.3, -6))
            return L.room(out, 1.2, 0.06), 'ultimate'
        if slot == 11:
            drop = L.room(L.trim(S('drip__174718'), -30)[:L.N(0.5)], 2.0, 0.3, 3000)
            bowl = L.lp(around_peak('bowl__202018', 0.003, 2.2, 0.6), 3000)
            return mix(2.4, (breath_in(2), 0, -10), (drop, 0.35, 0), (bowl, 0.4, -9)), 'form'
        raise ValueError(slot)
    return fn


def fform(slot):
    def fn(v):
        if slot == 1:
            return mix(1.1, (blade_air('stick__346373', 1.0, 0.35), 0, 0), (fire_src(1, 0.9), 0.08, -2)), 'form'
        if slot == 2:
            rise = L.envelope(L.semis(fire_src(0, 1.0), 2.0), 0, [(0, 0.3), (0.5, 1), (1, 0)])
            return mix(1.3, (rise, 0, 0), (blade_air('stick__352719', 1.0, 0.45), 0.1, -2)), 'form'
        if slot == 3:
            return mix(1.8, (fire_src(0, 0.8), 0, -2), (flame_impact(0)[0], 0.32, -2)), 'form'
        if slot == 4:
            out = L.canvas(1.6)
            for i in range(3):
                L.place(out, fire_src(i, 0.7), i * 0.27, L.db(-2))
            return out, 'form'
        if slot == 5:
            roar = L.semis(cut('fire_whoosh__145729', 0.62, 1.5, 0.01, 0.4), -2)
            return mix(1.8, (roar, 0, -2), (fire_src(1, 1.0), 0.15, -1)), 'form'
        if slot == 6:
            crack = cut('fire_crackle__186374', 3.0, 1.0)
            return mix(1.4, (blade_air('stick__60013', -1.0, 0.5), 0, 0), (fire_src(2, 0.6), 0.04, -4),
                       (crack, 0.2, -10)), 'form'
        if slot == 7:
            return mix(1.2, (fire_src(0, 0.5), 0, 0), (fire_src(1, 0.5), 0.2, 0),
                       (L.lp(L.trim(S('body_fall__447922')), 1200)[:L.N(0.3)], 0.42, -6)), 'form'
        if slot == 8:
            spin = L.envelope(cut('fire_whoosh__242721', 3.0, 1.6), 0, [(0, 0), (0.3, 1), (1, 0)])
            return mix(1.8, (spin, 0, 0), (fire_src(2, 0.6), 0.6, -4)), 'form'
        if slot == 9:   # ultimate
            roar = L.semis(cut('fire_whoosh__145729', 0.62, 1.7, 0.02, 0.5), -4)
            swell = L.envelope(cut('fire_whoosh__260555', 0.0, 1.2), 0, [(0, 0), (1, 1)])
            boom = flame_impact(0)[0]
            taiko = L.trim(S('taiko__486140'), -30)[:L.N(1.5)]
            out = mix(3.2, (swell, 0, -6), (roar, 0.2, -3), (boom, 1.1, 0), (taiko, 1.1, -4),
                      (L.sub_drop(1.4, 50, 24, 0.5), 1.1, -3))
            return L.room(out, 1.4, 0.06), 'ultimate'
        if slot == 10:
            out = mix(1.1, (dash(0)[0], 0, -2))
            for i in range(3):
                L.place(out, L.semis(fire_src(i, 0.4), 2.0), 0.06 + i * 0.12, L.db(-4))
            return out, 'form'
        if slot == 11:
            return mix(1.5, (parry(1)[0], 0, 0), (fire_src(1, 0.8), 0.02, -3)), 'form'
        raise ValueError(slot)
    return fn


def tform(slot):
    def fn(v):
        if slot == 1:
            return mix(0.8, (thread_cast(0)[0], 0, 0), (thread_cut(0)[0], 0.16, -1)), 'form'
        if slot == 2:
            pl = L.trim(S('string__449267'), -30)[:L.N(1.4)]
            return mix(1.6, (pl, 0, 0), (thread_cast(1)[0], 0, -4)), 'form'
        if slot == 3:
            whir = L.hp(cut('fire_whoosh__171255', 0.1, 1.3), 1500)
            return mix(1.4, (whir, 0, -2), (thread_cut(1)[0], 0.55, 0)), 'form'
        if slot == 4:
            return mix(1.6, (thread_cage_rise(0)[0], 0, 0), (thread_cut(2)[0], 1.1, -2)), 'form'
        if slot == 5:
            creak = cut('rope__676988', 0.0, 1.1)
            return mix(1.2, (creak, 0, -2), (thread_cast(2)[0], 0.55, 0)), 'form'
        if slot == 6:
            creak = cut('rope__861827', 0.6, 1.4)
            return mix(1.6, (creak, 0, 0), (L.semis(L.trim(S('string__449267'))[:L.N(1.0)], -5), 0.1, -4)), 'form'
        if slot == 7:
            return mix(1.0, (thread_cast(0)[0], 0, 0), (L.hp(cut('rope__676988', 0.0, 0.8), 300), 0.15, -3)), 'form'
        if slot == 8:
            return mix(1.2, (blood_cast(0)[0], 0, 0), (thread_cast(1)[0], 0.05, -4)), 'form'
        if slot == 9:
            return mix(0.9, (wire_whip(1), 0, 0)), 'form'
        if slot == 10:
            out = L.canvas(1.8)
            for i in range(6):
                L.place(out, L.semis(thread_cut(i % 3)[0], 2 - i), i * 0.12, L.db(-3 - i))
            L.place(out, L.hp(cut('reverse__23127', 0.0, 1.0), 1500), 0.0, L.db(-10))
            return out, 'form'
        if slot == 11:  # ultimate
            drone = L.lp(L.semis(cut('rope__552026', 2.0, 2.0), -8), 1500)
            tight = thread_cage_rise(1)[0]
            snap = thread_cage_snap(0)[0]
            bell = L.lp(around_peak('bell__131348', 0.003, 2.0, 0.6), 1200)
            out = mix(3.4, (drone, 0, -8), (tight, 0.1, -2), (snap, 1.5, 0), (bell, 1.52, -8),
                      (L.sub_drop(1.2, 55, 24, 0.4), 1.5, -3))
            return L.room(out, 1.4, 0.06), 'ultimate'
        raise ValueError(slot)
    return fn


# ----------------------------------------------------------------------------- catalog

EVENTS = {
    'sword/swing': (swing, 4), 'sword/swing_heavy': (swing_heavy, 2), 'sword/hit': (hit, 4),
    'sword/hit_crit': (hit_crit, 2), 'sword/hit_light': (hit_light, 2),
    'sheath/draw': (draw, 2), 'sheath/sheathe': (sheathe, 2),
    'dash/dash': (dash, 3), 'dash/evade': (evade, 2),
    'guard/raise': (guard_raise, 2), 'guard/block': (block, 3), 'guard/block_fist': (block_fist, 2), 'guard/parry': (parry, 2),
    'charge/start_water': (charge_water, 2), 'charge/start_flame': (charge_flame, 2), 'charge/start_thread': (charge_thread, 2),
    'charge/full': (charge_full, 1), 'charge/release': (charge_release, 2),
    'water/slash': (water_slash, 3), 'water/splash': (water_splash, 3), 'water/impact': (water_impact, 2),
    'water/swell': (water_swell, 2), 'water/rain': (water_rain, 1), 'water/thrust': (water_thrust, 2), 'water/ripple': (water_ripple, 2),
    'flame/slash': (flame_slash, 3), 'flame/burst': (flame_burst, 3), 'flame/impact': (flame_impact, 2),
    'flame/roar': (flame_roar, 2), 'flame/crackle': (flame_crackle, 2), 'flame/ignite': (flame_ignite, 1),
    'thread/cast': (thread_cast, 3), 'thread/cut': (thread_cut, 3), 'thread/cage_rise': (thread_cage_rise, 2),
    'thread/cage_snap': (thread_cage_snap, 2), 'thread/hiss': (thread_hiss, 2),
    'blood/burst': (blood_burst, 2), 'blood/cast': (blood_cast, 1),
    'scroll/open': (scroll_open, 2), 'scroll/gather': (scroll_gather, 1),
    'art/learn_water': (art_learn('water'), 1), 'art/learn_flame': (art_learn('flame'), 1),
    'art/learn_thread': (art_learn('thread'), 1), 'art/forget': (art_forget, 1),
    'ui/book_open': (ui_book_open, 1), 'ui/book_close': (ui_book_close, 1), 'ui/page_turn': (ui_page, 3),
    'ui/click': (ui_click, 2), 'ui/deny': (ui_deny, 1), 'ui/select': (ui_select, 1),
    'ui/charge_tick': (ui_charge_tick, 1), 'ui/charge_full': (ui_charge_full, 1),
    'ui/slot_pick': (ui_slot_pick, 2), 'ui/slot_place': (ui_slot_place, 2), 'ui/level_up': (ui_level_up, 1),
}
for _s in range(1, 12):
    EVENTS[f'water/form_{_s}'] = (wform(_s), 1)
    EVENTS[f'flame/form_{_s}'] = (fform(_s), 1)
    EVENTS[f'thread/form_{_s}'] = (tform(_s), 1)
EVENTS['flame/form_9'] = (fform(9), 1)


# ----------------------------------------------------------------------------- anime tone pass
# Measured from anime fight clips (analysis only: band balance at each hit, contrast before
# the hit, tail length; no audio kept). Applied to forms after the recipe, before mastering.
#   water: low-mid body plus sub under big strikes, spray lifted around 2-6 kHz, long wet tail.
#   flame: roar sits in 120-2000 Hz, sub modest (ours was boom-heavy), long tail.
#   thread: snaps are short (~0.4-0.8 s) and bright, but carry low-mid body and sub under the
#           big cuts; ours was thin (no body below 500 Hz).
#   sword hits: clashes centre on 500 Hz-16 kHz with little sub; ours had too much boom.

def _strike_sub(x, gain_db, f0=60, f1=28, decay=0.3):
    t = L.peak_time(x)
    out = np.concatenate([x, np.zeros(L.N(1.0))])
    pk = np.max(np.abs(x)) + 1e-9
    L.place(out, L.sub_drop(1.0, f0, f1, decay), max(0.0, t - 0.005), pk * L.db(gain_db))
    return out


def tone(event, x):
    group, name = event.split('/', 1)
    if group == 'sword' and name.startswith('hit') and name != 'hit_crit':
        return L.eq(x, ('low', 150, -9.0, 0.7), ('peak', 1500, 2.0, 0.8), ('high', 7000, 2.5, 0.7))
    if not name.startswith('form_'):
        return x
    if group == 'water':
        x = L.eq(x, ('peak', 3500, 6.0, 0.7), ('peak', 1200, 4.0, 0.8), ('peak', 250, 2.0, 0.8))
        x = _strike_sub(x, -23)
        return L.room(x, 1.8, 0.07, 3500, predelay=0.02)
    if group == 'flame':
        x = L.eq(x, ('low', 120, -12.0, 0.7), ('peak', 1000, 4.0, 0.8), ('peak', 3000, 2.0, 0.8), ('high', 8000, -3.0, 0.7))
        return L.room(x, 1.6, 0.07, 3500, predelay=0.02)
    if group == 'thread':
        return TONE_THREAD(x)
    return x


def TONE_THREAD(x):
    body = L.lp(L.semis(x, -12), 700)[:len(x)]
    x = x + 0.6 * np.concatenate([body, np.zeros(len(x) - len(body))])
    x = L.eq(x, ('peak', 300, 9.0, 0.7), ('peak', 3000, 2.0, 0.7))
    x = _strike_sub(x, -22, 75, 32, 0.15)
    return L.room(x, 1.2, 0.06, 4000, predelay=0.015)


# Categories installed by tools/audio/install_sfx.py (data-driven arts).
ART_CATEGORIES = ('thunder', 'wind', 'stone', 'mist', 'serpent', 'sound', 'insect',
                  'flower', 'love', 'beast', 'sun', 'moon', 'compass', 'cryo',
                  'sickle', 'obi', 'emotion', 'spatial', 'bloodfire', 'vector', 'dream')


def main():
    global RAW
    ap = argparse.ArgumentParser()
    ap.add_argument('--raw', default=RAW)
    ap.add_argument('--out', default='src/main/resources/assets/kimetsu-eternal-night')
    ap.add_argument('--wav', action='store_true')
    ap.add_argument('--only', default='')
    args = ap.parse_args()
    RAW = args.raw
    only = [p for p in args.only.split(',') if p]
    sounds = {}
    report = []
    for event, (fn, variants) in sorted(EVENTS.items()):
        names = []
        for v in range(variants):
            name = event if variants == 1 else f'{event}_{v + 1}'
            names.append(name)
            if only and not any(event.startswith(p) for p in only):
                continue
            x, role = fn(v)
            x = tone(event, np.asarray(x, dtype=np.float64))
            x = L.master(np.asarray(x, dtype=np.float64), ROLE[role])
            L.save_ogg(os.path.join(args.out, 'sounds', 'sfx', name + '.ogg'), x)
            if args.wav:
                L.save_wav(os.path.join('build', 'sfx_preview', name + '.wav'), x)
            report.append((name, role, round(L.dur(x), 2), round(L.loud_max(x), 1),
                           round(20 * np.log10(np.max(np.abs(x)) + 1e-9), 1)))
        sounds['sfx/' + event] = {
            'subtitle': 'subtitles.kimetsu.sfx.' + event.replace('/', '.'),
            'sounds': [{'name': 'kimetsu-eternal-night:sfx/' + n} for n in names],
        }
    path = os.path.join(args.out, 'sounds.json')
    if os.path.exists(path):
        # The data-driven arts' entries belong to install_sfx.py: keep them.
        with open(path, encoding='utf-8') as fh:
            for key, entry in json.load(fh).items():
                if key.split('/')[1] in ART_CATEGORIES:
                    sounds[key] = entry
        sounds = {k: sounds[k] for k in sorted(sounds)}
    with open(path, 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(sounds, fh, indent=2)
        fh.write('\n')
    with open(os.path.join(RAW, 'used.json'), 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(sorted(USED), fh, indent=1)
    for r in report:
        print('%-26s %-12s %5.2fs  L%6.1f  pk%5.1f' % r)
    print(f'{len(EVENTS)} events, {len(report)} files, {len(USED)} sources')


if __name__ == '__main__':
    main()
