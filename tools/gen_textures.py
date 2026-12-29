#!/usr/bin/env python3
"""Paint every NeroTrees texture from ``tools/species.py``.

Needs Pillow. Deterministic: the same pixels on every run. Writes
``common/src/main/resources/assets/nerotrees/textures/{block,item,entity}/<name>.png``.

Usage, from the repo root:
    python3 tools/gen_textures.py            # write the textures
    python3 tools/gen_textures.py --check    # exit 1 if a file is missing, differs in pixels or is orphaned

Light comes from the top left everywhere. A colour is always a ramp of six steps, 0 the deepest shade and 5 the
highlight; shades lean towards violet and lights towards yellow, so nothing turns grey or black.

Hanging gifts (``block/<gift>.png`` and ``block/<gift>_unripe.png``) are skins for one small box, always in this layout,
with the width ``w`` and the height ``h`` from ``GIFTS``:

    side    0, 0 to w, h            top     8, 0 to 8 + w, w
    stem    0, 12 to 2, 16          bottom  8, 8 to 8 + w, 8 + w

``entity/face.png`` (64x64) holds the parts of a face. The grey parts are tinted: bark parts with the middle colour of
the bark, the iris with the colour of the sap.

    0, 0    16x16  eye socket               32, 0   16x16  iris (grey: sap)
    16, 0   16x16  eyeball                  48, 0   16x16  pupil and glint
    0, 16   32x16  upper lid (grey: bark)   32, 16  32x16  lower lid (grey: bark)
    0, 32   32x16  brow (grey: bark)        32, 32  32x16  nose and cheek (grey: bark)
    0, 48   32x16  mouth, friendly          32, 48  32x16  mouth, unhappy

Files that end in ``_glow`` hold only what shines, files that end in ``_tint`` only what takes a colour, in grey.
"""

import argparse
import colorsys
import math
import sys
from pathlib import Path

from PIL import Image

TOOLS = Path(__file__).resolve().parent
REPO = TOOLS.parent
sys.path.insert(0, str(TOOLS))

from neroland_style import finish, is_finished, save_block  # noqa: E402
from species import GUISES, SPECIES  # noqa: E402

NAMESPACE = "nerotrees"
TEXTURES = REPO / "common" / "src" / "main" / "resources" / "assets" / NAMESPACE / "textures"

BLOCK = {}
ITEM = {}
ENTITY = {}

# The box of each hanging gift: width and height in texels.
GIFTS = {
    "heartsap_bead": (6, 7), "geode_pod": (8, 8), "applebread": (7, 7), "honeycomb_pod": (7, 10), "sun_melon": (8, 8),
    "night_plum": (6, 7), "moon_cheese": (8, 5), "lantern_bud": (6, 8), "amber_bead": (5, 6), "burr": (7, 7),
    "thorn": (4, 10), "air_pod": (8, 8), "ember_nut": (6, 7), "frost_cone": (5, 11), "void_fruit": (7, 9),
    "crystal_chime": (4, 12),
}


# ---- colour ---------------------------------------------------------------------------------------------------

def rgb(code):
    return tuple(int(code[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, t):
    return tuple(int(round(p + (q - p) * t)) for p, q in zip(a, b))


def lean(colour, hue, far, light, rich):
    """The colour turned a little towards a hue, with its lightness and saturation changed."""
    h, s, v = colorsys.rgb_to_hsv(*(c / 255 for c in colour))
    way = ((hue / 360 - h + 0.5) % 1) - 0.5
    h = (h + way * far) % 1
    return tuple(int(round(c * 255)) for c in colorsys.hsv_to_rgb(h, min(1, s * rich), max(0, min(1, v * light))))


def ramp(code):
    """Six steps from one colour, which is step 3."""
    base = rgb(code) if isinstance(code, str) else code
    return [lean(base, 265, 0.20, 0.46, 1.25), lean(base, 265, 0.13, 0.66, 1.18), lean(base, 265, 0.06, 0.85, 1.08), base,
            mix(lean(base, 55, 0.08, 1.12, 0.92), (255, 255, 255), 0.16),
            mix(lean(base, 55, 0.14, 1.25, 0.72), (255, 255, 255), 0.45)]


def steps(dark, middle, light):
    """Six steps through three colours."""
    d, m, l = (rgb(c) if isinstance(c, str) else c for c in (dark, middle, light))
    return [lean(d, 265, 0.06, 0.78, 1.1), d, mix(d, m, 0.55), m, mix(m, l, 0.6), mix(l, (255, 255, 255), 0.18)]


GREY = [(70, 70, 70), (108, 108, 108), (148, 148, 148), (188, 188, 188), (224, 224, 224), (255, 255, 255)]
STONE = steps("#6E7686", "#A3ABB8", "#D6DBE2")
METAL = steps("#7C8798", "#B9C3D0", "#EEF3F8")
BRASS = steps("#A36A1E", "#E8B03C", "#FFE48A")
SAP = ramp("#FFB36B")
AMBER = steps("#D06A14", "#FFA62E", "#FFDC74")
OAK = steps(*SPECIES["heartoak"]["bark"])
PALE = steps(*SPECIES["heartoak"]["wood"])
SILVER = steps("#8C93AC", "#C3CADB", "#EEF1FA")
SILVER_WOOD = steps("#B9AEB8", "#DDD3D8", "#F6EFF0")
STEM = steps("#3E7A34", "#69B04A", "#A6DC6A")
WHITE = (255, 255, 255)


# ---- the canvas -----------------------------------------------------------------------------------------------

def dice(x, y, seed):
    """A fixed number from 0 to 1 for each place."""
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65535


class Tex:
    """A canvas of 16x16 unless told otherwise. A texel that is never painted stays clear."""

    def __init__(self, wide=16, high=16, wrap=False):
        self.w, self.h, self.wrap = wide, high, wrap
        self.px = {}

    def set(self, x, y, colour):
        if self.wrap:
            x, y = x % self.w, y % self.h
        if colour is not None and 0 <= x < self.w and 0 <= y < self.h:
            self.px[(x, y)] = tuple(colour)

    def get(self, x, y):
        if self.wrap:
            x, y = x % self.w, y % self.h
        return self.px.get((x, y))

    def rect(self, x1, y1, x2, y2, colour):
        """Fills x1..x2, y1..y2, both ends included."""
        for y in range(y1, y2 + 1):
            for x in range(x1, x2 + 1):
                self.set(x, y, colour)

    def plate(self, x1, y1, x2, y2, r, level=3):
        """A raised plate: lit along the top and left, in shade along the bottom and right."""
        self.rect(x1, y1, x2, y2, r[level])
        self.rect(x1, y2, x2, y2, r[max(0, level - 2)])
        self.rect(x2, y1, x2, y2, r[max(0, level - 1)])
        self.rect(x1, y1, x1, y2, r[min(5, level + 1)])
        self.rect(x1, y1, x2, y1, r[min(5, level + 2)])

    def draw(self, x0, y0, rows, colours):
        """Rows of text as pixels; a dot or a space is left as it is."""
        for y, row in enumerate(rows):
            for x, c in enumerate(row):
                if c not in ". ":
                    self.set(x0 + x, y0 + y, colours[c])

    def orb(self, cx, cy, rx, ry, r, square=2.0, rim=True, low=1):
        """A round body, lit from the top left, in clean steps with a dark rim below."""
        for y in range(self.h):
            for x in range(self.w):
                u, v = (x + 0.5 - cx) / rx, (y + 0.5 - cy) / ry
                d = abs(u) ** square + abs(v) ** square
                if d > 1:
                    continue
                light = -0.62 * u - 0.78 * v
                level = 3 + (1 if light > 0.28 else 0) - (1 if light < -0.22 else 0) - (1 if light < -0.62 else 0)
                if 0.45 < light < 0.86 and d < 0.62:
                    level = 5
                if rim and d > 0.72 and light < 0.1:
                    level -= 1
                self.set(x, y, r[max(low, level)])

    def rim(self, colour):
        """An outline round everything that is there, on clear texels only."""
        edge = [(x, y) for y in range(self.h) for x in range(self.w) if (x, y) not in self.px
                and any((x + a, y + b) in self.px for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))]
        for x, y in edge:
            self.set(x, y, colour)

    def paste(self, other, x0, y0):
        for (x, y), c in other.px.items():
            self.set(x0 + x, y0 + y, c)

    def image(self):
        img = Image.new("RGBA", (self.w, self.h), (0, 0, 0, 0))
        for (x, y), c in self.px.items():
            img.putpixel((x, y), c if len(c) == 4 else (*c, 255))
        return img


def key(r, letters="012345"):
    return dict(zip(letters, r))


def keys(main, other=None, third=None, **more):
    """0..5 are the first ramp, a..f the second, A..F the third."""
    k = key(main)
    if other:
        k.update(key(other, "abcdef"))
    if third:
        k.update(key(third, "ABCDEF"))
    k["*"] = WHITE
    k.update(more)
    return k


# ---- bark -----------------------------------------------------------------------------------------------------

# How the plates of a bark lie: columns, rows, how far they are pushed about, how wide the cracks are.
BARK = {
    "heartoak": (3, 2, 0.34, 1.0), "veinroot": (3, 3, 0.45, 0.8), "larder_tree": (3, 3, 0.25, 0.8),
    "lantern_willow": (4, 1, 0.30, 0.9), "strider_elm": (2, 4, 0.30, 0.7), "hollowheart": (2, 2, 0.30, 1.1),
    "thornguard": (4, 2, 0.40, 0.9), "airbloom": (1, 4, 0.2, 0.5), "emberpalm": (2, 4, 0.0, 0.9),
    "frostspire": (3, 2, 0.42, 0.35), "voidbloom": (4, 1, 0.45, 0.9), "chimewood": (4, 1, 0.12, 0.8),
}


def plates(r, how, seed, kind=0):
    """Bark as raised plates between cracks. It joins itself, and every other ``kind`` of it, on all four sides."""
    cols, rows, push, crack = how
    wide, high = 16 / cols, 16 / rows
    points = []
    for c in range(cols):
        for k in range(rows):
            x = (c + 0.5 + (dice(c, k, seed) - 0.5) * push * 2) * wide
            y = (k + 0.5 + (0.5 if c % 2 else 0) + (dice(c, k, seed + 1) - 0.5) * push) * high
            points.append((x, y, c * 7 + k))
    t = Tex(wrap=True)
    whose = {}
    for y in range(16):
        bend = round(math.sin((y / 16 + dice(0, 0, seed)) * 2 * math.pi) * push * 1.6)
        for x in range(16):
            best = []
            for px, py, n in points:
                dx = (x + 0.5 + bend - px + 8) % 16 - 8
                dy = (y + 0.5 - py + 8) % 16 - 8
                # Plates are long: the ends are rounded, the sides are straight.
                best.append((max(abs(dx) / wide, abs(dy) / high) + 0.35 * (abs(dx) / wide) * (abs(dy) / high), dx / wide, dy / high, n))
            best.sort()
            d, u, v, n = best[0]
            gap = (best[1][0] - d) * min(wide, high)
            if gap < crack * 0.55:
                level = 0 if v > 0.1 or u > 0.2 else 1
            else:
                light = -u * 1.1 - v * 0.8
                level = 3 + (1 if light > 0.22 else 0) - (1 if light < -0.30 else 0)
                if light > 0.5 and gap < crack + 1.2:
                    level = 5
                # One short groove in every second plate.
                if n % 2 and abs(u + 0.06) < 0.5 / wide and abs(v) < 0.22:
                    level = 1
            whose[x, y] = (n, level)
    # A plate that reaches no side may be lighter or darker than it is in the other kinds.
    border = {n for (x, y), (n, level) in whose.items() if x in (0, 15) or y in (0, 15)}
    for (x, y), (n, level) in whose.items():
        other = 0 if n in border or level < 2 or kind == 0 else (1 if (n + kind) % 2 else -1)
        t.set(x, y, r[max(1, min(5, level + other))] if other else r[level])
    return t


class Moved:
    """Draws on a picture that is pushed along; what leaves it on one side comes in on the other."""

    def __init__(self, t, dx, dy):
        self.t, self.dx, self.dy = t, dx, dy

    def set(self, x, y, colour):
        self.t.set(x + self.dx, y + self.dy, colour)

    def rect(self, x1, y1, x2, y2, colour):
        self.t.rect(x1 + self.dx, y1 + self.dy, x2 + self.dx, y2 + self.dy, colour)

    def draw(self, x, y, rows, colours):
        self.t.draw(x + self.dx, y + self.dy, rows, colours)


# Every bark has so many pictures, or a tall trunk would show the same marks over and over. They join each other.
BARKS = 3


def log(name, kind=0):
    s = SPECIES[name]
    r = steps(*s["bark"])
    sap = ramp(s["sap"])
    picture = plates(r, BARK[name], sum(map(ord, name)), kind)
    t = Moved(picture, *((0, 0), (5, 7), (11, 3))[kind])
    if kind == 2 and name not in ("airbloom", "emberpalm"):
        # No marks at all but one knot, where a branch has been.
        glows = name in ("veinroot", "lantern_willow", "frostspire", "voidbloom", "chimewood")
        picture.draw(6, 5, [".55..", "5441.", "42a31", "4aa31", "43321", ".211."], dict(keys(r), a=sap[4] if glows else r[0]))
        return picture
    if name == "veinroot":
        # Fine veins of metal in the stone-like bark.
        for x, y, l in ((3, 1, 3), (3, 2, 4), (4, 3, 5), (4, 4, 3), (5, 5, 2), (11, 8, 3), (11, 9, 5), (10, 10, 4), (10, 11, 3), (9, 12, 2)):
            t.set(x, y, sap[l])
    elif name == "larder_tree":
        for x, y in ((2, 3), (9, 6), (5, 11), (12, 14)):
            t.rect(x, y, x + 2, y, r[5])
            t.rect(x, y + 1, x + 2, y + 1, r[1])
    elif name == "strider_elm":
        for x, y, w in ((1, 2, 4), (8, 5, 5), (3, 9, 4), (11, 12, 3)):
            t.rect(x, y, x + w, y, r[1])
            t.rect(x, y + 1, x + w, y + 1, r[5])
    elif name == "airbloom":
        for y in range(16):
            for x in range(16):
                band = math.sin(x / 16 * 2 * math.pi + 2) + 0.35 * math.sin(y / 16 * 2 * math.pi + x)
                picture.set(x, y, r[5 if band > 0.75 else 4 if band > -0.25 else 3 if band > -0.95 else 2])
        for x, y, w in ((2, 2, 3), (10, 5, 4), (4, 9, 2), (12, 12, 2), (7, 14, 3)):
            t.rect(x, y, x + w, y, r[1])
            t.rect(x + 1, y + 1, x + w - 1, y + 1, r[2])
        if kind != 1:
            t.draw(9, 9, [".33.", "3aa3", ".33."], {"3": r[2], "a": sap[4]})
    elif name == "emberpalm":
        # The scales of a palm, one row over the other, with the glow of the sap between them.
        t = picture
        for y in range(16):
            row = y // 4
            for x in range(16):
                u = (x + 4 * (row % 2)) % 8
                v = y % 4
                edge = [3, 4, 6, 8][v] / 2
                inside = abs(u - 3.5) <= edge + 0.5
                if v == 3 and abs(u - 3.5) > 2.6:
                    t.set(x, y, sap[3] if (x * 3 + row + kind * 2) % 5 else sap[4])
                elif not inside:
                    t.set(x, y, r[1])
                else:
                    t.set(x, y, r[5 if v == 0 and u < 4 else 4 if u < 3 else 3 if u < 6 else 2] if v < 3 else r[2 if u < 5 else 1])
    elif name == "frostspire":
        for x, y, n in ((1, 5, 4), (6, 12, 4), (11, 6, 4), (8, 2, 3)):
            for i in range(n):
                t.set(x + i, y - i, WHITE if i % 3 == 1 else r[5])
        for x, y in ((3, 10), (13, 1), (9, 8)):
            t.draw(x - 1, y - 1, [".5.", "5*5", ".5."], keys(r))
    elif name == "voidbloom":
        for x, y in ((3, 3), (10, 7), (6, 12), (14, 14)):
            t.set(x, y, sap[4])
            t.set(x, y + 1, sap[2])
        for i in range(5):
            t.set(12 + (i % 3 == 1), 1 + i, sap[3])
    elif name == "thornguard":
        for x, y in ((2, 2), (9, 5), (5, 10), (13, 12)):
            t.draw(x, y, ["5..", "f5.", "ed0", ".0."], keys(r, ramp("#E8505A")))
    elif name == "hollowheart":
        t.draw(9, 5, [".44.", "4115", "4015", ".33."], keys(r))
    elif name == "chimewood":
        for x, y in ((2, 4), (6, 12), (10, 2), (14, 9)):
            t.set(x, y, WHITE)
            t.set(x, y + 1, sap[4])
            t.set(x, y + 2, sap[3])
    elif name == "lantern_willow":
        for x, y in ((2, 6), (9, 13), (13, 3)):
            t.set(x, y, sap[4])
            t.set(x, y + 1, sap[2])
    return picture


def rings(bark, wood, core, middle=(7.6, 7.8), wave=0.35):
    """The cut end of a trunk: bark round pale rings, and a heart in the colour of the sap."""
    t = Tex()
    for y in range(16):
        for x in range(16):
            edge = min(x, y, 15 - x, 15 - y)
            if edge == 0:
                n = (x if y in (0, 15) else y)
                t.set(x, y, bark[4 if (x == 0 or y == 0) and n % 4 else 1 if n % 4 == 0 else 2])
                continue
            dx, dy = x + 0.5 - middle[0] - 0.4, y + 0.5 - middle[1] - 0.2
            d = 0.62 * max(abs(dx), abs(dy)) + 0.38 * math.hypot(dx, dy) * 1.05
            d += wave * math.sin(math.atan2(dy, dx) * 3 + 1)
            if edge == 1:
                t.set(x, y, bark[1] if x == 14 or y == 14 else bark[0])
            elif d < 1.2:
                t.set(x, y, core[5])
            elif d < 2.2:
                t.set(x, y, core[4 if dx + dy < 0 else 3])
            elif d < 3.0:
                t.set(x, y, core[2])
            else:
                pale = int((d - 3.0) / 0.95) % 2 == 0
                lit = dx + dy < 0
                t.set(x, y, wood[(5 if lit else 4) if pale else (3 if lit else 2)])
    # One crack from the heart to the bark.
    for x, y in ((10, 5), (11, 4), (12, 4), (13, 3)):
        t.set(x, y, wood[1])
    return t


def log_top(name):
    s = SPECIES[name]
    return rings(steps(*s["bark"]), steps(*s["wood"]), ramp(s["sap"]))


KNOT = ["..cdddc..",
        ".cdeeedc.",
        "cde***edb",
        "de**f**ed",
        "de*fff*ed",
        "de**f**ed",
        "cde***edb",
        ".cdeeedb.",
        "..cddcb.."]


def heart(name, glow):
    s = SPECIES[name]
    r = steps(*s["bark"])
    sap = ramp(s["sap"])
    t = Tex() if glow else log(name)
    if not glow:
        t.wrap = False
        t.orb(8, 8, 7.2, 7.2, r, rim=False)
        t.orb(8, 8, 5.6, 5.6, [r[0]] * 6, rim=False, low=0)
    # The glowing knot, and threads of sap that run up and down from it.
    body = {"b": sap[1], "c": sap[2], "d": sap[3], "e": sap[4], "*": sap[5], "f": mix(sap[5], WHITE, 0.6)}
    t.draw(3, 3, KNOT, body)
    for x, y, l in ((8, 2, 3), (9, 1, 3), (9, 0, 2), (7, 12, 3), (6, 13, 3), (6, 14, 2), (7, 15, 2), (2, 6, 3), (1, 5, 2), (13, 9, 3), (14, 10, 2)):
        t.set(x, y, sap[l])
    return t


# ---- leaves ---------------------------------------------------------------------------------------------------

# The leaf shapes of each species, and where they lie: x, y, shape, change of brightness. The last ones lie on top.
LEAVES = {
    "heartoak": ([
        [".44..", "4543.", ".3453", "3454.", ".4332", "..32."],
        ["..44.", ".3454", "3543.", ".4543", "2334.", ".23.."]],
        [(0, 1, 0, -1), (8, 0, 1, -1), (4, 8, 1, -1), (12, 9, 0, -1), (4, 3, 0, 0), (12, 4, 1, 0), (0, 11, 1, 0), (8, 11, 0, 0), (6, 7, 1, 0), (14, 14, 0, 0)]),
    "veinroot": ([
        ["..4..", ".454.", "45*43", ".433.", "..2.."],
        [".44.", "4*43", "3432", ".22."]],
        [(1, 0, 0, -1), (9, 1, 0, -1), (5, 9, 0, -1), (13, 10, 0, -1), (5, 4, 0, 0), (13, 5, 0, 0), (1, 8, 1, 0), (9, 12, 0, 0), (0, 13, 0, 0), (9, 7, 1, 0), (6, 0, 1, 0)]),
    "larder_tree": ([
        [".444.", "45543", "45433", "43332", ".322."],
        [".44.", "4543", "4332", ".22."]],
        [(0, 0, 0, -1), (8, 1, 0, -1), (3, 9, 0, -1), (11, 9, 0, -1), (4, 4, 0, 0), (12, 5, 0, 0), (0, 7, 1, 0), (7, 12, 0, 0), (14, 12, 0, 0), (9, 8, 1, 0), (5, 0, 1, 0)]),
    "lantern_willow": ([
        [".4", "45", "54", "43", "43", "32", "2."],
        ["4.", "54", "45", "34", "34", "23", ".2"]],
        [(1, 0, 0, -1), (6, 2, 1, -1), (11, 1, 0, -1), (15, 5, 1, -1), (3, 8, 0, -1), (8, 10, 1, -1), (13, 9, 0, -1),
         (3, 2, 1, 0), (8, 4, 0, 0), (13, 3, 1, 0), (1, 7, 1, 0), (6, 9, 0, 0), (11, 8, 1, 0), (15, 12, 0, 0), (4, 14, 0, 0), (10, 13, 0, 0)]),
    "strider_elm": ([
        ["..444.", ".45543", "454332", ".3322."],
        [".444..", "34554.", "233454", ".2233."]],
        [(0, 0, 0, -1), (8, 2, 1, -1), (3, 7, 1, -1), (11, 9, 0, -1), (5, 13, 0, -1), (4, 3, 0, 0), (12, 5, 1, 0), (0, 5, 1, 0), (7, 8, 0, 0), (1, 11, 0, 0), (13, 12, 1, 0), (9, 14, 1, 0)]),
    "hollowheart": ([
        [".44.44.", "4554543", "4543432", ".43332.", "..332..", "...2..."],
        [".4.4.", "45443", "34332", ".332.", "..2.."]],
        [(0, 0, 0, -1), (8, 2, 0, -1), (4, 8, 0, -1), (12, 10, 0, -1), (4, 4, 1, 0), (12, 6, 0, 0), (0, 10, 0, 0), (8, 12, 0, 0), (7, 0, 1, 0), (9, 7, 1, 0)]),
    "thornguard": ([
        ["..5..", "..4..", ".454.", ".453.", "44433", "34332", ".322."],
        [".5.", ".4.", "454", "443", "332"]],
        [(0, 0, 0, -1), (8, 1, 0, -1), (4, 8, 0, -1), (12, 9, 0, -1), (4, 3, 0, 0), (12, 4, 0, 0), (0, 9, 0, 0), (8, 11, 0, 0), (9, 6, 1, 0), (1, 5, 1, 0), (5, 13, 1, 0)]),
    "airbloom": ([
        [".454.", "45*54", "5*554", "45543", ".433."],
        [".5.", "5*4", ".4."]],
        [(0, 0, 0, -1), (8, 1, 0, -1), (4, 9, 0, -1), (12, 8, 0, -1), (4, 3, 0, 0), (12, 4, 0, 0), (0, 8, 0, 0), (8, 11, 0, 0), (9, 7, 1, 0), (1, 14, 1, 0), (14, 12, 0, 0), (6, 0, 1, 0)]),
    "emberpalm": ([
        ["......5", "5....54", ".5..54.", "..454..", "4433432", "..32..3", ".32....", "32....."],
        ["5......", "45....5", ".45..5.", "..454..", "2343344", "3..23..", "....23.", ".....23"]],
        [(0, 0, 0, -1), (8, 0, 1, -1), (0, 8, 1, -1), (8, 8, 0, -1), (4, 4, 0, 0), (12, 4, 1, 0), (4, 12, 1, 0), (12, 12, 0, 0)]),
    "frostspire": ([
        ["..5..", "4.5.4", ".454.", "55*55", ".454.", "4.5.4", "..4.."],
        [".5.", "5*5", ".4."]],
        [(0, 0, 0, -1), (8, 0, 0, -1), (4, 8, 0, -1), (12, 8, 0, -1), (4, 4, 0, 0), (12, 3, 0, 0), (0, 10, 0, 0), (8, 11, 0, 0), (1, 6, 1, 0), (9, 7, 1, 0), (13, 14, 1, 0), (6, 1, 1, 0)]),
    "voidbloom": ([
        ["..4..", ".454.", ".4*4.", "45*54", "34543", ".333.", "..2.."],
        [".44.", "4554", "3*53", "2332"]],
        [(0, 1, 0, -1), (8, 0, 0, -1), (4, 9, 0, -1), (12, 9, 0, -1), (4, 3, 0, 0), (12, 4, 0, 0), (0, 9, 1, 0), (8, 11, 0, 0), (9, 7, 1, 0), (0, 14, 1, 0)]),
    "chimewood": ([
        ["5...4", "545.44", ".45443", "..4433", ".3.322", "3...2."],
        ["..5..", ".554.", "55443", ".433.", "..3.."]],
        [(0, 0, 1, -1), (8, 1, 0, -1), (4, 9, 1, -1), (12, 9, 1, -1), (4, 3, 0, 0), (12, 5, 1, 0), (0, 8, 0, 0), (8, 11, 0, 0), (9, 7, 1, 0), (0, 4, 1, 0), (14, 13, 1, 0), (6, 0, 1, 0)]),
}


def leaves(name, tone, like=None):
    look = (GUISES if like else SPECIES)[name]
    r = ramp((look["tones"] + look.get("extra", []))[tone])
    # Light falls through leaves: their shade is softer than that of wood, or a whole crown looks dull from afar.
    r[:4] = [mix(r[0], r[2], 0.55), mix(r[1], r[3], 0.5), mix(r[2], r[3], 0.8), mix(r[3], r[4], 0.45)]
    shapes, places = LEAVES[like or name]
    t = Tex(wrap=True)
    level = {}
    for x0, y0, which, change in places:
        # Every other tone is the mirror of the one before, so that two tones side by side do not look copied.
        for y, row in enumerate(shapes[which]):
            for x, c in enumerate(row):
                if c == ".":
                    continue
                px = x0 + x
                here = 5 if c == "*" else int(c)
                level[(px % 16, (y0 + y) % 16)] = (max(1, here + change - (here > 3 and change < 0)), c == "*" and change == 0)
    for y in range(16):
        for x in range(16):
            got = level.get((x, y))
            if got:
                colour = mix(r[5], WHITE, 0.55) if got[1] else r[got[0]]
            elif (x, (y - 1) % 16) in level and ((x - 1) % 16, y) in level:
                colour = r[0]
            elif (x, (y - 1) % 16) in level:
                colour = r[1]
            else:
                continue
            t.set(15 - x if tone % 2 else x, y, colour)
    return t


# ---- strands --------------------------------------------------------------------------------------------------

def strand(name, end, tone=None):
    """Four cords that hang down. The upper picture joins itself above and below; the end has the tips."""
    s = SPECIES[name]
    tones = s["tones"]
    sap = ramp(s["sap"])
    wood = steps(*s["bark"])
    lights = ramp("#FFE9A8")
    t = Tex()
    # Each cord: x, colour, length of the end.
    if tone is None:
        pick = {"lantern_willow": (0, 2, 4, 5), "voidbloom": (2, 5, 4, 0), "chimewood": (4, 2, 6, 7), "emberpalm": (5, 3, 4, 6),
                "frostspire": (0, 1, 3, 5), "veinroot": (1, 3, 5, 4), "strider_elm": (0, 2, 4, 6)}.get(name, (1, 2, 3, 2))
    else:
        pick = (tone,) * 4
    cords = [(2, ramp(tones[pick[0] % len(tones)]), 11), (6, ramp(tones[pick[1] % len(tones)]), 15),
             (10, ramp(tones[pick[2] % len(tones)]), 9), (13, ramp(tones[pick[3] % len(tones)]), 13)]
    for n, (x, r, length) in enumerate(cords):
        for y in range(length if end else 16):
            at = (y + n * 3) % 8
            side = -1 if (y + n * 3) % 16 < 8 else 1
            if name == "lantern_willow":
                t.set(x, y, r[3])
                if at in (1, 2, 3):
                    t.set(x + side, y, r[5 if at == 1 else 4 if at == 2 else 2])
                if at == 6:
                    t.set(x, y, lights[4])
            elif name == "frostspire":
                near = length - y if end else 9
                t.set(x, y, r[5] if near > 2 else WHITE)
                if near > 3:
                    t.set(x + 1, y, r[3] if at % 4 else r[4])
                if near > 7 and n % 2 == 0:
                    t.set(x - 1, y, WHITE if at == 2 else r[4])
            elif name == "voidbloom":
                bend = (0, 0, 1, 1, 0, 0, -1, -1)[at]
                t.set(x + bend, y, r[4])
                t.set(x + bend, y + 1, r[3])
                if at in (3, 7):
                    t.set(x + bend, y, WHITE)
                    t.set(x + bend + side, y, sap[4])
            elif name == "chimewood":
                if at in (0, 1):
                    t.set(x, y, wood[4])
                else:
                    t.set(x, y, r[5 if at == 2 else 4])
                    t.set(x + 1, y, r[3 if at < 6 else 2])
                    if at == 3:
                        t.set(x, y, WHITE)
            elif name == "thornguard":
                t.set(x, y, wood[4 if at < 4 else 3])
                t.set(x + 1, y, wood[1])
                if at in (2, 3):
                    t.set(x + (2 if side > 0 else -1), y, r[5 if at == 2 else 3])
            elif name == "emberpalm":
                t.set(x, y, r[4])
                t.set(x + 1, y, r[2])
                if at in (1, 5):
                    t.set(x - 1, y, r[3])
                if at == 3:
                    t.set(x, y, sap[5])
            elif name == "veinroot":
                t.set(x, y, wood[4 if at % 4 < 2 else 2])
                if at in (4, 5, 6):
                    t.set(x, y, r[5 if at == 4 else 4])
                    t.set(x + 1, y, r[3 if at < 6 else 2])
            elif name == "airbloom":
                t.set(x, y, STEM[4])
                if at in (2, 3, 4):
                    t.set(x + (at == 3), y, WHITE if at == 2 else r[5])
                    t.set(x - (at == 3), y, r[4])
                    if at == 3:
                        t.set(x, y, sap[3])
            elif name == "strider_elm":
                # Thin twigs with round coins of leaves.
                t.set(x, y, wood[3 if at % 4 else 2])
                if at in (1, 2, 3):
                    for i, c in enumerate(((None, 5, None), (5, 4, 3), (None, 2, None))[at - 1]):
                        if c is not None and 0 <= x + side + i - 1 < 16:
                            t.set(x + side + i - 1, y, r[c])
            elif name == "hollowheart":
                # Ivy: leaves on both sides, and now and then a drop of amber.
                t.set(x, y, STEM[2])
                if at in (1, 2, 5, 6):
                    t.set(x + 1 if at < 4 else x - 1, y, r[5 if at in (1, 5) else 3])
                if at in (2, 6):
                    t.set(x + 2 if at < 4 else x - 2, y, r[4])
                if at == 7 and side > 0:
                    t.set(x, y, AMBER[4])
            else:
                t.set(x, y, STEM[3])
                if at in (1, 2, 3):
                    t.set(x + side, y, r[5 if at == 1 else 4 if at == 2 else 2])
                    if at == 2:
                        t.set(x + side * 2, y, r[3])
                if at == 6 and name in ("larder_tree", "heartoak"):
                    t.set(x, y, ramp("#F2564E")[4] if name == "larder_tree" else sap[4])
        if end and name == "lantern_willow":
            t.rect(x - 1, length - 3, x + 1, length - 1, lights[3])
            t.rect(x - 1, length - 3, x, length - 2, lights[5])
            t.set(x, length, lights[4])
            t.set(x, length - 4, lights[4])
        elif end and name == "voidbloom":
            t.draw(x - 1, length - 3, [".4.", "4*4", "343", ".2."], keys(sap))
        elif end and name in ("chimewood", "airbloom", "larder_tree", "heartoak", "emberpalm", "veinroot", "hollowheart"):
            drop = {"chimewood": r, "airbloom": ramp("#FF9CCB"), "larder_tree": ramp("#F2564E"), "heartoak": sap,
                    "emberpalm": sap, "veinroot": r, "hollowheart": AMBER}[name]
            t.draw(x - 1, length - 3, [".4.", "543", "432", ".2."], keys(drop))
        elif end:
            t.set(x, length, r[4])
    return t


# ---- young plants and seeds -----------------------------------------------------------------------------------

SPROUT = {
    "heartoak": ["......44........", ".....4543.......", ".....4453..44...", "......443.4543..", ".......4..4433..", "...44..a..443...",
                 "..4543.a.a4.....", "..34453aa.......", "...3443a........", ".....4aa.44.....", ".......a4543....", ".......aa443....",
                 ".......a........", "......bac.......", "......bac.......", ".....bbacc......"],
    "veinroot": ["................", ".......4........", "......4*3.......", "......433...A...", "..D....3...A*B..", ".DEC...a...BBB..",
                 ".CDB...a....B...", "..B.a..a..aa....", ".....aaa.aa.....", ".......aaa......", "...4...ab.......", "..4*3..ab..4....",
                 "...3aaaab.4*3...", ".......aba.3....", "......baac......", ".....bbaacc....."],
    "larder_tree": ["................", "......444.......", ".....45543......", ".....45433......", "..44..433..444..", ".4543..a..45543.",
                    ".4433..a..45433.", "..33a..a.a.332..", ".....a.aa.......", "..FE..aa........", ".FEDC..a..44....", ".EDDC..a.4543...",
                    "..CB.aaaa433....", ".......a........", "......bac.......", ".....bbacc......"],
    "lantern_willow": [".......aa.......", ".....aaaaaa.....", "...aa.a.a..aa...", "..4..a..a...4...", "..5.4...4.4.5...", "..4.5.a.5.5.4...",
                       ".4..4.a.4.4..4..", ".5.4..a..4.5.5..", ".4.5..a..5.4.4..", ".F.4..a..4.F.F..", "...F..a..F......", "......a.........",
                       "......ac........", "......ac........", "......acc.......", ".....baacc......"],
    "strider_elm": ["................", ".....FFFE.......", "...FFEEEEDD.....", "....CDDDDC......", ".......a........", ".444...a..4443..",
                    "45544..a.455432.", ".3332a.aa.332...", "......aa........", "..4443.a........", ".455432a........", "..322.aa........",
                    ".......a........", "......aaa.......", ".....a.a.a......", "....a..a..a....."],
    "hollowheart": ["................", ".....44.44......", "....4554543.....", "....4543432.....", ".....43332......", "......332.......",
                    ".44.4..a..4.44..", "45443.aa.45443..", "34332.a..34332..", ".332.aaa..332...", "..2.a.a..aa.....", "......aaa.......",
                    ".....baaac......", ".....baoac......", ".....baoac......", "....bbaaacc....."],
    "thornguard": ["................", ".......5........", "..5....4....5...", "..4...454...4...", ".454..453..454..", ".443.44433.443..",
                   ".332.34332.332..", "..a...322...a...", "..aa...a...aa...", "...aa..a.F.a....", ".....a.aa.a.....", "...F.aaaaa......",
                   "....a..a.F......", ".......aa.......", "......baac......", ".....bbaacc....."],
    "airbloom": ["................", "......454.......", ".....45*54......", ".....5*553......", "..5...433...55..", ".5*5...a...5*54.",
                 "..54...a...5543.", "...a...a..a.33..", "....a..a.a......", ".....a.aa.......", "...FE..a........", "..FEED.a.FE.....",
                 "...DC.aaaED.....", ".......a........", "......bac.......", ".....bbacc......"],
    "emberpalm": ["................", "...FF......FF...", "..FEEF.FF.FEEF..", ".EDDDEFEEFEDDDE.", ".D...DDEEDD...D.", "4..DD.DCCD.DD..4",
                  "4.D..4.aa.4..D.4", "3.4..4.aa.4..4.3", "..3..3.aa.3..3..", ".......ab.......", ".......ab.......", ".......ab.......",
                  "......aab.......", "......aab.......", ".....baabb......", "....bbaabbc....."],
    "frostspire": [".......*........", ".......E........", "......EFD.......", ".......D........", "......FFE.......", ".....FEEDD......",
                   ".......a........", ".....4454.......", "....455433......", "...4.3333.3.....", ".......a........", "....444554......",
                   "...45554333.....", "..*4.3333.3*....", ".......a........", "......baac......"],
    "voidbloom": ["...a.....a......", "...a.a..a..a....", "....aa..a.a.....", ".....aa.aa......", "......aaa.......", ".......a........",
                  ".......a........", "......4a4.......", "....FF4a443.....", "...FEE444433....", "..FEED45*433D...", "..EED.44433.DD..",
                  "..E.D.4.4.3..D..", "....C.*.3.*.....", "..*.............", "................"],
    "chimewood": ["......5.........", ".....554....B...", "..E.55443..BAA..", ".FED.433..BAAC..", "FEEDC.3....AC...", ".DDC..a....a....",
                  "..C...a...a.....", "...a..a..a......", "....a.a.a..E....", ".....aaa..FED...", "..4...a..FEDDC..", ".454..a.a.DDC...",
                  "45443aaa...C....", ".433..a.........", "......ac........", ".....baacc......"],
}


def sprout(name):
    s = SPECIES[name]
    tones = s["tones"]
    main = ramp(tones[min(1, len(tones) - 1)])
    def tone(i):
        return tones[min(i, len(tones) - 1)]
    other = {"veinroot": "#5CC8E8", "larder_tree": "#F2564E", "strider_elm": tones[-2], "thornguard": "#FF8A7A", "airbloom": "#FF9CCB",
             "emberpalm": tones[1 % len(tones)], "frostspire": tones[-1], "voidbloom": tone(2), "chimewood": tones[-3], "lantern_willow": "#FFE9A8"}.get(name)
    third = ramp(other) if other else None
    if name == "emberpalm":
        main = ramp(tones[-1])
    b = steps(*s["bark"])
    k = keys(main, None, third)
    k.update(a=b[4], b=b[3], c=b[2], o=ramp(s["sap"])[4])
    if name == "veinroot":
        k.update(key(ramp("#F0553E"), "ABGHIJ"))
        k.update(A=ramp("#F0553E")[4], B=ramp("#F0553E")[2])
    if name == "chimewood":
        k.update(A=ramp(tones[1 % len(tones)])[3], B=ramp(tones[1 % len(tones)])[5], C=ramp(tones[-3])[2])
    if name == "frostspire":
        k.update(key(ramp(tones[0])))
    t = Tex()
    t.draw(0, 0, SPROUT[name], k)
    return t


SEED = {
    # An acorn with a heart of sap.
    "heartoak": ["................", "........a.......", ".......ab.......", ".....eedcca.....", "....efedcdcb....", "...eedcdcdcba...",
                 "...dcdcdcbcba...", "...accbbbbbba...", "....0A5443210...", "....0454332.0...", "....04AAA320....", "....04AF A20....",
                 ".....034320.....", "......0320......", ".......00.......", "................"],
    # A nugget of stone, split open, with metals inside.
    "veinroot": ["................", "......0000......", "....00444300....", "...04554AB430...", "..0454ABFE320...", "..044ABEEB3320..",
                 "..034BEEDBCC20..", ".0343ABDBCFEC20.", ".033233BBCEEC20.", ".02332333CCC210.", "..022322332210..", "...0022222100...",
                 ".....0000000....", "................", "................", "................"],
    # A round fruit pip with a leaf and a drop of honey.
    "larder_tree": ["................", "........cd......", "......abdee.....", "......bcdc......", ".....00b0.......", "...0044430......",
                    "..045544330.....", "..0455443320....", "..0544333320....", "..0443333210....", "..034333210.....", "...0332210......",
                    "....00000.......", "................", "................", "................"],
    # A lantern bulb on a hook.
    "lantern_willow": ["................", ".....aaa........", "....a...b.......", "........bc......", ".......0bb0.....", "......0443 0....",
                       ".....045A4320...", ".....04AFA320...", ".....0AFFFA20...", ".....04AFA320...", ".....034A3210...", "......033210....",
                       ".......0210.....", "........00......", "........A.......", "........E......."],
    # A winged key that walks: two wings and a pair of rootlets.
    "strider_elm": ["................", "..000.....000...", ".05440...04450..", ".0543300034430..", "..04332bb23320..", "...0322cdb220...",
                    "....00bcedb0....", ".....abcddba....", ".....abcccba....", "......abbba.....", "......a.a.a.....", ".....aa.a..a....",
                    ".....a..aa..a...", "....aa...a..aa..", "................", "................"],
    # A walnut with a tiny lit door.
    "hollowheart": ["................", ".......bb.......", ".....000000.....", "....0454430.....", "...045433332 0..", "...0543303320...",
                    "..04543AA03320..", "..0443AFFA3320..", "..0433AFEA2320..", "..0333AFEA2210..", "...032AEEA210...", "...022ADDA110...",
                    "....00000000....", "................", "................", "................"],
    # A dark burr seed with thorns.
    "thornguard": [".......c........", "...c...d...c....", "....d.0b0.d.....", ".....044330.....", "....04543320....", "cd.0454AA3320.dc",
                   "...0443AFA320...", "..b0433AAA3210b.", "...0343 32210...", "cd.03333332 0.dc", "....033322 0....", ".....0222 0.....",
                   "....d.000.d.....", "...c...b...c....", ".......c........", "................"],
    # A tuft of down with a pearl.
    "airbloom": ["................", "..5...5...5.....", "...5..5..5......", ".5..4.5.4..5....", "..54.454.45.....", "....44*44.......",
                 ".555 4*4.555....", ".....444........", "......c.........", "......cb........", ".......cb.......", ".......0AA0.....",
                 "......0AFEB0....", "......0AEDB0....", ".......0BB0.....", "........00......"],
    # A coal-dark nut with fire in its cracks.
    "emberpalm": ["................", "........F.......", ".......FE.......", "......0EE0......", "....004ED3 0....", "...0454E43320...",
                  "...054EF433D20..", "..0454DE43DE20..", "..044334EFED20..", "..03433DE43320..", "..0D3FE433D210..", "...0DE333DD10...",
                  "....033322110...", ".....0000000....", "................", "................"],
    # A snow crystal.
    "frostspire": [".......*........", ".....5.5.5......", "......555.......", "..5....4....5...", "...55..4..55....", "..5.45 4 54.5...",
                   ".....44F44......", "*5544FF*FF4455*.", ".....44F44......", "..3.34.4.43.3...", "...33..4..33....", "..3....4....3...",
                   "......333.......", ".....3.3.3......", ".......5........", "................"],
    # A crescent round a star.
    "voidbloom": ["................", ".....0000.......", "...0045540..*...", "..045543 0......", "..0544 0...F....", ".04543 0..FEF...",
                  ".0443 0..FE*EF..", ".0443 0...FEF...", ".04433 0...F....", "..04333 0....00.", "..034333 000430.", "...03333334430..",
                  "....002333300...", "......00000.....", "..*.............", "................"],
    # Three crystals side by side in a wooden cup.
    "chimewood": ["......5.........", ".....554........", ".....554..F.....", "..E..5443FED....", ".FED.5443FED....", ".FED.5443FEDC...",
                  ".FEDC5443FEDC...", ".FEDC5433EDDC...", ".EEDC5433EDDC...", ".aEDC4433DDCa...", ".cdeedddccbba...", "..bcddccbbba....",
                  "...abccbba......", ".....aaaa.......", "................", "................"],
}


def seed(name):
    s = SPECIES[name]
    tones = s["tones"]
    sap = ramp(s["sap"])
    b = steps(*s["bark"])
    w = steps(*s["wood"])
    k = {
        "heartoak": keys(ramp("#E2A050"), b, sap), "veinroot": keys(b, None, sap), "larder_tree": keys(ramp("#FF9A3C"), STEM),
        "lantern_willow": keys(ramp(tones[1 % len(tones)]), b, ramp("#FFE9A8")), "strider_elm": keys(ramp(tones[0]), ramp(tones[2 % len(tones)])),
        "hollowheart": keys(b, STEM, sap), "thornguard": keys(ramp("#A03A66"), steps("#8E6A9A", "#C9A6D2", "#FFE6F4"), sap),
        "airbloom": keys(ramp("#BFF5E2"), STEM, ramp("#FF9CCB")), "emberpalm": keys(ramp("#8A3B34"), None, sap),
        "frostspire": keys(ramp(tones[1 % len(tones)]), None, ramp(tones[5 % len(tones)])), "voidbloom": keys(ramp(tones[1 % len(tones)]), None, ramp(tones[5 % len(tones)])),
        "chimewood": keys(ramp(tones[4 % len(tones)]), b, ramp(tones[7 % len(tones)])),
    }[name]
    if name == "veinroot":
        k.update({"C": ramp("#46D0F2")[1], "F": ramp("#8AF0FF")[4], "E": sap[4], "D": sap[3], "A": sap[1], "B": sap[2]})
        k["C"] = ramp("#E65A48")[2]
    if name == "chimewood":
        k.update({"5": ramp(tones[4 % len(tones)])[5], "4": ramp(tones[4 % len(tones)])[4], "3": ramp(tones[4 % len(tones)])[2]})
    t = Tex()
    t.draw(0, 0, SEED[name], k)
    if name in ("strider_elm", "airbloom", "frostspire"):
        t.rim(k["1"])
    if name == "chimewood":
        t.rim(b[0])
    return t


def register_species():
    for name in SPECIES:
        for kind in range(BARKS):
            BLOCK[name + "_log" + ("_%d" % kind if kind else "")] = lambda n=name, k=kind: log(n, k)
        BLOCK[name + "_log_top"] = lambda n=name: log_top(n)
        for tone in range(len(SPECIES[name]["tones"]) + len(SPECIES[name].get("extra", ()))):
            BLOCK["%s_leaves_%d" % (name, tone)] = lambda n=name, i=tone: leaves(n, i)
        BLOCK[name + "_strand"] = lambda n=name: strand(n, False)
        BLOCK[name + "_strand_end"] = lambda n=name: strand(n, True)
        BLOCK[name + "_heart"] = lambda n=name: heart(n, False)
        BLOCK[name + "_heart_glow"] = lambda n=name: heart(n, True)
        BLOCK[name + "_sprout"] = lambda n=name: sprout(n)
        ITEM[name + "_seed"] = lambda n=name: seed(n)


register_species()
for guise, look in GUISES.items():
    for number in range(len(look["tones"])):
        BLOCK["%s_leaves_%d" % (guise, number)] = lambda n=guise, i=number, o=look["like"]: leaves(n, i, o)

from texture_sets import register  # noqa: E402

register(sys.modules[__name__])

from texture_ancestor import register as register_ancestor  # noqa: E402

register_ancestor(sys.modules[__name__])

from texture_wild import register as register_wild  # noqa: E402

register_wild(sys.modules[__name__])

from texture_ties import register as register_ties  # noqa: E402

register_ties(sys.modules[__name__])


# ---- writing --------------------------------------------------------------------------------------------------

def expected():
    files = {}
    for kind, table in (("block", BLOCK), ("item", ITEM), ("entity", ENTITY)):
        for name, paint in table.items():
            files[TEXTURES / kind / (name + ".png")] = paint().image()
    return files


def up_to_date(path, img):
    if not path.exists():
        return False
    with Image.open(path) as there:
        if path.parent.name == "block":
            if not is_finished(there):
                return False
            img = finish(img, path.stem, NAMESPACE)
        return there.convert("RGBA").tobytes() == img.tobytes()


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="verify the files on disk; write nothing")
    args = parser.parse_args()
    files = expected()
    problems = []
    for path, img in files.items():
        if up_to_date(path, img):
            continue
        if args.check:
            problems.append(("STALE   " if path.exists() else "MISSING ") + path.relative_to(REPO).as_posix())
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            if path.parent.name == "block":
                save_block(img, str(path), NAMESPACE)
            else:
                img.save(path, format="PNG", optimize=False, compress_level=9)
    for kind in ("block", "item", "entity"):
        for path in sorted((TEXTURES / kind).glob("*.png")):
            if path not in files:
                problems.append("ORPHAN  " + path.relative_to(REPO).as_posix())
    for line in problems:
        print(line)
    print("%d block, %d item and %d entity textures: %s"
          % (len(BLOCK), len(ITEM), len(ENTITY), "FAILED" if problems else "ok"))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
