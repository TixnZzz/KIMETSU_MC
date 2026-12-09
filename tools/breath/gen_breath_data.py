"""Builds the JSON of the 12 new breathing styles (11 forms each) from the design doc.

Run: python tools/breath/gen_breath_data.py [--doc design/KIMETSU_BREATHING_12_STYLES_11_SKILLS.md]

Numbers that come from the doc (per form table + detail block):
  name, cooldown, hit count, coefficient per hit, max targets, startup / active ticks.
Everything else (shape of each step, visuals, movement) is authored below, one
line per form, with the doc's hitbox sizes. Shapes are steps a small server engine
runs (ability/breath/BreathEngine) and the client draws (client/vfx/BreathFx);
the animation builder (tools/anim/build_breath_anims.py) reads the same steps.

Writes:
  src/main/resources/kimetsu-eternal-night/ability/<style>/form_<n>.json
  tools/breath/out/lang_breath.json (merged into en_us.json by merge_lang.py)

Step kinds (s<i>.kind): 0 MOVE, 1 CAPSULE, 2 SECTOR, 3 SPHERE, 4 PROJECTILE,
5 ZONE, 6 COUNTER, 7 GUARD, 8 BUFF.  Local frame: f forward, s right, h up (feet).
Visual codes (s<i>.vis): see VIS below; the client keeps the same numbers.
"""
import argparse
import json
import math
import os
import re
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
DATA = os.path.join(ROOT, 'src', 'main', 'resources', 'kimetsu-eternal-night', 'ability')
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out')

# style id, skill id base, header word in the doc
STYLES = [
    ('thunder', 400, 'THUNDER'), ('wind', 500, 'WIND'), ('stone', 600, 'STONE'), ('mist', 700, 'MIST'),
    ('serpent', 800, 'SERPENT'), ('sound', 900, 'SOUND'), ('insect', 1000, 'INSECT'), ('flower', 1100, 'FLOWER'),
    ('love', 1200, 'LOVE'), ('beast', 1300, 'BEAST'), ('sun', 1400, 'SUN'), ('moon', 1500, 'MOON'),
]

MOVE, CAP, SEC, SPH, PROJ, ZONE, COUNTER, GUARD, BUFF = range(9)

VIS = dict(NONE=0, LINE=1, HCUT=2, VCUT=3, RISE=4, DIAG=5, SPIN=6, THRUST=7, BOLT=8, CURVE=9, SLAM=10,
           CONE=11, CLAW=12, XCUT=13, WAVE=14, FAN=15, ORBIT=16, CRACK=17, CRESCENT=18)
globals().update({'V_' + k: v for k, v in VIS.items()})

# effect codes (engine maps them to MobEffects)
E_SLOW, E_POISON, E_WEAK, E_GLOW, E_FATIGUE, E_SPEED, E_RESIST, E_REGEN, E_JUMP = range(1, 10)


# ----------------------------------------------------------------------------- doc parsing

def parse_doc(path):
    text = open(path, encoding='utf-8').read()
    styles = {}
    current = None
    detail = None
    for line in text.splitlines():
        m = re.match(r'## 3\. .*\((\w+)\)\s*$', line)
        if m:
            current = m.group(1)
            styles[current] = {}
            continue
        if current is None:
            continue
        if line.startswith('## 4'):
            current = None
            continue
        m = re.match(r'\| *(\d+) \| \*\*(.+?)\*\*<br>(.+?) \| (.+?) \| (.+?) \| (.+?) \| ([\d.]+) \| ([\d.]+)s / (\d+)t \| (\d+) \|', line)
        if m:
            slot = int(m.group(1))
            styles[current][slot] = dict(slot=slot, name=m.group(2).replace('’', "'"), tag=m.group(3).strip(),
                                         role=m.group(4), hitbox=m.group(5), hits=m.group(6),
                                         cd=int(m.group(9)), stamina=int(m.group(10)))
            continue
        m = re.match(r'### (\d+)\. ', line)
        if m:
            detail = styles[current].get(int(m.group(1)))
            continue
        if detail is not None and line.startswith('- **Hitbox:**'):
            mt = re.search(r'สูงสุด: (\d+)', line)
            st = re.search(r'startup (\d+) ticks และ active (\d+)', line)
            detail['max_targets'] = int(mt.group(1)) if mt else 3
            detail['startup'] = int(st.group(1)) if st else 4
            detail['active'] = int(st.group(2)) if st else 4
    for forms in styles.values():
        for p in forms.values():
            p['coefs'] = parse_coefs(p['hits'])
    return styles


def parse_coefs(s):
    if s.startswith('0 damage'):
        return []
    m = re.match(r'(\d+) .*?× \(([\d.+ ]+)\)', s)
    if m:
        return [float(x) for x in m.group(2).split('+')]
    m = re.match(r'(\d+) .*?× ([\d.]+)', s)
    n, c = int(m.group(1)), float(m.group(2))
    return [c] * n


# ----------------------------------------------------------------------------- step helpers

def spread(start, active, n):
    """n hit ticks spread over the active window."""
    if n <= 1:
        return [start]
    return [start + round(i * (active - 1) / (n - 1)) for i in range(n)]


def move(tick, dist, ticks, yaw=0, up=0.0, iframe=0, vis=V_NONE):
    return dict(kind=MOVE, tick=tick, dist=dist, ticks=max(1, ticks), yaw=yaw, up=up, iframe=iframe, vis=vis)


def cap(tick, coef, a, b, r, vis=V_LINE, mark=0, bend=0.0, side=1, **kw):
    """Capsule a (f,s,h) -> b; mark=1: from where the last MOVE started to b (relative to now)."""
    d = dict(kind=CAP, tick=tick, coef=coef, f0=a[0], s0=a[1], h0=a[2], f1=b[0], s1=b[1], h1=b[2], r=r,
             vis=vis, mark=mark, bend=bend, side=side)
    d.update(kw)
    return d


def sec(tick, coef, r, ang, h, vis=V_HCUT, side=1, yaw=0, up=1.1, **kw):
    d = dict(kind=SEC, tick=tick, coef=coef, r=r, ang=ang, h=h, vis=vis, side=side, yaw=yaw, up=up)
    d.update(kw)
    return d


def sph(tick, coef, f, r, ht=0.0, vis=V_SLAM, s=0.0, up=0.0, **kw):
    d = dict(kind=SPH, tick=tick, coef=coef, f=f, s=s, up=up, r=r, ht=ht, vis=vis)
    d.update(kw)
    return d


def proj(tick, coef, lanes, rng, width, speed, r, h=1.1, vis=V_CRESCENT, f=1.0, drop=0.0, **kw):
    d = dict(kind=PROJ, tick=tick, coef=coef, lanes=lanes, range=rng, width=width, speed=speed, r=r, h=h,
             vis=vis, f=f, drop=drop)
    d.update(kw)
    return d


def zone(tick, coef, f, r, ht, dur, pulses, eff=0, eff_ticks=0, eff_amp=0, vis=V_WAVE, trigger=0, delay=0):
    return dict(kind=ZONE, tick=tick, coef=coef, f=f, r=r, ht=ht, dur=dur, pulses=pulses, eff=eff,
                eff_ticks=eff_ticks, eff_amp=eff_amp, vis=vis, trigger=trigger, delay=delay)


def counter(tick, coef, win, arc, r, vis=V_HCUT, red=0.0):
    return dict(kind=COUNTER, tick=tick, coef=coef, win=win, arc=arc, r=r, vis=vis, red=red)


def guard(tick, win, red, arc=360, vis=V_ORBIT, r=1.6):
    return dict(kind=GUARD, tick=tick, win=win, red=red, arc=arc, vis=vis, r=r)


def buff(tick, eff, eff_ticks, eff_amp=0, r=0.0, allies=0, reveal=0.0, vis=V_WAVE):
    return dict(kind=BUFF, tick=tick, eff=eff, eff_ticks=eff_ticks, eff_amp=eff_amp, r=r, allies=allies,
                reveal=reveal, vis=vis)


# ----------------------------------------------------------------------------- archetypes
# p = parsed doc row (startup S, active A, coefs, max_targets). Each returns a list of steps.

def S(p):
    return p['startup']


def A(p):
    return p['active']


def dash_cut(p, dist, diam, vis=V_LINE, end_vis=V_HCUT, h=1.0, yaw=0, coefs=None, knock=0.25, **kw):
    """Dash `dist` during the active window; hits run along the dashed line (mark -> now)."""
    coefs = p['coefs'] if coefs is None else coefs
    s, a = S(p), A(p)
    steps = [move(max(0, s - 1), dist, max(2, a), yaw=yaw, vis=vis)]
    ticks = spread(s + 1, a, len(coefs)) if len(coefs) > 1 else [s + a]
    for i, (t, c) in enumerate(zip(ticks, coefs)):
        steps.append(cap(t, c, (0, 0, h), (1.2, 0, h), diam / 2.0, vis=end_vis if i == len(coefs) - 1 else V_NONE,
                         mark=1, side=1 if i % 2 == 0 else -1, knock=knock, **kw))
    return steps


def multi_dash(p, segs, seglen, diam, zig, coefs_per_seg, vis=V_LINE, h=1.0, final_vis=V_HCUT):
    """Zigzag dashes; every segment cuts its own line; the per-target cap limits the hits."""
    s, a = S(p), A(p)
    per = max(2, a // segs)
    steps = []
    for k in range(segs):
        t0 = s - 1 + k * per
        yaw = zig if k % 2 == 0 else -zig
        steps.append(move(t0, seglen, per, yaw=yaw, vis=vis))
        steps.append(cap(t0 + per, coefs_per_seg, (0, 0, h), (0.6, 0, h), diam / 2.0, mark=1,
                         vis=final_vis if k == segs - 1 else V_NONE, side=1 if k % 2 == 0 else -1))
    return steps


def sweep(p, r, ang, h, vises, lunge=0.0, coefs=None, up=1.1, ticks=None, **kw):
    """Front sector cuts, alternating sides; vises cycles over the hits."""
    coefs = p['coefs'] if coefs is None else coefs
    ticks = spread(S(p), A(p), len(coefs)) if ticks is None else ticks
    steps = []
    if lunge:
        steps.append(move(max(0, S(p) - 2), lunge, 3))
    for i, (t, c) in enumerate(zip(ticks, coefs)):
        steps.append(sec(t, c, r, ang, h / 2.0 + 0.6, vis=vises[i % len(vises)], side=1 if i % 2 == 0 else -1,
                         up=up + (0.25 * (i % 3) if len(coefs) > 2 else 0), **kw))
    return steps


def spin(p, r, h, coefs=None, vis=V_SPIN, lunge=0.0, **kw):
    return sweep(p, r, 360, h, [vis], lunge=lunge, coefs=coefs, **kw)


def thrust(p, length, width, h=1.2, lunge=0.6, coefs=None, vis=V_THRUST, **kw):
    coefs = p['coefs'] if coefs is None else coefs
    steps = []
    if lunge:
        steps.append(move(max(0, S(p) - 2), lunge, 3))
    for i, (t, c) in enumerate(zip(spread(S(p), A(p), len(coefs)), coefs)):
        off = 0.0 if len(coefs) == 1 else ((i % 3) - 1) * 0.35
        steps.append(cap(t, c, (0.3, off, h + off * 0.5), (length, off, h - off * 0.3), width / 2.0, vis=vis,
                         side=1 if i % 2 == 0 else -1, **kw))
    return steps


def fan(p, lanes, rng, width, speed, r, h=1.1, coef=None, vis=V_CRESCENT, drop=0.0, f=1.0, waves=1, **kw):
    """Projectile fan; the doc's hit count is the per-target cap (one hit per blade)."""
    coefs = p['coefs']
    steps = []
    for w in range(waves):
        c = coef if coef is not None else coefs[min(w, len(coefs) - 1)]
        steps.append(proj(S(p) + w * 3, c, lanes, rng, width, speed, r, h=h, vis=vis, drop=drop, f=f, **kw))
    return steps


def slam(p, f, r, leap=0.0, coefs=None, ht=1.0, vis=V_SLAM, arc_r=None, arc_ang=70, knock=0.3, **kw):
    """Leap (optional), overhead cut in front, ground impact sphere at f."""
    coefs = p['coefs'] if coefs is None else coefs
    s = S(p)
    steps = []
    if leap:
        steps.append(move(max(0, s - 4), 1.2, 3, up=leap))
    ticks = spread(s, A(p), len(coefs))
    for i, (t, c) in enumerate(zip(ticks, coefs)):
        if arc_r and i < len(coefs) - 1:
            steps.append(sec(t, c, arc_r, arc_ang, 2.0, vis=V_VCUT, side=1 if i % 2 == 0 else -1))
        else:
            steps.append(sph(t, c, f, r, ht=ht, vis=vis, knock=knock, **kw))
    return steps


def cross(p, length, width, h=1.2, lunge=0.8, coefs=None, vis=V_DIAG):
    coefs = p['coefs'] if coefs is None else coefs
    steps = []
    if lunge:
        steps.append(move(max(0, S(p) - 2), lunge, 3))
    ticks = spread(S(p), A(p), len(coefs))
    for i, (t, c) in enumerate(zip(ticks, coefs)):
        side = 1 if i % 2 == 0 else -1
        steps.append(cap(t, c, (0.6, -1.4 * side, h + 1.0), (length, 1.4 * side, h - 0.7), width / 2.0, vis=vis,
                         side=side))
    return steps


def cone(p, length, end_width, h, vis=V_CONE, coefs=None, **kw):
    ang = 2 * math.degrees(math.atan(end_width / 2.0 / length)) + 10
    return sweep(p, length, ang, h, [vis], coefs=coefs, **kw)


def evade(p, dist, yaw, graze_coef, diam=1.0, iframe=3, vis=V_LINE):
    s, a = S(p), A(p)
    steps = [move(max(0, s - 1), dist, max(2, a + 1), yaw=yaw, iframe=iframe, vis=vis)]
    if graze_coef:
        steps.append(cap(s + a + 1, graze_coef, (0, 0, 1.0), (0.3, 0, 1.0), diam / 2.0, mark=1, vis=V_NONE))
    return steps


def parry(p, arc, r, coef, win=None, red=0.0, vis=V_HCUT):
    return [counter(S(p), coef, win or max(4, A(p) + 2), arc, r, vis=vis, red=red)]


# ----------------------------------------------------------------------------- lock-on kit
# A cast locks on to the enemy in view: steps face it, home() dashes are measured from it
# (tf past it, ts beside it; dist/yaw are the fallback with no enemy). Aerial moves CATCH
# first: the caught enemy is held at (gf ahead, gh above the caster's feet) until a SPIKE.

def home(t, tf=-2.4, ts=0.0, ticks=2, dist=3.0, yaw=0, up=0.0, hang=0, flip=0, iframe=0, vis=V_NONE):
    d = move(t, dist, ticks, yaw=yaw, up=up, iframe=iframe, vis=vis)
    d.update(home=1, tf=tf, ts=ts, hang=hang, flip=flip)
    return d


def rise(t, up=0.95, hang=14, ticks=3, dist=0.0, flip=0, iframe=0):
    """Leap (flip 1 backflip, 2 front flip, 3 upside down) and hover while cutting."""
    d = move(t, dist, ticks, up=up, iframe=iframe)
    d.update(hang=hang, flip=flip)
    return d


def catch(t, coef, dur, gf=1.8, gh=0.0, r=3.0, ang=220, vis=V_RISE, **kw):
    return sec(t, coef, r, ang, 3.0, vis=vis, up=1.2, grab=dur, gf=gf, gh=gh, **kw)


def pin(t, dur, coef=0.0, gf=1.8, r=3.0, ang=240, vis=V_NONE, **kw):
    """Hold the enemy on the ground so a long combo keeps landing."""
    return catch(t, coef, dur, gf=gf, gh=0.0, r=r, ang=ang, vis=vis, **kw)


def spiked(step, v=1.6):
    step['spike'] = v
    return step


def zig(t0, coefs, pts, per=2, h=1.0, vis=V_BOLT, cut_vis=V_NONE, final_vis=V_HCUT, bend=0.0, iframe=0, **kw):
    """Chain of homing dashes around/through the enemy; every leg cuts the line it ran."""
    steps = []
    for i, (c, (tf, ts)) in enumerate(zip(coefs, pts)):
        t = t0 + i * per
        steps.append(home(t, tf, ts, ticks=per, dist=3.2, yaw=55 if i % 2 == 0 else -55, vis=vis, iframe=iframe))
        last = i == len(coefs) - 1
        sd = 1 if i % 2 == 0 else -1
        steps.append(cap(t + per, c, (0, 0, h), (0.4, 0, h), 0.8, mark=1, vis=final_vis if last else cut_vis,
                         side=sd, bend=bend * sd, **kw))
    return steps


def shower(t0, coefs, F=1.8, h=1.0, top=3.8, per=1, r=0.7, vis=V_VCUT, spread_s=1.6, **kw):
    """Cuts falling from above through the enemy."""
    out = []
    for i, c in enumerate(coefs):
        sd = 1 if i % 2 == 0 else -1
        s = sd * spread_s * (0.35 + 0.65 * ((i * 3) % 4) / 3.0)
        out.append(cap(t0 + i * per, c, (F - 1.2 + (i % 3) * 0.4, s, h + top), (F + 0.4, -s * 0.5, h - 0.8), r,
                       vis=vis, side=sd, **kw))
    return out


# ----------------------------------------------------------------------------- designs v3 (remake)
# Every form re-choreographed (owner 2026-12-03: "new patterns, the old ones are weak").
# Sizes here are BASE sizes; amplify() scales them x1.7 (ultimates x2.0) afterwards.
# Coefficients are the doc's, one per listed hit; steps with coef 0 are visual only
# (drawn by the client, no damage) and give each pattern its shape.

def on(n, coefs):
    """Spread len(coefs) hits over n slots, the last slot always a hit: list of coef or 0."""
    k = len(coefs)
    out = [0.0] * n
    if k == 0:
        return out
    picks = [round((i + 1) * n / k) - 1 for i in range(k)]
    for i, idx in enumerate(picks):
        out[min(n - 1, max(0, idx))] = coefs[i]
    return out


def blitz(t0, legs, length, yaws, per=2, h=1.0, vis=V_BOLT, cut_vis=V_NONE, final_vis=V_HCUT, iframe=0, bend=0.0, **kw):
    """Chained dashes; legs = list of coefs (0 = no hit); each leg cuts the line it ran."""
    steps = []
    for i, c in enumerate(legs):
        t = t0 + i * per
        steps.append(move(t, length, per, yaw=yaws[i % len(yaws)], vis=vis, iframe=iframe))
        last = i == len(legs) - 1
        steps.append(cap(t + per, c, (0, 0, h), (0.8, 0, h), 0.7, mark=1, vis=final_vis if last else cut_vis,
                         side=1 if i % 2 == 0 else -1, bend=bend * (1 if i % 2 == 0 else -1), **kw))
    return steps


def around(t0, coefs, F, R, angles, per=1, h=1.1, vis=V_HCUT, r=0.6, tilt=0.0, **kw):
    """Cuts through a point F ahead, each from another angle (clones / compound eye / star)."""
    steps = []
    for i, (c, a) in enumerate(zip(coefs, angles)):
        ra = math.radians(a)
        df, ds = math.cos(ra) * R, math.sin(ra) * R
        dh = tilt * (1 if i % 2 == 0 else -1)
        steps.append(cap(t0 + i * per, c, (F - df, -ds, h + dh), (F + df, ds, h - dh), r, vis=vis,
                         side=1 if i % 2 == 0 else -1, **kw))
    return steps


def march(t0, coefs, start, step, r, ht=0.0, per=2, vis=V_SLAM, s=0.0, **kw):
    """A line of bursts walking away from the caster (quake, rolling boulder, beats)."""
    return [sph(t0 + i * per, c, start + i * step, r, ht=ht, vis=vis, s=s, **kw) for i, c in enumerate(coefs)]


def whirl(t0, coefs, r, dist, per=3, h=2.6, vis=V_SPIN, **kw):
    """Advancing spins: a short push then a full turn, again and again."""
    steps = []
    for i, c in enumerate(coefs):
        t = t0 + i * per
        if dist:
            steps.append(move(t, dist / max(1, len(coefs)), 2))
        steps.append(sec(t + 1, c, r, 360, h, vis=vis, side=1 if i % 2 == 0 else -1, up=1.0 + 0.3 * (i % 3), **kw))
    return steps


def leap(t, up=0.9, dist=0.8, ticks=3):
    return move(t, dist, ticks, up=up)


def rain(t0, coef, lanes, f, width, h=5.0, speed=0.18, drop=0.55, r=0.6, waves=1, vis=V_CRESCENT, **kw):
    """Blades falling from above in front of the caster."""
    rng = speed * max(3, int(h / drop) + 2)
    return [proj(t0 + w * 3, coef, lanes, rng, width, speed, r, h=h + 0.3 * w, vis=vis, f=f + w * 0.8, drop=drop, **kw)
            for w in range(waves)]


def wave(t0, coef, lanes, rng, width, speed=1.0, r=0.8, h=1.1, vis=V_CRESCENT, **kw):
    return proj(t0, coef, lanes, rng, width, speed, r, h=h, vis=vis, **kw)


def lasso(t0, coefs, F, R, per=1, h=1.1, vis=V_CURVE, r=0.55):
    """Arcs that run around a point ahead (coil, choke, orbit)."""
    steps = []
    n = len(coefs)
    for i, c in enumerate(coefs):
        a0 = math.radians(360.0 * i / n)
        a1 = math.radians(360.0 * (i + 1) / n)
        steps.append(cap(t0 + i * per, c, (F + math.cos(a0) * R, math.sin(a0) * R, h + 0.15 * (i % 2)),
                         (F + math.cos(a1) * R, math.sin(a1) * R, h), r, vis=vis, bend=R * 0.3))
    return steps


def thunder(f):
    c = lambda n: f[n]['coefs']
    return {
        # CANON iai: crouch, one flash through the target, the cut lands behind it.
        1: ([home(S(f[1]) - 1, 3.2, 0, ticks=2, dist=7.5, vis=V_BOLT),
             cap(S(f[1]) + 1, c(1)[0], (0, 0, 1.0), (0.4, 0, 1.0), 0.9, mark=1, vis=V_HCUT, eff=E_SLOW,
                 eff_ticks=6, eff_amp=2)], {}),
        # Sixfold: six flashes ricocheting through the target from alternating sides.
        2: (zig(S(f[2]) - 1, on(6, c(2)), [(1.5, 3.2), (1.5, -3.2), (-2.5, 3.0), (3.0, 2.0), (-2.5, -3.0), (3.4, 0)],
                per=2), dict(max_hits=3)),
        # Eightfold: an eight-pointed star of flashes, every line crossing the target.
        3: ([pin(S(f[3]) - 1, 22, r=6.0)] +
            zig(S(f[3]), on(8, c(3)), [(3.5, 0), (-2.5, 2.5), (0, -3.5), (2.5, 2.5), (-3.5, 0), (2.5, -2.5), (0, 3.5),
                                       (3.4, 0)], per=2), dict(max_hits=4)),
        # CANON Rice Spirit: five arcing electric slashes in one breath, bolts jumping off each.
        4: ([home(S(f[4]) - 2, -2.2, 0, ticks=2, dist=1.0), pin(S(f[4]) - 1, 10)] +
            [sec(S(f[4]) + i, cc, 3.8, 160, 2.6, vis=v, side=sd, up=u) for i, (cc, v, sd, u) in
             enumerate(zip(on(5, c(4)), [V_HCUT, V_DIAG, V_RISE, V_DIAG, V_HCUT], [1, -1, 1, -1, 1],
                           [1.8, 1.0, 0.6, 1.5, 1.0]))] +
            [wave(S(f[4]) + 2, 0.0, 5, 7.0, 7.0, speed=1.6, r=0.4, vis=V_BOLT)], dict(max_hits=3)),
        # CANON Thunder Swarm: the target is boxed in, slashes arriving from every side.
        5: ([home(S(f[5]) - 2, -2.2, 0, ticks=2, dist=1.0), pin(S(f[5]) - 1, 16)] +
            around(S(f[5]) + 1, on(8, c(5)), 1.8, 2.6, [0, 135, 270, 45, 180, 315, 90, 225], per=1, tilt=0.9,
                   vis=V_BOLT), dict(max_hits=4)),
        # Distant Thunder: a long rail of lightning.
        6: ([wave(S(f[6]), c(6)[0], 1, 14.0, 0.0, speed=2.4, r=0.6, vis=V_BOLT, eff=E_SLOW, eff_ticks=8, eff_amp=1),
             wave(S(f[6]) + 1, 0.0, 2, 12.0, 3.0, speed=2.2, r=0.4, vis=V_BOLT)], {}),
        # CANON Heat Lightning: low rising slash - a bolt climbs from the blade and carries the target up.
        7: ([home(S(f[7]) - 2, -2.2, 0, ticks=2, dist=2.0, vis=V_BOLT),
             catch(S(f[7]), c(7)[0], 14, eff=E_SLOW, eff_ticks=20, eff_amp=1),
             rise(S(f[7]) + 1, up=0.9, hang=9),
             spiked(cap(S(f[7]) + 7, c(7)[1], (0.3, 0.4, -0.8), (2.4, -0.4, 4.0), 1.0, vis=V_BOLT), 0.9)], {}),
        # CANON Rumble and Flash: planted stance, strikes hammer the target from several directions.
        8: ([pin(S(f[8]) - 2, 12, r=6.0, ang=90),
             cap(S(f[8]), c(8)[0], (1.8, -3.0, 6.0), (1.8, 0.2, 0.2), 1.0, vis=V_BOLT),
             cap(S(f[8]) + 2, 0.0, (4.5, 2.0, 6.0), (1.8, 0.0, 0.2), 0.6, vis=V_BOLT, side=-1),
             cap(S(f[8]) + 4, 0.0, (-0.5, 2.5, 6.0), (1.8, 0.0, 0.2), 0.6, vis=V_BOLT),
             spiked(sph(S(f[8]) + 7, c(8)[1], 1.8, 2.8, ht=2.2, vis=V_CRACK), 0.1)] +
            march(S(f[8]) + 7, [0.0, 0.0], 4.0, 2.0, 1.2, vis=V_CRACK), {}),
        # Godlike Speed: gone, behind, back through - one visible cut after three flashes.
        9: (zig(S(f[9]) - 1, [0.0, 0.0, c(9)[0]], [(4.0, 2.5), (-4.0, -2.0), (4.0, 0)], per=1, iframe=2), {}),
        # Scourge Biting Thunder: bolts snap shut on it one after another.
        10: ([home(S(f[10]) - 2, -2.8, 0, ticks=2, dist=1.0), pin(S(f[10]) - 1, 14, r=5.0)] +
             march(S(f[10]), on(5, c(10)), 1.2, 0.35, 1.5, ht=2.0, per=2, vis=V_SLAM), dict(max_hits=3)),
        # CANON Honoikazuchi no Kami: low stance, the blade becomes a lightning dragon, a dash through the neck.
        11: ([guard(0, S(f[11]), 0.5, vis=V_NONE),
              pin(S(f[11]) - 1, 18, r=8.0, ang=100),
              home(S(f[11]), 4.5, 0, ticks=3, dist=9.0, vis=V_BOLT, iframe=5),
              cap(S(f[11]) + 3, c(11)[0], (0, 0, 1.0), (0.4, 0, 1.0), 1.2, mark=1, vis=V_BOLT),
              spiked(sph(S(f[11]) + A(f[11]) - 2, c(11)[1], 1.8, 3.0, ht=2.5, vis=V_SLAM, knock=0.6), 0.2)], {}),
    }


def wind(f):
    c = lambda n: f[n]['coefs']
    return {
        # CANON Dust Whirlwind Cutter: a cyclone-wrapped dash straight through.
        1: ([home(S(f[1]) - 1, 3.0, 0, ticks=4, dist=4.5, vis=V_LINE)] +
            [sec(S(f[1]) + i * 2, cc, 2.8, 360, 2.4, vis=V_SPIN, side=1 if i % 2 == 0 else -1, up=0.8 + 0.4 * i)
             for i, cc in enumerate(c(1))], dict(max_hits=3)),
        # CANON Claws-Purifying Wind: blade high on the right, four vertical rakes in a row.
        2: ([home(S(f[2]) - 2, -2.8, 0, ticks=2, dist=1.0), pin(S(f[2]) - 1, 8)] +
            [cap(S(f[2]) + i, cc, (0.6, (i - 1.5) * 0.45, 3.8), (2.6, (i - 1.5) * 0.35, -0.2), 0.75, vis=V_CLAW)
             for i, cc in enumerate(c(2))], {}),
        # Clear Storm Wind Tree: guard, then a rising tornado that lifts.
        3: ([guard(S(f[3]) - 2, A(f[3]), 0.45, vis=V_NONE)] +
            [sec(t, cc, 2.8, 360, 3.6, vis=V_SPIN, up=1.0 + i, lift=0.35) for i, (t, cc) in
             enumerate(zip(spread(S(f[3]), A(f[3]), 2), c(3)))] +
            [zone(S(f[3]), 0.0, 0.0, 2.4, 3.0, 12, 0, vis=V_WAVE)], {}),
        # CANON Rising Dust Storm: from below, a whirlwind scoops the target up; cut it at the top.
        4: ([home(S(f[4]) - 3, -2.0, 0, ticks=3, dist=2.0),
             catch(S(f[4]), c(4)[0], 18, vis=V_SPIN),
             rise(S(f[4]) + 1, up=1.0, hang=12),
             sec(S(f[4]) + 4, 0.0, 3.0, 360, 2.0, vis=V_SPIN, up=0.4),
             sec(S(f[4]) + 7, 0.0, 3.0, 360, 2.0, vis=V_SPIN, up=1.4, side=-1),
             spiked(sec(S(f[4]) + 11, c(4)[1], 3.2, 220, 2.5, vis=V_XCUT, up=1.2), 1.4)], {}),
        # CANON Cold Mountain Wind: take it up, get above it, ringed arcs that grow as they fall.
        5: ([home(S(f[5]) - 5, -2.0, 0, ticks=2, dist=2.0), catch(S(f[5]) - 3, 0.0, 22, gh=-1.4),
             rise(S(f[5]) - 2, up=1.1, hang=16)] +
            [sph(S(f[5]) + i * 4, cc, 1.8, 1.4 + i * 0.7, vis=V_SPIN, up=-0.4 - i * 0.2)
             for i, cc in enumerate(c(5))] +
            [spiked(shower(S(f[5]) + 12, [0.0], h=-0.4, top=2.4)[0], 1.6)], dict(max_hits=3)),
        # CANON Black Wind Mountain Mist: the torso wrenches round in an uppercut, a tornado of cuts.
        6: ([home(S(f[6]) - 2, -2.2, 0, ticks=2, dist=1.0),
             catch(S(f[6]), c(6)[0], 10, gh=1.0, eff=E_WEAK, eff_ticks=30),
             sec(S(f[6]) + 2, 0.0, 2.6, 360, 3.5, vis=V_SPIN, up=0.5),
             sec(S(f[6]) + 4, 0.0, 3.0, 360, 3.5, vis=V_SPIN, up=2.0, side=-1),
             spiked(cap(S(f[6]) + 7, c(6)[1], (0.4, 1.6, 0.2), (2.6, -1.6, 4.0), 1.0, vis=V_RISE), 0.4)], {}),
        # CANON Gale, Sudden Gusts: leap, hang upside down over the target and shred it from above.
        7: ([home(S(f[7]) - 5, -1.8, 0, ticks=2, dist=1.5), catch(S(f[7]) - 3, 0.0, 24, gf=1.0, gh=-2.0),
             rise(S(f[7]) - 2, up=1.15, hang=16, flip=3)] +
            shower(S(f[7]) + 2, on(9, c(7)), F=1.0, h=-1.1, top=2.2, per=1, vis=V_CRESCENT) +
            [spiked(sph(S(f[7]) + 13, 0.0, 1.0, 2.4, vis=V_SPIN, up=-1.4), 1.7)], dict(max_hits=3)),
        # CANON Primary Gale Slash: leap and swing circular torrents into the lifted target.
        8: ([home(S(f[8]) - 5, -3.0, 0, ticks=2, dist=1.0), catch(S(f[8]) - 3, 0.0, 22, r=4.0),
             rise(S(f[8]) - 2, up=0.95, hang=16)] +
            [sec(S(f[8]) + i * 4, cc, 3.4, 360, 2.2, vis=V_SPIN, up=0.6 + 0.5 * i, side=1 if i % 2 == 0 else -1)
             for i, cc in enumerate(c(8))] +
            [wave(S(f[8]) + 12, 0.0, 1, 8.0, 0.0, speed=1.4, r=1.2),
             spiked(sec(S(f[8]) + 12, 0.0, 3.0, 200, 2.0, vis=V_CRESCENT), 1.2)], dict(max_hits=3)),
        # CANON Idaten Typhoon: backflip, inverted over the target, a gust that carves everything below.
        9: ([home(S(f[9]) - 6, -1.6, 0, ticks=2, dist=1.5), catch(S(f[9]) - 4, 0.0, 28, gf=1.0, gh=-1.6),
             rise(S(f[9]) - 3, up=1.15, hang=20, flip=1)] +
            [sph(S(f[9]) + 1 + i * 3, cc, 1.0, 2.2 + i * 0.4, vis=V_SPIN, up=-0.8)
             for i, cc in enumerate(c(9)[:3])] +
            [rise(S(f[9]) + 11, up=-1.3, hang=0, ticks=3),
             spiked(sph(S(f[9]) + 13, c(9)[3], 1.0, 3.4, ht=3.0, vis=V_SPIN), 1.8)], dict(max_hits=4)),
        # Crosswind Reversal: slip aside (i-frames), counter cut on the way back.
        10: ([move(0, 2.0, 2, yaw=-90, iframe=3)] + parry(f[10], 150, 3.0, c(10)[0], win=A(f[10]) + 4) +
             [sec(S(f[10]) + 1, 0.0, 3.0, 150, 2.0, vis=V_HCUT)], {}),
        # Idaten Tempest Breaker: scoop up, two storms of blades in the air, then ride it into the ground.
        11: ([home(S(f[11]) - 8, -2.0, 0, ticks=3, dist=3.0), catch(S(f[11]) - 5, 0.0, 34, r=4.0, vis=V_SPIN),
              rise(S(f[11]) - 4, up=1.15, hang=28)] +
             around(S(f[11]), [c(11)[0], 0.0, 0.0, 0.0], 1.8, 2.8, [0, 90, 45, 135], per=1, tilt=1.2, vis=V_CLAW) +
             shower(S(f[11]) + 5, [c(11)[1], 0.0, 0.0, 0.0, 0.0], per=1, vis=V_CRESCENT) +
             [sec(S(f[11]) + 11, 0.0, 3.4, 360, 3.0, vis=V_SPIN),
              rise(S(f[11]) + A(f[11]) - 2, up=-1.4, hang=0, ticks=3),
              spiked(sph(S(f[11]) + A(f[11]) + 1, c(11)[2], 1.8, 3.6, ht=3.5, vis=V_SPIN, knock=0.7), 1.9)],
             dict(max_hits=3)),
    }


def stone(f):
    c = lambda n: f[n]['coefs']
    return {
        # Serpentinite Bipolar: flail flies out left and right, the axe comes back down the middle.
        1: ([wave(S(f[1]), c(1)[0], 2, 8.0, 4.0, speed=1.0, r=0.6, vis=V_THRUST),
             wave(S(f[1]) + 5, c(1)[1], 1, 8.0, 0.0, speed=1.2, r=0.8, vis=V_THRUST)], dict(max_hits=2)),
        # CANON Upper Smash: flail and axe thrown in a pincer, the chain snaps and the flail rebounds from above.
        2: ([cap(S(f[2]), c(2)[0], (0.3, -2.6, 0.2), (2.4, 0.3, 1.6), 0.8, vis=V_CURVE, bend=-1.8, grab=12, gf=2.4,
                 gh=1.2),
             cap(S(f[2]), 0.0, (0.3, 2.6, 0.2), (2.4, -0.3, 1.6), 0.8, vis=V_CURVE, bend=1.8, side=-1),
             cap(S(f[2]) + 4, 0.0, (1.0, -2.0, 2.0), (3.2, 2.0, 2.4), 0.5, vis=V_ORBIT, bend=1.2),
             spiked(cap(S(f[2]) + A(f[2]) - 1, c(2)[1], (0.3, 0, 5.5), (2.6, 0, 0.8), 1.2, vis=V_SLAM, knock=0.2), 1.6),
             sph(S(f[2]) + A(f[2]) + 1, 0.0, 2.4, 2.2, ht=1.2, vis=V_CRACK)], {}),
        # Stone Skin: the chain spins a wall; any hit is answered.
        3: ([guard(S(f[3]), A(f[3]) + 2, 0.6)] + parry(f[3], 360, 2.8, c(3)[0], win=A(f[3]) + 4, vis=V_SPIN) +
            [sec(S(f[3]) + 1, 0.0, 2.6, 360, 2.0, vis=V_ORBIT)], {}),
        # Volcanic Rock: two wide flail swings, the ground erupts after each.
        4: ([sec(S(f[4]), c(4)[0], 4.6, 80, 2.2, vis=V_HCUT, yaw=-35),
             sec(S(f[4]) + 3, c(4)[1], 4.6, 80, 2.2, vis=V_HCUT, yaw=35, side=-1)] +
            march(S(f[4]) + 1, [0.0, 0.0, 0.0], 2.5, 1.5, 1.2, ht=1.5, s=-1.5, vis=V_CRACK) +
            march(S(f[4]) + 4, [0.0, 0.0, 0.0], 2.5, 1.5, 1.2, ht=1.5, s=1.5, vis=V_CRACK), dict(max_hits=2)),
        # Arcs of Justice: flail, axe, flail; the last lands as a crater.
        5: ([cap(S(f[5]), c(5)[0], (0.3, -1.6, 2.6), (4.2, 1.6, 0.4), 0.9, vis=V_DIAG),
             cap(S(f[5]) + 4, c(5)[1], (0.3, 1.6, 2.6), (4.2, -1.6, 0.4), 0.9, vis=V_DIAG, side=-1),
             sph(S(f[5]) + A(f[5]) - 1, c(5)[2], 3.0, 2.2, ht=1.4, vis=V_SLAM)], {}),
        # Earth-Shattering Morningstar: leap in, come down with the flail, cracks run out.
        6: ([home(S(f[6]) - 6, -2.6, 0, ticks=3, dist=1.5, up=0.8),
             rise(S(f[6]) - 3, up=-0.9, hang=0, ticks=3),
             sph(S(f[6]), c(6)[0], 1.6, 3.0, ht=2.0, vis=V_CRACK, eff=E_SLOW, eff_ticks=6, eff_amp=3)] +
            march(S(f[6]) + 2, [0.0, 0.0, 0.0], 4.0, 2.0, 1.4, vis=V_CRACK), {}),
        # Raging Boulder: the rolling boulder catches it and keeps grinding.
        7: ([home(S(f[7]) - 2, -2.8, 0, ticks=2, dist=0.0), pin(S(f[7]) - 1, 14, r=5.0)] +
            march(S(f[7]), on(5, c(7)), 1.0, 0.45, 1.5, ht=1.6, per=2, vis=V_SLAM, knock=0.1), dict(max_hits=2)),
        # Dance of Divine Protection: chain orbit guard, answer with an orbit sweep.
        8: ([guard(S(f[8]), A(f[8]), 0.65)] +
            parry(f[8], 360, 3.0, c(8)[0], win=A(f[8]), red=0.65, vis=V_SPIN) +
            [sec(S(f[8]) + i * 3, 0.0, 2.6, 360, 2.0, vis=V_ORBIT) for i in range(3)], {}),
        # Demolishing Blow: seize it, rise together, drive it into the ground.
        9: ([home(S(f[9]) - 8, -2.0, 0, ticks=3, dist=2.0), catch(S(f[9]) - 5, 0.0, 14, gh=-0.4),
             rise(S(f[9]) - 4, up=1.15, hang=6),
             rise(S(f[9]) - 1, up=-1.4, hang=0, ticks=3),
             spiked(sph(S(f[9]) + 1, c(9)[0], 1.8, 3.0, ht=4.0, vis=V_SLAM, knock=0.3), 2.0)] +
            march(S(f[9]) + 3, [0.0, 0.0, 0.0], 3.2, 1.2, 1.2, ht=2.0, per=1, vis=V_CRACK), {}),
        # Faultline Advance: step, the earth splits in a line, then again beside it.
        10: ([move(S(f[10]) - 2, 1.5, 3),
              cap(S(f[10]), c(10)[0], (0.5, -0.4, 0.2), (8.0, -0.4, 0.2), 0.9, vis=V_CRACK, eff=E_SLOW,
                  eff_ticks=12, eff_amp=0),
              cap(S(f[10]) + 4, c(10)[1], (0.5, 0.6, 0.2), (8.5, 0.6, 0.2), 0.9, vis=V_CRACK, side=-1)] +
             march(S(f[10]) + 1, [0.0, 0.0, 0.0], 3.0, 2.2, 1.0, ht=1.2, vis=V_CRACK), dict(max_hits=2)),
        # Mountain's Wrath: quake pins it, the chain hoists it, the mountain comes down on top.
        11: ([sph(S(f[11]), c(11)[0], 0.0, 3.4, ht=1.5, vis=V_CRACK, knock=0.0)] +
             march(S(f[11]) + 2, [0.0, 0.0, 0.0, 0.0], 3.0, 2.0, 1.2, ht=2.5, vis=V_SLAM) +
             [catch(S(f[11]) + 4, 0.0, 22, r=5.0, ang=360, vis=V_ORBIT),
              rise(S(f[11]) + 5, up=1.1, hang=10),
              sec(S(f[11]) + 9, c(11)[1], 3.6, 360, 2.5, vis=V_ORBIT),
              rise(S(f[11]) + A(f[11]) - 2, up=-1.4, hang=0, ticks=3),
              spiked(sph(S(f[11]) + A(f[11]) + 1, c(11)[2], 1.8, 3.8, ht=4.0, vis=V_SLAM, knock=0.8), 2.0)], {}),
    }


def mist(f):
    c = lambda n: f[n]['coefs']
    return {
        # CANON Low Clouds, Distant Haze: one plain, pointed thrust out of the haze.
        1: ([home(S(f[1]) - 2, -2.0, 0, ticks=2, dist=1.4),
             cap(S(f[1]), c(1)[0], (0.2, 0, 1.2), (6.0, 0, 1.2), 0.5, vis=V_THRUST, eff=E_SLOW, eff_ticks=6, eff_amp=1),
             zone(S(f[1]) - 2, 0.0, 0.5, 1.6, 1.5, 12, 0, vis=V_WAVE)], {}),
        # CANON Eight-Layered Mist: eight forward cuts stacked on top of each other.
        2: ([home(S(f[2]) - 2, -2.2, 0, ticks=2, dist=1.5), pin(S(f[2]) - 1, 14)] +
            [cap(S(f[2]) + i, cc, (0.4, sd * 1.9, 1.0 + h), (3.2, -sd * 1.9, 1.0 - h), 0.55, vis=V_CURVE,
                 side=1 if sd > 0 else -1, bend=sd * 0.9)
             for i, (cc, sd, h) in enumerate(zip(on(8, c(2)), [1, -1] * 4, [1.4, 0.4, -0.8, 1.0, 0.0, -1.0, 0.8, 0.0]))],
            dict(max_hits=4)),
        # Scattering Mist Splash: a wide ring cut that leaves mist behind.
        3: ([sec(S(f[3]), c(3)[0], 3.6, 360, 2.4, vis=V_SPIN),
             zone(S(f[3]), 0.0, 0.0, 3.0, 2.0, 30, 0, eff=E_SLOW, eff_ticks=20, eff_amp=0, vis=V_WAVE)], {}),
        # CANON Shifting Flow Slash: low sprint, then a drawn upward cut at the head.
        4: ([zone(S(f[4]) - 3, 0.0, 0.0, 1.8, 1.5, 12, 0, vis=V_WAVE),
             home(S(f[4]) - 3, -1.4, 0, ticks=3, dist=4.0, vis=V_LINE, iframe=2),
             cap(S(f[4]) + 1, c(4)[0], (0.2, 0.8, 0.1), (2.4, -0.8, 3.0), 1.0, vis=V_RISE)], {}),
        # CANON Sea of Clouds and Haze: a blur of a charge, then a wide flurry.
        5: ([home(S(f[5]) - 3, -2.2, 0, ticks=3, dist=4.0, vis=V_LINE), pin(S(f[5]), 12, r=4.0)] +
            [sec(S(f[5]) + 1 + i, cc, 3.8, 150, 2.6, vis=v, side=1 if i % 2 == 0 else -1, up=u)
             for i, (cc, v, u) in enumerate(zip(on(7, c(5)), [V_HCUT, V_DIAG, V_RISE, V_HCUT, V_DIAG, V_VCUT, V_HCUT],
                                                [1.0, 1.6, 0.7, 1.8, 1.2, 1.0, 0.8]))], dict(max_hits=4)),
        # CANON Lunar Dispersing Mist: backflip into the air, upside down, a wide fall of cuts below.
        6: ([home(S(f[6]) - 6, -1.8, 0, ticks=2, dist=1.0), catch(S(f[6]) - 4, 0.0, 24, gh=-1.8, r=4.0),
             rise(S(f[6]) - 3, up=1.1, hang=18, flip=1)] +
            shower(S(f[6]) + 1, on(12, [c(6)[0]] * 5), h=-0.9, top=2.4, per=1, vis=V_CRESCENT, spread_s=3.0, r=1.4) +
            [spiked(sph(S(f[6]) + 14, 0.0, 1.8, 2.6, vis=V_WAVE, up=-1.4), 1.2)], dict(max_hits=5)),
        # Obscuring Clouds: a mist field that slows, the caster speeds up inside.
        7: ([zone(S(f[7]), c(7)[0], 0.0, 3.6, 2.5, 60, 1, eff=E_SLOW, eff_ticks=24, eff_amp=0, vis=V_WAVE),
             buff(S(f[7]), E_SPEED, 60, 1)] +
            around(S(f[7]) + 2, [0.0, 0.0, 0.0], 0.0, 3.0, [0, 120, 240], per=2), {}),
        # Veil Step: slip aside, graze on the way.
        8: (evade(f[8], 2.6, 80, c(8)[0], iframe=3) + [cap(S(f[8]) + 1, 0.0, (0, -2, 1.1), (0, 0, 1.1), 0.4, vis=V_LINE)],
            {}),
        # Mist Mirror: step back, any hit lets you appear and cut.
        9: ([move(0, 1.2, 2, yaw=180)] + parry(f[9], 160, 3.4, c(9)[0], win=6, vis=V_XCUT), {}),
        # Silent Haze Thrust: vanish in mist, reappear already running the target through.
        10: ([zone(0, 0.0, 0.0, 1.5, 2.0, 10, 0, vis=V_WAVE),
              home(S(f[10]) - 1, -1.8, 0, ticks=2, dist=5.5, iframe=3),
              cap(S(f[10]) + 1, c(10)[0], (0.2, 0, 1.2), (4.5, 0, 1.2), 0.55, vis=V_THRUST, eff=E_SLOW, eff_ticks=10,
                  eff_amp=0)], {}),
        # Oboro: slow as a drifting cloud, then gone - blinks around a held target, the curtain closes.
        11: ([zone(S(f[11]) - 8, 0.0, 2.0, 3.5, 3.0, 40, 0, vis=V_WAVE), pin(S(f[11]) - 2, 24, r=5.0)] +
             zig(S(f[11]), [c(11)[0], 0.0, c(11)[1]], [(3.0, 2.5), (-1.0, -3.5), (3.0, -0.5)], per=3, vis=V_NONE,
                 cut_vis=V_CURVE, final_vis=V_CURVE, iframe=3) +
             [spiked(sph(S(f[11]) + A(f[11]) + 1, c(11)[2], 1.8, 2.8, ht=2.0, vis=V_XCUT, knock=0.5), 0.2)], {}),
    }


def serpent(f):
    c = lambda n: f[n]['coefs']
    return {
        # CANON Winding Serpent Slash: one cut that winds in on the target and out again.
        1: ([home(S(f[1]) - 2, -2.8, 0, ticks=2, dist=1.0),
             cap(S(f[1]) + 1, c(1)[0], (0.3, -2.4, 1.1), (1.9, 0, 1.1), 0.9, vis=V_CURVE, bend=1.0),
             cap(S(f[1]) + 2, 0.0, (1.9, 0, 1.1), (3.8, 2.4, 1.1), 0.7, vis=V_CURVE, bend=-1.0)], {}),
        # CANON Venom Fangs of the Narrow Head: slither past at speed, take the head from behind.
        2: ([home(S(f[2]) - 3, -0.5, 2.8, ticks=2, dist=3.0, yaw=40),
             home(S(f[2]) - 1, 2.4, 0, ticks=2, dist=3.0, yaw=-40),
             cap(S(f[2]) + 1, c(2)[0], (-0.2, 0.9, 1.8), (2.4, -0.5, 1.3), 0.8, vis=V_CURVE, bend=1.0)], {}),
        # CANON Coil Choke: circle the target, cutting from every direction as the coil tightens.
        3: ([x for i, cc in enumerate(on(6, c(3))) for x in
             (home(S(f[3]) - 1 + i * 2, [-2.4, -1.2, 1.2, 2.4, 1.2, -1.2][i], [0, 2.1, 2.1, 0, -2.1, -2.1][i], ticks=2,
                   dist=2.0, yaw=60),
              sec(S(f[3]) + 1 + i * 2, cc, 2.0, 360, 2.2, vis=V_SPIN if i % 3 == 0 else V_HCUT,
                  side=1 if i % 2 == 0 else -1, up=0.7 + (i % 3) * 0.4))] +
            [sph(S(f[3]) + 14, 0.0, 1.5, 1.6, ht=1.2, vis=V_ORBIT, knock=-0.4, eff=E_SLOW, eff_ticks=6, eff_amp=4)],
            dict(max_hits=3)),
        # CANON Twin-Headed Reptile: leap forward, two heads close on it, the cut goes through.
        4: ([home(S(f[4]) - 3, -2.2, 0, ticks=3, dist=3.0, up=0.25),
             cap(S(f[4]) + 1, c(4)[0], (0.2, -2.2, 1.6), (1.6, 0.1, 1.0), 1.0, vis=V_CURVE, bend=-1.0),
             cap(S(f[4]) + 1, c(4)[1], (0.2, 2.2, 1.6), (1.6, -0.1, 1.0), 1.0, vis=V_CURVE, bend=-1.0, side=-1),
             home(S(f[4]) + 3, 2.6, 0, ticks=2, dist=3.0, vis=V_LINE)], dict(max_hits=2)),
        # CANON Slithering Serpent: the blade bends every way at once, hitting a whole crowd.
        5: ([home(S(f[5]) - 3, -2.8, 0, ticks=3, dist=3.0, vis=V_LINE), pin(S(f[5]) - 1, 14, r=4.0)] +
            [cap(S(f[5]) + i * 2, cc, (0.3, (i - 2.5) * 0.1, 1.2), (3.2, (i - 2.5) * 1.1, 0.6 + (i % 3) * 0.7), 1.1,
                 vis=V_CURVE, bend=0.8 if i % 2 == 0 else -0.8, side=1 if i % 2 == 0 else -1)
             for i, cc in enumerate(on(6, c(5)))], dict(max_hits=2)),
        # Coiled Feint: show a cut on the left, the snake comes in from the right.
        6: ([home(S(f[6]) - 3, -2.8, 0, ticks=2, dist=1.0),
             sec(S(f[6]) - 1, 0.0, 2.4, 60, 1.6, vis=V_HCUT, yaw=-60),
             cap(S(f[6]) + 1, c(6)[0], (0.4, 2.2, 1.4), (1.9, -0.2, 1.0), 1.0, vis=V_CURVE, bend=1.0)], {}),
        # Fang Reversal: parry, then a fang thrust.
        7: (parry(f[7], 130, 3.0, c(7)[0], win=5, vis=V_THRUST) +
            [cap(S(f[7]) + 2, 0.0, (0.3, 0, 1.2), (4.0, 0, 1.2), 0.3, vis=V_THRUST)], {}),
        # Crossing Serpent: two snakes cross through the same point.
        8: ([home(S(f[8]) - 2, -2.8, 0, ticks=2, dist=1.0),
             cap(S(f[8]), c(8)[0], (0.4, -2.2, 2.2), (3.2, 2.2, 0.2), 0.9, vis=V_CURVE, bend=0.4),
             cap(S(f[8]) + 3, c(8)[1], (0.4, 2.2, 2.2), (3.2, -2.2, 0.2), 0.9, vis=V_CURVE, bend=0.4, side=-1)],
           dict(max_hits=2)),
        # Sidewinder Chase: three bends of a pursuit, the strike follows the whole curve.
        9: (zig(S(f[9]) - 2, [0.0, 0.0, c(9)[0]], [(-4.0, 3.0), (-2.0, -2.8), (2.8, 0)], per=2, vis=V_LINE,
                cut_vis=V_CURVE, final_vis=V_CURVE, bend=1.6), {}),
        # Molting Step: shed the skin and slip back.
        10: (evade(f[10], 3.2, 160, c(10)[0], iframe=3) +
             [zone(0, 0.0, 0.0, 1.0, 2.0, 12, 0, vis=V_WAVE)], {}),
        # Eightfold Serpent Coil: eight bends wrap it, hoist it, and the great fang runs it through.
        11: ([home(S(f[11]) - 3, -3.0, 0, ticks=2, dist=3.0), catch(S(f[11]) - 1, 0.0, 28, gh=0.8, r=5.0, vis=V_NONE)] +
             lasso(S(f[11]), on(8, c(11)[:3]), 1.8, 1.2, per=1, h=1.8, r=1.0) +
             [sph(S(f[11]) + 10, 0.0, 1.8, 1.8, vis=V_ORBIT, up=1.8, knock=0.0),
              spiked(cap(S(f[11]) + A(f[11]) - 1, c(11)[3], (0.2, 0, 1.4), (5.5, 0, 2.0), 1.2, vis=V_THRUST,
                         knock=0.7), 0.3),
              home(S(f[11]) + A(f[11]), 3.0, 0, ticks=3, dist=6.0, up=0.25, vis=V_LINE)], dict(max_hits=4)),
    }


def sound(f):
    c = lambda n: f[n]['coefs']
    return {
        # CANON Roar: both cleavers raised, slammed down together with the bombs.
        1: ([home(S(f[1]) - 4, -2.2, 0, ticks=4, dist=1.5, up=0.55),
             pin(S(f[1]) - 1, 5),
             cap(S(f[1]), 0.0, (0.4, -0.8, 3.6), (2.4, -0.4, 0.1), 0.6, vis=V_VCUT),
             cap(S(f[1]), 0.0, (0.4, 0.8, 3.6), (2.4, 0.4, 0.1), 0.6, vis=V_VCUT, side=-1),
             spiked(sph(S(f[1]) + 1, c(1)[0], 1.8, 2.8, ht=1.6, vis=V_SLAM, knock=0.5), 0.3)] +
            march(S(f[1]) + 3, [0.0, 0.0], 3.6, 1.4, 1.2, per=1), {}),
        # Constant Resounding Slashes: walking spins, a blast every turn.
        2: (whirl(S(f[2]), c(2), 2.4, 3.0, per=2) +
            march(S(f[2]) + 1, [0.0, 0.0, 0.0, 0.0], 1.0, 0.8, 1.0, per=2, vis=V_SLAM), dict(max_hits=4)),
        # String Performance: chain spins with blasts on the rim.
        3: ([sec(t, cc, 3.6, 300, 2.4, vis=V_SPIN, side=sd) for t, cc, sd in
             zip(spread(S(f[3]), A(f[3]), 3), c(3), [1, -1, 1])] +
            [sph(S(f[3]) + i * 3, 0.0, 3.0, 0.9, vis=V_SLAM, s=(-2 + 2 * i)) for i in range(3)], {}),
        # Musical Score: three beats, each a blast further ahead.
        4: (march(S(f[4]), c(4), 1.5, 0.55, 1.6, per=4, vis=V_SLAM, knock=0.15), {}),
        # Echoing Detonation: a cone of sound, blasts all along it.
        5: ([sec(S(f[5]), c(5)[0], 6.0, 50, 3.0, vis=V_CONE, eff=E_SLOW, eff_ticks=6, eff_amp=4)] +
            march(S(f[5]) + 1, [0.0, 0.0, 0.0], 2.0, 1.6, 1.2, per=1), {}),
        # Resonance Mine: a charge that bursts when someone steps in.
        6: ([zone(S(f[6]), c(6)[0], 3.5, 2.0, 2.0, 24, 1, vis=V_SLAM, trigger=1, delay=24)], {}),
        # Beat Parry: answer on the beat with a blast.
        7: (parry(f[7], 150, 3.0, c(7)[0], win=5, vis=V_XCUT) + [sph(S(f[7]) + 1, 0.0, 1.0, 1.4, vis=V_SLAM)], {}),
        # Chain Orbit Sweep: two huge chain circles.
        8: ([sec(S(f[8]), c(8)[0], 4.6, 360, 2.2, vis=V_ORBIT),
             sec(S(f[8]) + 4, c(8)[1], 4.6, 360, 2.2, vis=V_ORBIT, side=-1, knock=0.25)], dict(max_hits=2)),
        # Explosive Beat: cut, cut, boom.
        9: ([cap(S(f[9]), c(9)[0], (0.3, -1.6, 1.4), (4.0, 1.6, 1.0), 0.8, vis=V_HCUT),
             cap(S(f[9]) + 4, c(9)[1], (0.3, 1.6, 2.4), (4.0, -1.6, 0.4), 0.8, vis=V_DIAG, side=-1),
             sph(S(f[9]) + A(f[9]) - 1, c(9)[2], 3.0, 2.4, ht=1.5, vis=V_SLAM)], {}),
        # Rhythm Breaker: a shock ring that breaks the rhythm (fatigue).
        10: ([sph(S(f[10]), c(10)[0], 0.0, 3.0, ht=1.6, vis=V_SLAM, eff=E_FATIGUE, eff_ticks=40, eff_amp=0)] +
             [sph(S(f[10]) + 2 + i * 2, 0.0, 0.0, 3.0 + i, ht=0.5, vis=V_CRACK) for i in range(2)], {}),
        # Finale: three walking spins with blasts, then the grand detonation.
        11: (whirl(S(f[11]), c(11)[:3], 3.0, 4.0, per=4) +
             march(S(f[11]) + 2, [0.0, 0.0, 0.0], 2.0, 1.6, 1.3, per=4) +
             [sph(S(f[11]) + A(f[11]) - 1, c(11)[3], 3.0, 3.8, ht=2.4, vis=V_SLAM, knock=0.8)], dict(max_hits=4)),
    }


def insect(f):
    c = lambda n: f[n]['coefs']
    return {
        # CANON Butterfly Dance, Caprice: float up with it and sting again and again from the air.
        1: ([home(S(f[1]) - 5, -2.0, 0, ticks=2, dist=1.5), catch(S(f[1]) - 3, 0.0, 18, gh=-0.6),
             rise(S(f[1]) - 2, up=0.85, hang=13)] +
            [cap(S(f[1]) + 1 + i * 2, cc, (0.2, sd * 1.8, 2.8), (2.4, -sd * 0.4, -0.2), 0.55, vis=V_THRUST,
                 side=1 if sd > 0 else -1) for i, (cc, sd) in enumerate(zip(c(1), [1, -1, 0.5, -0.5]))] +
            [spiked(sph(S(f[1]) + 9, 0.0, 1.8, 1.4, vis=V_WAVE, up=0.3), 0.4)], dict(max_hits=4)),
        # CANON Bee Sting, True Flutter: one explosive dash, the whole momentum in a single needle.
        2: ([home(S(f[2]) - 2, -1.6, 0, ticks=2, dist=5.5, iframe=1, vis=V_LINE),
             cap(S(f[2]), c(2)[0] - 0.35, (-1.0, 0, 1.2), (3.0, 0, 1.2), 0.55, vis=V_THRUST, dot=0.35)], {}),
        # CANON Compound Eye Hexagon: six stings into six weak points, a hexagon of thrusts.
        3: ([home(S(f[3]) - 2, -2.0, 0, ticks=2, dist=1.5), pin(S(f[3]) - 1, 10)] +
            around(S(f[3]), c(3), 1.8, 2.2, [0, 60, 120, 180, 240, 300], per=1, vis=V_THRUST, r=0.45, tilt=0.8),
            dict(max_hits=6)),
        # CANON Hundred-Legged Zigzag: full-speed zigzag that cannot be read, then a stab at the neck.
        4: (zig(S(f[4]) - 2, on(6, c(4)), [(-2.0, 2.5), (2.2, -0.8), (-1.5, -2.5), (2.2, 0.8), (-2.4, 1.0), (2.4, 0)],
                per=2, h=0.9, vis=V_LINE, final_vis=V_THRUST), dict(max_hits=3)),
        # Butterfly Veil: flutter aside, graze.
        5: (evade(f[5], 2.4, 90, c(5)[0], iframe=2), {}),
        # Wisteria Needle: a long poison needle.
        6: ([wave(S(f[6]), c(6)[0] - 0.3, 1, 14.0, 0.0, speed=2.2, r=0.3, h=1.4, vis=V_THRUST, dot=0.3)], {}),
        # Pollen Screen: hop back, a slowing cloud stays.
        7: ([move(S(f[7]) - 1, 2.0, 3, yaw=180),
             zone(S(f[7]), c(7)[0], 1.5, 2.6, 2.5, 50, 1, eff=E_SLOW, eff_ticks=40, eff_amp=0, vis=V_WAVE)], {}),
        # Dragonfly Cross Stabs: two X's of thrusts.
        8: (around(S(f[8]), c(8), 1.8, 1.8, [40, 140, 220, 320], per=2, vis=V_THRUST, r=0.35, tilt=1.0),
            dict(max_hits=4)),
        # Venom Reversal.
        9: (parry(f[9], 110, 2.8, c(9)[0], win=4, vis=V_THRUST) +
            [cap(S(f[9]) + 1, 0.0, (0.3, 0, 1.3), (3.2, 0, 1.2), 0.25, vis=V_THRUST)], {}),
        # Thousand Wing Assault: it cannot move; wings dart through it from all around.
        10: ([home(S(f[10]) - 3, -2.4, 0, ticks=2, dist=1.5), pin(S(f[10]) - 2, 18)] +
             zig(S(f[10]) - 1, c(10), [(2.4, 1.1), (2.4, -1.1), (2.6, 0.6), (2.2, -1.3), (2.4, 1.3), (2.6, 0)], per=2,
                 vis=V_LINE, cut_vis=V_THRUST, final_vis=V_THRUST), dict(max_hits=6)),
        # Butterfly Funeral: carry it into the air, four diving stings, the poison blooms.
        11: ([home(S(f[11]) - 7, -2.0, 0, ticks=2, dist=1.5), catch(S(f[11]) - 5, 0.0, 28, gh=-0.8),
              rise(S(f[11]) - 4, up=1.05, hang=22)] +
             [cap(S(f[11]) + i * 3, cc, (0.2, sd * 2.2, 3.4), (2.6, -sd * 0.4, -0.6), 0.6, vis=V_THRUST,
                  side=1 if sd > 0 else -1) for i, (cc, sd) in enumerate(zip(c(11)[:4], [1, -1, 0.6, -0.6]))] +
             [spiked(sph(S(f[11]) + A(f[11]) + 2, c(11)[4] - 0.4, 1.8, 2.4, vis=V_SLAM, up=0.2, dot=0.4), 1.0)],
             dict(max_hits=5)),
    }


def flower(f):
    c = lambda n: f[n]['coefs']
    return {
        # Honorable Shadow Plum: two blossoming turns, high then low.
        1: ([sec(S(f[1]), c(1)[0], 2.8, 360, 2.0, vis=V_SPIN, up=1.6),
             sec(S(f[1]) + 4, c(1)[1], 3.0, 360, 2.0, vis=V_SPIN, up=0.6, side=-1)], dict(max_hits=2)),
        # CANON Crimson Hanagoromo: one great curving, twisting cut like a swinging sleeve.
        2: ([home(S(f[2]) - 2, -2.8, 0, ticks=3, dist=1.0),
             cap(S(f[2]) + 1, c(2)[0], (0.3, -1.8, 3.2), (1.9, 0.1, 1.0), 0.9, vis=V_CURVE, bend=1.0),
             cap(S(f[2]) + 2, 0.0, (1.9, 0.1, 1.0), (3.6, 1.8, 0.2), 0.7, vis=V_CURVE, bend=-1.0)], {}),
        # CANON Peonies of Futility: nine strokes that flow and weave back in on themselves.
        3: ([home(S(f[3]) - 2, -2.2, 0, ticks=2, dist=1.5), pin(S(f[3]) - 1, 14)] +
            around(S(f[3]), on(9, c(3)), 1.8, 2.4, [0, 40, 80, 120, 160, 200, 240, 280, 320], per=1, vis=V_CURVE,
                   r=0.7, bend=0.6), dict(max_hits=4)),
        # Whirling Peach: slip aside, spin back.
        4: ([move(0, 1.6, 2, yaw=-90, iframe=2),
             home(S(f[4]) - 1, -2.0, 0, ticks=1, dist=0.0),
             sec(S(f[4]), c(4)[0], 2.8, 360, 2.2, vis=V_SPIN, lift=0.2)], {}),
        # Equinoctial Vermilion Eye: focus (speed + reveal), cost after.
        5: ([buff(S(f[5]), E_SPEED, 60, 1, reveal=16.0), buff(S(f[5]) + 60, E_SLOW, 80, 0, vis=V_NONE)], {}),
        # Petal Guard: petal shield, answer with a fan of petals.
        6: ([guard(S(f[6]), A(f[6]), 0.55, arc=200)] +
            parry(f[6], 200, 3.0, c(6)[0], win=A(f[6]) + 2, red=0.55, vis=V_FAN) +
            [wave(S(f[6]) + 2, 0.0, 5, 6.0, 5.0, speed=1.0, r=0.4)], {}),
        # Bloom Step.
        7: (evade(f[7], 3.0, 30, c(7)[0], iframe=2), {}),
        # Falling Blossom Arc: toss it up like a petal, cut twice on the way down.
        8: ([home(S(f[8]) - 5, -2.0, 0, ticks=2, dist=1.5), catch(S(f[8]) - 3, 0.0, 15, vis=V_RISE),
             rise(S(f[8]) - 2, up=0.9, hang=10),
             cap(S(f[8]) + 2, c(8)[0], (0.3, -1.8, 3.0), (2.6, 1.4, -0.2), 0.9, vis=V_DIAG),
             spiked(cap(S(f[8]) + 6, c(8)[1], (0.3, 1.8, 3.0), (2.6, -1.4, -0.2), 0.9, vis=V_DIAG, side=-1), 1.4)], {}),
        # Petal Mirror Counter.
        9: (parry(f[9], 130, 3.2, c(9)[0], win=4, vis=V_DIAG) +
            [sph(S(f[9]) + 1, 0.0, 2.0, 1.5, vis=V_WAVE)], {}),
        # Pollen Veil: a field that pulses twice.
        10: ([zone(S(f[10]), c(10)[0], 1.0, 3.0, 2.3, 40, 2, eff=E_SLOW, eff_ticks=20, eff_amp=0, vis=V_WAVE)], {}),
        # Vermilion Petal Requiem: the eye slows the world; two weaving passes through a held target, full bloom.
        11: ([buff(0, E_SPEED, 20, 1, vis=V_NONE), pin(S(f[11]) - 3, 28, r=6.0)] +
             zig(S(f[11]) - 1, [c(11)[0], c(11)[1]], [(3.2, 1.6), (-2.8, -1.6)], per=3, vis=V_LINE, cut_vis=V_CURVE,
                 final_vis=V_DIAG, bend=1.4) +
             around(S(f[11]) + 6, [0.0] * 6, 1.8, 2.8, [0, 60, 120, 180, 240, 300], per=1, vis=V_CURVE, bend=1.2) +
             [spiked(sec(S(f[11]) + A(f[11]) + 1, c(11)[2], 4.0, 360, 2.6, vis=V_SPIN, knock=0.5), 0.2)],
             dict(max_hits=3)),
    }


def love(f):
    c = lambda n: f[n]['coefs']
    return {
        # CANON Shivers of First Love: dash in, the whip winds around the target and shivers through it.
        1: ([home(S(f[1]) - 3, -3.2, 0, ticks=3, dist=3.0, vis=V_LINE), pin(S(f[1]) - 1, 12, gf=2.4, r=4.0)] +
            lasso(S(f[1]), [c(1)[0], 0.0, 0.0], 2.4, 1.0, per=1, r=0.9) +
            [spiked(cap(S(f[1]) + A(f[1]) + 1, c(1)[1], (0.4, 2.2, 1.6), (4.0, -1.6, 0.8), 1.0, vis=V_CURVE, bend=-1.0,
                        side=-1), 0.1)], {}),
        # Love Pangs: two whipping sweeps that reach far.
        2: ([sec(S(f[2]), c(2)[0], 5.5, 140, 2.4, vis=V_CURVE),
             sec(S(f[2]) + 4, c(2)[1], 5.5, 140, 2.4, vis=V_CURVE, side=-1, up=0.6)], dict(max_hits=2)),
        # CANON Catlove Shower: leap with it, arcs of whip cascading over it in the air.
        3: ([home(S(f[3]) - 5, -2.6, 0, ticks=2, dist=1.5), catch(S(f[3]) - 3, 0.0, 22, gf=2.0, gh=-1.0, r=4.0),
             rise(S(f[3]) - 2, up=1.0, hang=17)] +
            [cap(S(f[3]) + 1 + i * 2, cc, (0.2, (i % 3 - 1) * 2.4, 3.0), (2.4, -(i % 3 - 1) * 0.8, -0.8), 1.1,
                 vis=V_CURVE, bend=1.2 if i % 2 == 0 else -1.2, side=1 if i % 2 == 0 else -1)
             for i, cc in enumerate(on(6, c(3)))] +
            [spiked(sph(S(f[3]) + 13, 0.0, 2.0, 2.2, vis=V_WAVE, up=-0.6), 1.3)], dict(max_hits=3)),
        # CANON Swaying Love, Wildclaw: back somersault, the long whip coils the neck, a pink tornado downward.
        4: ([home(S(f[4]) - 5, -2.8, 0, ticks=2, dist=1.5), catch(S(f[4]) - 3, 0.0, 24, gf=2.2, gh=-1.2, r=4.0),
             rise(S(f[4]) - 2, up=1.05, hang=15, flip=1)] +
            lasso(S(f[4]) + 1, on(6, c(4)), 2.2, 1.0, per=1, h=-0.2, r=1.0) +
            [sph(S(f[4]) + 8, 0.0, 2.2, 2.4, vis=V_SPIN, up=-0.4),
             rise(S(f[4]) + 10, up=-1.2, hang=0, ticks=3),
             spiked(sph(S(f[4]) + 12, 0.0, 2.2, 2.8, ht=3.0, vis=V_SPIN, knock=0.0), 1.6)], dict(max_hits=3)),
        # CANON Cat-Legged Winds of Love: twirl upside down, the blade extends and snaps back, volley after volley.
        5: ([home(S(f[5]) - 5, -3.0, 0, ticks=2, dist=1.5), catch(S(f[5]) - 3, 0.0, 18, gf=2.4, gh=-1.6, r=4.0),
             rise(S(f[5]) - 2, up=1.0, hang=12, flip=3)] +
            shower(S(f[5]) + 1, [0.0, 0.0, c(5)[0], 0.0, 0.0], F=2.4, h=-0.7, top=2.2, vis=V_CURVE, bend=0.8,
                   spread_s=1.4, r=1.2) +
            [spiked(sph(S(f[5]) + 7, 0.0, 2.4, 2.0, vis=V_WAVE, up=-1.0), 1.4)], {}),
        # Ribbon Arc Reversal: hop back, the ribbon answers far.
        6: ([move(0, 1.4, 2, yaw=180)] + parry(f[6], 110, 4.8, c(6)[0], win=6, vis=V_CURVE), {}),
        # Spiral Embrace: two spirals that pull in.
        7: ([sec(S(f[7]), c(7)[0], 3.2, 360, 2.4, vis=V_SPIN, knock=-0.5),
             sec(S(f[7]) + 4, c(7)[1], 3.4, 360, 2.4, vis=V_SPIN, side=-1, up=1.6)], dict(max_hits=2)),
        # Heartline Chase: a curving dash, the whip follows the curve.
        8: (blitz(S(f[8]) - 2, [0.0, c(8)[0]], 3.4, [25, -30], per=2, vis=V_CURVE, final_vis=V_CURVE, bend=1.2), {}),
        # Whipblade Fan: three long whips in a fan.
        9: ([sec(S(f[9]) + i * 2, cc, 6.0, 85, 2.4, vis=V_CURVE, yaw=y) for i, (cc, y) in
             enumerate(zip(c(9), [-35, 0, 35]))], dict(max_hits=3)),
        # Love's Pulse: support.
        10: ([buff(S(f[10]), E_REGEN, 50, 0, r=5.0, allies=3),
              buff(S(f[10]), E_RESIST, 50, 0, r=5.0, allies=3, vis=V_NONE)], {}),
        # Endless Heart Dragon: three serpent whips hold it in the heart, which draws tight and bursts.
        11: ([home(S(f[11]) - 4, -3.4, 0, ticks=3, dist=3.0), pin(S(f[11]) - 1, 30, gf=2.6, r=6.0)] +
             [cap(S(f[11]) + i * 3, cc, (0.4, -2.6 * sd, 1.6), (4.6, 1.2 * sd, 1.2), 1.3, vis=V_CURVE, bend=1.2 * sd,
                  side=sd) for i, (cc, sd) in enumerate(zip(c(11)[:3], [1, -1, 1]))] +
             lasso(S(f[11]) + 9, [0.0] * 6, 2.6, 2.2, per=1) +
             [spiked(sph(S(f[11]) + A(f[11]) + 2, c(11)[3], 2.6, 2.8, ht=2.0, vis=V_SLAM, knock=0.7), 0.1)],
             dict(max_hits=4)),
    }


def beast(f):
    c = lambda n: f[n]['coefs']
    return {
        # CANON Pierce: a boar's charge, both blades at the throat.
        1: ([home(S(f[1]) - 2, -1.8, 0, ticks=2, dist=2.5, vis=V_LINE),
             cap(S(f[1]), c(1)[0], (0.2, -0.7, 1.4), (3.0, -0.15, 1.4), 0.6, vis=V_THRUST),
             cap(S(f[1]), 0.0, (0.2, 0.7, 1.4), (3.0, 0.15, 1.4), 0.4, vis=V_THRUST)], {}),
        # CANON Slice: one X-shaped double slash across the body.
        2: ([home(S(f[2]) - 2, -2.0, 0, ticks=3, dist=1.5),
             cap(S(f[2]) + 1, c(2)[0], (0.4, -1.8, 3.0), (2.8, 1.6, -0.1), 0.8, vis=V_DIAG),
             cap(S(f[2]) + 1, c(2)[1], (0.4, 1.8, 3.0), (2.8, -1.6, -0.1), 0.8, vis=V_DIAG, side=-1)],
            dict(max_hits=2)),
        # CANON Devour: both blades sweep in level at the throat from both sides.
        3: ([home(S(f[3]) - 2, -2.0, 0, ticks=2, dist=1.5), pin(S(f[3]) - 1, 6),
             cap(S(f[3]), c(3)[0], (0.4, -2.4, 1.5), (2.2, 0.6, 1.5), 0.8, vis=V_CURVE, bend=-0.9),
             cap(S(f[3]) + 2, c(3)[1], (0.4, 2.4, 1.5), (2.2, -0.6, 1.5), 0.8, vis=V_CURVE, bend=0.9, side=-1)], {}),
        # CANON Slice 'n' Dice: rush it and shred with crossing diagonals.
        4: ([home(S(f[4]) - 3, -2.4, 0, ticks=3, dist=2.2), pin(S(f[4]) - 1, 10)] +
            [cap(t, cc, (0.3, -1.6 * sd, 2.4), (2.6, 1.4 * sd, 0.2), 0.8, vis=V_DIAG, side=sd) for t, cc, sd in
             zip(spread(S(f[4]), A(f[4]), 3), c(4), [1, -1, 1])] +
            [cap(S(f[4]) + 1, 0.0, (0.3, 1.2, 1.0), (3.4, -1.2, 1.6), 0.4, vis=V_DIAG, side=-1)], {}),
        # CANON Crazy Cutting: wild cuts in every direction at once.
        5: ([sec(t, cc, 3.2, 360, 2.4, vis=v, yaw=y, side=sd) for t, cc, v, y, sd in
             zip(spread(S(f[5]), A(f[5]), 4), c(5), [V_DIAG, V_CLAW, V_SPIN, V_XCUT], [0, 130, -120, 40],
                 [1, -1, 1, -1])], dict(max_hits=2)),
        # CANON Palisade Bite: blades bite into both sides of the neck and saw back and forth.
        6: ([home(S(f[6]) - 3, -1.8, 0, ticks=3, dist=2.5, up=0.25), pin(S(f[6]) - 1, 10),
             cap(S(f[6]), c(6)[0], (0.3, -2.2, 1.5), (2.2, 0.3, 1.4), 0.8, vis=V_HCUT),
             cap(S(f[6]), c(6)[1], (0.3, 2.2, 1.5), (2.2, -0.3, 1.4), 0.8, vis=V_HCUT, side=-1),
             cap(S(f[6]) + 3, 0.0, (1.8, -1.8, 1.3), (1.8, 1.8, 1.6), 0.4, vis=V_CLAW),
             cap(S(f[6]) + 5, 0.0, (1.8, 1.8, 1.3), (1.8, -1.8, 1.6), 0.4, vis=V_CLAW, side=-1)], dict(max_hits=2)),
        # Spatial Awareness.
        7: ([buff(S(f[7]), E_GLOW, 40, 0, reveal=12.0, vis=V_WAVE)], {}),
        # CANON Explosive Rush: headlong, both blades swinging, never slowing.
        8: (zig(S(f[8]) - 2, c(8), [(-2.0, 0), (1.2, 0.4), (4.0, 0)], per=3, vis=V_LINE, cut_vis=V_XCUT,
                final_vis=V_XCUT), dict(max_hits=3)),
        # Extending Bendy Slash: one whip-like cut that reaches far.
        9: ([cap(S(f[9]) + 1, c(9)[0], (0.3, -2.2, 1.4), (8.0, 0.4, 1.0), 0.9, vis=V_CURVE, bend=1.0)], {}),
        # Whirling Fangs: leap and spin like a top.
        10: ([leap(S(f[10]) - 3, up=0.5, dist=1.5)] + whirl(S(f[10]), c(10), 2.8, 2.0, per=3, vis=V_CLAW),
             dict(max_hits=3)),
        # Unbound Fang: circle it like hunted prey, toss it, pounce and tear it down.
        11: (zig(S(f[11]) - 2, on(3, c(11)[:2]), [(1.8, 3.0), (1.8, -3.0), (-2.2, 0)], per=2, vis=V_LINE,
                 cut_vis=V_CLAW, final_vis=V_CLAW) +
             [catch(S(f[11]) + 5, 0.0, 20, vis=V_CLAW),
              rise(S(f[11]) + 6, up=0.95, hang=8),
              sec(S(f[11]) + 10, 0.0, 3.0, 360, 2.5, vis=V_CLAW),
              rise(S(f[11]) + A(f[11]), up=-1.2, hang=0, ticks=3),
              spiked(sph(S(f[11]) + A(f[11]) + 2, c(11)[2], 1.8, 2.8, ht=3.0, vis=V_CLAW, knock=0.7), 1.8)],
             dict(max_hits=3)),
    }


def sun(f):
    c = lambda n: f[n]['coefs']
    return {
        # CANON Dance: one great arc forward and down.
        1: ([home(S(f[1]) - 2, -2.2, 0, ticks=3, dist=1.0),
             cap(S(f[1]) + 1, c(1)[0], (-0.6, 0.2, 4.2), (3.6, -0.2, -0.2), 1.0, vis=V_VCUT, bend=0.4)], {}),
        # Dancing Flash: flash forward, follow with a turning cut.
        2: (blitz(S(f[2]) - 1, [c(2)[0]], 5.0, [0], per=2, vis=V_LINE, final_vis=V_HCUT) +
            [sec(S(f[2]) + 3, 0.0, 2.8, 200, 2.0, vis=V_CRESCENT, yaw=180)], {}),
        # CANON Clear Blue Sky: the whole body turns, a sun-shaped ring cutting every direction.
        3: ([home(S(f[3]) - 3, -1.6, 0, ticks=3, dist=1.5, up=0.35),
             sec(S(f[3]), c(3)[0], 3.4, 360, 2.6, vis=V_SPIN, up=1.8),
             sec(S(f[3]) + 4, c(3)[1], 3.6, 360, 2.6, vis=V_SPIN, up=0.8, side=-1)], dict(max_hits=2)),
        # CANON Raging Sun: two level cuts back to back that blast the enemy away.
        4: ([home(S(f[4]) - 2, -2.2, 0, ticks=2, dist=1.0),
             sec(S(f[4]), c(4)[0], 3.6, 180, 2.2, vis=V_HCUT, up=1.5),
             sec(S(f[4]) + 4, c(4)[1], 3.8, 180, 2.2, vis=V_HCUT, up=1.0, side=-1, knock=0.9),
             wave(S(f[4]) + 5, 0.0, 1, 8.0, 0.0, speed=1.3, r=1.0, h=1.0)], dict(max_hits=2)),
        # CANON Burning Bones, Summer Sun: one long spiral cut that answers anything close.
        5: ([home(S(f[5]) - 2, -1.8, 0, ticks=2, dist=1.0), guard(S(f[5]) - 1, 10, 0.4, vis=V_NONE),
             pin(S(f[5]) - 1, 12)] +
            [sec(S(f[5]) + i * 3, cc, 2.4 + i * 0.6, 360, 2.4, vis=V_SPIN, up=0.5 + i * 0.7)
             for i, cc in enumerate(c(5))], dict(max_hits=3)),
        # CANON Sunflower Thrust: only the tip, driven through the guard.
        6: ([home(S(f[6]) - 3, -2.4, 0, ticks=3, dist=2.5, vis=V_LINE),
             cap(S(f[6]), c(6)[0], (0.3, 0, 1.2), (4.5, 0, 1.2), 0.55, vis=V_THRUST, knock=0.5)] +
            [cap(S(f[6]) + 1, 0.0, (0.3, math.cos(a) * 0.7, 1.2 + math.sin(a) * 0.7),
                 (4.0, math.cos(a + 1.5) * 0.3, 1.2 + math.sin(a + 1.5) * 0.3), 0.25, vis=V_THRUST)
             for a in (0.0, 2.1, 4.2)], {}),
        # CANON Fire Wheel: backflip carrying the target up on the rising blade, then a vertical wheel splits it.
        7: ([home(S(f[7]) - 4, -2.0, 0, ticks=2, dist=2.0), catch(S(f[7]) - 2, 0.0, 20, vis=V_RISE),
             rise(S(f[7]) - 1, up=0.95, hang=12, flip=1),
             cap(S(f[7]) + 4, c(7)[0], (-0.4, 0, -0.8), (2.6, 0, 2.8), 1.4, vis=V_RISE, bend=0.3),
             rise(S(f[7]) + A(f[7]) - 2, up=-0.7, hang=0, ticks=3),
             spiked(cap(S(f[7]) + A(f[7]), c(7)[1], (-0.4, 0, 3.8), (2.8, 0, -0.8), 1.4, vis=V_VCUT, bend=-0.3), 1.6)], {}),
        # CANON Fake Rainbow: spin away leaving afterimages, strike from where it is not looking.
        8: ([home(S(f[8]) - 1, 1.0, 2.8, ticks=2, dist=2.5, yaw=-70, iframe=4, vis=V_LINE),
             sec(S(f[8]), 0.0, 1.8, 360, 2.0, vis=V_SPIN),
             home(S(f[8]) + 2, 2.2, 0, ticks=2, dist=2.5, yaw=60, iframe=3, vis=V_LINE),
             sec(S(f[8]) + 5, c(8)[0], 3.0, 220, 2.2, vis=V_HCUT)], {}),
        # CANON Flame Dance: a heavy vertical cut, then the level one nobody expects.
        9: ([home(S(f[9]) - 2, -2.2, 0, ticks=2, dist=1.0), pin(S(f[9]) - 1, 8),
             cap(S(f[9]), c(9)[0], (0.3, 0, 4.0), (3.2, 0, -0.2), 1.0, vis=V_VCUT),
             spiked(cap(S(f[9]) + 4, c(9)[1], (1.2, -2.8, 1.2), (2.4, 2.8, 1.2), 1.0, vis=V_HCUT, side=-1, knock=0.5),
                    0.1)], {}),
        # CANON Sun Halo Dragon Head Dance: a run of cuts that never breaks, the dragon behind it.
        10: ([pin(S(f[10]) - 3, 28, r=6.0)] +
             zig(S(f[10]) - 2, on(8, c(10)), [(-3.0, 2.6), (-0.5, -2.8), (1.5, 2.6), (3.5, -0.5), (1.0, -3.2), (-2.5, -0.5),
                                              (-0.5, 3.0), (3.2, 0)], per=2, vis=V_LINE, cut_vis=V_CURVE,
                 final_vis=V_CURVE, bend=1.5), dict(max_hits=4)),
        # CANON Thirteenth Form: forms chained without a breath - wheel, flames, wheel in the air, the sun.
        11: ([home(S(f[11]) - 2, -2.2, 0, ticks=2, dist=1.5), pin(S(f[11]) - 1, 11),
              sec(S(f[11]), c(11)[0], 3.2, 360, 2.4, vis=V_SPIN),
              sec(S(f[11]) + 3, 0.0, 3.4, 180, 2.2, vis=V_HCUT),
              cap(S(f[11]) + 6, c(11)[1], (-0.6, 0, 4.2), (3.4, 0, -0.2), 1.0, vis=V_VCUT),
              catch(S(f[11]) + 11, 0.0, 22, vis=V_RISE),
              rise(S(f[11]) + 12, up=1.0, hang=10, flip=1),
              cap(S(f[11]) + 17, c(11)[2], (-0.4, 0, 3.8), (2.8, 0, -0.8), 1.1, vis=V_VCUT, bend=-0.9),
              sec(S(f[11]) + 20, 0.0, 3.4, 360, 2.4, vis=V_SPIN),
              rise(S(f[11]) + A(f[11]) + 1, up=-0.8, hang=0, ticks=3),
              spiked(sph(S(f[11]) + A(f[11]) + 3, c(11)[3], 1.8, 3.4, ht=3.0, vis=V_SLAM, knock=0.8), 1.6)],
             dict(max_hits=4)),
    }


def moon(f):
    c = lambda n: f[n]['coefs']
    return {
        # Dark Moon: quick-draw wide crescent and three small moons flying out.
        1: ([sec(S(f[1]), c(1)[0], 4.0, 180, 2.0, vis=V_CRESCENT),
             wave(S(f[1]) + 1, 0.0, 3, 7.0, 4.0, speed=1.1, r=0.4)], {}),
        # Pearl Flower Moongazing: three crescents stacked low to high.
        2: ([sec(t, cc, 4.4, 120, 1.6, vis=V_CRESCENT, up=u, side=sd) for t, cc, u, sd in
             zip(spread(S(f[2]), A(f[2]), 3), c(2), [0.6, 1.5, 2.4], [1, -1, 1])], {}),
        # Loathsome Moon, Chains: two broad crescents, a chain of small moons behind each.
        3: ([sec(S(f[3]), c(3)[0], 4.2, 150, 2.2, vis=V_CRESCENT),
             wave(S(f[3]) + 1, 0.0, 5, 7.0, 6.0, speed=0.9, r=0.4),
             sec(S(f[3]) + 4, c(3)[1], 4.2, 150, 2.2, vis=V_CRESCENT, side=-1),
             wave(S(f[3]) + 5, 0.0, 5, 7.0, 6.0, speed=0.9, r=0.4, h=1.6)], dict(max_hits=2)),
        # Calamitous Eddy: three rings, each wider and higher.
        4: ([sec(S(f[4]) + i * 3, cc, 3.6 + i * 0.6, 360, 2.0, vis=V_CRESCENT, up=0.6 + i * 0.8, side=1 if i % 2 == 0 else -1)
             for i, cc in enumerate(c(4))], dict(max_hits=3)),
        # Perpetual Night, Lonely Moon: walk-in chain of crescents, moons fly past.
        5: ([move(S(f[5]) - 1, 3.0, A(f[5]))] +
            [sec(t, cc, 3.4, 130, 2.2, vis=V_CRESCENT, side=sd) for t, cc, sd in
             zip(spread(S(f[5]), A(f[5]), 3), c(5), [1, -1, 1])] +
            [wave(S(f[5]) + 4, 0.0, 3, 7.0, 3.0, speed=1.2, r=0.4)], dict(max_hits=3)),
        # Mirror of Misfortune: front and back at once, then mirrored again.
        6: ([sec(S(f[6]), c(6)[0], 4.4, 150, 1.4, vis=V_CRESCENT, up=2.2),
             sec(S(f[6]), 0.0, 3.8, 150, 1.4, vis=V_CRESCENT, up=2.2, yaw=180),
             sec(S(f[6]) + A(f[6]) - 1, c(6)[1], 4.4, 150, 1.4, vis=V_CRESCENT, up=0.6, side=-1),
             sec(S(f[6]) + A(f[6]) - 1, 0.0, 3.8, 150, 1.4, vis=V_CRESCENT, up=0.6, side=-1, yaw=180)], {}),
        # Moon-Dragon Ringtail: one enormous tail sweep with moons along it.
        7: ([cap(S(f[7]), c(7)[0], (0.4, -3.0, 1.6), (8.5, 0.6, 1.0), 1.2, vis=V_CURVE, bend=1.2),
             wave(S(f[7]) + 2, 0.0, 4, 8.0, 6.0, speed=1.0, r=0.4)], {}),
        # CANON Waning Moonswaths: without a step, a string of upright and level crescents far out.
        8: ([pin(S(f[8]) - 2, 22, gf=3.6, r=9.0, ang=80)] +
            [cap(S(f[8]) + i * 2, cc,
                 (1.4, 0.0, 4.2) if i % 2 == 0 else (3.2, -3.0, 1.0),
                 (4.8, 0.0, -0.2) if i % 2 == 0 else (4.0, 3.0, 1.2), 1.0,
                 vis=V_VCUT if i % 2 == 0 else V_HCUT, bend=1.0 if i % 4 < 2 else -1.0, side=1 if i % 2 == 0 else -1)
             for i, cc in enumerate(on(10, [c(8)[0]] * 5))] +
            [wave(S(f[8]) + 3 + i * 5, 0.0, 5, 9.0, 7.0, speed=1.0, r=0.4) for i in range(3)] +
            [spiked(sph(S(f[8]) + 21, 0.0, 3.6, 2.0, ht=1.0, vis=V_WAVE), 0.1)], dict(max_hits=5)),
        # Drilling Slashes: a drill of crescents boring forward.
        9: ([move(S(f[9]) - 2, 1.5, 3)] +
            [cap(S(f[9]) + i * 3, cc, (0.3, 0, 1.2), (5.5 + i, 0, 1.2), 0.9, vis=V_SPIN) for i, cc in enumerate(c(9))] +
            [wave(S(f[9]) + 2, 0.0, 1, 9.0, 0.0, speed=1.4, r=0.8)], dict(max_hits=3)),
        # CANON Catastrophe, Tenman Crescent Moon: a chaotic vortex of huge cuts every way, no small blades.
        10: ([sec(S(f[10]) + i * 4, cc, 4.8, 360, 3.2, vis=V_CRESCENT, up=u, side=sd) for i, (cc, u, sd) in
              enumerate(zip(c(10), [0.6, 2.2, 1.2], [1, -1, 1]))] +
             [cap(S(f[10]) + 1 + i, 0.0, (math.cos(i * 0.9) * 4.0, math.sin(i * 0.9) * 4.0, 3.6 if i % 2 else 0.2),
                  (math.cos(i * 0.9 + 2.2) * 4.0, math.sin(i * 0.9 + 2.2) * 4.0, 0.2 if i % 2 else 3.6), 0.8,
                  vis=V_CURVE, bend=1.8) for i in range(10)], dict(max_hits=3)),
        # CANON Moonbow, Half Moon: six giant crescents crashing down one after another, leaving craters.
        11: ([pin(S(f[11]) - 4, 30, gf=3.2, r=9.0, ang=100)] +
             [cap(S(f[11]) + i * 3, cc, (0.6, s * 1.4, 5.5), (ff, s, -0.2), 1.5, vis=V_VCUT, bend=1.0,
                  side=1 if i % 2 == 0 else -1) for i, (cc, ff, s) in
              enumerate(zip(on(6, c(11)), [3.2, 3.6, 2.8, 4.0, 3.0, 3.2], [0.0, 1.2, -1.2, 0.6, -0.6, 0.0]))] +
             [sph(S(f[11]) + 1 + i * 3, 0.0, ff, 1.6, ht=1.0, vis=V_CRACK, s=s) for i, (ff, s) in
              enumerate(zip([3.2, 3.6, 2.8, 4.0, 3.0, 3.2], [0.0, 1.2, -1.2, 0.6, -0.6, 0.0]))] +
             [spiked(sph(S(f[11]) + 20, 0.0, 3.2, 3.0, ht=2.0, vis=V_SLAM), 0.2)], dict(max_hits=4)),
    }


# ----------------------------------------------------------------------------- remake: size + set-piece tier
# Every form is drawn and hits bigger than the doc's base sizes (owner: "bigger, more brutal").
# Damage coefficients stay the doc's. Spatial keys scale, heights a little; ultimates scale most.
SCALE = 1.7
SCALE_ULT = 2.0
SPATIAL = {MOVE: ('dist',), CAP: ('f0', 's0', 'f1', 's1', 'r', 'bend', 'gf'), SEC: ('r', 'gf'), SPH: ('f', 's', 'r', 'gf'),
           PROJ: ('range', 'width', 'r', 'f'), ZONE: ('f', 'r'), COUNTER: ('r',), GUARD: ('r',), BUFF: ('r',)}


def amplify(steps, ult):
    k = SCALE_ULT if ult else SCALE
    hitting = [st for st in steps if st.get('coef', 0) > 0]
    heaviest = max(hitting, key=lambda st: (st['coef'], st['tick'])) if hitting else None
    last = max(hitting, key=lambda st: st['tick']) if hitting else None
    for st in steps:
        st['tick'] = max(0, int(st['tick']))
        for key in SPATIAL.get(st['kind'], ()):
            if key in st:
                st[key] = st[key] * k
        if st['kind'] == MOVE:
            st['dist'] = min(st['dist'], 16.0)
        if st['kind'] == SPH and st.get('ht'):
            st['ht'] = st['ht'] * 1.3
        if st['kind'] == ZONE:
            st['ht'] = st['ht'] * 1.3
        if st['kind'] == PROJ:
            st['speed'] = st['speed'] * 1.25
        if 'knock' in st:
            st['knock'] = st['knock'] * 1.3
        # Set-piece tier the client draws on top: 1 accent, 2 big (heaviest hit), 3 mega (ultimate finisher).
        if st.get('coef', 0) > 0 or st.get('spike') or st['kind'] in (ZONE, BUFF, COUNTER):
            tier = 1
            if st is heaviest:
                tier = 2
            if ult and st is last:
                tier = 3
            st['tier'] = tier
            if tier >= 2:
                st['shake'] = max(st.get('shake', 0.0), 1.6 if tier == 2 else 2.6)
    return steps


# Melee forms with no travel of their own first close on a locked enemy (no enemy: they stay put).
APPROACH = {'mist': (3,), 'flower': (1, 4), 'love': (7,), 'sound': (2, 3, 4, 9, 10), 'insect': (8,), 'beast': (5,), 'stone': (2,)}

DESIGNS = dict(thunder=thunder, wind=wind, stone=stone, mist=mist, serpent=serpent, sound=sound, insect=insect,
               flower=flower, love=love, beast=beast, sun=sun, moon=moon)

ELEMENT_NAMES = dict(thunder='Thunder', wind='Wind', stone='Stone', mist='Mist', serpent='Serpent',
                     sound='Sound', insect='Insect', flower='Flower', love='Love', beast='Beast', sun='Sun', moon='Moon')

ORDINAL = ['', 'First', 'Second', 'Third', 'Fourth', 'Fifth', 'Sixth', 'Seventh', 'Eighth', 'Ninth', 'Tenth',
           'Eleventh']


def last_tick(steps):
    end = 0
    for st in steps:
        t = st['tick']
        if st['kind'] == MOVE:
            t += st['ticks'] + st.get('hang', 0)
        elif st['kind'] in (COUNTER, GUARD):
            t += st['win']
        elif st['kind'] == PROJ:
            t += int(math.ceil(st['range'] / max(0.1, st['speed'])))
        elif st['kind'] == ZONE:
            t += 2
        end = max(end, t)
    return end


def total_coef(steps):
    tot = 0.0
    for st in steps:
        tot += st.get('coef', 0.0) * (st.get('pulses', 1) if st['kind'] == ZONE else 1) + st.get('dot', 0.0)
    return tot


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--doc', default=os.path.join(ROOT, 'design', 'KIMETSU_BREATHING_12_STYLES_11_SKILLS.md'))
    args = ap.parse_args()
    doc = parse_doc(args.doc)
    os.makedirs(OUT, exist_ok=True)
    lang = {}
    report = []
    for style, base, word in STYLES:
        forms = doc[word]
        assert len(forms) == 11, (style, len(forms))
        designs = DESIGNS[style](forms)
        folder = os.path.join(DATA, style)
        os.makedirs(folder, exist_ok=True)
        el = ELEMENT_NAMES[style]
        lang['kimetsu.art.' + style] = el + ' Breathing'
        lang['kimetsu.style.' + style] = el + ' Breathing'
        lang['item.kimetsu-eternal-night.art_scroll_' + style] = el + ' Breathing Scroll'
        for slot in range(1, 12):
            p = forms[slot]
            steps, extra = designs[slot]
            ult = 'ULTIMATE' in p['tag']
            if slot in APPROACH.get(style, ()):
                steps = [home(max(0, S(p) - 3), -2.8, 0, ticks=2, dist=0.0)] + list(steps)
            steps = amplify([dict(st) for st in steps], ult)
            values = {
                'ult': 1 if ult else 0,
                'max_targets': p['max_targets'],
                'max_hits': extra.get('max_hits', max(1, len(p['coefs']))),
                'startup': p['startup'],
                'active': p['active'],
                'stamina': p['stamina'],
                'steps': len(steps),
            }
            for k, v in extra.items():
                if k != 'max_hits':
                    values[k] = v
            end = last_tick(steps)
            values['end_tick'] = end
            values['lock_ticks'] = max(6, min(26, end + 2 if not any(s['kind'] == ZONE for s in steps) else S(p) + 6))
            for i, st in enumerate(steps):
                for k, v in st.items():
                    values['s%d.%s' % (i, k)] = round(float(v), 4)
            form_id = base + slot
            data = {'schema_version': 1, 'id': 'kimetsu-eternal-night:ability/%s/form_%d' % (style, slot),
                    'faction': 'human', 'style': style, 'form': form_id, 'cooldown_ticks': p['cd'], 'values': values}
            with open(os.path.join(folder, 'form_%d.json' % slot), 'w', encoding='utf-8', newline='\n') as fh:
                json.dump(data, fh, indent=2)
                fh.write('\n')
            name = p['name']
            canon_form = re.search(r'(\w+) (Form|Fang)', p['tag'])
            full = name
            if canon_form and 'CANON' in p['tag'] and canon_form.group(1) in ORDINAL and not name.startswith(canon_form.group(1)):
                full = '%s %s: %s' % (canon_form.group(1), canon_form.group(2), name)
            if ult:
                full += ' (Ultimate)'
            lang['kimetsu.form.%s.%d' % (style, slot)] = full
            lang['kimetsu.form.%s.%d.short' % (style, slot)] = name.split(': ')[-1] if len(name) > 22 else name
            doc_sum = sum(p['coefs'])
            report.append('%-8s %2d %-44s cd%4d hits %d coef %.2f (doc %.2f) end %d' % (
                style, slot, name[:44], p['cd'], len(p['coefs']), total_coef(steps), doc_sum, end))
    with open(os.path.join(OUT, 'lang_breath.json'), 'w', encoding='utf-8', newline='\n') as fh:
        json.dump(lang, fh, indent=2, ensure_ascii=False)
    with open(os.path.join(OUT, 'report.txt'), 'w', encoding='utf-8', newline='\n') as fh:
        fh.write('\n'.join(report) + '\n')
    print('\n'.join(report))


if __name__ == '__main__':
    main()
