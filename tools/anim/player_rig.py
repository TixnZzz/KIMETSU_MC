"""Player rig + clip writer for the Kimetsu player animation files.

Used by build_player_anims.py. Writes Blockbench .bbmodel files (Modded
Entity, box UV, 64x64 skin layout) that contain the player rig and the clips.
Open them in Blockbench to edit; the game reads the "animations" part only.

Blockbench space: y up, feet at y = 0, the character faces -Z, its right
side is +X. Bones: root > torso > (body, head, right_arm, left_arm),
root > (right_leg, left_leg). torso and root pivot at the waist (0, 12, 0).
"""
import json
import uuid

U = lambda: str(uuid.uuid4())


def _cube(elements, name, frm, to, uv):
    e = {"name": name, "box_uv": True, "rescale": False, "locked": False, "render_order": "default",
         "allow_mirror_modeling": True, "from": frm, "to": to, "autouv": 0, "color": 0,
         "origin": [0, 0, 0], "uv_offset": uv, "inflate": 0, "mirror_uv": False,
         "faces": {}, "type": "cube", "uuid": U()}
    elements.append(e)
    return e["uuid"]


def build_rig():
    """Returns (elements, groups, outliner, bone uuid by name)."""
    elements, groups = [], []

    def group(name, origin, children):
        g = {"name": name, "origin": list(origin), "rotation": [0, 0, 0], "color": 0, "uuid": U(),
             "export": True, "mirror_uv": False, "isOpen": True, "locked": False, "visibility": True, "autouv": 0}
        groups.append(g)
        return {"uuid": g["uuid"], "isOpen": True, "children": children}

    head = group("head", (0, 24, 0), [_cube(elements, "head", [-4, 24, -4], [4, 32, 4], [0, 0])])
    body = group("body", (0, 24, 0), [_cube(elements, "body", [-4, 12, -2], [4, 24, 2], [16, 16])])
    # wrists: virtual bones that turn the held item about the hand (arm space)
    rwrist = group("right_wrist", (6, 12, 0), [])
    lwrist = group("left_wrist", (-6, 12, 0), [])
    rarm = group("right_arm", (5, 22, 0), [_cube(elements, "right_arm", [4, 12, -2], [8, 24, 2], [40, 16]), rwrist])
    larm = group("left_arm", (-5, 22, 0), [_cube(elements, "left_arm", [-8, 12, -2], [-4, 24, 2], [32, 48]), lwrist])
    rleg = group("right_leg", (1.9, 12, 0), [_cube(elements, "right_leg", [-0.1, 0, -2], [3.9, 12, 2], [0, 16])])
    lleg = group("left_leg", (-1.9, 12, 0), [_cube(elements, "left_leg", [-3.9, 0, -2], [0.1, 12, 2], [16, 48])])
    torso = group("torso", (0, 12, 0), [body, head, rarm, larm])
    root = group("root", (0, 12, 0), [torso, rleg, lleg])
    ids = {g["name"]: g["uuid"] for g in groups}
    return elements, groups, [root], ids


class Clip:
    """One animation. Keys are Blockbench values (degrees, pixels).

    rot(bone, [(time, (x, y, z)), ...], interp) / pos(...) add keyframes.
    A key may carry its own interpolation as a third item.
    """

    def __init__(self, name, length, loop="once"):
        self.name, self.length, self.loop = name, length, loop
        self.tracks = {}

    def _add(self, bone, channel, keys, interp):
        for k in keys:
            t, v = k[0], k[1]
            i = k[2] if len(k) > 2 else interp
            if isinstance(v, (int, float)):
                v = (v, 0, 0)
            self.tracks.setdefault((bone, channel), []).append((round(t, 3), v, i))
        return self

    def rot(self, bone, keys, interp="catmullrom"):
        return self._add(bone, "rotation", keys, interp)

    def pos(self, bone, keys, interp="catmullrom"):
        return self._add(bone, "position", keys, interp)

    def to_json(self, ids):
        animators = {}
        for (bone, channel), keys in self.tracks.items():
            a = animators.setdefault(ids[bone], {"name": bone, "type": "bone", "keyframes": []})
            for t, (x, y, z), interp in keys:
                a["keyframes"].append({"channel": channel,
                                       "data_points": [{"x": str(x), "y": str(y), "z": str(z)}],
                                       "uuid": U(), "time": t, "color": -1, "interpolation": interp})
        return {"uuid": U(), "name": self.name, "loop": self.loop, "override": False, "length": self.length,
                "snapping": 20, "selected": False, "anim_time_update": "", "blend_weight": "",
                "start_delay": "", "loop_delay": "", "animators": animators}


def write(path, name, clips):
    elements, groups, outliner, ids = build_rig()
    model = {"meta": {"format_version": "4.10", "model_format": "modded_entity", "box_uv": True},
             "name": name, "model_identifier": name, "visible_box": [1, 2, 0],
             "variable_placeholders": "", "variable_placeholder_buttons": [], "timeline_setups": [],
             "unhandled_root_fields": {}, "resolution": {"width": 64, "height": 64},
             "elements": elements, "groups": groups, "outliner": outliner, "textures": [],
             "animations": [c.to_json(ids) for c in clips]}
    with open(path, "w", encoding="utf-8") as f:
        json.dump(model, f, indent=1)
    print("wrote", path, len(clips), "clips")
