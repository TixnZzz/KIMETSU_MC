"""Builds the first version of every player clip into
src/main/resources/assets/kimetsu-eternal-night/rigs/player/*.bbmodel.

This is the bootstrap: after this, edit the .bbmodel files in Blockbench and
do NOT run this again over them (it would overwrite your edits). Values are
Blockbench values; see docs/animation/ANIMATION_GUIDE.md for what each axis
does to each bone.

Quick axis card (Blockbench values):
  arm / leg  X+  swing forward and up      X-  backward
  right_arm  Z+  out to the side           left_arm Z-  out to the side
  torso/root X-  lean forward   Y+ turn to own left   Y- turn to own right
  head       X+  look up        Y+ look left
  position   x+ right   y+ up   z- forward (pixels)
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from player_rig import Clip, write  # noqa: E402
from katana import d, grip, hand_keys  # noqa: E402

OUT = os.path.join(os.path.dirname(__file__), "..", "..", "src", "main", "resources", "assets",
                   "kimetsu-eternal-night", "rigs", "player")

Z = (0, 0, 0)
# Two-handed chudan (middle guard): the pose every sword clip starts and ends in.
# Solved from the grip (katana.py) so skills and the combo share one stance.
_G = grip((1.0, 15.0, -6.5), (0.0, 0.75, -0.66))
GUARD_R = tuple(round(v, 2) for v in _G[0])
GUARD_L = tuple(round(v, 2) for v in _G[1])
GUARD_T = (-3, -6, 0)
L = "linear"
C = "catmullrom"


# ---------------------------------------------------------------- locomotion
def locomotion():
    idle = (Clip("loco.idle", 2.4, "loop")
            .rot("torso", [(0, Z), (1.2, (-1.5, 0, 0)), (2.4, Z)])
            .rot("head", [(0, Z), (1.2, (1.5, 0, 0)), (2.4, Z)])
            .rot("right_arm", [(0, (0, 0, 2)), (1.2, (-2, 0, 4)), (2.4, (0, 0, 2))])
            .rot("left_arm", [(0, (0, 0, -2)), (1.2, (-2, 0, -4)), (2.4, (0, 0, -2))])
            .pos("root", [(0, Z), (1.2, (0, -0.15, 0)), (2.4, Z)]))

    walk = (Clip("loco.walk", 1.0, "loop")
            .rot("right_leg", [(0, Z), (0.25, (28, 0, 0)), (0.5, Z), (0.75, (-28, 0, 0)), (1.0, Z)])
            .rot("left_leg", [(0, Z), (0.25, (-28, 0, 0)), (0.5, Z), (0.75, (28, 0, 0)), (1.0, Z)])
            .rot("right_arm", [(0, (0, 0, 3)), (0.25, (-24, 0, 3)), (0.5, (0, 0, 3)), (0.75, (24, 0, 3)), (1.0, (0, 0, 3))])
            .rot("left_arm", [(0, (0, 0, -3)), (0.25, (24, 0, -3)), (0.5, (0, 0, -3)), (0.75, (-24, 0, -3)), (1.0, (0, 0, -3))])
            .rot("torso", [(0, (-2, 0, 0)), (0.25, (-2, -4, 0)), (0.5, (-2, 0, 0)), (0.75, (-2, 4, 0)), (1.0, (-2, 0, 0))])
            .rot("head", [(0, (2, 0, 0)), (0.25, (2, 4, 0)), (0.5, (2, 0, 0)), (0.75, (2, -4, 0)), (1.0, (2, 0, 0))])
            .pos("root", [(0, Z), (0.25, (0, -0.6, 0)), (0.5, Z), (0.75, (0, -0.6, 0)), (1.0, Z)]))

    run = (Clip("loco.run", 1.0, "loop")
           .rot("right_leg", [(0, (5, 0, 0)), (0.25, (55, 0, 0)), (0.5, (5, 0, 0)), (0.75, (-45, 0, 0)), (1.0, (5, 0, 0))])
           .rot("left_leg", [(0, (5, 0, 0)), (0.25, (-45, 0, 0)), (0.5, (5, 0, 0)), (0.75, (55, 0, 0)), (1.0, (5, 0, 0))])
           .rot("right_arm", [(0, (0, 0, 8)), (0.25, (-50, 0, 8)), (0.5, (0, 0, 8)), (0.75, (55, 0, 8)), (1.0, (0, 0, 8))])
           .rot("left_arm", [(0, (0, 0, -8)), (0.25, (55, 0, -8)), (0.5, (0, 0, -8)), (0.75, (-50, 0, -8)), (1.0, (0, 0, -8))])
           .rot("torso", [(0, (-14, 0, 0)), (0.25, (-14, -7, 0)), (0.5, (-14, 0, 0)), (0.75, (-14, 7, 0)), (1.0, (-14, 0, 0))])
           .rot("head", [(0, (12, 0, 0)), (0.25, (12, 7, 0)), (0.5, (12, 0, 0)), (0.75, (12, -7, 0)), (1.0, (12, 0, 0))])
           .pos("root", [(0, (0, -0.8, 0)), (0.25, (0, 0.4, 0)), (0.5, (0, -0.8, 0)), (0.75, (0, 0.4, 0)), (1.0, (0, -0.8, 0))]))

    sneak = (Clip("loco.sneak", 2.0, "loop")
             .rot("torso", [(0, (-26, 0, 0)), (1.0, (-27.5, 0, 0)), (2.0, (-26, 0, 0))])
             .rot("head", [(0, (22, 0, 0)), (1.0, (23, 0, 0)), (2.0, (22, 0, 0))])
             .rot("right_arm", [(0, (18, 0, 6)), (1.0, (16, 0, 7)), (2.0, (18, 0, 6))])
             .rot("left_arm", [(0, (18, 0, -6)), (1.0, (16, 0, -7)), (2.0, (18, 0, -6))])
             .rot("right_leg", [(0, (8, 0, 0)), (2.0, (8, 0, 0))])
             .rot("left_leg", [(0, (-8, 0, 0)), (2.0, (-8, 0, 0))]))

    sneak_walk = (Clip("loco.sneak_walk", 1.0, "loop")
                  .rot("torso", [(0, (-26, 0, 0)), (0.25, (-26, -3, 0)), (0.5, (-26, 0, 0)), (0.75, (-26, 3, 0)), (1.0, (-26, 0, 0))])
                  .rot("head", [(0, (22, 0, 0)), (0.25, (22, 3, 0)), (0.5, (22, 0, 0)), (0.75, (22, -3, 0)), (1.0, (22, 0, 0))])
                  .rot("right_leg", [(0, Z), (0.25, (22, 0, 0)), (0.5, Z), (0.75, (-22, 0, 0)), (1.0, Z)])
                  .rot("left_leg", [(0, Z), (0.25, (-22, 0, 0)), (0.5, Z), (0.75, (22, 0, 0)), (1.0, Z)])
                  .rot("right_arm", [(0, (18, 0, 6)), (0.25, (8, 0, 6)), (0.5, (18, 0, 6)), (0.75, (28, 0, 6)), (1.0, (18, 0, 6))])
                  .rot("left_arm", [(0, (18, 0, -6)), (0.25, (28, 0, -6)), (0.5, (18, 0, -6)), (0.75, (8, 0, -6)), (1.0, (18, 0, -6))]))

    jump = (Clip("loco.jump", 0.4, "hold")
            .rot("right_leg", [(0, Z), (0.15, (40, 0, 0))])
            .rot("left_leg", [(0, Z), (0.15, (-20, 0, 0))])
            .rot("right_arm", [(0, Z), (0.15, (-20, 0, 25))])
            .rot("left_arm", [(0, Z), (0.15, (30, 0, -25))])
            .rot("torso", [(0, Z), (0.15, (-6, 0, 0))]))

    fall = (Clip("loco.fall", 1.2, "loop")
            .rot("right_arm", [(0, (10, 0, 40)), (0.6, (15, 0, 48)), (1.2, (10, 0, 40))])
            .rot("left_arm", [(0, (10, 0, -40)), (0.6, (15, 0, -48)), (1.2, (10, 0, -40))])
            .rot("right_leg", [(0, (15, 0, 0)), (0.6, (5, 0, 0)), (1.2, (15, 0, 0))])
            .rot("left_leg", [(0, (-5, 0, 0)), (0.6, (10, 0, 0)), (1.2, (-5, 0, 0))])
            .rot("head", [(0, (-12, 0, 0)), (1.2, (-12, 0, 0))])
            .rot("torso", [(0, (4, 0, 0)), (1.2, (4, 0, 0))]))
    return [idle, walk, run, sneak, sneak_walk, jump, fall]


# ---------------------------------------------------------------- sword (katana)
# Authored with katana.hand_keys: ONE hand (right) on the katana. Each key says
# where the right arm aims (shoulder -> hand), where the blade points and, in a
# cut, where the edge faces (torso space, Blockbench axes, -Z = forward). The
# solver gives the arm and the right_wrist bone (the wrist points the blade).
#
# Katana rules used here (see docs/animation/ANIMATION_GUIDE.md, "Katana"):
#  - One hand on the tsuka. The free left arm is not keyed in the stances, so
#    idle / walk / run swing it naturally; in a cut it counter-swings for balance.
#  - Arms never pass through the body (the solver nudges the aim out).
#  - Ha-suji: in a cut the edge faces the way the blade travels.
#  - Every cut: raise -> step in + hips turn -> cut through the target line ->
#    zanshin (stay a beat, blade still) -> back to the stance (ease-out).

STANCE_AIM = d(0.05, -0.6, -0.8)   # right hand forward at the belt
STANCE_B = d(-0.05, 0.4, -0.92)    # blade forward, tip at the opponent's throat
STANCE_T = (-3, -6, 0)             # slight half-turn to the right, chest a bit forward
STANCE_HEAD = (2, 6, 0)            # head looks straight at the target
STANCE_RLEG = (14, 0, 1)           # right foot leads
STANCE_LLEG = (-16, 0, -1)         # left foot back, heel up
STANCE_ROOT = (0, -0.6, 0)         # knees soft
LEFT_REST = (6, 0, -10)            # free left arm, relaxed a little away from the body


HEAD_LEAD = 0.03    # eyes turn first, the body follows (overlapping action)
STEP_LEAD = 0.015   # the front foot lands a hair before the blade hits


def _ease_out(keys, at=0.35, amount=0.75):
    """Return-to-guard as ease-out: 75 % of the way in the first 35 % of the time."""
    if len(keys) < 2:
        return keys
    a, b = keys[-2], keys[-1]
    t = round(a[0] + (b[0] - a[0]) * at, 3)
    v = tuple(round(x + (y - x) * amount, 3) for x, y in zip(a[1], b[1]))
    return list(keys[:-1]) + [(t, v), b]


def _lead(keys, dt):
    """Moves the inner keys earlier by dt (first and last stay put)."""
    out = [keys[0]]
    for k in keys[1:-1]:
        out.append((round(max(out[-1][0] + 0.01, k[0] - dt), 3),) + tuple(k[1:]))
    return out + [keys[-1]]


def _hold(name, length, keys, loop="loop"):
    rk, wk = hand_keys(keys)
    return Clip(name, length, loop).rot("right_arm", rk).rot("right_wrist", wk)


def _cut(name, length, sword, left, torso, head, rleg, lleg, root):
    """One katana cut. Choreography (AnimPlus): the blade is the lead; the left
    arm counter-swings with it (support), the head leads the turn by
    HEAD_LEAD, the step lands STEP_LEAD before the hit, and every channel
    returns with the same ease-out so the body reads as one motion."""
    c = Clip(name, length)
    rk, wk = hand_keys(sword, ease_out=True)
    c.rot("right_arm", rk).rot("right_wrist", wk).rot("left_arm", _ease_out(left))
    c.rot("torso", _ease_out(torso)).rot("head", _ease_out(_lead(head, HEAD_LEAD)))
    c.rot("right_leg", _ease_out(_lead(rleg, STEP_LEAD))).rot("left_leg", _ease_out(_lead(lleg, STEP_LEAD)))
    c.pos("root", _ease_out(_lead(root, STEP_LEAD)))
    return c


def combat():
    # Stance: one hand, blade forward at throat height, slow breathing. The left
    # arm is free (base idle/walk drive it).
    hold = (_hold("hold.sword", 3.0, [(0, STANCE_AIM, STANCE_B), (1.5, d(0.05, -0.57, -0.82), STANCE_B),
                                      (3.0, STANCE_AIM, STANCE_B)])
            .rot("torso", [(0, STANCE_T), (1.5, (-4.2, -6, 0)), (3.0, STANCE_T)])
            .rot("head", [(0, STANCE_HEAD), (1.5, (3, 6, 0)), (3.0, STANCE_HEAD)])
            .rot("right_leg", [(0, STANCE_RLEG), (3.0, STANCE_RLEG)])
            .rot("left_leg", [(0, STANCE_LLEG), (3.0, STANCE_LLEG)])
            .pos("root", [(0, STANCE_ROOT), (1.5, (0, -0.75, 0)), (3.0, STANCE_ROOT)]))

    # Running: the sword hand stays forward and steady, the left arm swings with the run.
    hold_run = _hold("hold.sword_run", 1.0, [(0, STANCE_AIM, STANCE_B), (1.0, STANCE_AIM, STANCE_B)])

    # In the air (jump / fall): sword hand a little higher, blade more upright.
    air_aim, air_b = d(0.1, -0.35, -0.93), d(-0.05, 0.75, -0.66)
    hold_air = (_hold("hold.sword_air", 1.0, [(0, air_aim, air_b), (1.0, air_aim, air_b)])
                .rot("torso", [(0, (2, -6, 0)), (1.0, (2, -6, 0))]))

    # 1. Kesa-giri: blade raised over the right shoulder, then diagonally down
    #    through the target, finishing low on the left. Edge cuts down-left. Hit 0.17 s.
    slash1 = _cut(
        "combat.slash_1", 0.6,
        [(0.0, STANCE_AIM, STANCE_B),
         (0.10, d(0.35, 0.85, -0.1), d(0.1, 0.45, 0.89)),                              # raise: blade back over the shoulder
         (0.14, d(0.15, 0.6, -0.8), d(-0.2, 0.85, -0.45), d(-0.35, -0.45, -0.82)),     # comes over, edge forward
         (0.17, d(-0.15, -0.05, -0.98), d(-0.55, 0.05, -0.83), d(-0.5, -0.8, 0.3)),    # hit: edge cuts down-left
         (0.22, d(-0.3, -0.75, -0.6), d(-0.5, -0.55, -0.67), d(-0.4, -0.6, 0.6)),      # finishes low left
         (0.40, d(-0.3, -0.73, -0.62), d(-0.5, -0.53, -0.69), d(-0.4, -0.6, 0.6)),     # zanshin
         (0.60, STANCE_AIM, STANCE_B)],
        left=[(0, LEFT_REST), (0.10, (30, 0, -12)), (0.17, (-25, 0, -30)), (0.40, (-20, 0, -26)), (0.60, LEFT_REST)],
        torso=[(0, STANCE_T), (0.10, (4, -22, 0)), (0.17, (-8, 8, 0), L), (0.22, (-13, 24, 0)), (0.40, (-12, 22, 0)),
               (0.60, STANCE_T)],
        head=[(0, STANCE_HEAD), (0.10, (0, 20, 0)), (0.17, (6, -6, 0)), (0.22, (10, -20, 0)), (0.40, (9, -18, 0)),
              (0.60, STANCE_HEAD)],
        rleg=[(0, STANCE_RLEG), (0.10, (6, 0, 1)), (0.17, (32, 0, 2), L), (0.40, (30, 0, 2)), (0.60, STANCE_RLEG)],
        lleg=[(0, STANCE_LLEG), (0.10, (-10, 0, -1)), (0.17, (-24, 0, -2), L), (0.40, (-22, 0, -2)), (0.60, STANCE_LLEG)],
        root=[(0, STANCE_ROOT), (0.10, (0, 0, 0.3)), (0.17, (0, -1.4, -1.8), L), (0.40, (0, -1.3, -1.6)),
              (0.60, STANCE_ROOT)])

    # 2. Do-giri: hand drawn out to the right, then the blade sweeps flat across
    #    the belly line to the left, edge leading, hips unwinding. Hit 0.16 s.
    slash2 = _cut(
        "combat.slash_2", 0.6,
        [(0.0, STANCE_AIM, STANCE_B),
         (0.09, d(0.75, -0.2, -0.45), d(0.6, 0.15, 0.78)),                             # drawn back right, blade behind
         (0.13, d(0.5, -0.2, -0.84), d(0.85, 0.05, -0.5), d(-0.5, -0.1, -0.85)),       # tip comes round, edge forward
         (0.16, d(0.0, -0.2, -0.98), d(-0.2, 0.0, -0.98), d(-1.0, -0.1, 0.2)),         # hit: flat, edge cuts left
         (0.21, d(-0.45, -0.25, -0.86), d(-0.85, 0.0, -0.5), d(-0.5, -0.1, 0.85)),     # carried through to the left
         (0.40, d(-0.43, -0.25, -0.87), d(-0.83, 0.02, -0.53), d(-0.5, -0.1, 0.85)),   # zanshin
         (0.60, STANCE_AIM, STANCE_B)],
        left=[(0, LEFT_REST), (0.09, (25, 0, -18)), (0.16, (-20, 0, -32)), (0.40, (-18, 0, -30)), (0.60, LEFT_REST)],
        torso=[(0, STANCE_T), (0.09, (-2, -32, 0)), (0.16, (-8, 8, 0), L), (0.21, (-8, 34, 0)), (0.40, (-7, 32, 0)),
               (0.60, STANCE_T)],
        head=[(0, STANCE_HEAD), (0.09, (0, 28, 0)), (0.16, (4, -6, 0)), (0.21, (6, -28, 0)), (0.40, (5, -26, 0)),
              (0.60, STANCE_HEAD)],
        rleg=[(0, STANCE_RLEG), (0.09, (10, 0, 1)), (0.16, (30, 0, 6), L), (0.40, (28, 0, 6)), (0.60, STANCE_RLEG)],
        lleg=[(0, STANCE_LLEG), (0.09, (-12, 0, -1)), (0.16, (-22, 0, -4), L), (0.40, (-20, 0, -4)), (0.60, STANCE_LLEG)],
        root=[(0, STANCE_ROOT), (0.09, (0, -0.4, 0)), (0.16, (0, -1.6, -1.6), L), (0.40, (0, -1.5, -1.5)),
              (0.60, STANCE_ROOT)])

    # 3. Shomen-giri (finisher): sword raised overhead, big step, straight down
    #    the centre line; at the hit arm and blade make one straight line forward.
    #    Edge up -> forward -> down. Hit 0.24 s.
    slash3 = _cut(
        "combat.slash_3", 0.7,
        [(0.0, STANCE_AIM, STANCE_B),
         (0.13, d(0.05, 0.95, 0.1), d(0.0, 0.25, 0.97)),                               # overhead, blade behind the head
         (0.17, d(0.05, 0.95, 0.05), d(0.0, 0.3, 0.95)),                               # the breath before the cut
         (0.21, d(0.0, 0.7, -0.7), d(0.0, 0.8, -0.6), d(0, -0.6, -0.8)),               # comes over, edge forward
         (0.24, d(0.0, 0.05, -1.0), d(0.0, -0.05, -1.0), d(0, -1, 0)),                 # hit: arm and blade in one line
         (0.29, d(0.0, -0.35, -0.94), d(0.0, -0.25, -0.97), d(0, -0.97, 0.25)),        # stops, tip a little low
         (0.48, d(0.0, -0.33, -0.94), d(0.0, -0.23, -0.97), d(0, -0.97, 0.23)),        # zanshin
         (0.70, STANCE_AIM, STANCE_B)],
        left=[(0, LEFT_REST), (0.13, (25, 0, -20)), (0.24, (-30, 0, -25)), (0.48, (-26, 0, -22)), (0.70, LEFT_REST)],
        torso=[(0, STANCE_T), (0.13, (8, -2, 0)), (0.17, (9, -2, 0)), (0.24, (-12, 0, 0), L), (0.29, (-22, 0, 0)),
               (0.48, (-20, 0, 0)), (0.70, STANCE_T)],
        head=[(0, STANCE_HEAD), (0.13, (-6, 2, 0)), (0.24, (10, 0, 0)), (0.29, (18, 0, 0)), (0.48, (16, 0, 0)),
              (0.70, STANCE_HEAD)],
        rleg=[(0, STANCE_RLEG), (0.13, (4, 0, 1)), (0.17, (4, 0, 1)), (0.24, (40, 0, 1), L), (0.48, (38, 0, 1)),
              (0.70, STANCE_RLEG)],
        lleg=[(0, STANCE_LLEG), (0.13, (-8, 0, -1)), (0.17, (-8, 0, -1)), (0.24, (-32, 0, -1), L),
              (0.48, (-30, 0, -1)), (0.70, STANCE_LLEG)],
        root=[(0, STANCE_ROOT), (0.13, (0, 0.4, 0.5)), (0.17, (0, 0.4, 0.5)), (0.24, (0, -2.0, -2.8), L),
              (0.48, (0, -1.9, -2.6)), (0.70, STANCE_ROOT)])
    return [hold, hold_run, hold_air, slash1, slash2, slash3]


# ---------------------------------------------------------------- water forms
def water():
    clips = []

    # 1 Water Surface Slash: one huge horizontal cut on frame 0, lunge.
    clips.append(Clip("skill.water_1", 0.8)
                 .rot("right_arm", [(0, (40, 0, 70)), (0.1, (88, 0, 0), L), (0.2, (85, 0, -55)), (0.45, (82, 0, -58)), (0.8, GUARD_R)])
                 .rot("left_arm", [(0, (30, 0, -15)), (0.2, (15, 0, -70)), (0.45, (15, 0, -70)), (0.8, GUARD_L)])
                 .rot("torso", [(0, (0, -50, 0)), (0.1, Z, L), (0.2, (-6, 60, 0)), (0.45, (-5, 62, 0)), (0.8, GUARD_T)])
                 .rot("head", [(0, (0, 40, 0)), (0.1, Z), (0.2, (0, -48, 0)), (0.45, (0, -50, 0)), (0.8, (0, 10, 0))])
                 .rot("right_leg", [(0, Z), (0.2, (35, 0, 0)), (0.45, (35, 0, 0)), (0.8, Z)])
                 .rot("left_leg", [(0, Z), (0.2, (-17, 0, 0)), (0.45, (-17, 0, 0)), (0.8, Z)])
                 .pos("root", [(0, Z), (0.2, (0, -1.5, -2)), (0.45, (0, -1.5, -2)), (0.8, Z)]))

    # 2 Water Wheel: forward somersault with the blade overhead, slam on 0.3 s.
    clips.append(Clip("skill.water_2", 1.0)
                 .rot("root", [(0, Z, L), (0.05, Z, L), (0.3, (-360, 0, 0), "step"), (0.31, Z)])
                 .pos("root", [(0, Z), (0.12, (0, 3, 0)), (0.3, Z), (0.4, (0, -1.5, 0)), (0.7, (0, -1, 0)), (1.0, Z)])
                 .rot("right_arm", [(0, GUARD_R), (0.08, (175, 0, 10)), (0.25, (180, 0, 5)), (0.33, (40, 0, -5), L), (0.6, (30, 0, -5)), (1.0, GUARD_R)])
                 .rot("left_arm", [(0, GUARD_L), (0.08, (170, 0, -10)), (0.25, (178, 0, -5)), (0.33, (45, 0, 15), L), (0.6, (35, 0, 18)), (1.0, GUARD_L)])
                 .rot("right_leg", [(0, Z), (0.12, (70, 0, 0)), (0.25, (60, 0, 0)), (0.33, (30, 0, 0)), (0.6, (30, 0, 0)), (1.0, Z)])
                 .rot("left_leg", [(0, Z), (0.12, (70, 0, 0)), (0.25, (60, 0, 0)), (0.33, (-15, 0, 0)), (0.6, (-15, 0, 0)), (1.0, Z)])
                 .rot("torso", [(0, GUARD_T), (0.12, (-17, 0, 0)), (0.33, (-30, 0, 0)), (0.6, (-18, 0, 0)), (1.0, GUARD_T)])
                 .rot("head", [(0, Z), (0.12, (10, 0, 0)), (0.33, (25, 0, 0)), (0.6, (15, 0, 0)), (1.0, Z)]))

    # 3 Flowing Dance: three weaving cuts at 0, 0.25, 0.5 s, swaying like water.
    clips.append(Clip("skill.water_3", 0.95)
                 .rot("right_arm", [(0, (70, 0, 55)), (0.12, (75, 0, -50), L), (0.25, (70, 0, -55)), (0.37, (80, 0, 50), L),
                                    (0.5, (70, 0, 55)), (0.62, (78, 0, -55), L), (0.8, (76, 0, -55)), (0.95, GUARD_R)])
                 .rot("left_arm", [(0, (20, 0, -35)), (0.8, (20, 0, -40)), (0.95, GUARD_L)])
                 .rot("torso", [(0, (-5, -35, 0)), (0.06, (-8, 0, 8)), (0.12, (-6, 35, 0)), (0.25, (-6, 35, 0)), (0.31, (-8, 0, -8)),
                                (0.37, (-6, -35, 0)), (0.5, (-6, -35, 0)), (0.56, (-8, 0, 8)), (0.62, (-8, 40, 0)), (0.8, (-6, 38, 0)), (0.95, GUARD_T)])
                 .rot("head", [(0, (5, 28, 0)), (0.12, (5, -28, 0)), (0.25, (5, -28, 0)), (0.37, (5, 28, 0)), (0.5, (5, 28, 0)),
                               (0.62, (6, -32, 0)), (0.8, (5, -30, 0)), (0.95, Z)])
                 .rot("right_leg", [(0, (25, 0, 0)), (0.25, (-15, 0, 0)), (0.5, (25, 0, 0)), (0.8, (20, 0, 0)), (0.95, Z)])
                 .rot("left_leg", [(0, (-15, 0, 0)), (0.25, (25, 0, 0)), (0.5, (-15, 0, 0)), (0.8, (-10, 0, 0)), (0.95, Z)])
                 .pos("root", [(0, (0, -1, 0)), (0.06, (1, -1, 0)), (0.31, (-1, -1, 0)), (0.56, (1, -1, 0)), (0.8, (0, -1, 0)), (0.95, Z)]))

    # 4 Striking Tide: three rising cuts at 0, 0.25, 0.5 s, each higher.
    clips.append(Clip("skill.water_4", 0.95)
                 .rot("right_arm", [(0, (25, 0, -40)), (0.1, (150, 0, 25), L), (0.18, (30, 0, -45)), (0.25, (25, 0, -45)),
                                    (0.35, (160, 0, 28), L), (0.43, (30, 0, -48)), (0.5, (25, 0, -48)), (0.62, (175, 0, 32), L),
                                    (0.8, (170, 0, 30)), (0.95, GUARD_R)])
                 .rot("left_arm", [(0, (25, 0, -30)), (0.5, (25, 0, -30)), (0.62, (60, 0, -50)), (0.8, (60, 0, -50)), (0.95, GUARD_L)])
                 .rot("torso", [(0, (-10, 30, 0)), (0.1, (5, -25, 0), L), (0.18, (-10, 30, 0)), (0.25, (-10, 32, 0)), (0.35, (8, -30, 0), L),
                                (0.43, (-12, 34, 0)), (0.5, (-12, 34, 0)), (0.62, (12, -38, 0), L), (0.8, (10, -35, 0)), (0.95, GUARD_T)])
                 .rot("head", [(0, (8, -24, 0)), (0.1, (0, 20, 0)), (0.18, (8, -24, 0)), (0.25, (8, -26, 0)), (0.35, (0, 24, 0)),
                               (0.43, (8, -27, 0)), (0.5, (8, -27, 0)), (0.62, (-5, 30, 0)), (0.8, (-5, 28, 0)), (0.95, Z)])
                 .rot("right_leg", [(0, (30, 0, 0)), (0.5, (30, 0, 0)), (0.62, (15, 0, 0)), (0.8, (15, 0, 0)), (0.95, Z)])
                 .rot("left_leg", [(0, (-20, 0, 0)), (0.5, (-20, 0, 0)), (0.62, (-35, 0, 0)), (0.8, (-35, 0, 0)), (0.95, Z)])
                 .pos("root", [(0, (0, -1, 0)), (0.5, (0, -1, 0)), (0.62, (0, 2, -1)), (0.8, (0, 1.5, -1)), (0.95, Z)]))

    # 5 Blessed Rain After the Drought: one calm, merciful downward cut, head bowed.
    clips.append(Clip("skill.water_5", 1.1)
                 .rot("right_arm", [(0, GUARD_R), (0.06, (170, 0, 5)), (0.16, (55, 0, -5), L), (0.5, (50, 0, -5)), (0.85, (48, 0, -5)), (1.1, GUARD_R)])
                 .rot("left_arm", [(0, GUARD_L), (0.06, (165, 0, -5)), (0.16, (55, 0, 15), L), (0.85, (50, 0, 15)), (1.1, GUARD_L)])
                 .rot("torso", [(0, GUARD_T), (0.06, (6, 0, 0)), (0.16, (-18, 0, 0), L), (0.85, (-16, 0, 0)), (1.1, GUARD_T)])
                 .rot("head", [(0, Z), (0.06, (8, 0, 0)), (0.16, (-12, 0, 0)), (0.85, (-14, 0, 0)), (1.1, Z)])
                 .rot("right_leg", [(0, Z), (0.16, (25, 0, 0)), (0.85, (25, 0, 0)), (1.1, Z)])
                 .rot("left_leg", [(0, Z), (0.16, (-15, 0, 0)), (0.85, (-15, 0, 0)), (1.1, Z)])
                 .pos("root", [(0, Z), (0.16, (0, -1, -1.5)), (0.85, (0, -1, -1.5)), (1.1, Z)]))

    # 6 Whirlpool: two full spins with the blade out (0-1.0 s), rising finish at 1.0 s.
    clips.append(Clip("skill.water_6", 1.35)
                 .rot("root", [(0, Z, L), (0.5, (0, 360, 0), "step"), (0.501, Z, L), (1.0, (0, 360, 0), "step"), (1.001, Z)])
                 .pos("root", [(0, (0, -1, 0)), (0.95, (0, -1, 0)), (1.05, (0, 2.5, 0)), (1.2, (0, 1.5, 0)), (1.35, Z)])
                 .rot("right_arm", [(0, (60, 0, 60)), (0.08, (88, 0, 70)), (0.95, (88, 0, 70)), (1.05, (175, 0, 20), L), (1.2, (170, 0, 20)), (1.35, GUARD_R)])
                 .rot("left_arm", [(0, (60, 0, -60)), (0.08, (85, 0, -70)), (0.95, (85, 0, -70)), (1.05, (165, 0, -15), L), (1.2, (165, 0, -15)), (1.35, GUARD_L)])
                 .rot("torso", [(0, (-8, 0, 0)), (0.95, (-8, 0, 0)), (1.05, (10, 0, 0)), (1.2, (8, 0, 0)), (1.35, GUARD_T)])
                 .rot("head", [(0, (-5, 0, 0)), (0.95, (-5, 0, 0)), (1.05, (12, 0, 0)), (1.35, Z)])
                 .rot("right_leg", [(0, (0, 0, 10)), (0.95, (0, 0, 10)), (1.05, (-10, 0, 0)), (1.35, Z)])
                 .rot("left_leg", [(0, (0, 0, -10)), (0.95, (0, 0, -10)), (1.05, (-10, 0, 0)), (1.35, Z)]))

    # 7 Drop Ripple Thrust: instant deep lunge, blade level and pointing ahead.
    clips.append(Clip("skill.water_7", 0.75)
                 .rot("right_arm", [(0, GUARD_R), (0.05, (-10, 0, 5), L), (0.1, (42, 0, 0), L), (0.4, (40, 0, 0)), (0.75, GUARD_R)])
                 .pos("right_arm", [(0, Z), (0.1, (0, 0, -3)), (0.4, (0, 0, -3)), (0.75, Z)])
                 .rot("left_arm", [(0, GUARD_L), (0.05, (10, 0, -20)), (0.1, (-30, 0, -25)), (0.4, (-30, 0, -25)), (0.75, GUARD_L)])
                 .rot("torso", [(0, GUARD_T), (0.05, (5, -15, 0), L), (0.1, (-30, -10, 0), L), (0.4, (-28, -10, 0)), (0.75, GUARD_T)])
                 .rot("head", [(0, Z), (0.1, (28, 10, 0)), (0.4, (26, 10, 0)), (0.75, Z)])
                 .rot("right_leg", [(0, Z), (0.1, (55, 0, 0)), (0.4, (55, 0, 0)), (0.75, Z)])
                 .rot("left_leg", [(0, Z), (0.1, (-35, 0, 0)), (0.4, (-35, 0, 0)), (0.75, Z)])
                 .pos("root", [(0, Z), (0.1, (0, -2.5, -2)), (0.4, (0, -2.5, -2)), (0.75, Z)]))

    # 8 Waterfall Basin: leap with the blade high (0-0.28 s), plunge, impact at 0.5 s.
    clips.append(Clip("skill.water_8", 1.1)
                 .rot("right_arm", [(0, GUARD_R), (0.1, (175, 0, 8)), (0.28, (185, 0, 8)), (0.42, (60, 0, -5), L), (0.5, (30, 0, -5)), (0.8, (30, 0, -5)), (1.1, GUARD_R)])
                 .rot("left_arm", [(0, GUARD_L), (0.1, (170, 0, -8)), (0.28, (183, 0, -8)), (0.42, (62, 0, 12), L), (0.5, (32, 0, 15)), (0.8, (32, 0, 15)), (1.1, GUARD_L)])
                 .rot("torso", [(0, GUARD_T), (0.1, (8, 0, 0)), (0.28, (12, 0, 0)), (0.42, (-30, 0, 0), L), (0.5, (-35, 0, 0)), (0.8, (-30, 0, 0)), (1.1, GUARD_T)])
                 .rot("head", [(0, Z), (0.28, (15, 0, 0)), (0.5, (30, 0, 0)), (0.8, (25, 0, 0)), (1.1, Z)])
                 .rot("right_leg", [(0, Z), (0.1, (-20, 0, 0)), (0.28, (40, 0, 0)), (0.5, (45, 0, 0)), (0.8, (45, 0, 0)), (1.1, Z)])
                 .rot("left_leg", [(0, Z), (0.1, (10, 0, 0)), (0.28, (40, 0, 0)), (0.5, (-30, 0, 0)), (0.8, (-30, 0, 0)), (1.1, Z)])
                 .pos("root", [(0, Z), (0.28, (0, 1, 0)), (0.5, (0, -3, 0)), (0.8, (0, -2, 0)), (1.1, Z)]))

    # 9 Splashing Water Flow: a low gliding run, blade trailing, cutting on every other step.
    clips.append(Clip("skill.water_9", 1.05)
                 .rot("right_arm", [(0, (-35, 0, 20)), (0.15, (45, 0, -30), L), (0.3, (-30, 0, 22)), (0.45, (48, 0, -32), L),
                                    (0.6, (-30, 0, 22)), (0.75, (50, 0, -35), L), (0.9, (20, 0, 0)), (1.05, GUARD_R)])
                 .rot("left_arm", [(0, (-20, 0, -30)), (0.9, (-20, 0, -30)), (1.05, GUARD_L)])
                 .rot("torso", [(0, (-25, 10, 0)), (0.15, (-25, -10, 0)), (0.3, (-25, 10, 0)), (0.45, (-25, -10, 0)),
                                (0.6, (-25, 10, 0)), (0.75, (-25, -10, 0)), (0.9, (-15, 0, 0)), (1.05, GUARD_T)])
                 .rot("head", [(0, (24, -8, 0)), (0.15, (24, 8, 0)), (0.3, (24, -8, 0)), (0.45, (24, 8, 0)), (0.6, (24, -8, 0)),
                               (0.75, (24, 8, 0)), (0.9, (14, 0, 0)), (1.05, Z)])
                 .rot("right_leg", [(0, (45, 0, 0)), (0.15, (-35, 0, 0)), (0.3, (45, 0, 0)), (0.45, (-35, 0, 0)), (0.6, (45, 0, 0)),
                                    (0.75, (-35, 0, 0)), (0.9, (10, 0, 0)), (1.05, Z)])
                 .rot("left_leg", [(0, (-35, 0, 0)), (0.15, (45, 0, 0)), (0.3, (-35, 0, 0)), (0.45, (45, 0, 0)), (0.6, (-35, 0, 0)),
                                   (0.75, (45, 0, 0)), (0.9, (-10, 0, 0)), (1.05, Z)])
                 .pos("root", [(0, (0, -1.5, 0)), (0.9, (0, -1.5, 0)), (1.05, Z)]))

    # 10 Constant Flux: spinning cuts that climb (0-1.0 s), wind-up, dive thrust at 1.3 s.
    clips.append(Clip("skill.water_10", 1.75)
                 .rot("root", [(0, Z, L), (0.575, (0, 360, 0), "step"), (0.576, Z, L), (1.15, (0, 360, 0), "step"), (1.151, Z)])
                 .pos("root", [(0, Z), (1.0, (0, 3, 0)), (1.15, (0, 3.5, 0)), (1.3, (0, -2.5, -2), L), (1.5, (0, -2.5, -2)), (1.75, Z)])
                 .rot("right_arm", [(0, (60, 0, 60)), (0.2, (120, 0, 60)), (0.4, (70, 0, 65)), (0.6, (140, 0, 55)), (0.8, (80, 0, 65)),
                                    (1.0, (160, 0, 40)), (1.15, (175, 0, 10)), (1.3, (42, 0, 0), L), (1.5, (40, 0, 0)), (1.75, GUARD_R)])
                 .pos("right_arm", [(0, Z), (1.15, Z), (1.3, (0, 0, -3)), (1.5, (0, 0, -3)), (1.75, Z)])
                 .rot("left_arm", [(0, (60, 0, -60)), (1.0, (60, 0, -60)), (1.15, (165, 0, -10)), (1.3, (-30, 0, -25), L), (1.5, (-30, 0, -25)), (1.75, GUARD_L)])
                 .rot("torso", [(0, (-6, 0, 0)), (1.0, (-6, 0, 0)), (1.15, (10, 0, 0)), (1.3, (-30, -10, 0), L), (1.5, (-28, -10, 0)), (1.75, GUARD_T)])
                 .rot("head", [(0, Z), (1.0, Z), (1.15, (12, 0, 0)), (1.3, (28, 10, 0)), (1.5, (26, 10, 0)), (1.75, Z)])
                 .rot("right_leg", [(0, (0, 0, 8)), (1.0, (0, 0, 8)), (1.15, (20, 0, 0)), (1.3, (55, 0, 0)), (1.5, (55, 0, 0)), (1.75, Z)])
                 .rot("left_leg", [(0, (0, 0, -8)), (1.0, (0, 0, -8)), (1.15, (-10, 0, 0)), (1.3, (-35, 0, 0)), (1.5, (-35, 0, 0)), (1.75, Z)]))

    # 11 Dead Calm: still, blade upright in both hands for 1.0 s, then one sweeping release.
    clips.append(Clip("skill.water_11", 1.45)
                 .rot("right_arm", [(0, GUARD_R), (0.15, (60, 0, -25)), (0.95, (60, 0, -25)), (0.98, (80, 0, 65), L), (1.1, (85, 0, -60), L),
                                    (1.3, (80, 0, -60)), (1.45, GUARD_R)])
                 .rot("left_arm", [(0, GUARD_L), (0.15, (62, 0, 28)), (0.95, (62, 0, 28)), (0.98, (40, 0, -20)), (1.1, (20, 0, -60)),
                                   (1.3, (20, 0, -60)), (1.45, GUARD_L)])
                 .rot("torso", [(0, GUARD_T), (0.15, (2, 0, 0)), (0.55, Z), (0.95, (2, 0, 0)), (0.98, (0, -35, 0), L), (1.1, (-5, 45, 0), L),
                                (1.3, (-4, 45, 0)), (1.45, GUARD_T)])
                 .rot("head", [(0, Z), (0.15, (-8, 0, 0)), (0.95, (-8, 0, 0)), (0.98, (0, 28, 0)), (1.1, (0, -35, 0)), (1.3, (0, -35, 0)), (1.45, Z)])
                 .rot("right_leg", [(0, Z), (0.15, (0, 0, 6)), (0.95, (0, 0, 6)), (1.1, (20, 0, 0)), (1.3, (20, 0, 0)), (1.45, Z)])
                 .rot("left_leg", [(0, Z), (0.15, (0, 0, -6)), (0.95, (0, 0, -6)), (1.1, (-15, 0, 0)), (1.3, (-15, 0, 0)), (1.45, Z)])
                 .pos("root", [(0, Z), (0.15, (0, -0.5, 0)), (0.95, (0, -0.5, 0)), (1.1, (0, -1, 0)), (1.45, Z)]))
    return clips


# ---------------------------------------------------------------- misc
def misc():
    read_r = (52, 0, -20)
    read_l = (52, 0, 20)
    book_open = (Clip("misc.book_open", 0.5, "hold")
                 .rot("right_arm", [(0, Z), (0.3, (60, 0, -15)), (0.5, read_r)])
                 .rot("left_arm", [(0, Z), (0.3, (60, 0, 15)), (0.5, read_l)])
                 .rot("head", [(0, Z), (0.5, (-17, 0, 0))])
                 .rot("torso", [(0, Z), (0.5, (-4, 0, 0))]))
    book_read = (Clip("misc.book_read", 4.0, "loop")
                 .rot("right_arm", [(0, read_r), (1.6, read_r), (1.75, (64, 0, -6)), (1.95, (56, 0, 8)), (2.15, read_r), (4.0, read_r)])
                 .rot("left_arm", [(0, read_l), (2.0, (50, 0, 19)), (4.0, read_l)])
                 .rot("head", [(0, (-17, 0, 0)), (1.0, (-18, 3, 1)), (2.0, (-17, 0, 0)), (3.0, (-19, -3, -1)), (4.0, (-17, 0, 0))])
                 .rot("torso", [(0, (-4, 0, 0)), (2.0, (-5, 0, 0)), (4.0, (-4, 0, 0))]))
    book_close = (Clip("misc.book_close", 0.35)
                  .rot("right_arm", [(0, read_r), (0.35, Z)])
                  .rot("left_arm", [(0, read_l), (0.35, Z)])
                  .rot("head", [(0, (-17, 0, 0)), (0.35, Z)])
                  .rot("torso", [(0, (-4, 0, 0)), (0.35, Z)]))
    return [book_open, book_read, book_close]


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    force = "--force" in sys.argv
    for name, clips in (("locomotion", locomotion()), ("combat", combat()), ("water", water()), ("misc", misc())):
        path = os.path.join(OUT, name + ".bbmodel")
        if os.path.exists(path) and not force:
            print("skip (exists, use --force to overwrite):", path)
            continue
        write(path, "player_" + name, clips)
