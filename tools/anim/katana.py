"""Katana grip solver: turns "where the hands are and where the blade points"
into Blockbench arm rotations, so sword clips are authored like a swordsman
thinks (grip position + blade direction) instead of guessing arm angles.

All inputs are in Blockbench space of the torso (before the torso turns):
y up, feet at y = 0, waist y = 12, shoulders y = 22, the character faces -Z,
its right side is +X. Units are pixels.

A held item in Minecraft points along the arm's "forward": with the arm hanging
down the blade points straight ahead (checked in game: arm (0,0,0) = blade level
forward, (90,0,0) = blade straight up, (0,90,0) = blade to the character's left).
The wrist cannot bend, so the blade is always at 90 degrees to the arm. The
solver keeps the blade direction exact and swings the arm onto the plane square
to it, as close to the wanted grip as it can. Consequence for posing: a level
blade needs the arm hanging almost straight down; a blade pointing up-back
(jodan) needs the arm forward-up; a blade pointing sideways lets the arm reach
straight forward. Use hand_pos() to see where the hands really end up.

Grip model (two hands on the tsuka, right hand at the tsuba):
  right hand = grip + blade * 1.5
  left hand  = grip - blade * 2.0   (towards the kashira / pommel)
Left-handed players get the whole pose mirrored at runtime.
"""
import math

R_SHOULDER = (5.0, 22.0, 0.0)
L_SHOULDER = (-5.0, 22.0, 0.0)


def _norm(v):
    n = math.sqrt(sum(c * c for c in v))
    return tuple(c / n for c in v)


def _sub(a, b):
    return tuple(x - y for x, y in zip(a, b))


def _add(a, b, s=1.0):
    return tuple(x + y * s for x, y in zip(a, b))


def _dot(a, b):
    return sum(x * y for x, y in zip(a, b))


def _cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def d(x, y, z):
    """A direction (normalised)."""
    return _norm((x, y, z))


BODY_MIN = (-4.0, 12.0, -2.0)
BODY_MAX = (4.0, 24.0, 2.0)
ARM_RADIUS = 2.0      # arms are 4x4 boxes
CLIP_SLACK = 0.8      # allowed graze (sleeves may touch the chest, not sink in)


def _box_dist(p):
    dx = max(BODY_MIN[0] - p[0], 0.0, p[0] - BODY_MAX[0])
    dy = max(BODY_MIN[1] - p[1], 0.0, p[1] - BODY_MAX[1])
    dz = max(BODY_MIN[2] - p[2], 0.0, p[2] - BODY_MAX[2])
    return math.sqrt(dx * dx + dy * dy + dz * dz)


def arm_clips(shoulder, aim):
    """True if an arm aimed along `aim` from `shoulder` sinks into the body.
    The arm box sits 1 px outward of its pivot and reaches 10 px to the hand."""
    a = _norm(aim)
    side = 1.0 if shoulder[0] > 0 else -1.0
    start = (shoulder[0] + side, shoulder[1], shoulder[2])
    for i in range(8, 21):   # the upper arm always meets the shoulder; check from mid-arm down
        t = i * 0.5
        p = _add(start, a, t)
        if _box_dist(p) < ARM_RADIUS - CLIP_SLACK:
            return True
    return False


def arm_euler(shoulder, hand, blade):
    """Blockbench (x, y, z) degrees for an arm whose hand reaches towards
    `hand` and whose held item points as close to `blade` as the arm allows
    (Blockbench torso space). Hands first: the grip is what keeps both hands
    on the tsuka; the blade is then squared to the arm (no wrist in Minecraft)."""
    a = _norm(_sub(hand, shoulder))
    b = _norm(blade)
    # to model space (y down, x mirrored)
    a = (-a[0], -a[1], a[2])
    b = (-b[0], -b[1], b[2])
    b2 = _add(b, a, -_dot(a, b))
    if math.sqrt(_dot(b2, b2)) < 1e-3:
        b2 = (0.0, 0.0, -1.0)
    b = _norm(b2)
    c0 = _cross(a, (-b[0], -b[1], -b[2]))
    c1 = a
    c2 = (-b[0], -b[1], -b[2])
    # R = [c0 c1 c2] = Rz(g) Ry(be) Rx(al)
    r20, r21, r22 = c0[2], c1[2], c2[2]
    r10, r00 = c0[1], c0[0]
    be = math.asin(max(-1.0, min(1.0, -r20)))
    al = math.atan2(r21, r22)
    g = math.atan2(r10, r00)
    return (-math.degrees(al), -math.degrees(be), math.degrees(g))


ARM_REACH = 10.0      # shoulder pivot to the hand / hilt


def real_blade(shoulder, hand, blade):
    """The blade direction the game will actually show (Blockbench space)."""
    a = _norm(_sub(hand, shoulder))
    b = _norm(blade)
    return _norm(_add(b, a, -_dot(a, b)))


def _angle(u, v):
    return math.degrees(math.acos(max(-1.0, min(1.0, _dot(_norm(u), _norm(v))))))


HAND_GAP = 1.5      # hands sit a little apart across the tsuka, so arms need not cross the chest


def _hands(g, blade):
    """Right hand at the tsuba, left at the pommel, a little apart sideways."""
    rh = _add(g, blade, 1.5)
    lh = _add(g, blade, -2.0)
    return (rh[0] + HAND_GAP, rh[1], rh[2]), (lh[0] - HAND_GAP, lh[1], lh[2])


def _grip_score(g, blade, asked):
    rh, lh = _hands(g, blade)
    if arm_clips(R_SHOULDER, _sub(rh, R_SHOULDER)) or arm_clips(L_SHOULDER, _sub(lh, L_SHOULDER)):
        return None
    reach = abs(math.dist(rh, R_SHOULDER) - ARM_REACH) + abs(math.dist(lh, L_SHOULDER) - ARM_REACH)
    off = _angle(real_blade(R_SHOULDER, rh, blade), blade)
    return reach * 4.0 + off + 0.3 * math.dist(g, asked)


def best_grip(g, blade, span=5.0, step=0.5):
    """Refines an asked two-hand grip: both hands within reach, neither arm in
    the body, and the shown blade as close to the wanted one as possible."""
    blade = _norm(blade)
    best = None
    n = int(span / step)
    for i in range(-n, n + 1):
        for j in range(-n, n + 1):
            for k in range(-n, n + 1):
                c = (g[0] + i * step, g[1] + j * step, g[2] + k * step)
                s = _grip_score(c, blade, g)
                if s is not None and (best is None or s < best[0]):
                    best = (s, c)
    return best[1] if best else g


def grip(g, blade, refine=True):
    """(right_arm, left_arm) Blockbench rotations for a two-hand grip."""
    blade = _norm(blade)
    if refine:
        g = best_grip(g, blade)
    rh = _add(g, blade, 1.5)
    lh = _add(g, blade, -2.0)
    return arm_euler(R_SHOULDER, rh, blade), arm_euler(L_SHOULDER, lh, blade)


def one_hand(hand, blade):
    """Right arm alone, blade EXACT: the arm is swung around the plane square
    to the blade to the aim closest to `hand` that does not enter the body.
    Use it for the strike and follow-through of a cut (left hand lets go)."""
    b = _norm(blade)
    want = _norm(_sub(hand, R_SHOULDER))
    # basis of the plane square to the blade
    ref = (0.0, 1.0, 0.0) if abs(b[1]) < 0.9 else (1.0, 0.0, 0.0)
    u = _norm(_add(ref, b, -_dot(ref, b)))
    v = _cross(b, u)
    best = None
    for i in range(360):
        th = math.radians(i)
        a = _add(_add((0, 0, 0), u, math.cos(th)), v, math.sin(th))
        if arm_clips(R_SHOULDER, a):
            continue
        ang = _angle(a, want)
        if best is None or ang < best[0]:
            best = (ang, a)
    a = best[1] if best else want
    return arm_euler(R_SHOULDER, _add(R_SHOULDER, a, ARM_REACH), b)


def _rotate_towards(v, axis_a, axis_b, ya, pb):
    """v turned by ya degrees towards axis_a and pb degrees towards axis_b (small cone sampling)."""
    ra, rb = math.radians(ya), math.radians(pb)
    w = _add(_add(v, axis_a, math.tan(ra)), axis_b, math.tan(rb))
    return _norm(w)


def edge_cut(hand, blade, edge, blade_cone=30.0, step=5.0):
    """Right arm alone, EDGE FIRST (ha-suji). The katana's edge faces along the
    arm, away from the shoulder (measured: arm (0,0,0) = blade forward, edge
    down). So `edge` (where the cutting edge should face = the direction the
    blade is travelling) picks the arm aim; the blade may bend up to
    `blade_cone` degrees from the asked one to stay square to that arm, and the
    hand stays near `hand`. No arm in the body. Returns (euler, info)."""
    b0 = _norm(blade)
    e0 = _norm(edge)
    ref = (0.0, 1.0, 0.0) if abs(b0[1]) < 0.9 else (1.0, 0.0, 0.0)
    p = _norm(_add(ref, b0, -_dot(ref, b0)))
    q = _cross(b0, p)
    want = _norm(_sub(hand, R_SHOULDER))
    n = int(blade_cone / step)
    best = None
    for i in range(-n, n + 1):
        for j in range(-n, n + 1):
            if (i * i + j * j) * step * step > blade_cone * blade_cone:
                continue
            b = _rotate_towards(b0, p, q, i * step, j * step)
            u = _norm(_add(e0, b, -_dot(e0, b))) if abs(_dot(e0, b)) < 0.999 else p
            v = _cross(b, u)
            for k in range(-36, 37):
                th = math.radians(k * 2.5)
                a = _norm(_add(_add((0, 0, 0), u, math.cos(th)), v, math.sin(th)))
                if arm_clips(R_SHOULDER, a):
                    continue
                h = _add(R_SHOULDER, a, ARM_REACH)
                s = _angle(a, e0) + 0.6 * _angle(b, b0) + 1.5 * math.dist(h, hand)
                if best is None or s < best[0]:
                    best = (s, a, b)
    if best is None:
        return one_hand(hand, blade), None
    _, a, b = best
    info = {"edge_off": _angle(a, e0), "blade_off": _angle(b, b0),
            "hand": tuple(round(c, 1) for c in _add(R_SHOULDER, a, ARM_REACH)), "blade": tuple(round(c, 2) for c in b)}
    return arm_euler(R_SHOULDER, _add(R_SHOULDER, a, ARM_REACH), b), info


def report(name, g, blade):
    """Prints what the game will show for a two-hand grip."""
    blade = _norm(blade)
    g2 = best_grip(g, blade)
    rb = real_blade(R_SHOULDER, _hands(g2, blade)[0], blade)
    print(f"{name:10s} grip {g2} (asked {tuple(g)}) blade {tuple(round(v, 2) for v in rb)}"
          f" off {_angle(rb, blade):5.1f} deg")


def _unwrap(prev, cur):
    if prev is None:
        return cur
    out = []
    for p, c in zip(prev, cur):
        while c - p > 180:
            c -= 360
        while c - p < -180:
            c += 360
        out.append(c)
    return tuple(out)


def ease_out_recovery(poses, at=0.35, amount=0.75):
    """Adds a key inside the last segment so the return to guard is ease-out:
    it leaves the zanshin fast and settles softly (75 % of the way at 35 % of
    the time). The game only has linear / Catmull-Rom keys, so the curve is
    built from keys."""
    if len(poses) < 2:
        return poses
    a, b = poses[-2], poses[-1]
    t = a[0] + (b[0] - a[0]) * at
    g = tuple(x + (y - x) * amount for x, y in zip(a[1], b[1]))
    bl = _norm(tuple(x + (y - x) * amount for x, y in zip(_norm(a[2]), _norm(b[2]))))
    mid = (round(t, 3), g, bl) if len(b) <= 3 else (round(t, 3), g, bl, b[3])
    return list(poses[:-1]) + [mid, b]


def sword_keys(poses, interp="catmullrom", ease_out=False):
    """poses: [(time, grip_or_hand, blade), ...] or with a 4th item, the left
    arm's Blockbench rotation, meaning: right hand alone (blade exact, see
    one_hand) and the left arm let go into that pose.
    ease_out=True shapes the last segment (the return to guard) as ease-out.
    Returns (right_keys, left_keys) for Clip.rot()."""
    if ease_out:
        poses = ease_out_recovery(poses)
    rk, lk = [], []
    pr = pl = None
    for p in poses:
        t, g, b = p[0], p[1], _norm(p[2])
        if len(p) > 4:
            r, l = edge_cut(g, b, p[4])[0], tuple(p[3])
        elif len(p) > 3:
            r, l = one_hand(g, b), tuple(p[3])
        else:
            r, l = grip(g, b)
        r = _unwrap(pr, r)
        l = _unwrap(pl, l)
        pr, pl = r, l
        rk.append((round(t, 3), tuple(round(v, 2) for v in r), interp))
        lk.append((round(t, 3), tuple(round(v, 2) for v in l), interp))
    return rk, lk


# ------------------------------------------------------------------ wrist (right_wrist bone)
# The game now has a wrist: the virtual bone `right_wrist` turns the held item
# about the hand, in the arm's own space (ItemInHandLayerAnimMixin). So the
# blade no longer has to be square to the arm: arms go where the hands are,
# the wrist points the blade and turns the edge. Both hands stay on the tsuka.

def _bb_to_model(v):
    return (-v[0], -v[1], v[2])


def _rot_zyx(al, be, g):
    """Rz(g) Ry(be) Rx(al) as rows."""
    ca, sa, cb, sb, cg, sg = math.cos(al), math.sin(al), math.cos(be), math.sin(be), math.cos(g), math.sin(g)
    rx = ((1, 0, 0), (0, ca, -sa), (0, sa, ca))
    ry = ((cb, 0, sb), (0, 1, 0), (-sb, 0, cb))
    rz = ((cg, -sg, 0), (sg, cg, 0), (0, 0, 1))
    return _mm(rz, _mm(ry, rx))


def _mm(a, b):
    return tuple(tuple(sum(a[i][k] * b[k][j] for k in range(3)) for j in range(3)) for i in range(3))


def _mt(a):
    return tuple(tuple(a[j][i] for j in range(3)) for i in range(3))


def _mv(a, v):
    return tuple(sum(a[i][k] * v[k] for k in range(3)) for i in range(3))


def _euler_bb(r):
    """Rotation rows -> Blockbench (x, y, z) degrees of a part (model space Rz Ry Rx)."""
    be = math.asin(max(-1.0, min(1.0, -r[2][0])))
    al = math.atan2(r[2][1], r[2][2])
    g = math.atan2(r[1][0], r[0][0])
    return (-math.degrees(al), -math.degrees(be), math.degrees(g))


def wrist_euler(arm_bb, blade, edge=None):
    """Blockbench rotation of `right_wrist` that makes the held blade point
    along `blade` with the edge facing `edge` (both Blockbench torso space).
    edge=None keeps the natural edge (along the forearm, square to the blade)."""
    al, be, g = (math.radians(c) for c in _bb_to_model(arm_bb))
    r = _rot_zyx(al, be, g)
    rt = _mt(r)
    bl = _norm(_mv(rt, _bb_to_model(_norm(blade))))
    if edge is None:
        e0 = (0.0, 1.0, 0.0)
    else:
        e0 = _norm(_mv(rt, _bb_to_model(_norm(edge))))
    el = _add(e0, bl, -_dot(e0, bl))
    if math.sqrt(_dot(el, el)) < 1e-3:
        el = (1.0, 0.0, 0.0)
    el = _norm(_add(el, bl, -_dot(el, bl)))
    # item frame columns: blade (default local -z), edge (default local +y), blade x edge
    fw = (bl, el, _cross(bl, el))
    f0 = ((0.0, 0.0, -1.0), (0.0, 1.0, 0.0), _cross((0.0, 0.0, -1.0), (0.0, 1.0, 0.0)))
    # Rw = Fw * F0^T with frames as columns
    fwc = _mt(fw)
    f0c = _mt(f0)
    return _euler_bb(_mm(fwc, _mt(f0c)))


def wrist_bend(shoulder, hand, blade):
    """Degrees the wrist bends off the square (0 = no bend)."""
    return abs(90.0 - _angle(_sub(hand, shoulder), blade))


def _grip_score_w(g, blade, asked):
    rh, lh = _hands(g, blade)
    if arm_clips(R_SHOULDER, _sub(rh, R_SHOULDER)) or arm_clips(L_SHOULDER, _sub(lh, L_SHOULDER)):
        return None
    reach = abs(math.dist(rh, R_SHOULDER) - ARM_REACH) + abs(math.dist(lh, L_SHOULDER) - ARM_REACH)
    return reach * 4.0 + 0.4 * wrist_bend(R_SHOULDER, rh, blade) + 0.6 * math.dist(g, asked)


def grip_w(g, blade, span=4.0, step=0.5):
    """Two-hand grip with a wrist: hands within reach, arms clear of the body,
    little wrist bend, close to the asked grip. Returns (right_arm, left_arm, grip)."""
    blade = _norm(blade)
    best = None
    n = int(span / step)
    for i in range(-n, n + 1):
        for j in range(-n, n + 1):
            for k in range(-n, n + 1):
                c = (g[0] + i * step, g[1] + j * step, g[2] + k * step)
                s = _grip_score_w(c, blade, g)
                if s is not None and (best is None or s < best[0]):
                    best = (s, c)
    g2 = best[1] if best else g
    rh, lh = _hands(g2, blade)
    return arm_euler(R_SHOULDER, rh, blade), arm_euler(L_SHOULDER, lh, blade), g2


def _rot_angle(bb):
    al, be, g = (math.radians(c) for c in _bb_to_model(bb))
    r = _rot_zyx(al, be, g)
    return math.degrees(math.acos(max(-1.0, min(1.0, (r[0][0] + r[1][1] + r[2][2] - 1.0) / 2.0))))


def _euler_dist(a, b):
    if b is None:
        return 0.0
    a = _unwrap(b, a)
    return sum(abs(x - y) for x, y in zip(a, b))


def _roll_arm(shoulder, hand, blade, edge, prev_arm, prev_wrist):
    """The arm's roll about its own axis barely shows (it is a box), so pick it
    to keep the wrist turn small and close to the last key: no sword flicks
    from Euler interpolation. Returns (arm, wrist) Blockbench rotations."""
    a = _norm(_sub(hand, shoulder))
    ref = (0.0, 0.0, -1.0) if abs(a[2]) < 0.9 else (1.0, 0.0, 0.0)
    u = _norm(_add(ref, a, -_dot(ref, a)))
    v = _cross(a, u)
    best = None
    for k in range(72):
        th = math.radians(k * 5)
        hint = _add(_add((0, 0, 0), u, math.cos(th)), v, math.sin(th))
        arm = arm_euler(shoulder, hand, hint)
        w = wrist_euler(arm, blade, edge)
        s = _rot_angle(w) + 0.15 * _euler_dist(w, prev_wrist) + 0.1 * _euler_dist(arm, prev_arm)
        if best is None or s < best[0]:
            best = (s, arm, w)
    return best[1], best[2]


def blade_keys(poses, interp="catmullrom", ease_out=False):
    """Two hands on the tsuka the whole time, blade EXACT through the wrist.
    poses: [(time, grip, blade[, edge]), ...]; edge = where the cutting edge
    faces (= the way the blade travels in a cut); leave it out in a kamae.
    Returns (right_arm_keys, left_arm_keys, right_wrist_keys)."""
    if ease_out and len(poses) >= 2:
        a, b = poses[-2], poses[-1]
        t = round(a[0] + (b[0] - a[0]) * 0.35, 3)
        g = tuple(x + (y - x) * 0.75 for x, y in zip(a[1], b[1]))
        bl = _norm(tuple(x + (y - x) * 0.75 for x, y in zip(_norm(a[2]), _norm(b[2]))))
        poses = list(poses[:-1]) + [(t, g, bl), b]
    rk, lk, wk = [], [], []
    pr = pl = pw = None
    for p in poses:
        t, g, b = p[0], p[1], _norm(p[2])
        edge = p[3] if len(p) > 3 else None
        r, l, g2 = grip_w(g, b)
        r, w = _roll_arm(R_SHOULDER, _hands(g2, b)[0], b, edge, pr, pw)
        r, l, w = _unwrap(pr, r), _unwrap(pl, l), _unwrap(pw, w)
        pr, pl, pw = r, l, w
        rk.append((round(t, 3), tuple(round(v, 2) for v in r), interp))
        lk.append((round(t, 3), tuple(round(v, 2) for v in l), interp))
        wk.append((round(t, 3), tuple(round(v, 2) for v in w), interp))
    return rk, lk, wk


def _clear_aim(a):
    """Nearest arm aim to `a` that stays out of the body."""
    a = _norm(a)
    if not arm_clips(R_SHOULDER, a):
        return a
    best = None
    for i in range(-12, 13):
        for j in range(-12, 13):
            c = _norm((a[0] + i * 0.05, a[1] + j * 0.05, a[2] - 0.3 * (abs(i) + abs(j)) * 0.05))
            if not arm_clips(R_SHOULDER, c):
                s = _angle(a, c)
                if best is None or s < best[0]:
                    best = (s, c)
    return best[1] if best else a


def hand_keys(poses, interp="catmullrom", ease_out=False):
    """ONE hand on the katana (right), blade exact through the wrist.
    poses: [(time, arm_aim, blade, edge_or_None), ...] where arm_aim is the
    direction from the shoulder to the hand (the hand sits at arm's reach).
    edge = where the cutting edge faces (= the way the blade travels in a
    cut); None in a kamae keeps the natural edge (along the forearm).
    Returns (right_arm_keys, right_wrist_keys)."""
    if ease_out and len(poses) >= 2:
        a, b = poses[-2], poses[-1]
        t = round(a[0] + (b[0] - a[0]) * 0.35, 3)
        aim = _norm(tuple(x + (y - x) * 0.75 for x, y in zip(_norm(a[1]), _norm(b[1]))))
        bl = _norm(tuple(x + (y - x) * 0.75 for x, y in zip(_norm(a[2]), _norm(b[2]))))
        poses = list(poses[:-1]) + [(t, aim, bl, b[3] if len(b) > 3 else None), b]
    rk, wk = [], []
    pr = pw = None
    for p in poses:
        t, aim, b = p[0], _clear_aim(p[1]), _norm(p[2])
        edge = p[3] if len(p) > 3 else None
        r, w = _roll_arm(R_SHOULDER, _add(R_SHOULDER, aim, ARM_REACH), b, edge, pr, pw)
        r, w = _unwrap(pr, r), _unwrap(pw, w)
        pr, pw = r, w
        rk.append((round(t, 3), tuple(round(v, 2) for v in r), interp))
        wk.append((round(t, 3), tuple(round(v, 2) for v in w), interp))
    return rk, wk


def blade_report(poses):
    """Prints grip, wrist bend and edge for each key (dev)."""
    for p in poses:
        t, g, b = p[0], p[1], _norm(p[2])
        r, l, g2 = grip_w(g, b)
        w = wrist_euler(r, b, p[3] if len(p) > 3 else None)
        rh = _hands(g2, b)[0]
        print(f"t {t:5.2f} grip {g2} bend {wrist_bend(R_SHOULDER, rh, b):5.1f} wrist {tuple(round(v) for v in w)}"
              f" arm {tuple(round(v) for v in r)}")


if __name__ == "__main__":
    # sanity: hand straight ahead at shoulder height, blade up -> (90, 0, 0)
    print(arm_euler(R_SHOULDER, (5, 22, -10), (0, 1, 0)))
    # hanging arm, blade forward -> (0, 0, 0)
    print(arm_euler(R_SHOULDER, (5, 12, 0), (0, 0, -1)))
    for name, g, b in (("chudan", (1, 15, -6.5), d(0, 0.75, -0.66)), ("jodan", (1, 27, -6), d(0, 0.5, 0.86)),
                       ("hasso", (2, 25, -8), d(0.35, 0.8, 0.45))):
        report(name, g, b)
