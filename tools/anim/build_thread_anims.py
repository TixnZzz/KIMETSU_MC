"""Builds the demon Thread Blood Art clips (Rui style) into
src/main/resources/assets/kimetsu-eternal-night/rigs/player/thread.bbmodel.

Run: python tools/anim/build_thread_anims.py --force
Only writes thread.bbmodel (other rig files belong to their own generators).
Rules: docs/animation/ANIMATION_GUIDE.md (axis card, timing, hold pose §12).

Bare hands, no sword stance. Arms: right_arm Z+ = out, left_arm Z- = out
(so Z- on the right arm / Z+ on the left arm = across the body).

Skill clips: 0.0 neutral -> 0.10 wind-up = the HELD pose
(ChargeAnimLayer.THREAD_HOLD_AT) -> release. The release starts the clip at
0.10 s = server cast tick 0, so key times below are t(tick) = 0.10 + tick/20.
Hands per skill (one / alternating / both, like the anime):

  skill.thread_1   Thread Cut      one hand   right flick, threads t0..t2
  skill.thread_2   Spider Web      both       palms together, push t0
  skill.thread_3   Thread Wheel    one hand   right circles t0..3, push t3
  skill.thread_4   Thread Cage     both       hands up, rip down on cut t8
  skill.thread_5   Thread Pull     one hand   left shoots t0, yanks t2
  skill.thread_6   Web Wall        both       crossed -> spread wide t0..2
  skill.thread_7   Thread Snare    one hand   crouch, right drags the ground
  skill.thread_8   Blood Thread    both       right nails cut left palm, clench
  skill.thread_9   Thread Whip     alternate  left t0, right t4, both (X) t8
  skill.thread_10  Sky Threads     both       right up, both slam down t3
  skill.thread_11  Cage of Death   both       held: arms wide; release clench t2, rip t4

Basic attack (no hold, strike at ~0.06 s), combo of 4 bare-hand claws:
  combat.claw_1 left, combat.claw_2 right, combat.claw_3 left, combat.claw_4 both (X)
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from player_rig import Clip, write  # noqa: E402
from build_player_anims import OUT, Z, L  # noqa: E402

HOLD = 0.10


def t(tick):
    """Clip time of server tick `tick` after the release."""
    return round(HOLD + tick / 20.0, 3)


def thread_cut():
    return (Clip("skill.thread_1", 0.65)
            .rot("right_arm", [(0, Z), (HOLD, (78, 0, -48)), (t(1), (88, 0, -5), L), (t(2), (86, 0, 48), L),
                               (t(4), (80, 0, 62)), (t(7), (74, 0, 58)), (0.65, Z)])
            .rot("left_arm", [(0, Z), (HOLD, (25, 0, -22)), (t(2), (18, 0, -40)), (t(7), (18, 0, -38)), (0.65, Z)])
            .rot("torso", [(0, Z), (HOLD, (-4, 26, 0)), (t(1), (-6, 0, 0), L), (t(2), (-6, -30, 0), L),
                           (t(4), (-5, -38, 0)), (t(7), (-4, -34, 0)), (0.65, Z)])
            .rot("head", [(0, Z), (HOLD, (0, -18, 0)), (t(2), (0, 22, 0)), (t(7), (0, 20, 0)), (0.65, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (-8, 0, 0)), (t(2), (18, 0, 0)), (t(7), (15, 0, 0)), (0.65, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (12, 0, 0)), (t(2), (-14, 0, 0)), (t(7), (-12, 0, 0)), (0.65, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -0.8, 0)), (t(2), (0, -1.2, -1)), (t(7), (0, -1, -1)), (0.65, Z)]))


def spider_web():
    # Both palms cup a ball at the chest, then shove it out.
    return (Clip("skill.thread_2", 0.75)
            .rot("right_arm", [(0, Z), (HOLD, (68, 0, -18)), (t(1), (92, 0, -6), L), (t(5), (88, 0, -6)), (0.75, Z)])
            .rot("left_arm", [(0, Z), (HOLD, (68, 0, 18)), (t(1), (92, 0, 6), L), (t(5), (88, 0, 6)), (0.75, Z)])
            .rot("torso", [(0, Z), (HOLD, (4, 0, 0)), (t(1), (-14, 0, 0), L), (t(5), (-10, 0, 0)), (0.75, Z)])
            .rot("head", [(0, Z), (HOLD, (-4, 0, 0)), (t(1), (6, 0, 0)), (0.75, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (-6, 0, 0)), (t(1), (24, 0, 0)), (t(5), (20, 0, 0)), (0.75, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (8, 0, 0)), (t(1), (-16, 0, 0)), (t(5), (-14, 0, 0)), (0.75, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -0.5, 1)), (t(1), (0, -1.2, -2), L), (t(5), (0, -1, -1.5)), (0.75, Z)]))


def thread_wheel():
    return (Clip("skill.thread_3", 0.95)
            .rot("right_arm", [(0, Z), (HOLD, (84, 0, 8)), (t(1), (100, 0, -12)), (t(2), (78, 0, -22)),
                               (t(3), (70, 0, 6)), (t(4), (96, 0, 2), L), (t(9), (92, 0, 2)), (0.95, Z)])
            .rot("left_arm", [(0, Z), (HOLD, (55, 0, -14)), (t(3), (50, 0, -18)), (t(4), (35, 0, -30)),
                              (t(9), (32, 0, -30)), (0.95, Z)])
            .rot("torso", [(0, Z), (HOLD, (-4, 8, 0)), (t(3), (2, 10, 0)), (t(4), (-14, -6, 0), L),
                           (t(9), (-12, -5, 0)), (0.95, Z)])
            .rot("head", [(0, Z), (HOLD, (0, -6, 0)), (t(4), (8, 4, 0)), (t(9), (6, 4, 0)), (0.95, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (-6, 0, 0)), (t(4), (26, 0, 0)), (t(9), (22, 0, 0)), (0.95, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (8, 0, 0)), (t(4), (-18, 0, 0)), (t(9), (-15, 0, 0)), (0.95, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -0.5, 0.5)), (t(3), (0, -0.5, 1)), (t(4), (0, -1.5, -1.5), L),
                          (t(9), (0, -1.2, -1.2)), (0.95, Z)]))


def thread_cage():
    up_r, up_l = (170, 0, 26), (170, 0, -26)
    return (Clip("skill.thread_4", 1.05)
            .rot("right_arm", [(0, Z), (HOLD, up_r), (t(2), (165, 0, 40)), (t(4), (171, 0, 32)),
                               (t(5), (166, 0, 38)), (t(6), (172, 0, 30)), (t(7), (176, 0, 18)),
                               (t(8), (42, 0, 14), L), (t(12), (38, 0, 18)), (1.05, Z)])
            .rot("left_arm", [(0, Z), (HOLD, up_l), (t(2), (165, 0, -40)), (t(4), (171, 0, -32)),
                              (t(5), (166, 0, -38)), (t(6), (172, 0, -30)), (t(7), (176, 0, -18)),
                              (t(8), (42, 0, -14), L), (t(12), (38, 0, -18)), (1.05, Z)])
            .rot("torso", [(0, Z), (HOLD, (6, 0, 0)), (t(7), (9, 0, 0)), (t(8), (-22, 0, 0), L),
                           (t(12), (-18, 0, 0)), (1.05, Z)])
            .rot("head", [(0, Z), (HOLD, (16, 0, 0)), (t(7), (14, 0, 0)), (t(8), (-6, 0, 0)),
                          (t(12), (-4, 0, 0)), (1.05, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (0, 0, 4)), (t(8), (28, 0, 6)), (t(12), (24, 0, 6)), (1.05, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (0, 0, -4)), (t(8), (-16, 0, -6)), (t(12), (-14, 0, -6)), (1.05, Z)])
            .pos("root", [(0, Z), (HOLD, (0, 0.3, 0)), (t(7), (0, 0.5, 0)), (t(8), (0, -2.5, 0), L),
                          (t(12), (0, -2, 0)), (1.05, Z)]))


def thread_pull():
    # Left hand shoots the thread, then the whole body yanks back.
    return (Clip("skill.thread_5", 0.7)
            .rot("left_arm", [(0, Z), (HOLD, (60, 0, 20)), (t(0.5), (96, 0, -2), L), (t(2), (94, 0, -4)),
                              (t(3), (55, 0, -35), L), (t(7), (50, 0, -32)), (0.7, Z)])
            .rot("right_arm", [(0, Z), (HOLD, (20, 0, 18)), (t(3), (35, 0, 30)), (t(7), (30, 0, 28)), (0.7, Z)])
            .rot("torso", [(0, Z), (HOLD, (-4, -20, 0)), (t(0.5), (-8, 10, 0), L), (t(3), (8, -28, 0), L),
                           (t(7), (6, -24, 0)), (0.7, Z)])
            .rot("head", [(0, Z), (HOLD, (0, 16, 0)), (t(3), (0, 24, 0)), (t(7), (0, 20, 0)), (0.7, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (10, 0, 0)), (t(3), (-18, 0, 0)), (t(7), (-14, 0, 0)), (0.7, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (-6, 0, 0)), (t(3), (22, 0, 0)), (t(7), (18, 0, 0)), (0.7, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -0.5, 0)), (t(0.5), (0, -0.8, -1)), (t(3), (0, -1, 1.5), L),
                          (t(7), (0, -0.8, 1)), (0.7, Z)]))


def web_wall():
    # Arms crossed in front, then thrown wide apart: the net opens with them.
    return (Clip("skill.thread_6", 0.8)
            .rot("right_arm", [(0, Z), (HOLD, (82, 0, -42)), (t(1), (90, 0, 20), L), (t(2), (88, 0, 78), L),
                               (t(8), (84, 0, 74)), (0.8, Z)])
            .rot("left_arm", [(0, Z), (HOLD, (82, 0, 42)), (t(1), (90, 0, -20), L), (t(2), (88, 0, -78), L),
                              (t(8), (84, 0, -74)), (0.8, Z)])
            .rot("torso", [(0, Z), (HOLD, (-8, 0, 0)), (t(2), (6, 0, 0)), (t(8), (4, 0, 0)), (0.8, Z)])
            .rot("head", [(0, Z), (HOLD, (-6, 0, 0)), (t(2), (4, 0, 0)), (0.8, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (0, 0, 2)), (t(2), (0, 0, 10)), (t(8), (0, 0, 8)), (0.8, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (0, 0, -2)), (t(2), (0, 0, -10)), (t(8), (0, 0, -8)), (0.8, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -0.6, 0)), (t(2), (0, -1.4, 0)), (t(8), (0, -1.2, 0)), (0.8, Z)]))


def thread_snare():
    # Low crouch, right fingers touch the ground and drag the thread forward.
    return (Clip("skill.thread_7", 0.8)
            .rot("right_arm", [(0, Z), (HOLD, (40, 0, 10)), (t(1), (24, 0, -8)), (t(3), (60, 0, -4), L),
                               (t(8), (50, 0, 0)), (0.8, Z)])
            .rot("left_arm", [(0, Z), (HOLD, (30, 0, -20)), (t(3), (20, 0, -30)), (t(8), (20, 0, -28)), (0.8, Z)])
            .rot("torso", [(0, Z), (HOLD, (-34, 0, 0)), (t(1), (-42, 0, 0)), (t(3), (-30, -10, 0)),
                           (t(8), (-24, -8, 0)), (0.8, Z)])
            .rot("head", [(0, Z), (HOLD, (20, 0, 0)), (t(3), (16, 6, 0)), (0.8, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (50, 0, 0)), (t(3), (46, 0, 0)), (t(8), (40, 0, 0)), (0.8, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (-20, 0, 0)), (t(3), (-22, 0, 0)), (t(8), (-18, 0, 0)), (0.8, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -4, 0)), (t(1), (0, -4.5, -1)), (t(3), (0, -3.5, -1)),
                          (t(8), (0, -3, 0)), (0.8, Z)]))


def blood_thread():
    # Left palm up; right nails cut across it (t0..2); both fists clench to the chest (t6).
    return (Clip("skill.thread_8", 0.85)
            .rot("left_arm", [(0, Z), (HOLD, (72, 0, 12)), (t(2), (74, 0, 14)), (t(6), (80, 0, 34), L),
                              (t(10), (78, 0, 30)), (0.85, Z)])
            .rot("right_arm", [(0, Z), (HOLD, (82, 0, 30)), (t(1), (80, 0, -10), L), (t(2), (78, 0, -38), L),
                               (t(6), (80, 0, -34)), (t(10), (78, 0, -30)), (0.85, Z)])
            .rot("torso", [(0, Z), (HOLD, (-10, 6, 0)), (t(2), (-12, -8, 0)), (t(6), (6, 0, 0), L),
                           (t(10), (4, 0, 0)), (0.85, Z)])
            .rot("head", [(0, Z), (HOLD, (-22, 0, 0)), (t(2), (-24, 0, 0)), (t(6), (8, 0, 0)), (0.85, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -0.4, 0)), (t(6), (0, 0.4, 0)), (t(10), (0, 0.2, 0)), (0.85, Z)]))


def thread_whip():
    # Alternating lashes like the anime: left (t0), right (t4), both crossing (t8).
    return (Clip("skill.thread_9", 0.95)
            .rot("left_arm", [(0, Z), (HOLD, (95, 0, -62)), (t(1), (88, 0, 30), L), (t(3), (70, 0, 34)),
                              (t(4), (40, 0, -10)), (t(7), (150, 0, 30)), (t(8), (60, 0, -55), L),
                              (t(12), (55, 0, -50)), (0.95, Z)])
            .rot("right_arm", [(0, Z), (HOLD, (40, 0, 12)), (t(3), (95, 0, 62)), (t(5), (88, 0, -30), L),
                               (t(7), (150, 0, -30)), (t(8), (60, 0, 55), L), (t(12), (55, 0, 50)), (0.95, Z)])
            .rot("torso", [(0, Z), (HOLD, (-6, 26, 0)), (t(1), (-8, -24, 0), L), (t(3), (-8, -28, 0)),
                           (t(5), (-8, 26, 0), L), (t(7), (6, 0, 0)), (t(8), (-18, 0, 0), L),
                           (t(12), (-14, 0, 0)), (0.95, Z)])
            .rot("head", [(0, Z), (HOLD, (0, -18, 0)), (t(1), (0, 18, 0)), (t(5), (0, -18, 0)), (t(8), (0, 0, 0)),
                          (0.95, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (12, 0, 0)), (t(5), (-14, 0, 0)), (t(8), (26, 0, 0)),
                               (t(12), (22, 0, 0)), (0.95, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (-12, 0, 0)), (t(5), (14, 0, 0)), (t(8), (-18, 0, 0)),
                              (t(12), (-15, 0, 0)), (0.95, Z)])
            .pos("root", [(0, Z), (HOLD, (0, -0.8, 0)), (t(1), (0, -1, -0.5)), (t(5), (0, -1, -0.5)),
                          (t(8), (0, -2, -1.5), L), (t(12), (0, -1.6, -1.2)), (0.95, Z)]))


def sky_threads():
    # Right hand pulls the threads up into the sky, then both arms slam them down.
    return (Clip("skill.thread_10", 0.9)
            .rot("right_arm", [(0, Z), (HOLD, (175, 0, 8)), (t(2), (178, 0, 14)), (t(3), (40, 0, 10), L),
                               (t(10), (36, 0, 12)), (0.9, Z)])
            .rot("left_arm", [(0, Z), (HOLD, (40, 0, -20)), (t(2), (172, 0, -14)), (t(3), (40, 0, -10), L),
                              (t(10), (36, 0, -12)), (0.9, Z)])
            .rot("torso", [(0, Z), (HOLD, (8, 0, 0)), (t(2), (10, 0, 0)), (t(3), (-26, 0, 0), L),
                           (t(10), (-20, 0, 0)), (0.9, Z)])
            .rot("head", [(0, Z), (HOLD, (24, 0, 0)), (t(2), (26, 0, 0)), (t(3), (-4, 0, 0)), (0.9, Z)])
            .rot("right_leg", [(0, Z), (t(3), (24, 0, 4)), (t(10), (20, 0, 4)), (0.9, Z)])
            .rot("left_leg", [(0, Z), (t(3), (-14, 0, -4)), (t(10), (-12, 0, -4)), (0.9, Z)])
            .pos("root", [(0, Z), (HOLD, (0, 0.5, 0)), (t(2), (0, 1, 0)), (t(3), (0, -2.5, 0), L),
                          (t(10), (0, -2, 0)), (0.9, Z)]))


def ayame_kago():
    # Ultimate. Held: arms wide, fingers hooked, the cage tightens with the charge.
    # Release: hands clench inward (t2), then rip down to the sides on the cut (t4).
    return (Clip("skill.thread_11", 1.2)
            .rot("right_arm", [(0, Z), (HOLD, (92, 0, 84)), (t(1), (96, 0, 60)), (t(2), (90, 0, 6), L),
                               (t(4), (-24, 0, 26), L), (t(14), (-18, 0, 22)), (1.2, Z)])
            .rot("left_arm", [(0, Z), (HOLD, (92, 0, -84)), (t(1), (96, 0, -60)), (t(2), (90, 0, -6), L),
                              (t(4), (-24, 0, -26), L), (t(14), (-18, 0, -22)), (1.2, Z)])
            .rot("torso", [(0, Z), (HOLD, (8, 0, 0)), (t(2), (-6, 0, 0)), (t(4), (-26, 0, 0), L),
                           (t(14), (-20, 0, 0)), (1.2, Z)])
            .rot("head", [(0, Z), (HOLD, (10, 0, 0)), (t(2), (4, 0, 0)), (t(4), (22, 0, 0)),
                          (t(14), (18, 0, 0)), (1.2, Z)])
            .rot("right_leg", [(0, Z), (HOLD, (0, 0, 8)), (t(4), (30, 0, 10)), (t(14), (26, 0, 10)), (1.2, Z)])
            .rot("left_leg", [(0, Z), (HOLD, (0, 0, -8)), (t(4), (-18, 0, -10)), (t(14), (-16, 0, -10)), (1.2, Z)])
            .pos("root", [(0, Z), (HOLD, (0, 0.5, 0)), (t(2), (0, 0.8, 0)), (t(4), (0, -3, 0), L),
                          (t(14), (0, -2.5, 0)), (1.2, Z)]))


def claws():
    """Bare-hand claw combo: left, right, left (rising), both (X)."""
    c1 = (Clip("combat.claw_1", 0.32)
          .rot("left_arm", [(0, (60, 0, -30)), (0.03, (115, 0, -55)), (0.09, (62, 0, 38), L), (0.18, (58, 0, 40)), (0.32, Z)])
          .rot("right_arm", [(0, Z), (0.09, (30, 0, 18)), (0.32, Z)])
          .rot("torso", [(0, Z), (0.03, (0, -18, 0)), (0.09, (-6, 22, 0), L), (0.18, (-5, 24, 0)), (0.32, Z)])
          .rot("head", [(0, Z), (0.09, (0, -14, 0)), (0.32, Z)])
          .pos("root", [(0, Z), (0.09, (0, -0.8, -0.8)), (0.32, Z)]))
    c2 = (Clip("combat.claw_2", 0.32)
          .rot("right_arm", [(0, (60, 0, 30)), (0.03, (115, 0, 55)), (0.09, (62, 0, -38), L), (0.18, (58, 0, -40)), (0.32, Z)])
          .rot("left_arm", [(0, Z), (0.09, (30, 0, -18)), (0.32, Z)])
          .rot("torso", [(0, Z), (0.03, (0, 18, 0)), (0.09, (-6, -22, 0), L), (0.18, (-5, -24, 0)), (0.32, Z)])
          .rot("head", [(0, Z), (0.09, (0, 14, 0)), (0.32, Z)])
          .pos("root", [(0, Z), (0.09, (0, -0.8, -0.8)), (0.32, Z)]))
    c3 = (Clip("combat.claw_3", 0.36)
          .rot("left_arm", [(0, (20, 0, -20)), (0.04, (10, 0, -35)), (0.1, (165, 0, 10), L), (0.2, (160, 0, 12)), (0.36, Z)])
          .rot("right_arm", [(0, Z), (0.1, (40, 0, 25)), (0.36, Z)])
          .rot("torso", [(0, Z), (0.04, (-12, -10, 0)), (0.1, (10, 16, 0), L), (0.2, (8, 14, 0)), (0.36, Z)])
          .rot("head", [(0, Z), (0.1, (12, -8, 0)), (0.36, Z)])
          .pos("root", [(0, Z), (0.04, (0, -1.5, 0)), (0.1, (0, 0.5, -1), L), (0.36, Z)]))
    c4 = (Clip("combat.claw_4", 0.45)
          .rot("right_arm", [(0, Z), (0.05, (160, 0, -28)), (0.12, (45, 0, 55), L), (0.26, (40, 0, 58)), (0.45, Z)])
          .rot("left_arm", [(0, Z), (0.05, (160, 0, 28)), (0.12, (45, 0, -55), L), (0.26, (40, 0, -58)), (0.45, Z)])
          .rot("torso", [(0, Z), (0.05, (8, 0, 0)), (0.12, (-24, 0, 0), L), (0.26, (-20, 0, 0)), (0.45, Z)])
          .rot("head", [(0, Z), (0.05, (12, 0, 0)), (0.12, (-6, 0, 0)), (0.45, Z)])
          .rot("right_leg", [(0, Z), (0.12, (26, 0, 0)), (0.26, (22, 0, 0)), (0.45, Z)])
          .rot("left_leg", [(0, Z), (0.12, (-18, 0, 0)), (0.26, (-15, 0, 0)), (0.45, Z)])
          .pos("root", [(0, Z), (0.05, (0, 0.5, 0)), (0.12, (0, -2, -1.5), L), (0.26, (0, -1.6, -1.2)), (0.45, Z)]))
    return [c1, c2, c3, c4]


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, "thread.bbmodel")
    if os.path.exists(path) and "--force" not in sys.argv:
        print("skip (exists, use --force to overwrite):", path)
    else:
        clips = [thread_cut(), spider_web(), thread_wheel(), thread_cage(), thread_pull(), web_wall(),
                 thread_snare(), blood_thread(), thread_whip(), sky_threads(), ayame_kago()] + claws()
        write(path, "player_thread", clips)
        print("wrote", os.path.abspath(path))
