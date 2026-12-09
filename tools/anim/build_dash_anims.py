"""Builds the dash clips into
src/main/resources/assets/kimetsu-eternal-night/rigs/player/dash.bbmodel.

Run: python tools/anim/build_dash_anims.py --force
Only writes dash.bbmodel (the other rig files belong to their own scripts).

Clips (played on the Q dash: locally on the key press by client/dash/DashClient,
on everyone else from the server's DashFxPayload). Move timing comes from
ability/common/dash.json: move.ticks 6 = 0.30 s of travel, lock.ticks 7 = 0.35 s.
Each clip: push-off 0.05 s, travel to 0.30 s, recover to guard by 0.45 s.

  move.dash_forward(_fist)  low glide: knees drop, chest leans in, rear leg drives.
  move.dash_back(_fist)     back step hop: chest stays over the feet facing the foe,
                            small lift, land soft on bent knees.
  move.dash_left/_right     side step: lean into the move, lead leg reaches out,
                            trail leg crosses after it.

Sword clips key no arm: the sword stance stays on the arms (blade kept on guard)
and rides the torso lean. _fist clips add the arms (swept back for forward,
up in front for back, lead arm out for the sides).
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from player_rig import Clip, write  # noqa: E402
from build_player_anims import OUT, Z  # noqa: E402

LEN = 0.45
PUSH, MID, END = 0.05, 0.30, LEN


def forward(fist):
    c = (Clip("move.dash_forward" + ("_fist" if fist else ""), LEN)
         .rot("torso", [(0, Z), (PUSH, (-10, 0, 0)), (0.12, (-30, 0, 0)), (MID, (-24, 0, 0)), (END, Z)])
         .rot("head", [(0, Z), (0.12, (20, 0, 0)), (MID, (16, 0, 0)), (END, Z)])
         .rot("right_leg", [(0, Z), (PUSH, (10, 0, 0)), (0.12, (-50, 0, 2)), (MID, (-28, 0, 2)), (END, Z)])
         .rot("left_leg", [(0, Z), (PUSH, (-8, 0, 0)), (0.12, (42, 0, -2)), (MID, (30, 0, -2)), (END, Z)])
         .pos("root", [(0, Z), (PUSH, (0, -1.5, 0)), (0.12, (0, -2.5, -1.5)), (MID, (0, -2.0, -1.0)), (END, Z)]))
    if fist:
        # Arms swept back along the body (wind), slightly out.
        c.rot("right_arm", [(0, Z), (PUSH, (-20, 0, 8)), (0.12, (-70, 0, 14)), (MID, (-62, 0, 12)), (END, Z)])
        c.rot("left_arm", [(0, Z), (PUSH, (-20, 0, -8)), (0.12, (-70, 0, -14)), (MID, (-62, 0, -12)), (END, Z)])
    return c


def back(fist):
    c = (Clip("move.dash_back" + ("_fist" if fist else ""), LEN)
         .rot("torso", [(0, Z), (PUSH, (-12, 0, 0)), (0.15, (-4, 0, 0)), (MID, (-10, 0, 0)), (END, Z)])
         .rot("head", [(0, Z), (PUSH, (8, 0, 0)), (MID, (8, 0, 0)), (END, Z)])
         .rot("right_leg", [(0, Z), (PUSH, (-10, 0, 0)), (0.15, (28, 0, 3)), (MID, (14, 0, 3)), (END, Z)])
         .rot("left_leg", [(0, Z), (PUSH, (-14, 0, 0)), (0.15, (12, 0, -3)), (MID, (-6, 0, -3)), (END, Z)])
         .pos("root", [(0, Z), (PUSH, (0, -1.5, 0)), (0.15, (0, 1.2, 1.0)), (0.24, (0, 0.6, 0.6)),
                       (MID, (0, -1.8, 0)), (END, Z)]))
    if fist:
        # Hands come up in front of the face: back step on guard.
        c.rot("right_arm", [(0, Z), (PUSH, (40, 0, -8)), (0.15, (75, 0, -18)), (MID, (65, 0, -14)), (END, Z)])
        c.rot("left_arm", [(0, Z), (PUSH, (45, 0, 10)), (0.15, (85, 0, 22)), (MID, (72, 0, 18)), (END, Z)])
    return c


def side(left, fist):
    s = 1 if left else -1          # +1: move to the character's left (-X in Blockbench)
    lead, trail = ("left_leg", "right_leg") if left else ("right_leg", "left_leg")
    c = (Clip("move.dash_" + ("left" if left else "right") + ("_fist" if fist else ""), LEN)
         # Lean into the move (roll) and turn the chest a little with it.
         .rot("torso", [(0, Z), (PUSH, (-6, 4 * s, -4 * s)), (0.12, (-10, 10 * s, -14 * s)),
                        (MID, (-8, 8 * s, -10 * s)), (END, Z)])
         .rot("head", [(0, Z), (0.12, (0, -8 * s, 10 * s)), (MID, (0, -6 * s, 8 * s)), (END, Z)])
         .rot(lead, [(0, Z), (PUSH, (6, 0, 0)), (0.12, (10, 0, -28 * s)), (MID, (6, 0, -16 * s)), (END, Z)])
         .rot(trail, [(0, Z), (PUSH, (-6, 0, 0)), (0.12, (-6, 0, -6 * s)), (MID, (-4, 0, -14 * s)), (END, Z)])
         .pos("root", [(0, Z), (PUSH, (0, -1.5, 0)), (0.12, (-1.5 * s, -2.2, 0)), (MID, (-0.8 * s, -1.6, 0)),
                       (END, Z)]))
    if fist:
        lead_arm, trail_arm = ("left_arm", "right_arm") if left else ("right_arm", "left_arm")
        # Lead arm opens out for balance, trail arm comes across the chest.
        c.rot(lead_arm, [(0, Z), (0.12, (20, 0, -45 * s)), (MID, (16, 0, -36 * s)), (END, Z)])
        c.rot(trail_arm, [(0, Z), (0.12, (55, 0, -18 * s)), (MID, (45, 0, -14 * s)), (END, Z)])
    return c


def clips():
    out = []
    for fist in (False, True):
        out += [forward(fist), back(fist), side(True, fist), side(False, fist)]
    return out


if __name__ == "__main__":
    path = os.path.join(OUT, "dash.bbmodel")
    if os.path.exists(path) and "--force" not in sys.argv:
        print("skip (exists, use --force to overwrite):", path)
    else:
        write(path, "player_dash", clips())
