"""20 male hairstyles drawn from Tin's reference sheet (skin-only).

Every style is a short spec: where the hair ends on each face, which way the
strands run, whether the sides are faded, and how jagged the hat layer is.
draw() turns a spec into pixel rows for the head base (a deep undercoat) and
the hat layer (the lit hair, with gaps and ragged tips that show the
undercoat), shaded in 5 tones of one colour:

    S shine > L light > H mid > D dark > E deep      u/v = faded hair on skin

Profiles give, per column, the row where the hair stops (exclusive), on the
hat layer. Front: x0 = wearer's right. Sides: index 0 = the column at the
face, 7 = the column at the back.
"""

def px(target, rows, at=(0, 0)):
    return {"target": target, "op": "pixels", "at": list(at), "rows": rows}


def _h(x, y, s):
    return (x * 73 + y * 151 + s * 37 + x * y * 11) % 97


# name: front, side_r, side_l, back, flow, fade, jag, cover_eye
# flow: down, curtain, left, right, back, up, curly, dread, wavy
SPECS = [
    ("Messy Curtain",   [6, 4, 3, 4, 2, 4, 3, 6], [7, 6, 5, 5, 6, 6, 6, 6], None, [7] * 8, "curtain", 0, 2, 0),
    ("Textured Quiff",  [3, 3, 2, 3, 2, 2, 3, 3], [3] * 8, None, [4] * 8, "up", 2, 2, 0),
    ("Long Shag",       [7, 4, 4, 3, 4, 4, 4, 8], [8, 7, 8, 7, 8, 8, 8, 8], None, [8] * 8, "down", 0, 3, 0),
    ("Curly Crop",      [3, 2, 3, 2, 3, 2, 3, 3], [3] * 8, None, [4] * 8, "curly", 2, 1, 0),
    ("Slick Back",      [2] * 8, [2] * 8, None, [3] * 8, "back", 3, 0, 0),
    ("Side Fringe",     [4, 4, 4, 3, 3, 2, 2, 4], [5, 4, 4, 4, 4, 4, 4, 4], [4] * 8, [5] * 8, "right", 0, 1, 0),
    ("Spiky Mess",      [5, 3, 4, 2, 4, 3, 4, 5], [6, 5, 5, 5, 5, 5, 5, 5], None, [6] * 8, "down", 0, 3, 0),
    ("Middle Part",     [6, 4, 3, 2, 2, 3, 4, 6], [6, 5, 5, 5, 5, 5, 5, 5], None, [6] * 8, "curtain", 0, 1, 0),
    ("Twists",          [5, 2, 4, 2, 4, 2, 4, 5], [6, 4, 6, 4, 6, 4, 6, 4], None, [6, 4, 7, 4, 6, 4, 7, 4], "dread", 2, 2, 0),
    ("Side Part",       [2] * 8, [2] * 8, None, [3] * 8, "right", 2, 0, 0),
    ("Anime Spikes",    [5, 4, 3, 4, 2, 4, 3, 5], [6, 6, 5, 6, 5, 6, 6, 6], None, [6] * 8, "down", 0, 4, 0),
    ("Short Crop",      [3] * 8, [3] * 8, None, [4] * 8, "curly", 2, 1, 0),
    ("Swept Fringe",    [4, 3, 3, 3, 2, 2, 3, 4], [5, 5, 4, 4, 4, 4, 4, 4], None, [5] * 8, "left", 0, 1, 0),
    ("Wolf Cut",        [8, 4, 4, 3, 4, 4, 4, 7], [8, 8, 7, 8, 7, 8, 8, 8], None, [8] * 8, "down", 0, 3, 0),
    ("Undercut",        [2] * 8, [2] * 8, None, [3] * 8, "back", 3, 0, 0),
    ("Curly Top",       [3, 2, 3, 2, 3, 2, 3, 3], [3] * 8, None, [4] * 8, "curly", 3, 2, 0),
    ("Emo Fringe",      [7, 5, 5, 4, 3, 3, 3, 6], [7, 7, 6, 6, 6, 6, 6, 6], None, [7] * 8, "right", 0, 1, 1),
    ("Spiky Twists",    [4, 3, 4, 3, 4, 3, 4, 4], [5, 4, 5, 4, 5, 4, 5, 4], None, [5, 4, 6, 4, 5, 4, 6, 4], "dread", 0, 4, 0),
    ("Wavy Medium",     [6, 4, 4, 3, 4, 4, 4, 6], [6, 6, 6, 5, 6, 6, 6, 6], None, [6] * 8, "wavy", 0, 2, 0),
    ("Side Swoop",      [6, 5, 4, 3, 2, 2, 2, 3], [7, 6, 6, 6, 6, 6, 6, 6], [4] * 8, [6] * 8, "left", 0, 1, 1),
]
NAMES = [s[0] for s in SPECS]
STEP = {"S": "L", "L": "H", "H": "D", "D": "E", "E": "E"}


def _lock(flow, face, x, y, seed):
    """Tone of a lit hair pixel before end-of-lock darkening."""
    if flow == "curly":
        k = ((x // 2) + (y // 2) + seed) % 2
        sub = (x + y) % 2
        return ("L" if sub else "H") if k else ("H" if sub else "D")
    if flow == "dread":
        c = (x + seed) % 2
        return ("L" if y % 3 == 0 else "H") if c == 0 else "D"
    if flow == "wavy":
        k = (x + (y // 2) % 2 + seed) % 4
        return "HLHD"[k]
    if face == "top":
        if flow in ("back", "up", "down", "curtain", "wavy"):
            k = (x + seed) % 4                              # strands run front to back
        else:
            d = 1 if flow == "right" else -1
            k = (x + d * y + seed) % 4
        return "HLHD"[k] if y % 3 else "HHDD"[k]
    d = {"left": 1, "right": -1, "curtain": -1 if x < 4 else 1}.get(flow, 0)
    if face in ("left", "right", "back") and flow in ("back", "up"):
        d = 1 if face == "right" else -1
    k = (x + d * y + seed) % 4
    return "HLHD"[k]


def _shine(face, x, y, seed):
    return face != "top" and y == 1 and (x + seed) % 4 == 1


def _face(face, prof, flow, fade, jag, seed, front=False, cover=False):
    base, hat = [], []
    for y in range(8):
        br, hr = [], []
        for x in range(8):
            end = prof[x]
            if front and not cover and 1 <= x <= 6:
                end = min(end, 4)
            lit = _lock(flow, face, x, y, seed)
            if _shine(face, x, y, seed) and lit != "D":
                lit = "S"
            if y < end:
                if y >= end - 1:
                    lit = "D" if lit in "LS" else "E"          # tips darken
                elif y >= end - 2 and lit == "L":
                    lit = "H"
                gap = (y >= 2 and y < end - 1 and _h(x, y, seed) % 9 == 0) or \
                      (y == end - 1 and (x + seed) % 3 == 0 and jag)
                hr.append("x" if gap else lit)
                br.append(STEP[STEP[lit]] if y < end - 1 else "E")
            elif fade and not front and y < end + fade:
                hr.append("x")
                br.append("u" if y == end else ("v" if y == end + 1 else "w"))
            else:
                hr.append("x")
                br.append(".")
        base.append("".join(br))
        hat.append("".join(hr))
    return base, hat


def _top(flow, jag, seed):
    base, hat = [], []
    for y in range(8):
        br, hr = [], []
        for x in range(8):
            lit = _lock(flow, "top", x, y, seed)
            if 2 <= y <= 4 and lit == "L" and (x + seed) % 3 == 0:
                lit = "S"                                      # crown shine
            edge = x in (0, 7) or y in (0, 7)
            gap = jag and edge and _h(x, y, seed) % (6 - min(jag, 4)) == 0
            hr.append("x" if gap else lit)
            br.append(STEP[lit])
        base.append("".join(br))
        hat.append("".join(hr))
    return base, hat


def ops(name):
    i = NAMES.index(name)
    _, front, sr, sl, back, flow, fade, jag, cover = SPECS[i]
    sl = sl or sr
    seed = i * 5 + 1
    out = []
    b, h = _top(flow, jag, seed)
    out += [px("head.base.top", b), px("head.outer.top", h)]
    b, h = _face("front", front, flow, 0, jag, seed, front=True, cover=bool(cover))
    out += [px("head.base.front", b), px("head.outer.front", h)]
    # right face: column 7 meets the front; left face: column 0 meets the front
    b, h = _face("right", list(reversed(sr)), flow, fade, jag, seed + 2)
    out += [px("head.base.right", b), px("head.outer.right", h)]
    b, h = _face("left", sl, flow, fade, jag, seed + 3)
    out += [px("head.base.left", b), px("head.outer.left", h)]
    b, h = _face("back", back, flow, fade, jag, seed + 4)
    out += [px("head.base.back", b), px("head.outer.back", h)]
    out.append(px("head.base.bottom", ["z" * 8] * 8))
    return out
