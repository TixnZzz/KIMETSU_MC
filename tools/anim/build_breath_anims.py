"""Builds the clips of the twelve data-driven breathings (Thunder .. Moon) into
src/main/resources/assets/kimetsu-eternal-night/rigs/player/breath.bbmodel.

Run: python tools/anim/build_breath_anims.py --force
Only writes breath.bbmodel. Rules: docs/animation/ANIMATION_GUIDE.md.

Clips are keyed from the same JSON steps the server runs
(kimetsu-eternal-night/ability/<art>/form_<n>.json), so every hit key sits on
its server tick:
  0.0 guard -> 0.10 wind-up of the first action (HELD pose, ChargeAnimLayer
  holds breath clips at 0.10) -> per hit step: wind-up ~1.5 ticks before,
  strike ON the tick (linear), short follow-through -> back to guard.
  Cut shape follows the step's visual code (horizontal / vertical / rising /
  diagonal / thrust / spin / slam / low sweep / claw), side alternates with the
  step's side. Dashes lean in; leaps lift the root only while airborne; spins
  turn the root 360 on the server's spin window; guards/counters hold a parry.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from player_rig import Clip, write  # noqa: E402
from build_player_anims import OUT, Z, L, GUARD_R, GUARD_L, GUARD_T  # noqa: E402

HOLD = 0.10
ROOT = os.path.join(os.path.dirname(__file__), "..", "..")
DATA = os.path.join(ROOT, "src", "main", "resources", "kimetsu-eternal-night", "ability")
ARTS = ["thunder", "wind", "stone", "mist", "serpent", "sound", "insect", "flower", "love", "beast", "sun", "moon"]

# kinds / visuals (BreathData)
MOVE, CAPSULE, SECTOR, SPHERE, PROJECTILE, ZONE, COUNTER, GUARD, BUFF = range(9)
(V_NONE, V_LINE, V_HCUT, V_VCUT, V_RISE, V_DIAG, V_SPIN, V_THRUST, V_BOLT, V_CURVE, V_SLAM, V_CONE, V_CLAW,
 V_XCUT, V_WAVE, V_FAN, V_ORBIT, V_CRACK, V_CRESCENT) = range(19)

BONES = ("right_arm", "left_arm", "torso", "head", "right_leg", "left_leg", "root")


def t(tick):
    return round(HOLD + tick / 20.0, 3)


def pose(ra, la, to, he, rl, ll, rp):
    return dict(zip(BONES, (ra, la, to, he, rl, ll, rp)))


GUARD_POSE = pose(GUARD_R, GUARD_L, GUARD_T, Z, Z, Z, Z)

# (wind-up, strike) pairs for side +1 (right to left / main hand). Side -1 = mirror.
CUTS = {
    "h": (pose((40, 0, 72), (30, 0, -12), (-12, -52, 0), (8, 42, 0), (25, 0, 0), (-25, 0, 0), (0, -2.0, 0.5)),
          pose((86, 0, -55), (15, 0, -70), (-8, 62, 0), (0, -48, 0), (40, 0, 0), (-20, 0, 0), (0, -1.8, -2.0))),
    "v": (pose((178, 0, 10), (172, 0, -8), (10, 0, 0), (12, 0, 0), (-10, 0, 0), (5, 0, 0), (0, -0.5, 0)),
          pose((30, 0, -5), (32, 0, 15), (-36, 0, 0), (28, 0, 0), (45, 0, 0), (-30, 0, 0), (0, -3.0, -1.5))),
    "rise": (pose((10, 0, 30), (15, 0, -25), (-22, 20, 0), (-6, -12, 0), (35, 0, 0), (-20, 0, 0), (0, -2.5, 0)),
             pose((175, 0, 18), (160, 0, -10), (10, -18, 0), (18, 10, 0), (10, 0, 0), (-10, 0, 0), (0, 1.0, -1))),
    "diag": (pose((160, 0, 40), (150, 0, -5), (8, 30, 0), (8, -20, 0), (10, 0, 0), (-10, 0, 0), (0, -0.5, 0)),
             pose((45, 0, -50), (40, 0, -30), (-12, -35, 0), (10, 25, 0), (35, 0, 0), (-20, 0, 0), (0, -1.5, -1.5))),
    "thrust": (pose((45, 0, 25), (35, 0, -10), (-8, 28, 0), (6, -20, 0), (20, 0, 0), (-15, 0, 0), (0, -1.5, 1.0)),
               pose((90, 0, -3), (75, 0, 18), (-30, 0, 0), (12, 0, 0), (55, 0, 0), (-35, 0, 0), (0, -2.5, -2.0))),
    "low": (pose((25, 0, 75), (20, 0, -10), (-28, -45, 0), (25, 35, 0), (55, 0, 10), (-40, 0, -10), (0, -3.5, 0)),
            pose((32, 0, -72), (10, 0, -60), (-28, 48, 0), (25, -35, 0), (55, 0, 10), (-40, 0, -10), (0, -3.2, -0.5))),
    "claw": (pose((120, 0, 45), (110, 0, -40), (5, 25, 0), (5, -15, 0), (15, 0, 0), (-10, 0, 0), (0, -1.0, 0.5)),
             pose((50, 0, -40), (45, 0, 40), (-20, -25, 0), (15, 15, 0), (40, 0, 0), (-25, 0, 0), (0, -2.0, -1.5))),
    "spin": (pose((70, 0, 65), (60, 0, -60), (-10, 0, 0), Z, (0, 0, 10), (0, 0, -10), (0, -1.5, 0)),
             pose((88, 0, 72), (85, 0, -70), (-6, 0, 0), Z, (0, 0, 10), (0, 0, -10), (0, -1.0, 0))),
}
DASH = pose((-30, 0, 22), (-20, 0, -30), (-28, 0, 0), (25, 0, 0), (-40, 0, 0), (45, 0, 0), (0, -2.0, -1.5))
IAI = pose((40, 0, 72), (30, 0, -12), (-22, -40, 0), (15, 35, 0), (45, 0, 0), (-35, 0, 0), (0, -2.8, 0))
PARRY = pose((95, 0, -18), (95, 0, 25), (-4, -12, 0), (-4, 8, 0), (15, 0, 6), (-12, 0, -6), (0, -1.0, 0.5))
BREATHE = pose((30, 0, 10), (25, 0, -10), (10, 0, 0), (-14, 0, 0), (10, 0, 6), (-8, 0, -6), (0, -0.8, 0))
PLANT = pose((60, 0, -10), (55, 0, 15), (-28, 0, 0), (25, 0, 0), (40, 0, 0), (-30, 0, 0), (0, -3.0, -0.5))


def mirror(p):
    out = {}
    for bone, (x, y, z) in p.items():
        if bone in ("right_arm", "left_arm", "right_leg", "left_leg"):
            out[bone] = (x, y, -z)
        elif bone in ("torso", "head"):
            out[bone] = (x, -y, z)
        else:
            out[bone] = (x, y, z)
    return out


def cut_of(kind, vis):
    if vis in (V_SPIN, V_ORBIT):
        return "spin"
    if vis in (V_VCUT, V_SLAM):
        return "v"
    if vis == V_RISE:
        return "rise"
    if vis in (V_DIAG, V_XCUT):
        return "diag"
    if vis in (V_THRUST, V_BOLT):
        return "thrust"
    if vis in (V_WAVE, V_CRACK):
        return "low"
    if vis == V_CLAW:
        return "claw"
    if kind == SPHERE:
        return "v"
    return "h"


def load(art, slot):
    with open(os.path.join(DATA, art, f"form_{slot}.json"), encoding="utf-8") as f:
        values = json.load(f)["values"]
    steps = []
    for i in range(int(values["steps"])):
        p = f"s{i}."
        steps.append({k[len(p):]: v for k, v in values.items() if k.startswith(p)})
    return values, steps


class Track:
    """Pose keys over time; later keys at (almost) the same time win."""

    def __init__(self):
        self.keys = []  # (time, pose, interp)

    def add(self, time, p, interp="catmullrom"):
        time = round(time, 3)
        self.keys = [k for k in self.keys if abs(k[0] - time) > 0.015]
        self.keys.append((time, p, interp))


def build(art, slot):
    values, steps = load(art, slot)
    ult = values.get("ult", 0) != 0
    track = Track()
    spins = []  # (start, end, dir)
    flips = []  # (start, end, mode): 1 backflip, 2 front flip, 3 hang upside down
    lifts = []  # (start, end, height)
    side_flip = 1
    first_action = None
    last_time = HOLD
    end_tick = int(values.get("end_tick", 10))

    actions = sorted(steps, key=lambda s: s.get("tick", 0))
    hit_ticks = []
    for s in actions:
        kind = int(s.get("kind", 0))
        tick = int(s.get("tick", 0))
        vis = int(s.get("vis", 0))
        side = -1 if s.get("side", 1) < 0 else 1
        if kind == MOVE:
            dist = s.get("dist", 0)
            ticks = max(1, int(s.get("ticks", 1)))
            if s.get("up", 0) > 0.05:
                lifts.append((t(tick), t(tick + ticks + int(s.get("hang", 0)) + 2), min(3.5, 1.0 + s["up"] * 3.0)))
            flip = int(s.get("flip", 0))
            if flip:
                stop = t(tick + ticks + (int(s.get("hang", 0)) if flip == 3 else min(8, int(s.get("hang", 0)))))
                flips.append((t(tick), max(stop, t(tick) + 0.3), flip))
            if dist > 0.6:
                p = IAI if vis in (V_BOLT,) else DASH
                if first_action is None:
                    first_action = IAI if vis == V_BOLT else CUTS["h"][0]
                track.add(max(t(tick), HOLD + 0.03), p, L)
                track.add(t(tick + ticks), p)
                last_time = max(last_time, t(tick + ticks))
            continue
        if kind in (COUNTER, GUARD):
            win = max(4, int(s.get("win", 8)))
            if first_action is None:
                first_action = PARRY
            track.add(max(t(tick), HOLD + 0.03), PARRY, L)
            track.add(t(tick + win), PARRY)
            last_time = max(last_time, t(tick + win))
            end_tick = max(end_tick, tick + win)
            continue
        if kind == BUFF:
            if first_action is None:
                first_action = BREATHE
            track.add(max(t(tick), HOLD + 0.03), BREATHE)
            track.add(t(tick + 8), BREATHE)
            last_time = max(last_time, t(tick + 8))
            end_tick = max(end_tick, tick + 8)
            continue
        if kind == ZONE and vis in (V_NONE, V_WAVE, V_CRACK) and s.get("coef", 0) <= 0:
            if first_action is None:
                first_action = CUTS["v"][0]
            track.add(max(t(tick), HOLD + 0.05), PLANT, L)
            track.add(t(tick + 6), PLANT)
            last_time = max(last_time, t(tick + 6))
            continue
        cut = cut_of(kind, vis)
        if kind == PROJECTILE and vis in (V_CRESCENT, V_FAN, V_CONE, V_HCUT, V_NONE):
            cut = "h"
        wind, strike = CUTS[cut]
        flip = side * side_flip
        if hit_ticks and cut in ("h", "diag", "claw") and tick - hit_ticks[-1] <= 6:
            # Combo: alternate the swing so each hit comes from the other side.
            side_flip = -side_flip
            flip = side * side_flip
        if flip < 0:
            wind, strike = mirror(wind), mirror(strike)
        if first_action is None:
            first_action = wind
        strike_at = max(t(tick), HOLD + 0.05)
        wind_at = strike_at - 0.075
        if wind_at > last_time + 0.04:
            track.add(wind_at, wind)
        track.add(strike_at, strike, L)  # HIT key = server tick
        follow = strike_at + (0.15 if ult else 0.1)
        track.add(follow, strike)
        last_time = max(last_time, follow)
        hit_ticks.append(tick)
        if cut == "spin":
            spins.append((strike_at - 0.05, strike_at + 0.2, side))

    end_time = max(last_time + 0.1, t(end_tick) + 0.05)
    length = round(end_time + 0.25, 3)
    clip = Clip(f"skill.{art}_{slot}", length)
    keys = [(0.0, GUARD_POSE, "catmullrom"), (HOLD, first_action or CUTS["h"][0], "catmullrom")]
    keys += sorted([k for k in track.keys if k[0] > HOLD + 0.01], key=lambda k: k[0])
    keys.append((round(end_time, 3), keys[-1][1], "catmullrom"))
    keys.append((length, GUARD_POSE, "catmullrom"))
    for bone in BONES:
        rows = [(time, p[bone], interp) for time, p, interp in keys]
        if bone == "root":
            rows = [(time, add_lift(time, v, lifts), interp) for time, v, interp in rows]
            clip.pos("root", rows)
        else:
            clip.rot(bone, rows)
    turns = [(a, max(b, a + 0.1), "spin", d) for a, b, d in spins] + [(a, b, "flip", m) for a, b, m in flips]
    if turns:
        rows = [(0.0, Z, L)]
        for start, stop, what, mode in sorted(turns):
            start = max(start, rows[-1][0] + 0.01)
            if what == "spin":
                stop = max(stop, start + 0.1)
                rows += [(round(start, 3), Z, L), (round(stop, 3), (0, -360 * mode, 0), "step"), (round(stop + 0.001, 3), Z, L)]
            elif mode == 3:
                # Over into a head-down hang, hold, and come back upright.
                stop = max(stop, start + 0.4)
                rows += [(round(start, 3), Z, L), (round(start + 0.15, 3), (180, 0, 0), L),
                         (round(stop, 3), (180, 0, 0), L), (round(stop + 0.15, 3), (360, 0, 0), "step"),
                         (round(stop + 0.151, 3), Z, L)]
            else:
                full = 360 if mode == 1 else -360
                stop = max(stop, start + 0.3)
                rows += [(round(start, 3), Z, L), (round(stop, 3), (full, 0, 0), "step"), (round(stop + 0.001, 3), Z, L)]
        length = max(length, round(rows[-1][0] + 0.05, 3))
        clip.length = length
        rows.append((length, Z, L))
        clip.rot("root", rows)
    return clip


def add_lift(time, v, lifts):
    x, y, z = v
    for start, stop, height in lifts:
        if start <= time <= stop:
            mid = (start + stop) / 2.0
            k = 1.0 - abs(time - mid) / max(0.01, (stop - start) / 2.0)
            y = y + height * max(0.0, k)
    return (x, round(y, 2), z)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, "breath.bbmodel")
    if os.path.exists(path) and "--force" not in sys.argv:
        print("skip (exists, use --force to overwrite):", path)
    else:
        clips = [build(art, slot) for art in ARTS for slot in range(1, 12)]
        write(path, "player_breath", clips)
        print("wrote", os.path.abspath(path), len(clips), "clips")
