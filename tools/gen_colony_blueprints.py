#!/usr/bin/env python3
"""Generate NeroTrees' colony building for NeroColonies: the Grovekeeper's Lodge (a mod building).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies (1.0.0 or later) builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``.
NeroTrees ships one chain there, levels I to III, with a tending file (a Neran keeps the Grove Tender in Heartsap and
bone meal and carries the gifts it gathered to the colony's storage) and a building morale file. All of it is data:
NeroTrees never depends on NeroColonies.

- Level I: 11 x 9, a cabin of living wood with a Grove Tender in it.
- Level II: 15 x 12, with two carved trees in the garden behind it.
- Level III: 19 x 15, with a tall silver tree, moss beds and amber lamps.

The trees are carvings of plain logs and leaves: no Heart, so nothing grows. The one block with a task is the Grove
Tender, which has no owner, keeps its place on every level and cares for living trees planted within its reach. Never
placed: a Heart, a Grovekeeper's Stone, or anything else that has an owner.

The rules checked (``check``): only ``nerotrees:`` blocks from the safe list, Neroland Core's plain cubes and air; every
property and value one the block has; NeroColonies' size limits; a full floor; a south entrance; every floor cell
reachable on foot; block light of at least 1 on every roofed standing cell; no floating block; upgrades never shrink;
never fewer fittings and a rising bill per level; display names in ``en_us``; the morale file; and the tending file.
``--check`` also fails on drift.

Coordinates: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where the entrance is.
Layer 0 is the floor. The plot of the chain is its top level's footprint; a lower level stands centred on X and flush
with the plot's south edge, as NeroColonies places an upgrade. Standard library only.
"""
import json
import math
import os
import sys
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common", "src", "main", "resources")
DATA = os.path.join(RES, "data", "nerotrees", "nerocolonies")
OUT_DIR = os.path.join(DATA, "blueprints")
TENDING_FILE = os.path.join(DATA, "tending", "grovekeepers_lodge.json")
MORALE_FILE = os.path.join(DATA, "morale", "grovekeepers_lodge.json")
LANG = os.path.join(RES, "assets", "nerotrees", "lang", "en_us.json")
BLOCKSTATES = os.path.join(RES, "assets", "nerotrees", "blockstates")
ITEMS = os.path.join(RES, "assets", "nerotrees", "items")

OWN = "nerotrees"
AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
CLEAR_UP_TO = 3                # unset cells up to this layer are air (clears the level below on upgrade)
LEVELS = (1, 2, 3)
SOCIAL = "social"


def ns(s):
    return OWN + ":" + s


def core(s):
    return "nerolandcore:" + s


def rng(a, b):
    return range(min(a, b), max(a, b) + 1)


def block_id(state):
    return state.split("[")[0]


def props_of(state):
    if "[" not in state:
        return {}
    inner = state[state.index("[") + 1:-1]
    return dict(kv.split("=", 1) for kv in inner.split(",") if kv)


# --------------------------------------------------------------------------- blocks

# Neroland Core's plain full cubes: no block entity, nothing that moves, spreads or ticks.
FLOOR = core("ferronickel_block")
GLASS = core("plasma_glass_block")      # a steady block light of 4
LIGHT = core("void_crystal_block")      # a steady block light of 6
CORE_BLOCKS = {"nero_alloy_block", "starsteel_block", "plasma_glass_block", "void_crystal_block", "ferronickel_block",
               "iridium_block"}

TENDER = ns("grove_tender")
LAMP = ns("amber_lamp")
MOSS = ns("glow_moss")
PATH = ns("root_path")
OAK = ns("heartoak_log")
PLANK = ns("heartoak_wood")
ROOF = ns("larder_tree_wood")
SILVER = ns("silver_bark")
FIXTURES = {TENDER, LAMP}

LIGHTS = {LIGHT: 6, GLASS: 4, LAMP: 15, MOSS: 9, PATH: 5}

SIDES = ("north", "east", "south", "west")
AXES = ("x", "y", "z")
LEAVES = [ns(tree + "_leaves") for tree in ("heartoak", "larder_tree", "moonwheel")]
# Every NeroTrees block a colony may place, with the properties it may set and their values.
SAFE = {
    TENDER: {"facing": SIDES, "lit": ("false",)},
    LAMP: {}, MOSS: {}, PATH: {},
    OAK: {"axis": AXES}, PLANK: {"axis": AXES}, ROOF: {"axis": AXES}, SILVER: {"axis": AXES},
    ns("larder_tree_log"): {"axis": AXES},
}
SAFE.update({leaf: {"tone": tuple("01234567")} for leaf in LEAVES})

# --------------------------------------------------------------------------- the chain

PLOT = (19, 15)
CX = 9                         # the middle column: the door, the Tender and the tall tree
SOUTH = 14
TENDER_AT = (CX, 1, 9)         # plot cell, the same on every level
# Each level's footprint in plot cells: (x0, z0, x1, z1). Centred on X, flush with the south edge.
FOOTPRINTS = {1: (4, 6, 14, 14), 2: (2, 3, 16, 14), 3: (0, 0, 18, 14)}
HEIGHT = {1: 9, 2: 11, 3: 17}

NAMES = {1: "Grovekeeper's Lodge I", 2: "Grovekeeper's Lodge II", 3: "Grovekeeper's Lodge III"}
STAGE = {1: "settled", 2: "growing", 3: "thriving"}
MAX_PER_COLONY = 1
# Morale points a finished level adds to its colony's morale target while it is the colony's best morale building.
MORALE_BONUS = {1: 1, 2: 2, 3: 3}
MAX_MORALE_BONUS = 10         # NeroColonies' MoraleBonusRules.MAX_BONUS


def bid_of(level):
    return "grovekeepers_lodge_%d" % level


def log(block, axis="y"):
    return "%s[axis=%s]" % (block, axis)


class B:
    """A voxel grid of one level in its own coordinates. Unset cells at or below CLEAR_UP_TO are air."""

    def __init__(self, level):
        self.level = level
        self.x0, self.z0, self.x1, self.z1 = FOOTPRINTS[level]
        self.w = self.x1 - self.x0 + 1
        self.d = self.z1 - self.z0 + 1
        self.h = HEIGHT[level]
        self.c = {}

    def set(self, x, y, z, s):
        if not (0 <= x < self.w and 0 <= z < self.d and 0 <= y < self.h):
            raise SystemExit("%s: cell (%d,%d,%d) outside %dx%dx%d"
                             % (bid_of(self.level), x, y, z, self.w, self.h, self.d))
        self.c[(x, y, z)] = s

    def plot(self, px, y, pz, s):
        """Sets a cell given in plot coordinates."""
        self.set(px - self.x0, y, pz - self.z0, s)

    def get(self, x, y, z):
        return self.c.get((x, y, z), AIR)


def lamp_post(b, px, pz, top):
    for y in rng(1, 2):
        b.plot(px, y, pz, log(OAK))
    b.plot(px, 3, pz, top)


def cabin(b):
    """Walls of living wood between log posts, windows of plasma glass and a steep roof with its ridge west to east."""
    x0, z0, x1, z1 = 6, 8, 12, 12
    for x in rng(x0, x1):
        for z in rng(z0, z1):
            edge = x in (x0, x1) or z in (z0, z1)
            corner = x in (x0, x1) and z in (z0, z1)
            for y in rng(1, 3):
                if corner:
                    b.plot(x, y, z, log(OAK))
                elif edge:
                    window = y == 2 and (z == 10 or x in (7, 11))
                    b.plot(x, y, z, GLASS if window else log(PLANK))
    for x in (x0 - 1, x1 + 1):
        for i in rng(0, 3):
            for z in (z0 - 1 + i, z1 + 1 - i):
                b.plot(x, 4 + i, z, log(OAK, "x"))
    for x in rng(x0, x1):
        for i in rng(0, 3):
            for z in (z0 - 1 + i, z1 + 1 - i):
                b.plot(x, 4 + i, z, log(ROOF, "x"))
        b.plot(x, 7, 10, log(OAK, "x"))
    for x in (x0, x1):
        for z in rng(z0, z1):
            for y in rng(4, 6 - abs(z - 10)):
                b.plot(x, y, z, GLASS if (y, z) == (5, 10) else log(PLANK))
        b.plot(x, 4, z0, log(PLANK))
        b.plot(x, 4, z1, log(PLANK))
    for y in (1, 2):
        b.plot(CX, y, z1, AIR)
    b.plot(CX, 3, z1, log(OAK, "x"))
    b.plot(*TENDER_AT, TENDER + "[facing=south,lit=false]")


def tree(b, cx, cz, top, radius, trunk, leaf):
    """A carved tree: a trunk and a round crown, with every tone of its leaves in bands from the bottom to the top."""
    for y in rng(1, top):
        b.plot(cx, y, cz, log(trunk))
    for dx in rng(-radius, radius):
        for dz in rng(-radius, radius):
            for dy in rng(-radius, radius):
                far = dx * dx + dz * dz + dy * dy * 1.3
                px, py, pz = cx + dx, top + dy, cz + dz
                if far > (radius + 0.3) ** 2 or not (b.x0 <= px <= b.x1 and b.z0 <= pz <= b.z1) or py < 4:
                    continue
                if b.get(px - b.x0, py, pz - b.z0) == AIR:
                    tone = min(7, (dy + radius) * 8 // (2 * radius + 1))
                    b.plot(px, py, pz, "%s[tone=%d]" % (leaf, tone))


def lodge(level):
    """One level of the lodge, in its own coordinates."""
    b = B(level)
    x0, z0, x1, z1 = FOOTPRINTS[level]
    walk_on = PATH if level >= 3 else log(PLANK, "z")
    for x in rng(x0, x1):
        for z in rng(z0, z1):
            inside = 6 <= x <= 12 and 8 <= z <= 12
            path = x == CX and z > 12 or level >= 2 and (z == z1 - 1 or z == 6 or x in (x0 + 1, x1 - 1) and z > 6)
            bed = level >= 3 and z < 6 and (x + z) % 3 == 0
            b.plot(x, 0, z, walk_on if path else log(PLANK, "x") if inside else MOSS if bed else FLOOR)
    cabin(b)
    top = LAMP if level >= 3 else LIGHT
    for x in (x0, x1):
        lamp_post(b, x, SOUTH, top)
    if level >= 2:
        tree(b, 4, 5, 8, 2, OAK, LEAVES[0])
        tree(b, 14, 5, 8, 2, ns("larder_tree_log"), LEAVES[1])
    if level >= 3:
        tree(b, CX, 3, 13, 3, SILVER, LEAVES[2])
        for x in (CX - 2, CX + 2):
            b.plot(x, 12, 3, LAMP)
        for x in (0, 18):
            for z in (0, 7):
                lamp_post(b, x, z, LAMP)
    b.plot(CX, 6, 10, LIGHT)
    return b


# --------------------------------------------------------------------------- materials

def materials_for(states, lower_states):
    """The bill. Fittings are priced for what this level adds over the level below, one item each. Lights and glass one for
    one; bulk building blocks at 45 % (rounded up), as NeroColonies prices its own. Largest first."""
    def tally(cells):
        out = {}
        for s in cells:
            bid = block_id(s)
            if bid == AIR:
                continue
            out[bid] = out.get(bid, 0) + 1
        return out
    counts = tally(states)
    before = tally(lower_states)
    out = []
    for bid, n in counts.items():
        if bid in FIXTURES:
            cnt = n - before.get(bid, 0)
        elif bid in LIGHTS:
            cnt = n
        else:
            cnt = max(1, int(math.ceil(n * 0.45)))
        if cnt > 0:
            out.append((bid, cnt))
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def cells(b):
    grid = dict(b.c)
    for x in range(b.w):
        for z in range(b.d):
            for y in range(1, CLEAR_UP_TO + 1):
                grid.setdefault((x, y, z), AIR)
    return grid


def to_doc(level, b, lower_states):
    W, D = b.w, b.d
    grid = cells(b)
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(b.h):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.nerotrees.%s" % bid_of(level), "category": "civic", "stage": STAGE[level],
           "priority": 70 + level, "max": MAX_PER_COLONY, "level": level}
    if level < 3:
        doc["upgrade_to"] = "nerotrees:%s" % bid_of(level + 1)
    doc["unlocks"] = []
    doc["roles"] = [SOCIAL]
    doc["capacity"] = {"housing": 0, "storage": 0, "jobs": 0}
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(grid.values(), lower_states)
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  %s: [' % json.dumps(k))
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


def morale_text():
    lines = ["{", '  "buildings": [']
    for i, level in enumerate(LEVELS):
        lines.append('    {"building": "nerotrees:%s", "bonus": %d}%s'
                     % (bid_of(level), MORALE_BONUS[level], "," if i < len(LEVELS) - 1 else ""))
    lines.append("  ]")
    lines.append("}")
    return "\n".join(lines) + "\n"


def tending_text():
    """What a Neran brings to the Grove Tender; with no output line, everything it gathered is carried away."""
    doc = {
        "buildings": ["%s:%s" % (OWN, bid_of(level)) for level in LEVELS],
        "machines": [{
            "block": TENDER,
            "inputs": [{"item": "minecraft:bone_meal", "keep": 16, "reserve": 16}],
            "fuel": [{"tag": "neroland:heartsap", "keep": 8, "reserve": 0, "face": "side"}],
            "budget": 32,
        }],
    }
    return json.dumps(doc, indent=2) + "\n"


# --------------------------------------------------------------------------- checks

ALLOWED_NS = (OWN, "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
STAGES = ("settled", "growing", "thriving")
STEP = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def dims(doc):
    L = doc["layers"]
    return len(L[0][0]), len(L[0]), len(L)


def passable(s):
    return s is None or block_id(s) in MOD_AIR


def stand_fn(g, W, D):
    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1:
            return False
        if not passable(g.get((x, y, z))) or not passable(g.get((x, y + 1, z))):
            return False
        below = g.get((x, y - 1, z))
        return below is not None and block_id(below) not in MOD_AIR
    return stand


def standing_cells(doc, g):
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    return [(x, y, z) for x in range(W) for z in range(D) for y in range(1, Hh) if stand(x, y, z)]


def walk(doc):
    """Cells a walker reaches from the south edge, stepping up or down one block. Every block is in the way."""
    g = grid_of(doc)
    W, D, _ = dims(doc)
    stand = stand_fn(g, W, D)
    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in seen:
                    continue
                if dy == 1 and not passable(g.get((x, y + 2, z))):
                    continue
                if stand(*n):
                    seen.add(n)
                    q.append(n)
    return seen, g


def light_at(lights, x, y, z):
    """Block light at a cell: the brightest light less its Manhattan distance (occlusion ignored; walls
    are thin)."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def lights_of(g):
    return [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]


def dark_cells(doc, g):
    """Every roofed cell a mob could stand on, reachable or not, whose feet get no block light."""
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    lights = lights_of(g)
    out = []
    for x in range(W):
        for z in range(D):
            for y in range(1, Hh - 1):
                if not stand(x, y, z):
                    continue
                roofed = any(g.get((x, yy, z)) is not None and block_id(g[(x, yy, z)]) not in MOD_AIR
                             for yy in range(y + 2, Hh))
                if roofed and light_at(lights, x, y, z) < 1:
                    out.append((x, y, z))
    return out


def light_up(level, b, lower_states):
    """Sets lights into the floor until no roofed standing cell is dark, each time under the open cell nearest the
    darkest one (never under a fitting)."""
    for _ in range(200):
        doc = to_doc(level, b, lower_states)
        g = grid_of(doc)
        dark = dark_cells(doc, g)
        if not dark:
            return doc
        lights = lights_of(g)
        x, y, z = min(dark, key=lambda c: (light_at(lights, *c), c))
        spots = [(abs(fx - x) + abs(fz - z), fx, fz) for fx in range(1, b.w - 1) for fz in range(1, b.d - 1)
                 if b.get(fx, 1, fz) == AIR and block_id(b.get(fx, 0, fz)) in (FLOOR, PLANK)]
        if not spots:
            break
        _, fx, fz = min(spots)
        b.set(fx, 0, fz, LIGHT)
    raise SystemExit("%s: could not light every roofed cell" % bid_of(level))


def item_known(item):
    nsp, name = item.split(":", 1)
    if nsp == OWN:
        return os.path.exists(os.path.join(ITEMS, name + ".json"))
    return nsp == "nerolandcore" and name in CORE_BLOCKS


def check(bid, doc, lang, all_docs):
    problems = []
    pal = doc["palette"]
    W, D, Hh = dims(doc)
    if doc.get("stage") not in STAGES:
        problems.append("stage %r (settled, growing or thriving; never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if doc.get("roles") != [SOCIAL]:
        problems.append("roles %r, not %s" % (doc.get("roles"), SOCIAL))
    if W > MAX_W or D > MAX_W or Hh > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, Hh, MAX_W, MAX_W, MAX_H))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        if b in MOD_AIR:
            continue
        nsp, name = b.split(":", 1)
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp == OWN:
            if not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                    and os.path.exists(os.path.join(ITEMS, name + ".json"))):
                problems.append("unknown NeroTrees block or block without an item: %s" % b)
            elif b not in SAFE:
                problems.append("NeroTrees block %s is not safe for a colony to place" % b)
            else:
                for p, v in props_of(s).items():
                    if p not in SAFE[b]:
                        problems.append("%s has no property %s" % (b, p))
                    elif v not in SAFE[b][p]:
                        problems.append("%s: %s=%s is not a value" % (b, p, v))
        elif nsp == "nerolandcore" and name not in CORE_BLOCKS:
            problems.append("unchecked Neroland Core block %s" % b)
        elif nsp == "nerocolonies":
            problems.append("unexpected NeroColonies block %s" % b)
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
        elif not item_known(m["item"]):
            problems.append("unknown material %s" % m["item"])
        if m.get("count", 0) <= 0:
            problems.append("material %s with no count" % m["item"])
    if not any(m["item"].startswith(OWN + ":") for m in doc.get("materials", [])):
        problems.append("no NeroTrees material on the bill")
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith(OWN + ":"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td, _ = dims(target)
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    dark = dark_cells(doc, g)
    if dark:
        problems.append("%d roofed standing cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    seen, g = walk(doc)
    if not seen:
        problems.append("no south (+Z) entrance")
    cut_off = [c for c in standing_cells(doc, g) if c[1] == 1 and c not in seen]
    if cut_off:
        problems.append("%d floor cells cannot be reached on foot, e.g. %d,%d,%d" % ((len(cut_off),) + cut_off[0]))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    return problems


def fittings(doc):
    return sum(1 for s in grid_of(doc).values() if block_id(s) in FIXTURES)


def check_chain(docs):
    """The top level fills the plot, and each level has no fewer fittings and a higher bill than the one below."""
    problems = []
    pw, pd, _ = dims(docs[bid_of(3)])
    if (pw, pd) != PLOT:
        problems.append("the plot is %dx%d, not %dx%d" % (pw, pd, PLOT[0], PLOT[1]))
    for level in LEVELS[1:]:
        doc, below = docs[bid_of(level)], docs[bid_of(level - 1)]
        if fittings(doc) < fittings(below):
            problems.append("%s: fewer fittings than the level below" % bid_of(level))
        if sum(m["count"] for m in doc["materials"]) <= sum(m["count"] for m in below["materials"]):
            problems.append("%s: the bill does not rise" % bid_of(level))
        if tender_cell(level, doc) != tender_cell(level - 1, below):
            problems.append("%s: the Grove Tender moved" % bid_of(level))
    return problems


def tender_cell(level, doc):
    """Where the one Grove Tender stands, in plot cells."""
    x0, z0 = FOOTPRINTS[level][:2]
    found = [(x + x0, y, z + z0) for (x, y, z), s in grid_of(doc).items() if block_id(s) == TENDER]
    return found[0] if len(found) == 1 else None


def check_morale(text):
    problems = []
    doc = json.loads(text)
    entries = doc.get("buildings", [])
    if [e.get("building") for e in entries] != ["nerotrees:%s" % bid_of(level) for level in LEVELS]:
        problems.append("morale: names %r, not each level once in order" % [e.get("building") for e in entries])
    bonuses = [e.get("bonus") for e in entries]
    if any(not isinstance(v, int) or isinstance(v, bool) or not 1 <= v <= MAX_MORALE_BONUS for v in bonuses):
        problems.append("morale: bonus outside 1 to %d: %r" % (MAX_MORALE_BONUS, bonuses))
    elif any(b2 <= b1 for b1, b2 in zip(bonuses, bonuses[1:])):
        problems.append("morale: bonus does not rise per level: %r" % bonuses)
    return problems


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def summary(docs):
    print("%-14s %-6s %-9s %-8s %5s %s" % ("id", "cat", "stage", "WxDxH", "bill", "fittings"))
    for bid in sorted(docs):
        d = docs[bid]
        W, D, Hh = dims(d)
        print("%-14s %-6s %-9s %-8s %5d %d" % (
            bid, d["category"], d["stage"], "%dx%dx%d" % (W, D, Hh), sum(x["count"] for x in d["materials"]),
            fittings(d)))


def build():
    docs = {}
    lower_states = []
    for level in LEVELS:
        doc = light_up(level, lodge(level), lower_states)
        docs[bid_of(level)] = doc
        lower_states = list(grid_of(doc).values())
    return docs


def main(argv):
    check_only = "--check" in argv
    docs = build()
    texts = {os.path.join(OUT_DIR, bid + ".json"): dumps(doc) for bid, doc in docs.items()}
    morale = morale_text()
    extra = {MORALE_FILE: morale, TENDING_FILE: tending_text()}
    drift = 0
    if check_only:
        for path, text in sorted(list(texts.items()) + list(extra.items())):
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT %s" % os.path.relpath(path, ROOT))
                drift += 1
        if os.path.isdir(OUT_DIR):
            for f in sorted(os.listdir(OUT_DIR)):
                if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                    print("DRIFT %s (no longer generated)" % os.path.relpath(os.path.join(OUT_DIR, f), ROOT))
                    drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        for path in extra:
            os.makedirs(os.path.dirname(path), exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                os.remove(os.path.join(OUT_DIR, f))
        for path, text in list(texts.items()) + list(extra.items()):
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        print("wrote %d blueprints with the tending and morale files" % len(docs))
    for path in list(texts) + list(extra):
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                json.load(f)
    lang = load_lang()
    names = {"blueprint.nerotrees.%s" % bid_of(level): NAMES[level] for level in LEVELS}
    missing = 0
    for k, v in sorted(names.items()):
        if lang.get(k) != v:
            print("LANG en_us needs %s: %s"
                  % (json.dumps(k), json.dumps(v)))
            missing += 1
    summary(docs)
    failed = drift + missing
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chain(docs) + check_morale(morale):
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(docs), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
