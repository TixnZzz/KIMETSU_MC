"""Offline 3D preview: player skin + 3D hair boxes (HairStyles) with the strand tile.

Ray-casts oriented cubes in model space (Minecraft ModelPart conventions:
y down, -z front, +x = wearer's left, rotation Rz*Ry*Rx). Every cube uses
Minecraft box UV, so the skin and the hair tile map exactly as in game.

usage: preview3d.py skin.png slim|classic boxes.json male|female STYLE_NAME hair.png \
           --hair "#2a2430" [--tip "#e0602a"] --out preview.png
"""
import argparse
import json
import math

import numpy as np
from PIL import Image, ImageDraw


def rot(rx, ry, rz):
    cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Rz @ Ry @ Rx


class Cube:
    """Box (x0,y0,z0,w,h,d) in a part frame (pivot p, rotation R); tex(u,v)->rgba arrays."""

    def __init__(self, x0, y0, z0, w, h, d, tex, tu, tv, p=(0, 0, 0), R=np.eye(3), grow=0.0, wrap=False):
        self.lo = np.array([x0 - grow, y0 - grow, z0 - grow], float)
        self.hi = np.array([x0 + w + grow, y0 + h + grow, z0 + d + grow], float)
        self.size = (w, h, d)
        self.tex, self.tu, self.tv = tex, tu, tv
        self.p, self.R, self.wrap = np.array(p, float), R, wrap

    def faces(self):
        w, h, d = self.size
        u, v = self.tu, self.tv
        # name, axis, side(0=lo,1=hi), atlas origin, size(fw,fh), (u-axis, flip), (v-axis, flip)
        return [
            # top/bottom: row 0 is the back edge (+z), as in the skin layout
            ("up", 1, 0, (u + d, v), (w, d), (0, False), (2, True)),
            ("down", 1, 1, (u + d + w, v), (w, d), (0, False), (2, True)),
            ("north", 2, 0, (u + d, v + d), (w, h), (0, False), (1, False)),
            ("south", 2, 1, (u + 2 * d + w, v + d), (w, h), (0, True), (1, False)),
            ("west", 0, 0, (u, v + d), (d, h), (2, True), (1, False)),
            ("east", 0, 1, (u + d + w, v + d), (d, h), (2, False), (1, False)),
        ]


def render(cubes, yaw, pitch, W=300, H=420, scale=9.0, center=(0, 6, 0), light=True):
    yaw, pitch = math.radians(yaw), math.radians(pitch)
    # camera in model space: looks along +z (from the front, which is -z) when yaw=0
    fwd = np.array([math.sin(yaw) * math.cos(pitch), math.sin(pitch), math.cos(yaw) * math.cos(pitch)])
    right = np.array([math.cos(yaw), 0, -math.sin(yaw)])
    down = np.cross(fwd, right)              # screen-down in model space (model y is down)
    xs = (np.arange(W) + 0.5 - W / 2) / scale
    ys = (np.arange(H) + 0.5 - H / 2) / scale
    gx, gy = np.meshgrid(xs, ys)
    origins = np.array(center) + gx[..., None] * right + gy[..., None] * down - fwd * 100
    lightdir = np.array([-0.45, -0.8, -0.55])  # toward the light: front, up, viewer-left; lightdir /= np.linalg.norm(lightdir)
    depths, colours = [], []
    for c in cubes:
        Rt = c.R.T
        o = (origins - c.p) @ Rt.T
        dvec = Rt @ fwd
        for name, ax, side, (fu, fv), (fw, fh), (ua, uflip), (va, vflip) in c.faces():
            if abs(dvec[ax]) < 1e-9:
                continue
            plane = c.hi[ax] if side else c.lo[ax]
            t = (plane - o[..., ax]) / dvec[ax]
            pt = o + t[..., None] * dvec
            ok = np.all((pt >= c.lo - 1e-6) & (pt <= c.hi + 1e-6), axis=-1)
            if not ok.any():
                continue
            uu = (pt[..., ua] - c.lo[ua]) / (c.hi[ua] - c.lo[ua])
            vv = (pt[..., va] - c.lo[va]) / (c.hi[va] - c.lo[va])
            if uflip:
                uu = 1 - uu
            if vflip:
                vv = 1 - vv
            px = np.clip(np.floor(uu * fw).astype(int), 0, max(0, int(math.ceil(fw)) - 1)) + int(fu)
            py = np.clip(np.floor(vv * fh).astype(int), 0, max(0, int(math.ceil(fh)) - 1)) + int(fv)
            tex = c.tex
            if c.wrap:
                px %= tex.shape[1]
                py %= tex.shape[0]
            else:
                px = np.clip(px, 0, tex.shape[1] - 1)
                py = np.clip(py, 0, tex.shape[0] - 1)
            s = tex[py, px].astype(float)
            s[..., 3] = np.where(ok, s[..., 3], 0)
            if light:
                n = np.zeros(3); n[ax] = 1 if side else -1
                n = c.R @ n
                k = 0.72 + 0.38 * max(0.0, float(n @ lightdir)) - (0.08 if n[1] > 0.5 else 0)
                s[..., :3] = np.minimum(255, s[..., :3] * k)
            depths.append(np.where(ok, t, np.inf))
            colours.append(s)
    out = np.empty((H, W, 3)); out[:] = (236, 230, 216)
    if depths:
        D = np.stack(depths); C = np.stack(colours)
        order = np.argsort(-D, axis=0)       # far to near
        rr, cc = np.indices((H, W))
        for k in order:
            px = C[k, rr, cc]
            a = px[..., 3:4] / 255
            out = px[..., :3] * a + out * (1 - a)
    return Image.fromarray(out.astype(np.uint8))


def recolour(tile, rgb):
    t = tile.astype(float)
    g = t[..., 0:1] / 128.0
    out = np.empty_like(t)
    out[..., :3] = np.clip(np.array(rgb, float) * g, 0, 255)
    out[..., 3] = t[..., 3]
    return out


def hexrgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def player_cubes(skin, slim):
    a = 3 if slim else 4
    S = skin
    cubes = [
        Cube(-4, -8, -4, 8, 8, 8, S, 0, 0), Cube(-4, -8, -4, 8, 8, 8, S, 32, 0, grow=0.5),
        Cube(-4, 0, -2, 8, 12, 4, S, 16, 16), Cube(-4, 0, -2, 8, 12, 4, S, 16, 32, grow=0.25),
        Cube(-4 - a, 0, -2, a, 12, 4, S, 40, 16), Cube(-4 - a, 0, -2, a, 12, 4, S, 40, 32, grow=0.25),
        Cube(4, 0, -2, a, 12, 4, S, 32, 48), Cube(4, 0, -2, a, 12, 4, S, 48, 48, grow=0.25),
        Cube(-4, 12, -2, 4, 12, 4, S, 0, 16), Cube(-4, 12, -2, 4, 12, 4, S, 0, 32, grow=0.25),
        Cube(0, 12, -2, 4, 12, 4, S, 16, 48), Cube(0, 12, -2, 4, 12, 4, S, 0, 48, grow=0.25),
    ]
    return cubes


def hair_cubes(boxes, tiles):
    cubes = []
    for slot, px, py, pz, rx, ry, rz, x0, y0, z0, w, h, d in boxes:
        R = rot(math.radians(rx), math.radians(ry), math.radians(rz))
        cubes.append(Cube(x0, y0, z0, w, h, d, tiles[slot], 0, 0, p=(px, py, pz), R=R, wrap=True))
    return cubes


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("skin"); ap.add_argument("model"); ap.add_argument("boxes"); ap.add_argument("body")
    ap.add_argument("style"); ap.add_argument("tile")
    ap.add_argument("--hair", required=True); ap.add_argument("--tip"); ap.add_argument("--out", required=True)
    ap.add_argument("--title", default="")
    a = ap.parse_args()
    skin = np.asarray(Image.open(a.skin).convert("RGBA"))
    tile = np.asarray(Image.open(a.tile).convert("RGBA"))
    main_c = hexrgb(a.hair); tip = hexrgb(a.tip) if a.tip else main_c
    mix = lambda c, k: tuple(int(x * k) for x in c)
    light = tuple(int(x + (255 - x) * 0.3) for x in main_c)
    tiles = {"MAIN": recolour(tile, main_c), "DARK": recolour(tile, mix(main_c, 0.72)),
             "LIGHT": recolour(tile, light), "TIP": recolour(tile, tip), "TIP_DARK": recolour(tile, mix(tip, 0.72)),
             "ACCENT": recolour(tile, (200, 40, 58))}
    data = json.load(open(a.boxes))[a.body]
    style = next(s for s in data if s["name"] == a.style)
    cubes = player_cubes(skin, a.model == "slim") + hair_cubes(style["boxes"], tiles)
    views = [(0, 8, "front"), (-40, 14, "3/4"), (-90, 6, "side"), (150, 12, "back 3/4"), (180, 6, "back")]
    imgs = [render(cubes, y, p) for y, p, _ in views]
    sheet = Image.new("RGB", (300 * len(imgs), 460), (236, 230, 216))
    dr = ImageDraw.Draw(sheet)
    for i, (im, (_, _, label)) in enumerate(zip(imgs, views)):
        sheet.paste(im, (i * 300, 30))
        dr.text((i * 300 + 130, 440), label, fill=(60, 50, 40))
    dr.text((10, 8), a.title or a.style, fill=(30, 25, 20))
    sheet.save(a.out)


if __name__ == "__main__":
    main()
