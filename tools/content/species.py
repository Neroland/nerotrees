"""The twelve species: their files, blocks, seeds and names. All from ``tools/species.py``."""

import species as living

from . import kit

TOOLTIPS = {
    "heartoak": "Mothers a grove and bears Heartsap",
    "veinroot": "Drinks ore through its roots",
    "larder_tree": "Bears bread, fruit and honey",
    "lantern_willow": "Glows at night. An elder can walk",
    "strider_elm": "An elder carries you and your goods",
    "hollowheart": "Keeps a dry room inside its trunk",
    "thornguard": "Defends its grove with thorns",
    "airbloom": "Makes air wherever it grows",
    "emberpalm": "Keeps its surroundings warm",
    "frostspire": "Grows in cold and calls the snow",
    "voidbloom": "Grows downwards, even over nothing",
    "chimewood": "Sings with the wind. An elder can walk",
}
WALKS = ("strider_elm", "lantern_willow", "chimewood")

BLOCKSTATES, MODELS, ITEMS, LOOT, RECIPES, TAGS, LANG, DATA = {}, {}, {}, {}, {}, {}, {}, {}
HIGHLIGHT = {"materials": []}
MOST_TONES = 8
# The pictures of a bark, as gen_textures.py names them
BARKS = ("", "_1", "_2")


def heart(name):
    """A log with a knot that glows: the glow is a second, slightly bigger skin that ignores the light."""
    side, top = kit.block(name + "_heart"), kit.block(name + "_log_top")
    faces = {d: {"texture": "#side", "cullface": d} for d in ("north", "south", "west", "east")}
    faces.update({d: {"texture": "#end", "cullface": d} for d in ("up", "down")})
    glow = {d: {"texture": "#glow", "uv": [0, 0, 16, 16]} for d in ("north", "south", "west", "east")}
    return {"parent": "minecraft:block/block",
            "textures": {"side": side, "end": top, "glow": kit.block(name + "_heart_glow"), "particle": side},
            "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": faces},
                         {"from": [-0.02, 0, -0.02], "to": [16.02, 16, 16.02], "shade": False, "light_emission": 15,
                          "faces": glow}]}


def barks(model, **turn):
    """Every bark of a log, by chance: the plain one most often."""
    return [dict({"model": kit.block(model + kind)}, **turn, **({"weight": 2} if kind == "" else {})) for kind in BARKS]


def add(name):
    look = living.SPECIES[name]
    title = look["name"]
    log, wood, leaves, strand, hearts, seed = (name + s for s in ("_log", "_wood", "_leaves", "_strand", "_heart", "_seed"))
    for kind in BARKS:
        column = {"end": kit.block(log + "_top"), "side": kit.block(log + kind)}
        MODELS["block/" + log + kind] = {"parent": "minecraft:block/cube_column", "textures": column}
        MODELS["block/" + log + "_horizontal" + kind] = {"parent": "minecraft:block/cube_column_horizontal", "textures": column}
        MODELS["block/" + wood + kind] = kit.cube(kit.block(log + kind))
    for block, lying in ((log, log + "_horizontal"), (wood, wood)):
        BLOCKSTATES[block] = {"variants": {
            "axis=x": barks(lying, x=90, y=90), "axis=y": barks(block), "axis=z": barks(lying, x=90)}}
    tones = len(look["tones"]) + len(look.get("extra", ()))
    for tone in range(tones):
        MODELS["block/%s_%d" % (leaves, tone)] = kit.cube(kit.block("%s_%d" % (leaves, tone)))
    BLOCKSTATES[leaves] = {"variants": {"tone=%d" % t: {"model": kit.block("%s_%d" % (leaves, t % tones))}
                                        for t in range(MOST_TONES)}}
    MODELS["block/" + strand] = kit.cross(kit.block(strand))
    MODELS["block/" + strand + "_end"] = kit.cross(kit.block(strand + "_end"))
    BLOCKSTATES[strand] = {"variants": {"end=false": {"model": kit.block(strand)},
                                        "end=true": {"model": kit.block(strand + "_end")}}}
    MODELS["block/" + hearts] = heart(name)
    MODELS["block/" + name + "_sprout"] = kit.cross(kit.block(name + "_sprout"))
    BLOCKSTATES[hearts] = {"variants": {"grown=false": {"model": kit.block(name + "_sprout")},
                                        "grown=true": {"model": kit.block(hearts)}}}
    ITEMS[log] = "block/" + log
    ITEMS[wood] = "block/" + wood
    ITEMS[leaves] = "block/%s_%d" % (leaves, min(1, tones - 1))
    MODELS["item/" + strand] = kit.flat(kit.block(strand + "_end"))
    MODELS["item/" + seed] = kit.flat(kit.item(seed))
    ITEMS[strand], ITEMS[seed] = "item/" + strand, "item/" + seed
    LOOT[log], LOOT[wood], LOOT[hearts] = kit.itself(log), kit.itself(wood), kit.itself(seed)
    LOOT[leaves] = kit.sheared(leaves, seed, 0.01)
    LOOT[strand] = kit.sheared(strand)
    RECIPES[wood] = kit.shaped(wood, 3, "building", ["##", "##"], {"#": log}, log)
    if kit.core_version() >= (1, 41):
        for block in (log, wood):
            RECIPES["living_planks_from_" + block] = kit.shapeless("nerolandcore:living_planks", 4, "building", [block], block)
    HIGHLIGHT["materials"] += [log, wood, leaves, strand, seed]
    LANG.update({"species.nerotrees." + name: title, "block.nerotrees." + log: title + " Log",
                 "block.nerotrees." + wood: title + " Wood", "block.nerotrees." + leaves: title + " Leaves",
                 "block.nerotrees." + strand: title + " Strand", "block.nerotrees." + hearts: title + " Heart",
                 "item.nerotrees." + seed: title + " Seed",
                 "item.nerotrees." + seed + ".tooltip": TOOLTIPS[name]})
    DATA["data/nerotrees/nerotrees/species/%s.json" % name] = {
        "shape": living.shape(name), "sap": look["sap"], "bark": look["bark"][1], "job": "nerotrees:" + name,
        "gift": "nerotrees:" + living.GIFTS[name], "walks": name in WALKS}


for species_name in living.SPECIES:
    add(species_name)

LANG["tooltip.nerotrees.cross"] = "Crossed: leaves of %s, gift of %s"
LANG["tooltip.nerotrees.same"] = "Grows into the very tree it came from"

NAMES = list(living.SPECIES)
WOODS = [n + s for n in NAMES for s in ("_log", "_wood")]
LEAVES = [n + "_leaves" for n in NAMES]
STRANDS = [n + "_strand" for n in NAMES]
HEARTS = [n + "_heart" for n in NAMES]


def maybe(*ids):
    """Ids that some Minecraft version does not have."""
    return [{"id": i, "required": False} for i in ids]


TAGS.update({
    "minecraft:block/mineable/axe": WOODS + HEARTS,
    "minecraft:block/mineable/hoe": LEAVES + STRANDS,
    "minecraft:block/logs": WOODS,
    "minecraft:block/logs_that_burn": WOODS,
    "minecraft:item/logs": WOODS,
    "minecraft:item/logs_that_burn": WOODS,
    "minecraft:block/leaves": LEAVES,
    "minecraft:item/leaves": LEAVES,
    "minecraft:block/climbable": STRANDS,
    "nerotrees:block/living": WOODS + HEARTS + LEAVES + STRANDS,
    "nerotrees:block/living_logs": WOODS + HEARTS,
    "nerotrees:item/living_logs": WOODS,
    "neroland:item/living_logs": WOODS,
    "nerotrees:item/seeds": [n + "_seed" for n in NAMES],
    "nerotrees:block/grows_on": ["#minecraft:dirt", "minecraft:grass_block", "minecraft:podzol", "minecraft:mycelium",
                                 "minecraft:farmland", "#minecraft:sand", "minecraft:gravel", "minecraft:snow_block",
                                 "minecraft:end_stone", "#minecraft:nylium", "minecraft:soul_sand",
                                 "minecraft:soul_soil", "#minecraft:base_stone_overworld"]
                                + maybe("minecraft:mud", "minecraft:muddy_mangrove_roots", "minecraft:moss_block",
                                        "minecraft:pale_moss_block", "#neroland:space/ground"),
    "nerotrees:block/roots_pass": ["#nerotrees:grows_on", "#minecraft:base_stone_nether", "#minecraft:terracotta",
                                   "minecraft:clay", "minecraft:calcite", "minecraft:sandstone",
                                   "minecraft:red_sandstone", "minecraft:dirt_path", "minecraft:packed_ice",
                                   "minecraft:magma_block"],
    "nerotrees:block/makes_way": ["#minecraft:small_flowers", "minecraft:sunflower", "minecraft:lilac",
                                  "minecraft:rose_bush", "minecraft:peony", "minecraft:sweet_berry_bush",
                                  "minecraft:brown_mushroom", "minecraft:red_mushroom", "minecraft:sugar_cane",
                                  "minecraft:bamboo", "minecraft:cactus", "minecraft:azalea",
                                  "minecraft:flowering_azalea", "minecraft:moss_carpet"]
                                 + maybe("minecraft:pale_moss_carpet", "minecraft:leaf_litter", "minecraft:pink_petals",
                                         "minecraft:wildflowers", "minecraft:pitcher_plant"),
})
