"""Builds the art scroll clip into
src/main/resources/assets/kimetsu-eternal-night/rigs/player/scroll.bbmodel.

Run: python tools/anim/build_scroll_anims.py --force
Only writes scroll.bbmodel. Rules: docs/animation/ANIMATION_GUIDE.md.

misc.scroll_use (1.5 s), server ArtScrolls ticks (t = tick / 20):
  0.00-0.25  both hands come up and pull the scroll open (left hand out wide)
  0.25-0.50  read: head down, small sway (t10 = 0.50 element motes at the hands)
  0.95       gather: dip, arms pull in
  1.10       t22 = APPLY: arms thrown up, chest open, head up (art changes, burst)
  1.10-1.50  settle back to rest
No sword stance: starts and ends at rest pose.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
from player_rig import Clip, write  # noqa: E402
from build_player_anims import OUT, Z, L  # noqa: E402


def scroll_use():
    open_r = (62, 0, -12)
    open_l = (58, 0, 34)
    read_r = (55, 0, -10)
    read_l = (52, 0, 30)
    up_r = (168, 0, -24)
    up_l = (168, 0, 24)
    return (Clip("misc.scroll_use", 1.5)
            .rot("right_arm", [(0, Z), (0.2, open_r), (0.5, read_r), (0.8, (57, 0, -12)), (0.95, (40, 0, -6)),
                               (1.1, up_r, L), (1.25, (160, 0, -20)), (1.5, Z)])
            .rot("left_arm", [(0, Z), (0.2, (60, 0, 12)), (0.28, open_l), (0.5, read_l), (0.8, (54, 0, 32)),
                              (0.95, (40, 0, 8)), (1.1, up_l, L), (1.25, (160, 0, 20)), (1.5, Z)])
            .rot("head", [(0, Z), (0.25, (-18, 0, 0)), (0.6, (-20, 4, 0)), (0.9, (-14, -3, 0)), (0.95, (-10, 0, 0)),
                          (1.1, (16, 0, 0)), (1.3, (12, 0, 0)), (1.5, Z)])
            .rot("torso", [(0, Z), (0.25, (-5, 0, 0)), (0.9, (-6, 0, 0)), (0.95, (-9, 0, 0)), (1.1, (6, 0, 0), L),
                           (1.3, (4, 0, 0)), (1.5, Z)])
            .rot("right_leg", [(0, Z), (0.95, (6, 0, 4)), (1.1, (0, 0, 6)), (1.5, Z)])
            .rot("left_leg", [(0, Z), (0.95, (-6, 0, -4)), (1.1, (0, 0, -6)), (1.5, Z)])
            .pos("root", [(0, Z), (0.9, Z), (0.95, (0, -1.2, 0)), (1.1, (0, 0.4, 0), L), (1.3, Z), (1.5, Z)]))


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    path = os.path.join(OUT, "scroll.bbmodel")
    if os.path.exists(path) and "--force" not in sys.argv:
        print("skip (exists, use --force to overwrite):", path)
    else:
        write(path, "player_scroll", [scroll_use()])
        print("wrote", os.path.abspath(path))
