"""Builds the Flame Breathing clips into
src/main/resources/assets/kimetsu-eternal-night/rigs/player/flame.bbmodel.

Run: python tools/anim/build_flame_anims.py --force
Only writes flame.bbmodel (other rig files belong to their own generators).
Rules: docs/animation/ANIMATION_GUIDE.md (axis card, timing, hold pose).

Sword clips, both hands like Water. Every clip: 0.0 guard -> 0.10 wind-up =
the HELD pose (ChargeAnimLayer.FLAME_HOLD_AT) -> release. The release starts
the clip at 0.10 s = server cast tick 0, so key times are t(tick) = 0.10 + tick/20.
Hit keys sit on the server hit ticks (FlameForms + ability/flame/*.json):

  skill.flame_1  Unknowing Fire       low crouch, dash, horizontal cut t2
  skill.flame_2  Rising Scorching Sun blade low, rising cut t1, ends above the shoulder
  skill.flame_3  Blazing Universe     blade overhead, small leap, downward cut t3, impact t4
  skill.flame_4  Flame Undulation     compact guard, circular sweeps t0, t4, t8
  skill.flame_5  Flame Tiger          wind-up t0..4 (blade high behind), diagonal pounce cut t4
  skill.flame_6  Cinder Crescent      low stance, low sweep right to left t1
  skill.flame_7  Scorching Cross      diagonal down t1, recoil, crossing diagonal t6
  skill.flame_8  Blazing Cyclone      three spins t0, t5, t10
  skill.flame_9  Rengoku (ULT)        held: blade at the shoulder; dash t1..5, strike t6
  skill.flame_10 Blazing Step         lean-in dash t0..3
  skill.flame_11 Searing Parry        blade upright in front, held for the window (t0..12)
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from player_rig import Clip, write  # noqa: E402
from build_player_anims import OUT, Z, L, GUARD_R, GUARD_L, GUARD_T  # noqa: E402

HOLD = 0.10


def t(tick):
    """Clip time of server tick `tick` after the release."""
    return round(HOLD + tick / 20.0, 3)


def unknowing_fire():
    return (Clip("skill.flame_1", 0.85)
            .rot("right_arm", [(0, GUARD_R), (HOLD, (40, 0, 72)), (t(1), (70, 0, 40), L), (t(2), (86, 0, -55), L),
                               (t(6), (82, 0, -60)), (0.85, GUARD_R)])
            .rot("left_arm", [(0, GUARD_L), (HOLD, (30, 0, -12)), (t(2), (15, 0, -70)), (t(6), (15, 0, -70)), (0.85, GUARD_L)])
            .rot("torso", [(0, GUARD_T), (HOLD, (-12, -52, 0)), (t(1), (-18, -10, 0), L), (t(2), (-8, 62, 0), L),
                           (t(6), (-6, 60, 0)), (0.85, GUARD_T)])
            .rot("head", [(0, Z), (HOLD, (8, 42, 0)), (t(2), (0, -48, 0)), (t(6), (0, -48, 0)), (0.85, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (25, 0, 0)), (t(1), (50, 0, 0)), (t(2), (40, 0, 0)), (t(6), (38, 0, 0)), (0.85, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (-25, 0, 0)), (t(1), (-35, 0, 0)), (t(2), (-20, 0, 0)), (t(6), (-18, 0, 0)), (0.85, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -2.5, 0.5)), (t(1), (0, -2.5, -2), L), (t(2), (0, -1.8, -2.5)),
                          (t(6), (0, -1.5, -2)), (0.85, Z)]))


def rising_sun():
    return (Clip("skill.flame_2", 0.9)
            .rot("right_arm", [(0, GUARD_R), (HOLD, (10, 0, 30)), (t(1), (175, 0, 18), L), (t(7), (172, 0, 15)), (0.9, GUARD_R)])
            .rot("left_arm", [(0, GUARD_L), (HOLD, (15, 0, -25)), (t(1), (160, 0, -10), L), (t(7), (155, 0, -10)), (0.9, GUARD_L)])
            .rot("torso", [(0, GUARD_T), (HOLD, (-22, 20, 0)), (t(1), (10, -18, 0), L), (t(7), (8, -15, 0)), (0.9, GUARD_T)])
            .rot("head", [(0, Z), (HOLD, (-6, -12, 0)), (t(1), (18, 10, 0)), (t(7), (14, 8, 0)), (0.9, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (35, 0, 0)), (t(1), (10, 0, 0)), (t(7), (10, 0, 0)), (0.9, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (-20, 0, 0)), (t(1), (-10, 0, 0)), (t(7), (-10, 0, 0)), (0.9, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -2.5, 0)), (t(1), (0, 1.5, -1), L), (t(4), (0, 1.0, -1)), (t(7), (0, 0.5, -1)), (0.9, Z)]))


def blazing_universe():
    return (Clip("skill.flame_3", 1.1)
            .rot("right_arm", [(0, GUARD_R), (HOLD, (178, 0, 10)), (t(2), (188, 0, 8)), (t(3), (90, 0, -5), L),
                               (t(4), (30, 0, -5), L), (t(10), (30, 0, -5)), (1.1, GUARD_R)])
            .rot("left_arm", [(0, GUARD_L), (HOLD, (172, 0, -8)), (t(2), (185, 0, -8)), (t(3), (90, 0, 12), L),
                              (t(4), (32, 0, 15), L), (t(10), (32, 0, 15)), (1.1, GUARD_L)])
            .rot("torso", [(0, GUARD_T), (HOLD, (10, 0, 0)), (t(2), (14, 0, 0)), (t(3), (-15, 0, 0), L),
                           (t(4), (-36, 0, 0), L), (t(10), (-30, 0, 0)), (1.1, GUARD_T)])
            .rot("head", [(0, Z), (HOLD, (12, 0, 0)), (t(4), (30, 0, 0)), (t(10), (25, 0, 0)), (1.1, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (-10, 0, 0)), (t(2), (40, 0, 0)), (t(4), (45, 0, 0)), (t(10), (45, 0, 0)), (1.1, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (5, 0, 0)), (t(2), (35, 0, 0)), (t(4), (-30, 0, 0)), (t(10), (-30, 0, 0)), (1.1, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -1, 0)), (t(2), (0, 2.5, -1)), (t(4), (0, -3, -1.5), L), (t(10), (0, -2, -1)), (1.1, Z)]))


def undulation():
    sweep_r = [(0, GUARD_R), (HOLD, (70, 0, 20))]
    sweep_t = [(0, GUARD_T), (HOLD, (-6, 0, 0))]
    for i, tick in enumerate((0, 4, 8)):
        side = 1 if i % 2 == 0 else -1
        sweep_r += [(t(tick), (85, 0, 60 * side)), (t(tick + 2), (82, 0, -58 * side), L)]
        sweep_t += [(t(tick), (-6, -35 * side, 0)), (t(tick + 2), (-6, 38 * side, 0), L)]
    sweep_r += [(t(14), (75, 0, 10)), (1.0, GUARD_R)]
    sweep_t += [(t(14), (-4, 0, 0)), (1.0, GUARD_T)]
    return (Clip("skill.flame_4", 1.0)
            .rot("right_arm", sweep_r)
            .rot("left_arm", [(0, GUARD_L), (HOLD, (60, 0, -30)), (t(10), (55, 0, -35)), (1.0, GUARD_L)])
            .rot("torso", sweep_t)
            .rot("head", [(0, Z), (HOLD, (4, 0, 0)), (t(12), (4, 0, 0)), (1.0, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (20, 0, 8)), (t(12), (20, 0, 8)), (1.0, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (-15, 0, -8)), (t(12), (-15, 0, -8)), (1.0, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -1.5, 0)), (t(12), (0, -1.5, 0)), (1.0, Z)]))


def flame_tiger():
    return (Clip("skill.flame_5", 1.15)
            .rot("right_arm", [(0, GUARD_R), (HOLD, (150, 0, 45)), (t(3), (182, 0, 30)), (t(4), (95, 0, -20), L),
                               (t(5), (40, 0, -55), L), (t(12), (38, 0, -55)), (1.15, GUARD_R)])
            .rot("left_arm", [(0, GUARD_L), (HOLD, (130, 0, -10)), (t(3), (165, 0, -5)), (t(5), (35, 0, -40), L),
                              (t(12), (35, 0, -40)), (1.15, GUARD_L)])
            .rot("torso", [(0, GUARD_T), (HOLD, (8, 35, 0)), (t(3), (12, 42, 0)), (t(5), (-22, -40, 0), L),
                           (t(12), (-20, -38, 0)), (1.15, GUARD_T)])
            .rot("head", [(0, Z), (HOLD, (6, -25, 0)), (t(5), (20, 30, 0)), (t(12), (18, 28, 0)), (1.15, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (-10, 0, 0)), (t(4), (20, 0, 0)), (t(5), (55, 0, 0)), (t(12), (52, 0, 0)), (1.15, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (15, 0, 0)), (t(5), (-35, 0, 0)), (t(12), (-32, 0, 0)), (1.15, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -1, 1)), (t(3), (0, -1.5, 1.5)), (t(5), (0, -2.5, -2.5), L),
                          (t(12), (0, -2, -2)), (1.15, Z)]))


def cinder_crescent():
    return (Clip("skill.flame_6", 0.9)
            .rot("right_arm", [(0, GUARD_R), (HOLD, (25, 0, 75)), (t(1), (35, 0, 0), L), (t(2), (32, 0, -72), L),
                               (t(8), (30, 0, -70)), (0.9, GUARD_R)])
            .rot("left_arm", [(0, GUARD_L), (HOLD, (20, 0, -10)), (t(2), (10, 0, -60)), (t(8), (10, 0, -60)), (0.9, GUARD_L)])
            .rot("torso", [(0, GUARD_T), (HOLD, (-28, -45, 0)), (t(1), (-30, 0, 0), L), (t(2), (-28, 48, 0), L),
                           (t(8), (-25, 45, 0)), (0.9, GUARD_T)])
            .rot("head", [(0, Z), (HOLD, (25, 35, 0)), (t(2), (25, -35, 0)), (t(8), (22, -32, 0)), (0.9, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (55, 0, 10)), (t(8), (55, 0, 10)), (0.9, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (-40, 0, -10)), (t(8), (-40, 0, -10)), (0.9, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -3.5, 0)), (t(8), (0, -3.2, 0)), (0.9, Z)]))


def scorching_cross():
    return (Clip("skill.flame_7", 1.0)
            .rot("right_arm", [(0, GUARD_R), (HOLD, (160, 0, 40)), (t(1), (45, 0, -50), L), (t(3), (42, 0, -52)),
                               (t(5), (165, 0, -25)), (t(6), (45, 0, 55), L), (t(11), (42, 0, 55)), (1.0, GUARD_R)])
            .rot("left_arm", [(0, GUARD_L), (HOLD, (150, 0, -5)), (t(1), (40, 0, -30), L), (t(5), (155, 0, -10)),
                              (t(6), (40, 0, -10), L), (t(11), (40, 0, -12)), (1.0, GUARD_L)])
            .rot("torso", [(0, GUARD_T), (HOLD, (8, 30, 0)), (t(1), (-12, -35, 0), L), (t(3), (-10, -32, 0)),
                           (t(5), (6, 28, 0)), (t(6), (-12, -10, 0), L), (t(11), (-10, -8, 0)), (1.0, GUARD_T)])
            .rot("head", [(0, Z), (HOLD, (8, -20, 0)), (t(1), (10, 25, 0)), (t(5), (8, -18, 0)), (t(6), (10, 5, 0)), (1.0, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (10, 0, 0)), (t(1), (35, 0, 0)), (t(6), (40, 0, 0)), (t(11), (38, 0, 0)), (1.0, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (-10, 0, 0)), (t(1), (-20, 0, 0)), (t(6), (-25, 0, 0)), (t(11), (-22, 0, 0)), (1.0, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -0.5, 0)), (t(1), (0, -1.5, -1.5)), (t(5), (0, -1, -1)), (t(6), (0, -2, -2.5)),
                          (t(11), (0, -1.5, -2)), (1.0, Z)]))


def blazing_cyclone():
    s0, s1, s2 = t(0), t(5), t(10)
    end = t(14)
    return (Clip("skill.flame_8", 1.15)
            .rot("root", [(0, Z, L), (HOLD, Z, L), (s1, (0, -360, 0), "step"), (s1 + 0.001, Z, L),
                          (s2, (0, -360, 0), "step"), (s2 + 0.001, Z, L), (end, (0, -360, 0), "step"), (end + 0.001, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -1.5, 0)), (s2, (0, -1, 0)), (end, (0, 0.5, 0)), (1.15, Z)])
            .rot("right_arm", [(0, GUARD_R), (HOLD, (70, 0, 65)), (s0 + 0.05, (88, 0, 72)), (end, (88, 0, 72)), (1.15, GUARD_R)])
            .rot("left_arm", [(0, GUARD_L), (HOLD, (60, 0, -60)), (s0 + 0.05, (85, 0, -70)), (end, (85, 0, -70)), (1.15, GUARD_L)])
            .rot("torso", [(0, GUARD_T), (HOLD, (-10, 0, 0)), (end, (-6, 0, 0)), (1.15, GUARD_T)])
            .rot("right_leg", [(0, Z), (HOLD, (0, 0, 10)), (end, (0, 0, 10)), (1.15, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (0, 0, -10)), (end, (0, 0, -10)), (1.15, Z)]))


def rengoku():
    return (Clip("skill.flame_9", 1.35)
            .rot("right_arm", [(0, GUARD_R), (HOLD, (150, 0, 35)), (t(1), (120, 0, 45), L), (t(5), (125, 0, 50)),
                               (t(6), (60, 0, -62), L), (t(14), (58, 0, -60)), (1.35, GUARD_R)])
            .rot("left_arm", [(0, GUARD_L), (HOLD, (140, 0, -15)), (t(1), (110, 0, -10)), (t(6), (30, 0, -55), L),
                              (t(14), (30, 0, -55)), (1.35, GUARD_L)])
            .rot("torso", [(0, GUARD_T), (HOLD, (6, 32, 0)), (t(1), (-28, 25, 0), L), (t(5), (-30, 28, 0)),
                           (t(6), (-20, -52, 0), L), (t(14), (-16, -48, 0)), (1.35, GUARD_T)])
            .rot("head", [(0, Z), (HOLD, (5, -22, 0)), (t(1), (25, -18, 0)), (t(6), (18, 40, 0)), (t(14), (15, 38, 0)), (1.35, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (20, 0, 12)), (t(1), (55, 0, 0)), (t(3), (-35, 0, 0)), (t(5), (55, 0, 0)),
                               (t(6), (50, 0, 0)), (t(14), (48, 0, 0)), (1.35, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (-20, 0, -12)), (t(1), (-35, 0, 0)), (t(3), (50, 0, 0)), (t(5), (-35, 0, 0)),
                              (t(6), (-35, 0, 0)), (t(14), (-32, 0, 0)), (1.35, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -2, 0)), (t(1), (0, -2.5, -2), L), (t(6), (0, -3, -3), L),
                          (t(14), (0, -2.5, -2.5)), (1.35, Z)]))


def blazing_step():
    return (Clip("skill.flame_10", 0.6)
            .rot("right_arm", [(0, GUARD_R), (HOLD, (20, 0, 25)), (t(1), (-30, 0, 22), L), (t(5), (-25, 0, 20)), (0.6, GUARD_R)])
            .rot("left_arm", [(0, GUARD_L), (HOLD, (10, 0, -20)), (t(1), (-20, 0, -30)), (t(5), (-15, 0, -28)), (0.6, GUARD_L)])
            .rot("torso", [(0, GUARD_T), (HOLD, (-15, 0, 0)), (t(1), (-28, 0, 0), L), (t(5), (-20, 0, 0)), (0.6, GUARD_T)])
            .rot("head", [(0, Z), (HOLD, (15, 0, 0)), (t(1), (25, 0, 0)), (0.6, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (25, 0, 0)), (t(1), (-40, 0, 0)), (t(3), (45, 0, 0)), (0.6, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (-20, 0, 0)), (t(1), (45, 0, 0)), (t(3), (-35, 0, 0)), (0.6, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -1.5, 0.5)), (t(1), (0, -2, -1.5), L), (t(4), (0, -1.5, -1)), (0.6, Z)]))


def searing_parry():
    return (Clip("skill.flame_11", 0.9)
            .rot("right_arm", [(0, GUARD_R), (HOLD, (95, 0, -18)), (t(12), (95, 0, -18)), (0.9, GUARD_R)])
            .rot("left_arm", [(0, GUARD_L), (HOLD, (95, 0, 25)), (t(12), (95, 0, 25)), (0.9, GUARD_L)])
            .rot("torso", [(0, GUARD_T), (HOLD, (-4, -12, 0)), (t(12), (-4, -12, 0)), (0.9, GUARD_T)])
            .rot("head", [(0, Z), (HOLD, (-4, 8, 0)), (t(12), (-4, 8, 0)), (0.9, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (15, 0, 6)), (t(12), (15, 0, 6)), (0.9, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (-12, 0, -6)), (t(12), (-12, 0, -6)), (0.9, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -1, 0.5)), (t(12), (0, -1, 0.5)), (0.9, Z)]))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, "flame.bbmodel")
    if os.path.exists(path) and "--force" not in sys.argv:
        print("skip (exists, use --force to overwrite):", path)
    else:
        clips = [unknowing_fire(), rising_sun(), blazing_universe(), undulation(), flame_tiger(), cinder_crescent(),
                 scorching_cross(), blazing_cyclone(), rengoku(), blazing_step(), searing_parry()]
        write(path, "player_flame", clips)
        print("wrote", os.path.abspath(path))
