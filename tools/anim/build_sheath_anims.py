"""Builds the draw / sheathe clips into
src/main/resources/assets/kimetsu-eternal-night/rigs/player/sheath.bbmodel.

Run: python tools/anim/build_sheath_anims.py --force
Only writes sheath.bbmodel (the other rig files belong to their own scripts).

Clips (played by client/sheath/SheathClient on the server's SheathPayload):
  sheath.draw     0.30 s  right hand crosses to the tsuka at the left hip (0.10 s,
                          the blade shows in hand from here: SheathClient.DRAW_GRAB),
                          nukitsuke sweep out to the right front, settles in the stance.
                          Only for a draw caused by being hit; a swing / guard / held
                          form is its own draw (no delay in PvP).
  sheath.sheathe  0.60 s  noto: blade comes back to the left, tip into the koiguchi
                          (0.30 s), slides home (0.42 s: SheathClient.SHEATHE_IN, the
                          blade then shows in the saya), hand drops to the side.
The left hand holds the saya mouth while the blade goes in or out.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from player_rig import Clip, write  # noqa: E402
from katana import d, hand_keys, arm_euler, R_SHOULDER  # noqa: E402
from build_player_anims import OUT, Z, STANCE_AIM, STANCE_B, STANCE_T  # noqa: E402


def l_at(hand):
    """Left arm towards `hand` (torso space): the right-arm solution, mirrored."""
    x, y, z = arm_euler(R_SHOULDER, (-hand[0], hand[1], hand[2]), (0, 1, 0))
    return (round(x, 1), round(-y, 1), round(-z, 1))


def aim_to(hand):
    return d(*(h - s for h, s in zip(hand, R_SHOULDER)))


TSUKA = (-3.0, 13.5, -6.0)            # the hilt, just in front of the left hip
MOUTH_OUT = (-1.5, 15.0, -12.0)       # hand forward of the hip: tip at the koiguchi
DOWN = d(0.1, -0.97, -0.15)           # relaxed arm
IN_SAYA = d(0.0, -0.3, 0.95)          # blade back along the saya
L_SAYA = l_at((-5.5, 12.5, -3.0))     # left hand on the saya mouth
TURN = (0, 14, 0)                     # torso turns left towards the hip


def draw():
    rk, wk = hand_keys([(0.0, DOWN, IN_SAYA), (0.1, aim_to(TSUKA), IN_SAYA),
                        (0.2, d(0.35, -0.35, -0.87), d(0.6, 0.1, -0.8)),
                        (0.3, STANCE_AIM, STANCE_B)])
    return (Clip("sheath.draw", 0.3)
            .rot("right_arm", rk).rot("right_wrist", wk)
            .rot("left_arm", [(0, Z), (0.08, L_SAYA), (0.18, L_SAYA), (0.3, Z)])
            .rot("torso", [(0, Z), (0.1, TURN), (0.3, STANCE_T)])
            .rot("head", [(0, Z), (0.1, (-6, 6, 0)), (0.3, Z)]))


def sheathe():
    rk, wk = hand_keys([(0.0, STANCE_AIM, STANCE_B), (0.18, d(-0.1, -0.45, -0.89), d(-0.8, 0.0, -0.6)),
                        (0.3, aim_to(MOUTH_OUT), IN_SAYA), (0.42, aim_to(TSUKA), IN_SAYA)])
    rk.append((0.6, Z, "catmullrom"))
    wk.append((0.6, Z, "catmullrom"))
    return (Clip("sheath.sheathe", 0.6)
            .rot("right_arm", rk).rot("right_wrist", wk)
            .rot("left_arm", [(0, Z), (0.2, L_SAYA), (0.45, L_SAYA), (0.6, Z)])
            .rot("torso", [(0, STANCE_T), (0.3, TURN), (0.45, (0, 10, 0)), (0.6, Z)])
            .rot("head", [(0, Z), (0.3, (-10, 8, 0)), (0.45, (-6, 4, 0)), (0.6, Z)]))


if __name__ == "__main__":
    path = os.path.join(OUT, "sheath.bbmodel")
    if os.path.exists(path) and "--force" not in sys.argv:
        print("skip (exists, use --force to overwrite):", path)
    else:
        write(path, "player_sheath", [draw(), sheathe()])
        print("wrote", path)
