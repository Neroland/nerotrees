"""What looks after a whole grove: the Grove Tender, the Grovekeeper's Stone and the ribbon."""

from . import kit
from .species import maybe

BLOCKSTATES, MODELS, ITEMS, LOOT, RECIPES, TAGS, LANG = {}, {}, {}, {}, {}, {}, {}
SIDES = ("north", "east", "south", "west")
TURN = {"north": 0, "east": 90, "south": 180, "west": 270}


def body(front, side, top, bottom):
    faces = {d: {"texture": "#side", "cullface": d} for d in SIDES}
    faces["north"] = {"texture": "#front", "cullface": "north"}
    faces["up"] = {"texture": "#top", "cullface": "up"}
    faces["down"] = {"texture": "#bottom", "cullface": "down"}
    return {"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces}


def glow():
    """The lit parts of the front, just in front of it, at full brightness."""
    return {"from": [0, 0, -0.02], "to": [16, 16, 0], "shade": False, "light_emission": 15,
            "faces": {"north": {"texture": "#glow", "uv": [0, 0, 16, 16]}}}


def pipe(lo, hi, long):
    """A square steel pipe along one axis, with its gold rings."""
    def uv(face):
        width = hi["xyz".index(long)] - lo["xyz".index(long)]
        return [0, 0, min(16, width), 2]
    faces = {}
    for d in SIDES + ("up", "down"):
        end = {"x": ("east", "west"), "y": ("up", "down")}[long]
        if d in end:
            faces[d] = {"texture": "#arm", "uv": [0, 0, 2, 2]}
        else:
            faces[d] = {"texture": "#arm", "uv": uv(d)}
            if long == "y" and d in SIDES or long == "x" and False:
                faces[d]["rotation"] = 90
    return {"from": lo, "to": hi, "faces": faces}


def head(x):
    faces = {d: {"texture": "#arm", "uv": [0, 8, 4, 10]} for d in SIDES}
    faces["up"] = {"texture": "#arm", "uv": [0, 8, 4, 12]}
    faces["down"] = {"texture": "#arm", "uv": [8, 8, 12, 12]}
    return {"from": [x, 20.5, 6], "to": [x + 4, 22.5, 10], "faces": faces}


def machine(name, front, lit, top="top", bottom=None, more=()):
    textures = {"front": kit.block("%s_%s" % (name, front)), "side": kit.block(name + "_side"),
                "top": kit.block("%s_%s" % (name, top)), "bottom": kit.block("%s_%s" % (name, bottom or top)),
                "particle": kit.block(name + "_side")}
    elements = [body(front, "side", top, bottom)] + list(more)
    if lit:
        textures["glow"] = kit.block(name + "_front_glow")
        elements.append(glow())
    if more:
        textures["arm"] = kit.block(name + "_arm")
    return {"parent": "minecraft:block/block", "textures": textures, "elements": elements}


ARMS = [pipe([7, 16, 7], [9, 22.5, 9], "y"), pipe([1, 22.5, 7], [15, 24.5, 9], "x"), head(1), head(11)]
MODELS["block/grove_tender"] = machine("grove_tender", "front", False, "top", "base", ARMS)
MODELS["block/grove_tender_lit"] = machine("grove_tender", "front_lit", True, "top", "base", ARMS)
MODELS["block/grovekeepers_stone"] = machine("grovekeepers_stone", "front", True)
MODELS["block/grovekeepers_stone_open"] = machine("grovekeepers_stone", "front", False)


def states(prop, off, on):
    out = {}
    for d in SIDES:
        for value, model in ((False, off), (True, on)):
            one = {"model": kit.block(model)}
            if TURN[d]:
                one["y"] = TURN[d]
            out["facing=%s,%s=%s" % (d, prop, str(value).lower())] = one
    return {"variants": out}


BLOCKSTATES["grove_tender"] = states("lit", "grove_tender", "grove_tender_lit")
BLOCKSTATES["grovekeepers_stone"] = states("open", "grovekeepers_stone", "grovekeepers_stone_open")
for name in ("grove_tender", "grovekeepers_stone"):
    ITEMS[name] = "block/" + name
    LOOT[name] = kit.itself(name)
MODELS["item/grove_ribbon"] = kit.flat(kit.item("grove_ribbon"))
ITEMS["grove_ribbon"] = "item/grove_ribbon"

RECIPES["grove_tender"] = kit.shaped("grove_tender", 1, "misc", ["CIC", "LBL", "IHI"], {
    "C": "minecraft:copper_ingot", "I": "minecraft:iron_ingot", "L": "#neroland:living_logs", "B": "minecraft:bucket",
    "H": "#neroland:heartsap"}, "#neroland:heartsap")
RECIPES["grovekeepers_stone"] = kit.shaped("grovekeepers_stone", 1, "misc", ["SSS", "AHA", "SSS"], {
    "S": "minecraft:stone", "A": "minecraft:amethyst_shard", "H": "#neroland:heartsap"}, "#neroland:heartsap")
RECIPES["grove_ribbon"] = kit.shapeless("grove_ribbon", 2, "misc", ["minecraft:string", "minecraft:string",
                                        "minecraft:pink_dye"], "minecraft:string")

TAGS["minecraft:block/mineable/pickaxe"] = ["nerotrees:grove_tender", "nerotrees:grovekeepers_stone"]
TAGS["nerotrees:item/fertiliser"] = ["minecraft:bone_meal"] + maybe("#c:fertilizers")
HIGHLIGHT = {"machines": ["grove_tender", "grovekeepers_stone"], "tools": ["grove_ribbon"]}

LANG.update({
    "block.nerotrees.grove_tender": "Grove Tender",
    "block.nerotrees.grove_tender.tooltip": "Waters, feeds and mends every living tree within 16 blocks.",
    "block.nerotrees.grovekeepers_stone": "Grovekeeper's Stone",
    "block.nerotrees.grovekeepers_stone.tooltip":
        "The living trees within 24 blocks are yours. It stores your player id for this.",
    "item.nerotrees.grove_ribbon": "Grove Ribbon",
    "item.nerotrees.grove_ribbon.tooltip": "Tie it to a living tree, and no Grove Tender fells it.",
    "nerotrees.ribbon.on": "The ribbon is tied. This tree stays.",
    "nerotrees.ribbon.off": "You take the ribbon off.",
    "nerotrees.stone.yours": "This grove is yours. Living trees here: %s.",
    "nerotrees.stone.open": "Guests may pick from your trees. Living trees here: %s.",
    "nerotrees.stone.closed": "Only you may pick from your trees. Living trees here: %s.",
    "nerotrees.stone.refused": "This grove belongs to somebody else.",
    "nerotrees.stone.near": "Too close to somebody else's Grovekeeper's Stone.",
    "nerotrees.stone.claimed": "This is somebody else's land.",
    "nerotrees.tender.timber": "Timber",
    "nerotrees.tender.timber.hover": "Fells grown trees and plants the next. Never an elder, a grafted tree or one with a ribbon.",
    "nerotrees.tender.energy": "Energy: %s / %s NE",
    "nerotrees.tender.energy.hover": "Take it from any Neroland energy source, or put Heartsap in: %s NE a piece.",
    "nerotrees.tender.water": "Water: %s / %s mB",
    "nerotrees.tender.water.hover": "Fill it with a pipe or a bucket. Trees within %s blocks drink from it.",
    "nerotrees.tender.axe": "An axe for timber",
    "nerotrees.tender.feed": "Fertiliser",
    "nerotrees.tender.seeds": "Seeds for the next trees",
    "nerotrees.tender.wood": "Wood and seeds",
    "nerotrees.tender.sap": "Heartsap for energy",
    "nerotrees.tender.trees": "Living trees: %s",
    "nerotrees.tender.status.idle": "All trees are well",
    "nerotrees.tender.status.working": "Tending",
    "nerotrees.tender.status.stopped": "Stopped by redstone",
    "nerotrees.tender.status.no_energy": "Needs energy",
    "nerotrees.tender.status.no_water": "Needs water",
    "nerotrees.tender.status.no_axe": "Needs an axe",
    "nerotrees.tender.status.full": "No room for more wood",
})
