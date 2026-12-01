#!/usr/bin/env python3
"""Draws contact sheets of the combat animations using the mod's own animation code.

Requires a JDK, Pillow, and a Gson jar. From the project root:
    python3 tools/preview/render_preview.py --gson path/to/gson.jar --out preview.png left_punch right_punch
"""
import argparse
import math
import os
import subprocess
import tempfile

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
SRC = os.path.join(ROOT, "src", "main", "java")
ANIMS = os.path.join(ROOT, "src", "main", "resources", "assets", "pixyhandcombat", "animations")

# name, min corner, max corner, colour (model space, y down)
PARTS = [
    ("head", (-4, -8, -4), (4, 0, 4), (232, 190, 160)),
    ("body", (-4, 0, -2), (4, 12, 2), (122, 92, 190)),
    ("right_arm", (-3, -2, -2), (1, 10, 2), (225, 90, 90)),
    ("left_arm", (-1, -2, -2), (3, 10, 2), (80, 150, 230)),
    ("right_leg", (-2, 0, -2), (2, 12, 2), (150, 60, 70)),
    ("left_leg", (-2, 0, -2), (2, 12, 2), (50, 80, 150)),
]
FACES = [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]


def rx(v, a):
    x, y, z = v
    return (x, y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a))


def ry(v, a):
    x, y, z = v
    return (x * math.cos(a) + z * math.sin(a), y, -x * math.sin(a) + z * math.cos(a))


def rz(v, a):
    x, y, z = v
    return (x * math.cos(a) - y * math.sin(a), x * math.sin(a) + y * math.cos(a), z)


def draw_figure(draw, cx, cy, scale, parts, root, view_yaw, view_pitch):
    quads = []
    rpx, rpy, rpz, rpitch, ryaw, rroll = root
    pivot = 14.4
    for (name, lo, hi, colour), (ox, oy, oz, pitch, yaw, roll) in zip(PARTS, parts):
        corners = []
        for x in (lo[0], hi[0]):
            for y in (lo[1], hi[1]):
                for z in (lo[2], hi[2]):
                    v = rz(ry(rx((x, y, z), pitch), yaw), roll)
                    # model space -> upright render space (matches the renderer's -1,-1,1 flip)
                    p = (-(v[0] + ox), 24 - (v[1] + oy), v[2] + oz)
                    p = (p[0], p[1] - pivot, p[2])
                    p = ry(rx(rz(p, math.radians(rroll)), math.radians(-rpitch)), math.radians(ryaw))
                    p = (p[0] + rpx, p[1] + pivot + rpy, p[2] - rpz)
                    p = rx(ry((p[0], p[1] - 14, p[2]), view_yaw), view_pitch)
                    corners.append(p)
        for index, face in enumerate(FACES):
            pts = [corners[i] for i in face]
            a = tuple(pts[1][i] - pts[0][i] for i in range(3))
            b = tuple(pts[2][i] - pts[0][i] for i in range(3))
            n = (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
            length = math.sqrt(sum(c * c for c in n)) or 1
            light = 0.62 + 0.38 * abs((n[0] * 0.3 + n[1] * 0.8 + n[2] * 0.5) / length)
            shade = tuple(min(255, int(c * light)) for c in colour)
            if name == "head" and index == 4:  # the face
                shade = (250, 240, 90)
            depth = sum(p[2] for p in pts) / 4
            screen = [(cx - p[0] * scale, cy - p[1] * scale) for p in pts]
            quads.append((depth, screen, shade))
    # The camera sits on the character's front side (negative z), so draw far (large z) first.
    for _, screen, shade in sorted(quads, key=lambda q: -q[0]):
        draw.polygon(screen, fill=shade, outline=(20, 18, 30))


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--gson", required=True)
    ap.add_argument("--out", default="preview.png")
    ap.add_argument("--frames", type=int, default=7)
    ap.add_argument("--view", type=float, default=55, help="camera yaw in degrees (0 front, 90 side)")
    ap.add_argument("names", nargs="*")
    args = ap.parse_args()
    names = args.names or sorted(f[:-5] for f in os.listdir(ANIMS) if f.endswith(".json"))

    with tempfile.TemporaryDirectory() as classes:
        sources = [os.path.join(SRC, "com", "pixygaming", "handcombat", "animation", f)
                   for f in os.listdir(os.path.join(SRC, "com", "pixygaming", "handcombat", "animation"))
                   if f != "AnimationIds.java"]
        sources.append(os.path.join(os.path.dirname(os.path.abspath(__file__)), "PosePreview.java"))
        subprocess.run(["javac", "-nowarn", "-d", classes, "-cp", args.gson] + sources, check=True)
        result = subprocess.run(["java", "-cp", classes + os.pathsep + args.gson, "PosePreview", ANIMS,
                                 str(args.frames)] + names, check=True, capture_output=True, text=True)

    cell_w, cell_h, label_w = 150, 170, 150
    image = Image.new("RGB", (label_w + cell_w * args.frames, cell_h * len(names)), (30, 27, 44))
    draw = ImageDraw.Draw(image)
    font = ImageFont.load_default()
    counters = {}
    for line in result.stdout.splitlines():
        fields = line.split()
        name, t = fields[0], fields[1]
        row = names.index(name)
        col = counters.get(name, 0)
        counters[name] = col + 1
        values = [tuple(float(v) for v in f.split(",")) for f in fields[2:]]
        x0, y0 = label_w + col * cell_w, row * cell_h
        draw.line([(x0 + 10, y0 + 148), (x0 + cell_w - 10, y0 + 148)], fill=(75, 70, 100))
        draw_figure(draw, x0 + cell_w / 2, y0 + 85, 3.3, values[:6], values[6],
                    math.radians(args.view), math.radians(-10))
        draw.text((x0 + 6, y0 + 156), "t=" + t, fill=(170, 165, 200), font=font)
        if col == 0:
            draw.text((10, y0 + 78), name, fill=(235, 230, 255), font=font)
            draw.line([(0, y0), (image.width, y0)], fill=(60, 55, 85))
    image.save(args.out)
    print("wrote", args.out)


if __name__ == "__main__":
    main()
