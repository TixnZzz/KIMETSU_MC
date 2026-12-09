"""Builds the guard (block / perfect block) clips into
src/main/resources/assets/kimetsu-eternal-night/rigs/player/guard.bbmodel.

Run: python tools/anim/build_guard_anims.py --force
Only writes guard.bbmodel (the other rig files belong to build_player_anims.py).
Rules: docs/animation/ANIMATION_GUIDE.md section 10 (Guard).

Clips (played by client/guard/GuardAnimLayer, server decides the state):
  guard.<sword|fist>_in       0.12 / 0.10 s  entry, overshoot then settle
  guard.<sword|fist>_hold     loop           guard with slow breathing
  guard.<sword|fist>_out      0.18 / 0.16 s  release (the layer eases its weight to 0)
  guard.<sword|fist>_hit      0.30 / 0.28 s  normal block: pushed back, recover
  guard.<sword|fist>_perfect  0.45 / 0.40 s  perfect block: snap out (deflect), zanshin, back
  guard.staggered             0.60 s         the attacker after a perfect block (PlayerAnimSync)
Every hit/perfect clip starts and ends on the hold pose, so it can cut in at
any time. Timing: the server event arrives on the hit tick; the contact key
is at 0.04-0.05 s so the body reacts on the same frame as the sparks.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from player_rig import Clip, write  # noqa: E402
from katana import d, hand_keys, arm_clips, arm_euler, R_SHOULDER  # noqa: E402
from build_player_anims import (OUT, Z, L, STANCE_AIM, STANCE_B, STANCE_T, STANCE_HEAD,  # noqa: E402
                                STANCE_RLEG, STANCE_LLEG, STANCE_ROOT, _ease_out, _lead, HEAD_LEAD)

WARNINGS = []


def r_at(hand):
    """Right arm (Blockbench degrees) that reaches towards `hand` (torso space).
    Raised arms turn inward with Y, not Z (see katana.arm_euler)."""
    if arm_clips(R_SHOULDER, tuple(h - s for h, s in zip(hand, R_SHOULDER))):
        WARNINGS.append(("right", hand))
    return tuple(round(v, 1) for v in arm_euler(R_SHOULDER, hand, (0, 1, 0)))


def l_at(hand):
    """Left arm towards `hand`: the right-arm solution, mirrored."""
    x, y, z = r_at((-hand[0], hand[1], hand[2]))
    return (x, round(-y, 1), round(-z, 1))

# ---------------------------------------------------------------- sword guard (uke)
# One hand on the tsuka, blade flat across the face at brow height, tip to the
# left, edge out towards the attacker. The free left hand comes up behind the
# middle of the blade (supports the mune) so the block reads as braced.
G_AIM = d(0.3, 0.5, -0.81)          # right hand up and forward, a little right
G_B = d(-0.96, 0.22, -0.18)         # blade across, tip left and a bit up
G_EDGE = d(0.0, 0.3, -0.95)         # edge faces the attacker
G_LEFT = l_at((-1, 26.5, -8.5))     # left hand under the middle of the blade
G_T = (-4, -8, 0)                   # chest square to the blade, a little forward
G_HEAD = (-2, 6, 0)                 # eyes under the blade
G_RLEG = (18, 0, 2)                 # wider stance, front foot leads
G_LLEG = (-22, 0, -2)
G_ROOT = (0, -1.4, 0.4)             # knees bent, weight a hair back


def _sword(name, length, hand, left, torso, head, rleg, lleg, root, loop="once", ease=True):
    rk, wk = hand_keys(hand, ease_out=ease)
    c = Clip(name, length, loop)
    c.rot("right_arm", rk).rot("right_wrist", wk)
    e = _ease_out if ease else (lambda k: k)
    c.rot("left_arm", e(left)).rot("torso", e(torso)).rot("head", e(_lead(head, HEAD_LEAD) if len(head) > 2 else head))
    c.rot("right_leg", e(rleg)).rot("left_leg", e(lleg)).pos("root", e(root))
    return c


def sword():
    g = (G_AIM, G_B, G_EDGE)
    guard_in = _sword(
        "guard.sword_in", 0.12,
        [(0.0, STANCE_AIM, STANCE_B, None),
         (0.07, d(0.32, 0.6, -0.74), d(-0.93, 0.32, -0.15), G_EDGE),   # overshoot up
         (0.12,) + g],
        left=[(0.0, (6, 0, -10)), (0.07, l_at((-1, 27.5, -8.3))), (0.12, G_LEFT)],
        torso=[(0.0, STANCE_T), (0.07, (-5, -9, 0)), (0.12, G_T)],
        head=[(0.0, STANCE_HEAD), (0.12, G_HEAD)],
        rleg=[(0.0, STANCE_RLEG), (0.12, G_RLEG)],
        lleg=[(0.0, STANCE_LLEG), (0.12, G_LLEG)],
        root=[(0.0, STANCE_ROOT), (0.07, (0, -1.6, 0.4)), (0.12, G_ROOT)],
        ease=False)

    breathe = d(0.3, 0.47, -0.83)
    guard_hold = _sword(
        "guard.sword_hold", 2.0,
        [(0.0,) + g, (1.0, breathe, G_B, G_EDGE), (2.0,) + g],
        left=[(0.0, G_LEFT), (1.0, l_at((-1, 26.2, -8.5))), (2.0, G_LEFT)],
        torso=[(0.0, G_T), (1.0, (-5, -8, 0)), (2.0, G_T)],
        head=[(0.0, G_HEAD), (2.0, G_HEAD)],
        rleg=[(0.0, G_RLEG), (2.0, G_RLEG)],
        lleg=[(0.0, G_LLEG), (2.0, G_LLEG)],
        root=[(0.0, G_ROOT), (1.0, (0, -1.55, 0.4)), (2.0, G_ROOT)],
        loop="loop", ease=False)

    guard_out = _sword(
        "guard.sword_out", 0.18,
        [(0.0,) + g, (0.18, STANCE_AIM, STANCE_B, None)],
        left=[(0.0, G_LEFT), (0.18, (6, 0, -10))],
        torso=[(0.0, G_T), (0.18, STANCE_T)],
        head=[(0.0, G_HEAD), (0.18, STANCE_HEAD)],
        rleg=[(0.0, G_RLEG), (0.18, STANCE_RLEG)],
        lleg=[(0.0, G_LLEG), (0.18, STANCE_LLEG)],
        root=[(0.0, G_ROOT), (0.18, STANCE_ROOT)],
        ease=False)

    # Normal block: the blow drives the blade back towards the face, the hips
    # give, the back foot takes the weight. Contact key 0.04 s, back by 0.30.
    guard_hit = _sword(
        "guard.sword_hit", 0.30,
        [(0.0,) + g,
         (0.04, d(0.28, 0.42, -0.86), d(-0.95, 0.16, 0.25), G_EDGE),
         (0.12, d(0.29, 0.45, -0.84), d(-0.96, 0.18, 0.05), G_EDGE),
         (0.30,) + g],
        left=[(0.0, G_LEFT), (0.04, l_at((-1.5, 27, -8.4))), (0.12, l_at((-1.2, 26.8, -8.5))), (0.30, G_LEFT)],
        torso=[(0.0, G_T), (0.04, (3, -12, 0), L), (0.12, (1, -10, 0)), (0.30, G_T)],
        head=[(0.0, G_HEAD), (0.04, (2, 9, 0)), (0.30, G_HEAD)],
        rleg=[(0.0, G_RLEG), (0.04, (12, 0, 2)), (0.30, G_RLEG)],
        lleg=[(0.0, G_LLEG), (0.04, (-26, 0, -2)), (0.30, G_LLEG)],
        root=[(0.0, G_ROOT), (0.04, (0, -1.7, 1.4), L), (0.12, (0, -1.6, 1.1)), (0.30, G_ROOT)])

    # Perfect block: the blade snaps out to the right (the attack is knocked
    # aside), hips turn into it, a small step in. Zanshin, then back to guard.
    guard_perfect = _sword(
        "guard.sword_perfect", 0.45,
        [(0.0,) + g,
         (0.05, d(0.45, 0.45, -0.77), d(0.3, 0.55, -0.78), d(0.9, 0.0, 0.35)),     # deflect: edge leads right
         (0.18, d(0.44, 0.44, -0.78), d(0.28, 0.56, -0.78), d(0.9, 0.0, 0.35)),    # zanshin
         (0.45,) + g],
        left=[(0.0, G_LEFT), (0.05, (30, 0, -20), L), (0.18, (28, 0, -18)), (0.45, G_LEFT)],
        torso=[(0.0, G_T), (0.05, (-8, -24, 0), L), (0.18, (-7, -22, 0)), (0.45, G_T)],
        head=[(0.0, G_HEAD), (0.05, (0, 16, 0)), (0.18, (0, 15, 0)), (0.45, G_HEAD)],
        rleg=[(0.0, G_RLEG), (0.05, (28, 0, 2), L), (0.18, (27, 0, 2)), (0.45, G_RLEG)],
        lleg=[(0.0, G_LLEG), (0.05, (-26, 0, -2), L), (0.18, (-25, 0, -2)), (0.45, G_LLEG)],
        root=[(0.0, G_ROOT), (0.05, (0, -1.6, -1.2), L), (0.18, (0, -1.5, -1.1)), (0.45, G_ROOT)])
    return [guard_in, guard_hold, guard_out, guard_hit, guard_perfect]


# ---------------------------------------------------------------- fist guard (forearms)
# Minecraft arms have no elbow, so the forearm guard is both arms raised
# forward-up and crossed in front of the face (right arm a little higher so
# the boxes do not z-fight). Chin tucked, knees bent.
F_R = r_at((0.5, 28.5, -11))   # hands meet in front of the face
F_L = l_at((-0.5, 27, -11))     # left a little lower: no z-fight
F_T = (-6, -4, 0)
F_HEAD = (-6, 0, 0)     # chin down; with torso -6 that is 12 deg total (< 20)
F_RLEG = (16, 0, 2)
F_LLEG = (-18, 0, -2)
F_ROOT = (0, -1.2, 0)
REST_R = (0, 0, 2)
REST_L = (0, 0, -2)


def _body(c, keys):
    for bone, ks in keys.items():
        if bone == "root":
            c.pos("root", ks)
        else:
            c.rot(bone, ks)
    return c


def fist():
    guard_in = _body(Clip("guard.fist_in", 0.10), {
        "right_arm": [(0.0, (40, 0, 10)), (0.06, r_at((0.5, 30, -10.5))), (0.10, F_R)],
        "left_arm": [(0.0, (40, 0, -10)), (0.06, l_at((-0.5, 28.5, -10.5))), (0.10, F_L)],
        "torso": [(0.0, Z), (0.06, (-8, -4, 0)), (0.10, F_T)],
        "head": [(0.0, Z), (0.10, F_HEAD)],
        "right_leg": [(0.0, Z), (0.10, F_RLEG)],
        "left_leg": [(0.0, Z), (0.10, F_LLEG)],
        "root": [(0.0, Z), (0.06, (0, -1.4, 0)), (0.10, F_ROOT)],
    })
    guard_hold = _body(Clip("guard.fist_hold", 1.6, "loop"), {
        "right_arm": [(0.0, F_R), (0.8, r_at((0.5, 28.1, -11))), (1.6, F_R)],
        "left_arm": [(0.0, F_L), (0.8, l_at((-0.5, 26.6, -11))), (1.6, F_L)],
        "torso": [(0.0, F_T), (0.8, (-7, -4, 0)), (1.6, F_T)],
        "head": [(0.0, F_HEAD), (1.6, F_HEAD)],
        "right_leg": [(0.0, F_RLEG), (1.6, F_RLEG)],
        "left_leg": [(0.0, F_LLEG), (1.6, F_LLEG)],
        "root": [(0.0, F_ROOT), (0.8, (0, -1.35, 0)), (1.6, F_ROOT)],
    })
    guard_out = _body(Clip("guard.fist_out", 0.16), {
        "right_arm": [(0.0, F_R), (0.16, (20, 0, 5))],
        "left_arm": [(0.0, F_L), (0.16, (20, 0, -5))],
        "torso": [(0.0, F_T), (0.16, Z)],
        "head": [(0.0, F_HEAD), (0.16, Z)],
        "right_leg": [(0.0, F_RLEG), (0.16, Z)],
        "left_leg": [(0.0, F_LLEG), (0.16, Z)],
        "root": [(0.0, F_ROOT), (0.16, Z)],
    })
    # Normal block: forearms knocked back towards the face, body rocks back.
    guard_hit = _body(Clip("guard.fist_hit", 0.28), {
        "right_arm": _ease_out([(0.0, F_R), (0.04, r_at((1.5, 29.2, -9.5)), L), (0.12, r_at((1.2, 29, -10))), (0.28, F_R)]),
        "left_arm": _ease_out([(0.0, F_L), (0.04, l_at((-1.5, 27.7, -9.5)), L), (0.12, l_at((-1.2, 27.5, -10))), (0.28, F_L)]),
        "torso": _ease_out([(0.0, F_T), (0.04, (4, -6, 0), L), (0.12, (2, -5, 0)), (0.28, F_T)]),
        "head": _ease_out([(0.0, F_HEAD), (0.04, (-2, 0, 0)), (0.28, F_HEAD)]),
        "right_leg": _ease_out([(0.0, F_RLEG), (0.04, (10, 0, 2)), (0.28, F_RLEG)]),
        "left_leg": _ease_out([(0.0, F_LLEG), (0.04, (-24, 0, -2)), (0.28, F_LLEG)]),
        "root": _ease_out([(0.0, F_ROOT), (0.04, (0, -1.5, 1.4), L), (0.12, (0, -1.4, 1.1)), (0.28, F_ROOT)]),
    })
    # Perfect block: the cross bursts open (push-off), step in, chest forward.
    guard_perfect = _body(Clip("guard.fist_perfect", 0.40), {
        "right_arm": _ease_out([(0.0, F_R), (0.05, r_at((8, 27, -9)), L), (0.16, r_at((7.5, 27, -9.3))), (0.40, F_R)]),
        "left_arm": _ease_out([(0.0, F_L), (0.05, l_at((-8, 26.5, -9.2)), L), (0.16, l_at((-7.5, 26.5, -9.4))), (0.40, F_L)]),
        "torso": _ease_out([(0.0, F_T), (0.05, (-12, 0, 0), L), (0.16, (-11, 0, 0)), (0.40, F_T)]),
        "head": _ease_out([(0.0, F_HEAD), (0.05, (2, 0, 0)), (0.16, (2, 0, 0)), (0.40, F_HEAD)]),
        "right_leg": _ease_out([(0.0, F_RLEG), (0.05, (28, 0, 2), L), (0.16, (27, 0, 2)), (0.40, F_RLEG)]),
        "left_leg": _ease_out([(0.0, F_LLEG), (0.05, (-26, 0, -2), L), (0.16, (-25, 0, -2)), (0.40, F_LLEG)]),
        "root": _ease_out([(0.0, F_ROOT), (0.05, (0, -1.5, -1.6), L), (0.16, (0, -1.4, -1.5)), (0.40, F_ROOT)]),
    })
    return [guard_in, guard_hold, guard_out, guard_hit, guard_perfect]


# ---------------------------------------------------------------- attacker
def staggered():
    """The attacker whose hit was perfect-blocked: thrown back off balance,
    arms flung open, a stumble step back, then recovers. Server stagger lasts
    20 ticks (1 s); the clip is the readable part (0.6 s)."""
    return _body(Clip("guard.staggered", 0.6), {
        "right_arm": _ease_out([(0.0, Z), (0.06, (60, 0, 45), L), (0.30, (35, 0, 32)), (0.60, (0, 0, 4))]),
        "left_arm": _ease_out([(0.0, Z), (0.06, (50, 0, -40), L), (0.30, (30, 0, -30)), (0.60, (0, 0, -4))]),
        "torso": _ease_out([(0.0, Z), (0.06, (12, 15, 0), L), (0.30, (10, 12, 0)), (0.60, Z)]),
        "head": _ease_out([(0.0, Z), (0.06, (14, -10, 0)), (0.30, (10, -8, 0)), (0.60, Z)]),
        "right_leg": _ease_out([(0.0, Z), (0.10, (-20, 0, 0)), (0.30, (-16, 0, 0)), (0.60, Z)]),
        "left_leg": _ease_out([(0.0, Z), (0.10, (10, 0, 0)), (0.30, (8, 0, 0)), (0.60, Z)]),
        "root": _ease_out([(0.0, Z), (0.06, (0, 0, 1.5), L), (0.30, (0, -0.8, 2.4)), (0.60, Z)]),
    })


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, "guard.bbmodel")
    if os.path.exists(path) and "--force" not in sys.argv:
        print("skip (exists, use --force to overwrite):", path)
    else:
        clips = sword() + fist() + [staggered()]
        for side, hand in WARNINGS:
            print("WARNING arm sinks into the body:", side, hand)
        write(path, "player_guard", clips)
