#!/usr/bin/env python3
"""
Generate the NEROTREES mod logo (square), in the shared Neroland family style: a deep-space
starfield with two nebula glows and the family faceted hexagonal core-prism with a glowing centre
node + specular sparkle.

NeroTrees is the living trees mod, so the exhibit is an elder tree built from blocks: a warm trunk with glowing eyes and
the family core-prism as its heart, a crown in many colours, and roots that glow in the colour of the ore they reach,
running out over the family perspective grid. The wordmark and tagline are drawn in a built-in 5x7 pixel font (no system
font needed, so the output is identical on every OS). Renders supersampled, then downsamples.

Outputs:
  art/logo/nerotrees_logo.png       (1024x1024 master)
  art/logo/nerotrees_logo_400.png   (CurseForge-ready)
  common/src/main/resources/nerotrees_logo.png  (256x256 in-game mods-list icon)

Usage: python tools/gen_logo.py   (needs Pillow and numpy)
"""
SEED = 84
MOD = 'nerotrees'
NAME = 'NEROTREES'
TAG = 'THEY OPEN THEIR EYES'
ACCENT = (255, 179, 107)          # family colour #ffb36b (apricot)
ACCENT_BRIGHT = (255, 222, 178)
BRIGHT = (255, 250, 238)
NEBULA = (150, 74, 70)
STAR_TINT = (255, 232, 205)
TAG_COL = (255, 238, 215)
BARK = (164, 104, 74)
LEAVES = [(255, 179, 107), (255, 128, 118), (255, 110, 168), (190, 128, 255), (104, 190, 255), (92, 226, 178)]
ORES = [(96, 212, 232), (255, 205, 72), (255, 96, 96), (92, 236, 140), (190, 128, 255)]

import math, os, random, sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "art", "logo")
ICON = os.path.join(ROOT, "common", "src", "main", "resources")

FINAL = 1024
SS = 1 if "--gif" in sys.argv else 2          # the animation is only 400 px wide, so it needs no supersampling
R = FINAL * SS
rng = random.Random(SEED)

NERO_ALLOY = (38, 166, 154)     # family teal
STARSTEEL  = (140, 178, 208)    # family steel-blue
PLASMA     = (96, 212, 232)     # family cyan
FACET_COLS = [STARSTEEL, NERO_ALLOY, ACCENT, STARSTEEL, NERO_ALLOY, ACCENT]

# ---- 5x7 pixel font ------------------------------------------------------------------------------
GLYPHS = {
    'A': ["01110", "10001", "10001", "11111", "10001", "10001", "10001"],
    'B': ["11110", "10001", "10001", "11110", "10001", "10001", "11110"],
    'C': ["01111", "10000", "10000", "10000", "10000", "10000", "01111"],
    'D': ["11110", "10001", "10001", "10001", "10001", "10001", "11110"],
    'E': ["11111", "10000", "10000", "11110", "10000", "10000", "11111"],
    'G': ["01111", "10000", "10000", "10011", "10001", "10001", "01111"],
    'H': ["10001", "10001", "10001", "11111", "10001", "10001", "10001"],
    'I': ["11111", "00100", "00100", "00100", "00100", "00100", "11111"],
    'K': ["10001", "10010", "10100", "11000", "10100", "10010", "10001"],
    'L': ["10000", "10000", "10000", "10000", "10000", "10000", "11111"],
    'M': ["10001", "11011", "10101", "10101", "10001", "10001", "10001"],
    'N': ["10001", "11001", "10101", "10011", "10001", "10001", "10001"],
    'O': ["01110", "10001", "10001", "10001", "10001", "10001", "01110"],
    'P': ["11110", "10001", "10001", "11110", "10000", "10000", "10000"],
    'R': ["11110", "10001", "10001", "11110", "10100", "10010", "10001"],
    'S': ["01111", "10000", "10000", "01110", "00001", "00001", "11110"],
    'T': ["11111", "00100", "00100", "00100", "00100", "00100", "00100"],
    'X': ["10001", "10001", "01010", "00100", "01010", "10001", "10001"],
    'U': ["10001", "10001", "10001", "10001", "10001", "10001", "01110"],
    'Y': ["10001", "10001", "01010", "00100", "00100", "00100", "00100"],
    '·': ["00000", "00000", "00000", "00100", "00000", "00000", "00000"],
    ' ': ["00000"] * 7,
}



def text_cells(text, gap=1):
    """(col, row) of every lit pixel, and the text's width in pixel columns."""
    cells, x = [], 0
    for ch in text:
        g = GLYPHS[ch]
        for r, row in enumerate(g):
            for c, bit in enumerate(row):
                if bit == '1':
                    cells.append((x + c, r))
        x += len(g[0]) + gap
    return cells, x - gap


def sprite_cells(rows):
    return [(c, r) for r, row in enumerate(rows) for c, bit in enumerate(row) if bit == '1']


# ---- background ----------------------------------------------------------------------------------
def background():
    top = np.array([20, 24, 46], float)
    bot = np.array([34, 28, 48], float)
    yy = np.linspace(0, 1, R)[:, None, None]
    img = top[None, None, :] * (1 - yy) + bot[None, None, :] * yy
    img = np.repeat(img, R, axis=1)
    Y, X = np.mgrid[0:R, 0:R].astype(float)

    def glow(cx, cy, rad, color, strength):
        d = np.sqrt((X - cx) ** 2 + (Y - cy) ** 2)
        f = np.clip(1 - d / rad, 0, 1) ** 2 * strength
        for c in range(3):
            img[:, :, c] += color[c] * f

    glow(R * 0.22, R * 0.26, R * 0.55, (30, 130, 150), 0.6)   # family teal nebula
    glow(R * 0.80, R * 0.40, R * 0.55, NEBULA, 0.85)         # mod accent nebula
    glow(R * 0.5, R * 0.36, R * 0.40, (150, 90, 80), 0.45)    # glow behind the exhibit

    d = np.sqrt((X - R / 2) ** 2 + (Y - R / 2) ** 2) / (R * 0.72)
    vig = np.clip(1 - (d ** 2) * 0.45, 0.55, 1)
    img *= vig[:, :, None]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), "RGB").convert("RGBA")


def add_stars(base):
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for _ in range(380):
        x, y = rng.randint(0, R), rng.randint(0, int(R * 0.66))
        s = rng.choice([1, 1, 1, 2, 2, 3]) * SS
        b = rng.randint(120, 255)
        tint = rng.choice([(b, b, b), (b, 255, 255), STAR_TINT, (200, 200, 255)])
        d.rectangle([x, y, x + s, y + s], fill=tint + (rng.randint(120, 255),))  # square: pixel stars
    base.alpha_composite(layer.filter(ImageFilter.GaussianBlur(2 * SS)))
    base.alpha_composite(layer)
    return base


def soft(draw_fn, blur):
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(layer))
    return layer.filter(ImageFilter.GaussianBlur(blur))


def neon(base, draw_fn, blur=10):
    """A shape drawn three times: wide glow, tight glow, crisp core."""
    base.alpha_composite(soft(draw_fn, blur * SS))
    base.alpha_composite(soft(draw_fn, max(1, blur * SS // 4)))
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(layer))
    base.alpha_composite(layer)


def grid_floor(base, horizon):
    """A retro perspective grid from the horizon to the bottom edge, fading out with distance."""
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    vx = R / 2
    for i in range(-14, 15):
        x_bottom = vx + i * R * 0.11
        d.line([(vx + i * R * 0.012, horizon), (x_bottom, R)], fill=ACCENT + (120,), width=SS * 2)
    for k in range(1, 14):
        t = (k / 13) ** 2.1
        y = horizon + (R - horizon) * t
        d.line([(0, y), (R, y)], fill=ACCENT + (int(40 + 110 * t),), width=SS * 2)
    # fade toward the horizon
    mask = np.zeros((R, R), np.uint8)
    ys = np.arange(R)
    fade = np.clip((ys - horizon) / (R - horizon), 0, 1) ** 0.8
    mask[:] = (fade * 255).astype(np.uint8)[:, None]
    a = np.array(layer.split()[3]).astype(float) * (mask / 255.0)
    layer.putalpha(Image.fromarray(a.astype(np.uint8)))
    base.alpha_composite(layer.filter(ImageFilter.GaussianBlur(4 * SS)))
    base.alpha_composite(layer)
    # horizon glow line
    neon(base, lambda dr: dr.line([(0, horizon), (R, horizon)], fill=ACCENT_BRIGHT + (200,), width=SS * 2), 12)


# ---- the family core-prism ----------------------------------------------------------------------
def draw_core_prism(base, cx, cy, rad):
    base.alpha_composite(soft(
        lambda dr: dr.ellipse([cx - rad * 1.3, cy - rad * 1.3, cx + rad * 1.3, cy + rad * 1.3],
                              fill=ACCENT + (110,)), 20 * SS))
    hexpts = [(cx + math.cos(math.radians(60 * i - 90)) * rad,
               cy + math.sin(math.radians(60 * i - 90)) * rad) for i in range(6)]
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for i in range(6):
        shade = 0.58 + 0.42 * (i / 5.0)
        col = tuple(int(c * shade) for c in FACET_COLS[i])
        d.polygon([(cx, cy), hexpts[i], hexpts[(i + 1) % 6]], fill=col + (255,))
    ir = rad * 0.36
    d.ellipse([cx - ir, cy - ir, cx + ir, cy + ir], fill=ACCENT_BRIGHT + (255,))
    d.ellipse([cx - ir * 0.5, cy - ir * 0.5, cx + ir * 0.5, cy + ir * 0.5], fill=BRIGHT + (255,))
    for i in range(6):
        d.line([hexpts[i], hexpts[(i + 1) % 6]], fill=(230, 240, 250, 235), width=max(1, SS * 2))
        d.line([(cx, cy), hexpts[i]], fill=(220, 230, 240, 150), width=max(1, SS))
    base.alpha_composite(layer)
    sx, sy = cx - rad * 0.16, cy - rad * 0.46
    base.alpha_composite(soft(lambda dr: dr.ellipse([sx - 7 * SS, sy - 7 * SS, sx + 7 * SS, sy + 7 * SS],
                                                    fill=(255, 255, 255, 255)), 4 * SS))
    dd = ImageDraw.Draw(base)
    L = 13 * SS
    dd.line([sx - L, sy, sx + L, sy], fill=(255, 255, 255, 230), width=SS * 2)
    dd.line([sx, sy - L, sx, sy + L], fill=(255, 255, 255, 230), width=SS * 2)


def pixels(d, cells, ox, oy, px, fill, inset=0.12):
    g = px * inset
    for c, r in cells:
        x, y = ox + c * px, oy + r * px
        d.rectangle([x + g, y + g, x + px - g, y + px - g], fill=fill)


# ---- the exhibit ---------------------------------------------------------------------------------
# One block = U pixels. x to the right, y up, z towards the viewer; the camera looks a little from the right and above.
U = R * 0.0142
YAW, PITCH = math.radians(24), math.radians(17)
BASE_X, BASE_Y = R * 0.5, R * 0.628
FACES = [((0, 1, 0), 1.22), ((0, 0, 1), 1.0), ((1, 0, 0), 0.70)]


def cam(x, y, z):
    """World point to (screen x, screen y, nearness)."""
    x, z = x * math.cos(YAW) - z * math.sin(YAW), x * math.sin(YAW) + z * math.cos(YAW)
    return BASE_X + x * U, BASE_Y - (y * math.cos(PITCH) - z * math.sin(PITCH)) * U, z * math.cos(PITCH) + y * math.sin(PITCH)


def shade(col, f):
    return tuple(max(0, min(255, int(c * f))) for c in col)


def mix(a, b, t):
    return tuple(int(a[i] * (1 - t) + b[i] * t) for i in range(3))


def leaf_colour(x, y, noise):
    """The crown's colour: apricot in the middle, through pink and violet to blue and mint at the edges."""
    t = min(0.999, max(0.0, (math.hypot(x / 17.0, (y - 21) / 13.0) * 0.95 + noise)))
    f = t * (len(LEAVES) - 1)
    i = int(f)
    return mix(LEAVES[i], LEAVES[i + 1], f - i)


def build_tree():
    """Two block maps, {(x, y, z): colour}: the wood, and the crown."""
    wood, crown = {}, {}
    r = random.Random(SEED)
    for y in range(0, 20):
        half = 4.6 + (2.6 * (1 - y / 4) ** 2 if y < 4 else 0) + (0.8 if y > 16 else 0)
        for x in range(-8, 9):
            for z in range(-8, 9):
                if abs(x) ** 3 + abs(z) ** 3 <= half ** 3:
                    groove = 0.80 if (x + z * 2 + (y // 5)) % 4 == 0 else 1.0
                    wood[x, y, z] = shade(BARK, groove * r.uniform(0.93, 1.07))
    for sx in (-1, 1):                                    # an arm on each side that carries its own leaves
        for i in range(9):
            for dy in (0, 1):
                for dz in (0, 1):
                    wood[sx * (4 + i), 12 + i // 2 + dy, dz] = shade(BARK, r.uniform(0.9, 1.05))
    blobs = [(0, 25, 0, 12, 7.5, 9), (-10, 21, 1, 7.5, 5.2, 6), (10, 21, 1, 7.5, 5.2, 6), (0, 31, -1, 7, 4.5, 6),
             (-5, 21, 5, 5, 3, 3.5), (6, 21, 5, 5, 3, 3.5)]
    for bx, by, bz, rx, ry, rz in blobs:
        for x in range(int(bx - rx) - 1, int(bx + rx) + 2):
            for y in range(int(by - ry) - 1, int(by + ry) + 2):
                for z in range(int(bz - rz) - 1, int(bz + rz) + 2):
                    d = ((x - bx) / rx) ** 2 + ((y - by) / ry) ** 2 + ((z - bz) / rz) ** 2
                    if d <= 1 + r.uniform(-0.16, 0.05) and (x, y, z) not in crown:
                        crown[x, y, z] = leaf_colour(x, y, r.uniform(-0.09, 0.09))
    for _ in range(26):                                   # a few strands that hang down from the crown's edge
        x, z = r.choice([-1, 1]) * r.randint(8, 15), r.randint(-2, 5)
        low = min((y for (a, y, c) in crown if a == x and c == z), default=None)
        if low is not None:
            for k in range(1, r.randint(2, 5)):
                crown[x, low - k, z] = leaf_colour(x, low - k, 0.12)
    return wood, crown


WOOD, CROWN = build_tree()
FACE_Z = 5                                                # one block in front of the trunk


def draw_blocks(base, blocks, sway=0.0):
    """Every visible face of the blocks, far ones first; the crown leans by `sway` blocks at its top."""
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for (x, y, z), col in sorted(blocks.items(), key=lambda b: cam(*b[0])[2]):
        ox = sway * max(0.0, (y - 14) / 20) + (0.35 * sway * math.sin(x * 0.7 + z) if y < 20 else 0)
        for (i, j, k), f in FACES:
            if (x + i, y + j, z + k) in blocks:
                continue
            if j:
                q = [(0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)]
            elif k:
                q = [(0, 0, 1), (1, 0, 1), (1, 1, 1), (0, 1, 1)]
            else:
                q = [(1, 0, 0), (1, 0, 1), (1, 1, 1), (1, 1, 0)]
            poly = [cam(x + a - 0.5 + ox, y + b, z + c - 0.5)[:2] for a, b, c in q]
            d.polygon(poly, fill=shade(col, f) + (255,), outline=shade(col, f * 0.86) + (255,))
    base.alpha_composite(layer)


def face_rects(open_share):
    """The eyes and the smile as flat rectangles (x0, y0, x1, y1) on the front of the trunk."""
    mid, half = 11.6, max(0.18, 1.35 * open_share)
    eyes = [(-3.4, mid - half, -1.3, mid + half), (1.3, mid - half, 3.4, mid + half)]
    smile = [(-2.4, 8.3, -1.4, 9.1), (-1.4, 7.6, 1.4, 8.4), (1.4, 8.3, 2.4, 9.1)]
    return eyes, smile


def draw_face(base, open_share=1.0):
    eyes, smile = face_rects(open_share)
    z = FACE_Z - 0.45

    def quad(rect):
        x0, y0, x1, y1 = rect
        return [cam(x, y, z)[:2] for x, y in ((x0, y0), (x1, y0), (x1, y1), (x0, y1))]

    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for x0, _, x1, _ in eyes:                             # the dark sockets the light shines out of
        d.polygon(quad((x0 - 0.5, 9.8, x1 + 0.5, 13.4)), fill=(74, 38, 34, 255))
    base.alpha_composite(layer)
    neon(base, lambda dr: [dr.polygon(quad(e), fill=(255, 240, 170, 255)) for e in eyes + smile], 12)


def root_paths():
    """Five roots over the ground, each a jagged line that ends in a block of ore."""
    ends = [(-0.40, 0.675), (-0.22, 0.700), (0.02, 0.705), (0.24, 0.698), (0.41, 0.672)]
    paths = []
    r = random.Random(7)
    for (ex, ey), col in zip(ends, ORES):
        sx, sy = R * (0.5 + ex * 0.17), R * 0.632
        pts = [(sx, sy)]
        for i in range(1, 7):
            t = i / 6
            wob = 0 if i == 6 else r.uniform(-1, 1) * R * 0.007
            pts.append((sx + (R * (0.5 + ex) - sx) * t, sy + (R * ey - sy) * t ** 1.3 + wob))
        paths.append((pts, col))
    return paths


ROOTS = root_paths()


def draw_roots(base, pulse=None):
    """The roots, and with `pulse` (0 to 1) a light that runs along each one from the ore to the trunk."""
    for pts, col in ROOTS:
        d = ImageDraw.Draw(base)
        for i in range(len(pts) - 1):
            d.line(pts[i:i + 2], fill=shade(BARK, 0.8) + (255,), width=int(U * (1.25 - 0.14 * i)))
        neon(base, lambda dr: dr.line(pts, fill=col + (235,), width=int(U * 0.34), joint="curve"), 8)
        if pulse is not None:
            f = (1 - pulse) * (len(pts) - 1)
            i = min(len(pts) - 2, int(f))
            x = pts[i][0] + (pts[i + 1][0] - pts[i][0]) * (f - i)
            y = pts[i][1] + (pts[i + 1][1] - pts[i][1]) * (f - i)
            rad = U * 0.55
            neon(base, lambda dr: dr.ellipse([x - rad, y - rad, x + rad, y + rad], fill=(255, 255, 255, 255)), 6)
        ore_block(base, pts[-1][0], pts[-1][1], col)


def ore_block(base, x, y, col):
    s = U * 1.35
    top = [(x, y - s * 1.5), (x + s, y - s), (x, y - s * 0.5), (x - s, y - s)]
    left = [(x - s, y - s), (x, y - s * 0.5), (x, y + s * 0.6), (x - s, y + s * 0.1)]
    right = [(x + s, y - s), (x, y - s * 0.5), (x, y + s * 0.6), (x + s, y + s * 0.1)]
    base.alpha_composite(soft(lambda dr: dr.ellipse([x - s * 1.8, y - s * 2.2, x + s * 1.8, y + s * 1.4],
                                                    fill=col + (150,)), 10 * SS))
    d = ImageDraw.Draw(base)
    d.polygon(top, fill=mix(col, (255, 255, 255), 0.45) + (255,))
    d.polygon(left, fill=col + (255,))
    d.polygon(right, fill=shade(col, 0.68) + (255,))


FIREFLIES = [(rng.uniform(0.10, 0.90), rng.uniform(0.12, 0.60), rng.random()) for _ in range(26)]


def draw_fireflies(base, time=0.0):
    layer = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for i, (x, y, phase) in enumerate(FIREFLIES):
        light = 0.5 + 0.5 * math.sin(2 * math.pi * (time + phase))
        px, py = R * (x + 0.006 * math.sin(2 * math.pi * (time + phase * 3))), R * y
        s = (1.6 + light) * SS
        d.rectangle([px - s, py - s, px + s, py + s], fill=LEAVES[i % len(LEAVES)] + (int(90 + 165 * light),))
    base.alpha_composite(layer.filter(ImageFilter.GaussianBlur(5 * SS)))
    base.alpha_composite(layer)


def backdrop(base):
    """The glow behind the tree and the ground light under it."""
    cx = R / 2
    base.alpha_composite(soft(lambda dr: dr.ellipse([cx - R * 0.33, R * 0.05, cx + R * 0.33, R * 0.60],
                                                    fill=(235, 120, 130, 120)), 55 * SS))
    base.alpha_composite(soft(lambda dr: dr.ellipse([cx - R * 0.26, R * 0.59, cx + R * 0.26, R * 0.67],
                                                    fill=ACCENT + (130,)), 22 * SS))


def draw_tree(base, time=None):
    """The living tree: the still when `time` is None, otherwise its state at `time` (0 to 1) of the loop."""
    sway, opened, pulse = 0.0, 1.0, None
    if time is not None:
        sway = 0.9 * math.sin(2 * math.pi * time)
        opened = min(1.0, abs(time - 0.72) / 0.05)        # one blink a loop
        pulse = (time * 2) % 1.0
    draw_roots(base, pulse)
    draw_blocks(base, WOOD)
    draw_face(base, opened)
    hx, hy, _ = cam(0, 4.2, FACE_Z)
    draw_core_prism(base, hx, hy, int(U * (2.1 + (0.12 * math.sin(4 * math.pi * time) if time is not None else 0))))
    draw_blocks(base, CROWN, sway)
    draw_fireflies(base, time or 0.0)


# ---- pixel wordmark -----------------------------------------------------------------------------
def pixel_text(base, text, cy, max_w, px_max, face_top, face_bot, glow, extrude=0.0, gap=1):
    cells, cols = text_cells(text, gap)
    px = min(px_max, max_w / cols)
    w = cols * px
    ox, oy = (R - w) / 2, cy - 7 * px / 2
    # glow
    gl = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    pixels(ImageDraw.Draw(gl), cells, ox, oy, px, glow + (255,), inset=0.0)
    base.alpha_composite(gl.filter(ImageFilter.GaussianBlur(px * 1.1)))
    # extrusion (retro 3-D drop)
    if extrude > 0:
        ex = Image.new("RGBA", (R, R), (0, 0, 0, 0))
        ed = ImageDraw.Draw(ex)
        steps = int(px * extrude)
        for k in range(steps, 0, -SS):
            shade = 0.25 + 0.35 * (1 - k / steps)
            pixels(ed, cells, ox + k * 0.55, oy + k, px, tuple(int(c * shade) for c in ACCENT) + (255,), 0.0)
        base.alpha_composite(ex)
    # face: vertical gradient, each pixel a bevelled block
    face = Image.new("RGBA", (R, R), (0, 0, 0, 0))
    fd = ImageDraw.Draw(face)
    for c, r in cells:
        t = r / 6.0
        col = tuple(int(face_top[i] * (1 - t) + face_bot[i] * t) for i in range(3))
        x, y = ox + c * px, oy + r * px
        g = px * 0.06
        fd.rectangle([x + g, y + g, x + px - g, y + px - g], fill=col + (255,))
        hi = tuple(min(255, int(v + (255 - v) * 0.55)) for v in col)
        fd.rectangle([x + g, y + g, x + px - g, y + g + px * 0.18], fill=hi + (255,))
        lo = tuple(int(v * 0.72) for v in col)
        fd.rectangle([x + g, y + px - g - px * 0.14, x + px - g, y + px - g], fill=lo + (255,))
    base.alpha_composite(face)
    return oy + 7 * px


def main():
    os.makedirs(OUT, exist_ok=True)
    os.makedirs(ICON, exist_ok=True)
    img = render_base()

    final = img.convert("RGB").resize((FINAL, FINAL), Image.LANCZOS)
    p1 = os.path.join(OUT, MOD + "_logo.png")
    p2 = os.path.join(OUT, MOD + "_logo_400.png")
    p3 = os.path.join(ICON, MOD + "_logo.png")
    final.save(p1)
    final.resize((400, 400), Image.LANCZOS).save(p2)
    final.resize((256, 256), Image.LANCZOS).save(p3)
    for p in (p1, p2, p3):
        print("wrote", os.path.relpath(p, ROOT))




def words(img):
    # dark band behind the wordmark so it reads over the grid
    img.alpha_composite(soft(lambda dr: dr.rectangle([0, R * 0.715, R, R * 0.935], fill=(14, 10, 20, 190)), 20 * SS))
    pixel_text(img, NAME, R * 0.785, R * 0.90, R * 0.0165, BRIGHT, ACCENT, ACCENT, extrude=0.55)
    pixel_text(img, TAG, R * 0.900, R * 0.72, R * 0.0072, TAG_COL, TAG_COL, ACCENT)


def render_base(tree=True):
    """The whole logo at render size, or only the scene behind the tree (the animation adds the rest per frame)."""
    img = background()
    img = add_stars(img)
    grid_floor(img, R * 0.60)
    backdrop(img)
    if tree:
        draw_tree(img)
        words(img)
    return img


FRAMES = 40
SCENE = None                     # the backdrop, drawn once in each worker


def animation_frame(index):
    """One frame of the loop, at the size of the GIF."""
    global SCENE
    if SCENE is None:
        SCENE = render_base(tree=False)
    frame = SCENE.copy()
    draw_tree(frame, index / FRAMES)
    words(frame)
    return frame.convert("RGB").resize((400, 400), Image.LANCZOS)


def shared_palette(frame):
    """One set of 256 colours for all frames, with the small ore blocks and eyes counted more than the dark sky."""
    w, h = frame.size
    ores = frame.crop((0, int(h * 0.63), w, int(h * 0.72))).resize((w, h // 2), Image.NEAREST)
    face = frame.crop((int(w * 0.38), int(h * 0.44), int(w * 0.60), int(h * 0.64))).resize((w, h // 4), Image.NEAREST)
    sample = Image.new("RGB", (w, h + h // 2 + h // 4))
    sample.paste(frame, (0, 0))
    sample.paste(ores, (0, h))
    sample.paste(face, (0, h + h // 2))
    return sample.quantize(256, Image.Quantize.MEDIANCUT)


def generate_gif(source=None, output=None):
    """The animated logo: the crown sways, light runs up the roots and the tree blinks, on a loop.

    With a source PNG (used by the tests), an apricot firefly crosses that image instead."""
    output = output or os.path.join(OUT, "nerotrees_logo.gif")
    frames = []
    if source is None:
        with ProcessPoolExecutor(min(4, os.cpu_count() or 1)) as pool:
            frames = list(pool.map(animation_frame, range(FRAMES), chunksize=5))
        palette = shared_palette(frames[0])
        frames = [frame.quantize(palette=palette, dither=Image.Dither.FLOYDSTEINBERG) for frame in frames]
    else:
        with Image.open(source) as image:
            logo = image.convert("RGB")
        logo.thumbnail((400, 400), Image.Resampling.LANCZOS)
        w, h = logo.size
        for index in range(FRAMES):
            image = logo.convert("RGBA")
            d = ImageDraw.Draw(image)
            x, y, sz = w * index / FRAMES, h * 0.5, max(1, w // 40)
            d.rectangle([x - sz, y - sz, x + sz, y + sz], fill=ACCENT + (255,))
            frames.append(image.convert("RGB"))
    frames[0].save(output, save_all=True, append_images=frames[1:], duration=80, loop=0, optimize=True)
    return output


if __name__ == "__main__":
    import argparse
    parser = argparse.ArgumentParser(description="Generate the logo or animate its existing master PNG.")
    parser.add_argument("--gif", action="store_true", help="generate the animated logo")
    args = parser.parse_args()
    if args.gif:
        print("wrote", os.path.relpath(generate_gif(), ROOT))
    else:
        main()
