"""What the trees bear, how it is picked, stored, grafted and crossed: gifts, metals, the Root Hollow and the knife."""

import species as living

from . import kit
from .species import maybe

BLOCKSTATES, MODELS, ITEMS, LOOT, RECIPES, TAGS, LANG, DATA = {}, {}, {}, {}, {}, {}, {}, {}
HIGHLIGHT = {"materials": [], "tools": [], "machines": []}

TONES = 16   # colours of a tinted block, the property ``tone``

# Every gift: how wide and high it hangs, its name, what its tooltip says
GIFTS = {
    "heartsap_bead": (6, 7, "Heartsap Bead", None),
    "geode_pod": (8, 8, "Geode Pod", None),
    "applebread": (7, 7, "Applebread", "Bread that grows on a tree"),
    "honeycomb_pod": (7, 10, "Honeycomb Pod", "Clears poison"),
    "sun_melon": (8, 8, "Sun Melon", "Quenches a thirsty tree too: use it on the trunk"),
    "night_plum": (6, 7, "Night Plum", "Lets you see in the dark for a while"),
    "moon_cheese": (8, 5, "Moon Cheese", "Only a Larder Tree planted on Luna bears it"),
    "lantern_bud": (6, 8, "Lantern Bud", "Still warm and bright. Makes torches"),
    "amber_bead": (5, 6, "Amber Bead", "Old sap from the walls of a Hollowheart"),
    "burr": (7, 7, "Burr", "Clings to everything. Spin it into string"),
    "thorn": (4, 10, "Thorn", "Sharp enough for an arrow"),
    "air_pod": (8, 8, "Air Pod", "Bite it to breathe under water for a while"),
    "ember_nut": (6, 7, "Ember Nut", "Furnace fuel, as good as two pieces of coal"),
    "frost_cone": (5, 11, "Frost Cone", "Never melts. Four make a block of ice"),
    "void_fruit": (7, 9, "Void Fruit", "Lets you fall slowly for a while"),
    "crystal_chime": (4, 12, "Crystal Chime", "Rings when somebody walks past"),
}
TINTED = ("geode_pod", "crystal_chime")
# These hang on the tree only; picking them gives something else.
NO_ITEM = ("heartsap_bead", "geode_pod")


def box(lo, hi, side, top, bottom, texture, **more):
    faces = {d: dict({"texture": texture, "uv": side}, **more) for d in ("north", "south", "west", "east")}
    faces["up"] = dict({"texture": texture, "uv": top}, **more)
    faces["down"] = dict({"texture": texture, "uv": bottom}, **more)
    return {"from": lo, "to": hi, "faces": faces}


def hanging(name, ripe):
    """A small box on a stem, right below the block it hangs from."""
    w, h = GIFTS[name][:2]
    stem = 4 if h <= 11 else 3
    if not ripe:   # still small
        inner = max(3, w - 2), max(3, h - 2)
    else:
        inner = w, h
    a, tall = inner
    lo, hi = 8 - a / 2, 8 + a / 2
    body = box([lo, 16 - stem - tall, lo], [hi, 16 - stem, hi], [0, 0, w, h], [8, 0, 8 + w, w], [8, 8, 8 + w, 8 + w], "#skin")
    if ripe:
        body["light_emission"] = 7
        body["shade"] = False
    parts = [body, {"from": [7, 16 - stem, 8], "to": [9, 16, 8], "faces": {
        d: {"texture": "#skin", "uv": [0, 12, 2, 16]} for d in ("north", "south")}},
        {"from": [8, 16 - stem, 7], "to": [8, 16, 9], "faces": {
            d: {"texture": "#skin", "uv": [0, 12, 2, 16]} for d in ("west", "east")}}]
    skin = kit.block(name if ripe else name + "_unripe")
    textures = {"skin": skin, "particle": skin}
    if ripe and name in TINTED:
        textures["tint"] = kit.block(name + "_tint")
        over = box([lo - .05, 15.95 - stem - tall, lo - .05], [hi + .05, 16.05 - stem, hi + .05], [0, 0, w, h],
                   [8, 0, 8 + w, w], [8, 8, 8 + w, 8 + w], "#tint", tintindex=0)
        parts.append(dict(over, light_emission=12, shade=False))
        if name == "geode_pod":
            parts += [spike(lo, hi) for lo, hi in SPIKES]
    return {"parent": "minecraft:block/block", "textures": textures, "elements": parts}


# Crystals that grow out of a full geode: out of its four sides and below.
SPIKES = (([6.5, 7, 2.8], [8, 9.5, 4]), ([8.2, 6, 3.2], [9.5, 7.6, 4]), ([8, 7, 12], [9.5, 9.5, 13.2]), ([6.5, 6, 12], [7.8, 7.6, 12.8]),
          ([2.8, 7, 8], [4, 9.5, 9.5]), ([3.2, 6, 6.5], [4, 7.6, 7.8]), ([12, 7, 6.5], [13.2, 9.5, 8]), ([12, 6, 8.2], [12.8, 7.6, 9.5]),
          ([6.6, 1.6, 6.8], [8.2, 4, 8.4]), ([8.4, 2.6, 8], [9.8, 4, 9.4]))


def spike(lo, hi):
    lit = {"north": [2, 3, 4, 5], "south": [2, 3, 4, 5], "west": [3, 3, 5, 5], "east": [3, 4, 5, 6], "up": [3, 2, 4, 3], "down": [4, 4, 5, 5]}
    return {"from": lo, "to": hi, "light_emission": 12, "shade": False,
            "faces": {d: {"texture": "#tint", "uv": uv, "tintindex": 0} for d, uv in lit.items()}}


def picked(name, gives):
    """What is ripe drops when its block breaks; what is not is lost."""
    entry = {"type": "minecraft:item", "name": kit.rid(gives)}
    return kit._tables(
        [{"conditions": [{"condition": "minecraft:block_state_property", "block": kit.rid(name), "properties": {"ripe": "true"}}],
          "entries": [entry], "rolls": 1.0}],
        [{"condition": {"type": "minecraft:match_block", "blocks": kit.rid(name), "state": {"ripe": "true"}},
          "entries": [entry], "rolls": 1}])


NOTHING = kit._tables([], [])

for name, (_, _, title, tip) in GIFTS.items():
    MODELS["block/" + name] = hanging(name, True)
    MODELS["block/" + name + "_unripe"] = hanging(name, False)
    BLOCKSTATES[name] = {"variants": {"ripe=false": {"model": kit.block(name + "_unripe")},
                                      "ripe=true": {"model": kit.block(name)}}}
    LOOT[name] = NOTHING if name == "geode_pod" else picked(
        name, "nerolandcore:heartsap" if name == "heartsap_bead" else name)
    LANG["block.nerotrees." + name] = title
    if name not in NO_ITEM:
        MODELS["item/" + name] = kit.flat(kit.item(name))
        ITEMS[name] = "item/" + name
        LANG["item.nerotrees." + name] = title
        LANG["item.nerotrees." + name + ".tooltip"] = tip
        HIGHLIGHT["materials"].append(name)

# ---- roots, spent stone, the Hollow ------------------------------------------------------------------------------


def vein_root():
    def skin(side, end, grow, **more):
        lo, hi = -grow, 16 + grow
        faces = {d: dict({"texture": side, "uv": [0, 0, 16, 16]}, **more) for d in ("north", "south", "west", "east")}
        faces.update({d: dict({"texture": end, "uv": [0, 0, 16, 16]}, **more) for d in ("up", "down")})
        return {"from": [lo, lo, lo], "to": [hi, hi, hi], "faces": faces}
    return {"parent": "minecraft:block/block",
            "textures": {"side": kit.block("vein_root"), "end": kit.block("vein_root_top"), "side_tint": kit.block("vein_root_tint"),
                         "end_tint": kit.block("vein_root_top_tint"), "particle": kit.block("vein_root")},
            "elements": [skin("#side", "#end", 0),
                         dict(skin("#side_tint", "#end_tint", .02, tintindex=0), shade=False, light_emission=13)]}


MODELS["block/vein_root"] = vein_root()
BLOCKSTATES["vein_root"] = {"variants": {
    "axis=x": {"model": kit.block("vein_root"), "x": 90, "y": 90},
    "axis=y": {"model": kit.block("vein_root")},
    "axis=z": {"model": kit.block("vein_root"), "x": 90}}}
LOOT["vein_root"] = kit.itself("veinroot_wood")
LANG["block.nerotrees.vein_root"] = "Vein Root"

MODELS["block/spent_stone"] = kit.cube(kit.block("spent_stone"))
BLOCKSTATES["spent_stone"] = {"variants": {"": {"model": kit.block("spent_stone")}}}
ITEMS["spent_stone"] = "block/spent_stone"
LOOT["spent_stone"] = kit.itself("spent_stone")
LANG["block.nerotrees.spent_stone"] = "Spent Stone"
LANG["block.nerotrees.spent_stone.tooltip"] = "A Veinroot drank the ore out of it. Left alone, it fills again"
HIGHLIGHT["materials"].append("spent_stone")

for full in (False, True):
    MODELS["block/root_hollow" + ("_full" if full else "")] = {
        "parent": "minecraft:block/orientable_with_bottom",
        "textures": {"top": kit.block("root_hollow_top" + ("_full" if full else "")), "front": kit.block("root_hollow_front"),
                     "side": kit.block("root_hollow_side"), "bottom": kit.block("root_hollow_bottom")}}
TURNS = {"north": 0, "east": 90, "south": 180, "west": 270}
BLOCKSTATES["root_hollow"] = {"variants": {
    "facing=%s,full=%s" % (way, str(full).lower()):
        dict({"model": kit.block("root_hollow" + ("_full" if full else ""))}, **({"y": turn} if turn else {}))
    for way, turn in TURNS.items() for full in (False, True)}}
ITEMS["root_hollow"] = "block/root_hollow"
LOOT["root_hollow"] = kit.itself("root_hollow")
HIGHLIGHT["machines"].append("root_hollow")
LANG["block.nerotrees.root_hollow"] = "Root Hollow"
LANG["block.nerotrees.root_hollow.tooltip"] = "Put it at the foot of a tree. Ripe gifts drop into it"
RECIPES["root_hollow"] = kit.shaped("root_hollow", 1, "misc", ["LSL", "LCL", "LLL"],
                                    {"L": "#nerotrees:living_logs", "S": "nerolandcore:heartsap", "C": "minecraft:chest"},
                                    "nerolandcore:heartsap")

# ---- the knife and the grafts --------------------------------------------------------------------------------------

MODELS["item/grafting_knife"] = {"parent": "minecraft:item/handheld", "textures": {"layer0": kit.item("grafting_knife")}}
ITEMS["grafting_knife"] = "item/grafting_knife"
HIGHLIGHT["tools"].append("grafting_knife")
LANG["item.nerotrees.grafting_knife"] = "Grafting Knife"
LANG["item.nerotrees.grafting_knife.tooltip"] = "Cuts a graft from the leaves of a grown tree"
RECIPES["grafting_knife"] = kit.shaped("grafting_knife", 1, "equipment", ["I", "S", "T"],
                                       {"I": "minecraft:iron_ingot", "S": "nerolandcore:heartsap", "T": "minecraft:stick"},
                                       "nerolandcore:heartsap")
for name, look in list(living.SPECIES.items()) + list(living.GUISES.items()):
    graft = name + "_graft"
    MODELS["item/" + graft] = kit.flat(kit.item(graft))
    ITEMS[graft] = "item/" + graft
    HIGHLIGHT["materials"].append(graft)
    LANG["item.nerotrees." + graft] = look["name"] + " Graft"
LANG["tooltip.nerotrees.graft"] = "Tie it to a grown tree, and one limb becomes a %s"
LANG["tooltip.nerotrees.graft_larder"] = "On another Larder Tree it brings the next kind of food"

for key, text in {
    "graft.young": "Only a grown tree gives or takes a graft",
    "graft.wounded": "This tree is hurt. Let it heal first",
    "graft.full": "This tree already carries four grafts",
    "graft.same": "That is its own kind already",
    "graft.foods": "This tree already bears every food there is",
    "graft.woken": "A woken tree keeps the shape it had. It takes and gives no graft",
    "graft.none": "Cut it from the leaves",
    "graft.done": "The graft holds. New leaves come with the next growth",
    "hollow.far": "No living tree stands close enough. Put it within seven blocks of a Heart",
    "room.thin": "The wall is too thick or too thin there. Try beside it",
    "room.ladder": "There is no floor above this one yet. Ask for it with planks",
    "room.high": "The trunk is too thin for another floor",
    "room.floor": "The tree makes room for another floor",
    "land": "This land is claimed",
}.items():
    LANG["message.nerotrees." + key] = text

# ---- the Moonwheel: what a Larder Tree becomes on Luna ----------------------------------------------------------------

for guise, look in living.GUISES.items():
    leaves, like, tones = guise + "_leaves", look["like"], len(look["tones"])
    for tone in range(tones):
        MODELS["block/%s_%d" % (leaves, tone)] = kit.cube(kit.block("%s_%d" % (leaves, tone)))
    BLOCKSTATES[leaves] = {"variants": {"tone=%d" % t: {"model": kit.block("%s_%d" % (leaves, t % tones))} for t in range(8)}}
    ITEMS[leaves] = "block/%s_1" % leaves
    LOOT[leaves] = kit.sheared(leaves, like + "_seed", 0.01)
    HIGHLIGHT["materials"].append(leaves)
    LANG["block.nerotrees." + leaves] = look["name"] + " Leaves"
    LANG["species.nerotrees." + guise] = look["name"]
    own = living.SPECIES[like]
    DATA["data/nerotrees/nerotrees/species/%s.json" % guise] = {
        "shape": living.shape(like), "sap": own["sap"], "bark": own["bark"][1], "job": "nerotrees:" + like,
        "gift": "nerotrees:moon_cheese", "walks": False,
        "blocks": dict({k: "nerotrees:%s_%s" % (like, k) for k in ("log", "wood", "strand", "heart")}, leaves="nerotrees:" + leaves)}
    for tag in ("minecraft:block/mineable/hoe", "minecraft:block/leaves", "minecraft:item/leaves", "nerotrees:block/living"):
        TAGS[tag] = [leaves]

# ---- what the gifts are good for -------------------------------------------------------------------------------------

RECIPES["torches_from_lantern_bud"] = kit.shapeless("minecraft:torch", 4, "misc", ["lantern_bud", "minecraft:stick"], "lantern_bud")
RECIPES["string_from_burr"] = kit.shapeless("minecraft:string", 2, "misc", ["burr"], "burr")
RECIPES["arrows_from_thorn"] = kit.shaped("minecraft:arrow", 4, "equipment", ["T", "S", "F"],
                                          {"T": "thorn", "S": "minecraft:stick", "F": "minecraft:feather"}, "thorn")
RECIPES["ice_from_frost_cone"] = kit.shaped("minecraft:ice", 1, "building", ["CC", "CC"], {"C": "frost_cone"}, "frost_cone")
RECIPES["orange_dye_from_amber_bead"] = kit.shapeless("minecraft:orange_dye", 1, "misc", ["amber_bead"], "amber_bead")
RECIPES["amethyst_from_crystal_chime"] = kit.shapeless("minecraft:amethyst_shard", 1, "misc", ["crystal_chime"], "crystal_chime")

# ---- metals -------------------------------------------------------------------------------------------------------------

# ores, what comes out, how much for one block of ore (about what Fortune III would give), its colour
METALS = {
    "iron": (["minecraft:iron_ore", "minecraft:deepslate_iron_ore"], "minecraft:raw_iron", 2, "#E8B08A"),
    "gold": (["minecraft:gold_ore", "minecraft:deepslate_gold_ore"], "minecraft:raw_gold", 2, "#FFD84A"),
    "copper": (["minecraft:copper_ore", "minecraft:deepslate_copper_ore"], "minecraft:raw_copper", 7, "#F08A5A"),
    "coal": (["minecraft:coal_ore", "minecraft:deepslate_coal_ore"], "minecraft:coal", 2, "#5E6478"),
    "redstone": (["minecraft:redstone_ore", "minecraft:deepslate_redstone_ore"], "minecraft:redstone", 9, "#F2453A"),
    "lapis": (["minecraft:lapis_ore", "minecraft:deepslate_lapis_ore"], "minecraft:lapis_lazuli", 14, "#4A78F0"),
    "diamond": (["minecraft:diamond_ore", "minecraft:deepslate_diamond_ore"], "minecraft:diamond", 2, "#5CE8E0"),
    "emerald": (["minecraft:emerald_ore", "minecraft:deepslate_emerald_ore"], "minecraft:emerald", 2, "#4CDB7C"),
    "nether_gold": (["minecraft:nether_gold_ore"], "minecraft:gold_nugget", 8, "#FFD84A"),
    "nether_quartz": (["minecraft:nether_quartz_ore"], "minecraft:quartz", 2, "#F4EEE8"),
}
for name, (ores, gives, count, colour) in METALS.items():
    DATA["data/nerotrees/nerotrees/metals/%s.json" % name] = {"ores": ores, "gives": gives, "count": count, "colour": colour}

KINDS = ("coal", "copper", "diamond", "emerald", "gold", "iron", "lapis", "quartz", "redstone")
VANILLA = [ore for ores, _, _, _ in METALS.values() for ore in ores]
FOODS = [n for n in ("applebread", "honeycomb_pod", "sun_melon", "night_plum", "moon_cheese", "void_fruit")]
TAGS.update({
    "nerotrees:item/windows": ["minecraft:glass", "minecraft:glass_pane", "minecraft:tinted_glass"]
                              + maybe("#c:glass_blocks", "#c:glass_panes", "#forge:glass", "#forge:glass_panes"),
    "nerotrees:block/gifts": sorted(GIFTS),
    "nerotrees:block/goes_along": ["#nerotrees:gifts"],
    "nerotrees:block/ancestor_passes": ["vein_root"],
    "nerotrees:block/ancestor_keeps": ["spent_stone"],
    "nerotrees:block/drinkable_ores": VANILLA + maybe("#c:ores", "#forge:ores"),
    "nerotrees:block/not_drinkable": maybe("minecraft:ancient_debris", "#c:ores/netherite_scrap"),
    "nerotrees:block/no_refill": ["#minecraft:diamond_ores", "#minecraft:emerald_ores"],
    "minecraft:block/mineable/pickaxe": ["spent_stone"],
    "minecraft:block/mineable/axe": ["vein_root", "root_hollow"],
    "nerotrees:item/grafts": [n for n in ITEMS if n.endswith("_graft")],
    "nerotrees:item/tree_foods": FOODS,
    "c:item/foods": FOODS,
    "c:item/foods/fruit": ["sun_melon", "night_plum", "void_fruit"],
    "c:item/foods/bread": ["applebread"],
    "forge:item/foods": FOODS,
})

LANG["container.nerotrees.root_hollow"] = "Root Hollow"
for key, text in {"gather": "Gathers from", "none": "No tree near", "stage": "%s, %s", "ripe": "%s ripe, %s growing",
                  "full": "Full. Ripe gifts wait on the tree"}.items():
    LANG["screen.nerotrees.hollow." + key] = text
