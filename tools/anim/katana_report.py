"""Prints, for every sword key in build_player_anims.combat(), where the
two-hand grip really lands (after the no-clip search) and how far the shown
blade is from the wanted one. One-hand keys are exact by construction.
Run after changing a sword clip: python tools/anim/katana_report.py"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import katana  # noqa: E402
import build_player_anims as bpa  # noqa: E402

_orig = katana.sword_keys


def _spy(poses, *args, **kw):
    for p in poses:
        if len(p) > 3:
            print(f"  t={p[0]:.2f} one hand, blade exact")
        else:
            katana.report(f"  t={p[0]:.2f}", p[1], p[2])
    return _orig(poses, *args, **kw)


bpa.sword_keys = _spy
for clip in bpa.combat():
    pass
