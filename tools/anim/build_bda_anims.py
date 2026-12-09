"""Builds the clips of the nine Blood Demon Arts (compass .. dream) into
src/main/resources/assets/kimetsu-eternal-night/rigs/player/bda.bbmodel.

Run: python tools/anim/build_bda_anims.py --force
Same timing rules as build_breath_anims.py (hit key ON the server tick, keyed
from the form JSON) but bare-hand demon poses picked by the step's fx code:
punch, palm push, fan sweep, overhead throw, cast/point, biwa strum, kick,
ground slam, claw, spin. Also the right-click basic combo clips skill.<art>_b1..b4
(DemonBasic). Rules: docs/animation/ANIMATION_GUIDE.md.
"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import build_breath_anims as B  # noqa: E402
from build_breath_anims import pose, Z  # noqa: E402
from player_rig import write  # noqa: E402

ARTS = ["compass", "cryo", "sickle", "obi", "emotion", "spatial", "bloodfire", "vector", "dream"]

# Demon bare-hand poses: (wind-up, strike) for side +1.
DEMON = {
    "punch": (pose((-25, 0, 18), (70, 0, -25), (0, 38, 0), (0, -25, 0), (30, 0, 0), (-25, 0, 0), (0, -2.0, 0.8)),
              pose((92, 0, -4), (-20, 0, -12), (-12, -32, 0), (6, 25, 0), (58, 0, 0), (-38, 0, 0), (0, -2.6, -2.2))),
    "palm": (pose((35, 0, 25), (35, 0, -25), (12, 0, 0), (-6, 0, 0), (20, 0, 4), (-18, 0, -4), (0, -1.2, 0.8)),
             pose((92, 0, -14), (92, 0, 14), (-18, 0, 0), (10, 0, 0), (45, 0, 4), (-30, 0, -4), (0, -2.4, -1.6))),
    "fan": (pose((75, 0, 85), (60, 0, -20), (-8, -50, 0), (6, 38, 0), (22, 0, 0), (-22, 0, 0), (0, -1.6, 0.4)),
            pose((85, 0, -70), (80, 0, -35), (-6, 60, 0), (0, -42, 0), (38, 0, 0), (-18, 0, 0), (0, -1.8, -1.4))),
    "throw": (pose((165, 0, 25), (40, 0, -30), (12, 28, 0), (-8, -18, 0), (-15, 0, 0), (30, 0, 0), (0, -0.8, 0.6)),
              pose((55, 0, -18), (-15, 0, -20), (-28, -25, 0), (16, 18, 0), (50, 0, 0), (-32, 0, 0), (0, -2.4, -1.8))),
    "point": (pose((40, 0, 30), (55, 0, -35), (4, 22, 0), (0, -14, 0), (12, 0, 4), (-10, 0, -4), (0, -0.8, 0.3)),
              pose((98, 0, -6), (70, 0, 40), (-10, -18, 0), (6, 12, 0), (30, 0, 4), (-20, 0, -4), (0, -1.4, -0.9))),
    "strum": (pose((70, 0, 45), (70, 0, -35), (6, 10, 0), (14, 0, 0), (8, 0, 4), (-6, 0, -4), (0, -0.5, 0)),
              pose((40, 0, -40), (72, 0, -35), (-6, -10, 0), (-6, 0, 0), (12, 0, 4), (-8, 0, -4), (0, -0.8, 0))),
    "kick": (pose((40, 0, 40), (40, 0, -40), (10, 20, 0), (-6, -10, 0), (75, 0, 0), (-8, 0, 0), (0, -1.0, 0.5)),
             pose((20, 0, 60), (25, 0, -55), (18, -25, 0), (-10, 15, 0), (105, 0, -12), (-15, 0, 0), (0, 0.4, -1.2))),
    "slam": (pose((175, 0, 8), (40, 0, -25), (12, 0, 0), (12, 0, 0), (-8, 0, 0), (6, 0, 0), (0, 0.6, 0)),
             pose((22, 0, -6), (35, 0, 25), (-45, 0, 0), (32, 0, 0), (60, 0, 0), (-45, 0, 0), (0, -4.0, -1.5))),
}

FX_CUT = {
    1: "punch", 2: "slam", 3: "punch", 4: "fan", 5: "fan", 6: "fan", 7: "throw", 8: "spin", 9: "point", 10: "point",
    11: "slam", 12: "fan", 13: "thrust", 14: "palm", 15: "palm", 16: "strum", 17: "strum", 18: "strum", 19: "kick",
    20: "claw", 21: "palm", 22: "throw", 23: "point", 24: "point", 25: "point", 26: "fan", 27: "palm", 28: "point",
}
FX_VIS = 100  # synthetic visual codes: 100 + fx, resolved by cut_of below

_orig_load = B.load
_orig_cut = B.cut_of


def load(art, slot):
    if isinstance(slot, str):  # basic combo step "b1".."b4" -> basic_<n>.json
        import json
        with open(os.path.join(B.DATA, art, "basic_%s.json" % slot[1:]), encoding="utf-8") as fh:
            values = json.load(fh)["values"]
        steps = []
        for i in range(int(values["steps"])):
            p = f"s{i}."
            steps.append({k[len(p):]: v for k, v in values.items() if k.startswith(p)})
    else:
        values, steps = _orig_load(art, slot)
    for s in steps:
        fx = int(s.get("fx", 0))
        if fx and int(s.get("kind", 0)) != B.MOVE and fx in FX_CUT:
            s["vis"] = FX_VIS + fx
    return values, steps


def cut_of(kind, vis):
    if vis >= FX_VIS:
        return FX_CUT[int(vis) - FX_VIS]
    return _orig_cut(kind, vis)


def main():
    B.CUTS.update(DEMON)
    B.load = load
    B.cut_of = cut_of
    os.makedirs(B.OUT, exist_ok=True)
    path = os.path.join(B.OUT, "bda.bbmodel")
    if os.path.exists(path) and "--force" not in sys.argv:
        print("skip (exists, use --force to overwrite):", path)
        return
    clips = [B.build(art, slot) for art in ARTS for slot in list(range(1, 12)) + ["b1", "b2", "b3", "b4"]]
    write(path, "player_bda", clips)
    print("wrote", os.path.abspath(path), len(clips), "clips")


if __name__ == "__main__":
    main()
