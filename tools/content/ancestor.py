"""The Ancestor: silver wood, the walls and things in its roots, its Heart and its seed."""

import species as living

from . import kit
from .species import maybe

BLOCKSTATES, MODELS, ITEMS, LOOT, RECIPES, TAGS, LANG, DATA = {}, {}, {}, {}, {}, {}, {}, {}
HIGHLIGHT = {"materials": [], "tools": []}

METALS = ("coal", "iron", "copper", "gold", "redstone", "lapis", "diamond", "emerald", "quartz", "amethyst")
TONES = 5
SCENES = 6
SIDES = ("north", "south", "west", "east", "up", "down")


def glowing(name, glow=None):
    """A block with a second skin that ignores the light."""
    side = kit.block(name)
    return {"parent": "minecraft:block/block",
            "textures": {"all": side, "glow": kit.block(glow or name + "_glow"), "particle": side},
            "elements": [{"from": [0, 0, 0], "to": [16, 16, 16],
                          "faces": {d: {"texture": "#all", "cullface": d} for d in SIDES}},
                         {"from": [-0.02] * 3, "to": [16.02] * 3, "shade": False, "light_emission": 15,
                          "faces": {d: {"texture": "#glow", "uv": [0, 0, 16, 16], "cullface": d} for d in SIDES}}]}


def lit(texture, how=12):
    """A cube that shines a little by itself."""
    return {"parent": "minecraft:block/block", "textures": {"all": texture, "particle": texture},
            "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "light_emission": how,
                          "faces": {d: {"texture": "#all", "cullface": d} for d in SIDES}}]}


def lit_cross(texture, how=12):
    planes = []
    for a, b, faces in (([0.8, 0, 8], [15.2, 16, 8], ("north", "south")), ([8, 0, 0.8], [8, 16, 15.2], ("west", "east"))):
        planes.append({"from": a, "to": b, "shade": False, "light_emission": how,
                       "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": 45, "rescale": True},
                       "faces": {d: {"uv": [0, 0, 16, 16], "texture": "#cross"} for d in faces}})
    return {"ambientocclusion": False, "textures": {"cross": texture, "particle": texture}, "elements": planes}


def simple(name, title, model=None, loot=None, item=None):
    MODELS["block/" + name] = model or kit.cube(kit.block(name))
    BLOCKSTATES[name] = {"variants": {"": {"model": kit.block(name)}}}
    named(name, title, loot, item or "block/" + name)


def named(name, title, loot, item):
    ITEMS[name] = item
    LOOT[name] = loot or kit.itself(name)
    LANG["block.nerotrees." + name] = title
    HIGHLIGHT["materials"].append(name)


def picture(name, texture):
    """Its item is a flat picture."""
    MODELS["item/" + name] = kit.flat(kit.block(texture))
    return "item/" + name


# ---- wood -----------------------------------------------------------------------------------------------------

column = {"end": kit.block("silver_bark_top"), "side": kit.block("silver_bark")}
MODELS["block/silver_bark"] = {"parent": "minecraft:block/cube_column", "textures": column}
MODELS["block/silver_bark_horizontal"] = {"parent": "minecraft:block/cube_column_horizontal", "textures": column}
BLOCKSTATES["silver_bark"] = {"variants": {
    "axis=x": {"model": kit.block("silver_bark_horizontal"), "x": 90, "y": 90}, "axis=y": {"model": kit.block("silver_bark")},
    "axis=z": {"model": kit.block("silver_bark_horizontal"), "x": 90}}}
named("silver_bark", "Silver Bark", None, "block/silver_bark")
simple("silver_wood", "Silver Wood")
simple("root_wood", "Root Wood")
simple("root_rib", "Old Root")
simple("root_path", "Root Path")
simple("cracked_wood", "Singing Wood")
simple("charred_wood", "Charred Wood")
simple("sap_vein", "Sap Vein", glowing("sap_vein"))
simple("scar_vein", "Scar Vein", glowing("scar_vein"))
simple("glow_moss", "Glowing Moss", glowing("glow_moss"))

for half in ("bottom", "top"):
    MODELS["block/root_path_slab" + ("" if half == "bottom" else "_top")] = {
        "parent": "minecraft:block/slab" + ("" if half == "bottom" else "_top"),
        "textures": {k: kit.block("root_path") for k in ("bottom", "top", "side")}}
BLOCKSTATES["root_path_slab"] = {"variants": {
    "type=bottom": {"model": kit.block("root_path_slab")}, "type=top": {"model": kit.block("root_path_slab_top")},
    "type=double": {"model": kit.block("root_path")}}}


def slab():
    entry = {"type": "minecraft:item", "name": kit.rid("root_path_slab")}
    double = {"block": kit.rid("root_path_slab"), "properties": {"type": "double"}}
    return kit._tables(
        [{"rolls": 1.0, "entries": [dict(entry, functions=[
            {"function": "minecraft:set_count", "count": 2.0, "add": False,
             "conditions": [dict(double, condition="minecraft:block_state_property")]}])]}],
        [{"rolls": 1, "entries": [
            {"type": "minecraft:alternatives", "children": [
                dict(entry, condition={"type": "minecraft:match_block", "blocks": double["block"],
                                       "state": double["properties"]},
                     modifier={"type": "minecraft:set_count", "count": 2}), entry]}]}])


named("root_path_slab", "Root Path Slab", slab(), "block/root_path_slab")

# ---- doors, knots and amber -----------------------------------------------------------------------------------


def door(gift):
    faces = {d: {"texture": "#side", "uv": [0, 0, 16, 16]} for d in SIDES}
    shine = [{"from": [0, 0, 3.98], "to": [16, 16, 12.02], "shade": False, "light_emission": 15,
              "faces": {d: {"texture": "#glow", "uv": [0, 0, 16, 16]} for d in ("north", "south")}}]
    return {"parent": "minecraft:block/block",
            "textures": {"side": kit.block("sap_door"), "glow": kit.block("sap_door_gift" if gift else "sap_door_glow"),
                         "particle": kit.block("sap_door")},
            "elements": [{"from": [0, 0, 4], "to": [16, 16, 12], "faces": faces}] + shine}


MODELS["block/sap_door"], MODELS["block/sap_door_gift"] = door(False), door(True)
BLOCKSTATES["sap_door"] = {"variants": {
    "axis=%s,loves=%d" % (axis, loves): dict({"model": kit.block("sap_door_gift" if loves else "sap_door")},
                                             **({"y": 90} if axis == "x" else {}))
    for axis in "xz" for loves in range(len(living.SPECIES) + 1)}}
named("sap_door", "Sap Door", kit.itself("silver_bark"), "block/sap_door")

MODELS["block/sap_knot"] = glowing("sap_knot")
MODELS["block/sap_knot_empty"] = kit.cube(kit.block("sap_knot_empty"))
BLOCKSTATES["sap_knot"] = {"variants": {"full=true": {"model": kit.block("sap_knot")},
                                        "full=false": {"model": kit.block("sap_knot_empty")}}}
named("sap_knot", "Sap Knot", kit.itself("root_wood"), "block/sap_knot")

simple("amber", "Amber", lit(kit.block("amber"), 4))
simple("amber_lamp", "Amber Lamp", lit(kit.block("amber_lamp"), 15))
for n in range(SCENES):
    MODELS["block/amber_scene_%d" % n] = lit(kit.block("amber_scene_%d" % n), 13)
BLOCKSTATES["amber_scene"] = {"variants": {"scene=%d" % n: {"model": kit.block("amber_scene_%d" % n)} for n in range(SCENES)}}
named("amber_scene", "Memory in Amber", kit.itself("amber"), "block/amber_scene_0")

# ---- crystals, strands and caps -------------------------------------------------------------------------------

for metal in METALS:
    MODELS["block/geode_" + metal] = kit.cube(kit.block("geode_" + metal))
    MODELS["block/crystal_" + metal] = lit_cross(kit.block("crystal_" + metal), 11)
BLOCKSTATES["geode_stone"] = {"variants": {"metal=" + m: {"model": kit.block("geode_" + m)} for m in METALS}}
TURNS = {"up": {}, "down": {"x": 180}, "north": {"x": 90}, "south": {"x": 90, "y": 180}, "west": {"x": 90, "y": 270},
         "east": {"x": 90, "y": 90}}
BLOCKSTATES["crystal_cluster"] = {"variants": {"facing=%s,metal=%s" % (f, m): dict({"model": kit.block("crystal_" + m)}, **turn)
                                               for f, turn in TURNS.items() for m in METALS}}
GIVES = {"coal": ("minecraft:coal", 1, 2), "iron": ("minecraft:raw_iron", 1, 2), "copper": ("minecraft:raw_copper", 2, 4),
         "gold": ("minecraft:raw_gold", 1, 2), "redstone": ("minecraft:redstone", 2, 5), "lapis": ("minecraft:lapis_lazuli", 2, 5),
         "diamond": ("minecraft:diamond", 1, 1), "emerald": ("minecraft:emerald", 1, 1), "quartz": ("minecraft:quartz", 1, 3),
         "amethyst": ("minecraft:amethyst_shard", 1, 3)}


def stack(name, least, most, weight=None):
    """An entry in both formats."""
    entry = {"type": "minecraft:item", "name": kit.rid(name)}
    if weight:
        entry["weight"] = weight
    if (least, most) == (1, 1):
        return entry, dict(entry)
    count = {"type": "minecraft:uniform", "min": least, "max": most}
    return (dict(entry, functions=[{"function": "minecraft:set_count", "count": count}]),
            dict(entry, modifier={"type": "minecraft:set_count", "count": count}))


def crystals():
    old, new = [], []
    for metal, what in GIVES.items():
        a, b = stack(*what)
        need = {"block": kit.rid("crystal_cluster"), "properties": {"metal": metal}}
        old.append(dict(a, conditions=[dict(need, condition="minecraft:block_state_property")]))
        new.append(dict(b, condition={"type": "minecraft:match_block", "blocks": need["block"],
                                      "state": need["properties"]}))
    return kit._tables([{"rolls": 1.0, "entries": [{"type": "minecraft:alternatives", "children": old}]}],
                       [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": new}]}])


named("geode_stone", "Geode Stone", None, "block/geode_amethyst")
named("crystal_cluster", "Metal Crystals", crystals(), picture("crystal_cluster", "crystal_amethyst"))

for tone in range(TONES):
    MODELS["block/glow_strand_%d" % tone] = lit_cross(kit.block("glow_strand_%d" % tone))
    MODELS["block/glow_strand_%d_end" % tone] = lit_cross(kit.block("glow_strand_%d_end" % tone), 15)
    MODELS["block/glow_cap_%d" % tone] = lit_cross(kit.block("glow_cap_%d" % tone), 13)
    MODELS["block/glow_fern_%d" % tone] = lit_cross(kit.block("glow_fern_%d" % tone), 9)
BLOCKSTATES["glow_fern"] = {"variants": {"tone=%d" % t: {"model": kit.block("glow_fern_%d" % t)} for t in range(TONES)}}
BLOCKSTATES["glow_strand"] = {"variants": {"end=%s,tone=%d" % (str(end).lower(), t): {
    "model": kit.block("glow_strand_%d%s" % (t, "_end" if end else ""))} for end in (False, True) for t in range(TONES)}}
BLOCKSTATES["glow_cap"] = {"variants": {"tone=%d" % t: {"model": kit.block("glow_cap_%d" % t)} for t in range(TONES)}}
named("glow_strand", "Glowing Strand", None, picture("glow_strand", "glow_strand_0_end"))
named("glow_fern", "Glowing Fern", None, picture("glow_fern", "glow_fern_0"))
named("glow_cap", "Glowing Cap", None, picture("glow_cap", "glow_cap_1"))

# ---- the Heart and its seed -----------------------------------------------------------------------------------

MODELS["block/ancestor_heart"] = glowing("ancestor_heart")
MODELS["block/ancestor_heart_asleep"] = kit.cube(kit.block("ancestor_heart"))
BLOCKSTATES["ancestor_heart"] = {"variants": {"awake=true": {"model": kit.block("ancestor_heart")},
                                              "awake=false": {"model": kit.block("ancestor_heart_asleep")}}}
named("ancestor_heart", "Ancestor Heart", kit._tables([], []), "block/ancestor_heart")

MODELS["item/ancestor_seed"] = kit.flat(kit.item("ancestor_seed"))
ITEMS["ancestor_seed"] = "item/ancestor_seed"
HIGHLIGHT["tools"].append("ancestor_seed")

# ---- recipes --------------------------------------------------------------------------------------------------

RECIPES["silver_wood"] = kit.shapeless("silver_wood", 4, "building", ["silver_bark"], "silver_bark")
RECIPES["root_path"] = kit.shaped("root_path", 4, "building", ["##", "##"], {"#": "root_wood"}, "root_wood")
RECIPES["root_path_slab"] = kit.shaped("root_path_slab", 6, "building", ["###"], {"#": "root_path"}, "root_path")
RECIPES["amber_lamp"] = kit.shaped("amber_lamp", 2, "building", [" a ", "ata", " a "],
                                   {"a": "amber", "t": "minecraft:glowstone_dust"}, "amber")

# ---- what lies in the knots: the deeper, the better -----------------------------------------------------------

SEEDS = [(n + "_seed", 1, 1, 1) for n in living.SPECIES]
FINDS = {
    "shallow": (((2, 3), [("amber", 1, 3, 10), ("minecraft:raw_copper", 2, 6, 8), ("minecraft:raw_iron", 1, 4, 8),
                          ("minecraft:apple", 1, 3, 6), ("minecraft:honey_bottle", 1, 2, 5), ("minecraft:glow_berries", 2, 5, 6),
                          ("minecraft:amethyst_shard", 2, 4, 5)]),),
    "middle": (((3, 4), [("amber", 2, 4, 8), ("minecraft:raw_gold", 2, 5, 8), ("minecraft:raw_iron", 3, 7, 8),
                         ("minecraft:lapis_lazuli", 4, 9, 7), ("minecraft:amethyst_shard", 3, 8, 6), ("amber_lamp", 1, 2, 4),
                         ("minecraft:name_tag", 1, 1, 2), ("minecraft:golden_carrot", 2, 5, 5), ("minecraft:emerald", 1, 3, 4)]),
               ((0, 1), SEEDS)),
    "deep": (((4, 5), [("minecraft:diamond", 1, 3, 7), ("minecraft:emerald", 2, 6, 7), ("minecraft:experience_bottle", 3, 8, 8),
                       ("minecraft:golden_apple", 1, 2, 5), ("minecraft:raw_gold", 4, 9, 7), ("minecraft:echo_shard", 1, 2, 3),
                       ("amber_lamp", 2, 4, 5), ("minecraft:ancient_debris", 1, 1, 1)]),
             ((1, 2), SEEDS)),
}
# Nine kinds of relic against so many empty places: one deep knot in five.
NO_RELIC = 36
for name, pools in FINDS.items():
    both = ([], [])
    for (least, most), what in pools:
        entries = [stack(*one) for one in what]
        for i in (0, 1):
            both[i].append({"rolls": {"type": "minecraft:uniform", "min": least, "max": most}, "entries": [e[i] for e in entries]})
    if name == "deep":
        # With NeroRuins, an old thing lies among the deepest roots now and then. Without it, nothing does.
        for one, tag in zip(both, ({"name": "nerotrees:old_relics"}, {"items": "#nerotrees:old_relics"})):
            one.append({"rolls": 1, "entries": [
                {"type": "minecraft:tag", "expand": True, **tag},
                {"type": "minecraft:empty", "weight": NO_RELIC}]})
    for i, where in enumerate(("", "26.3:")):
        DATA["%sdata/nerotrees/loot_table/ancestor/%s.json" % (where, name)] = {"type": "minecraft:chest", "pools": both[i]}

# ---- tags -----------------------------------------------------------------------------------------------------

WOOD = ["silver_bark", "silver_wood", "root_wood", "root_rib", "root_path", "root_path_slab", "cracked_wood", "charred_wood",
        "sap_vein", "scar_vein", "sap_door", "sap_knot"]
OTHER = ["amber", "amber_lamp", "amber_scene", "geode_stone", "crystal_cluster", "glow_strand", "glow_cap", "glow_fern",
         "glow_moss", "ancestor_heart"]
TAGS.update({
    "minecraft:block/mineable/axe": WOOD,
    "minecraft:block/mineable/pickaxe": ["amber", "amber_lamp", "amber_scene", "geode_stone", "crystal_cluster"],
    "minecraft:block/mineable/hoe": ["glow_moss"],
    "minecraft:block/slabs": ["root_path_slab"],
    "minecraft:item/slabs": ["root_path_slab"],
    "minecraft:block/climbable": ["glow_strand"],
    "nerotrees:block/ancestor": WOOD + OTHER,
    "nerotrees:block/ancestor_passes": ["#nerotrees:roots_pass", "#minecraft:base_stone_overworld", "#minecraft:base_stone_nether",
                                        "#minecraft:ice", "#minecraft:snow", "minecraft:dripstone_block",
                                        "minecraft:pointed_dripstone", "minecraft:amethyst_block", "minecraft:smooth_basalt",
                                        "minecraft:mud", "minecraft:moss_block", "minecraft:sculk", "minecraft:sculk_vein",
                                        "minecraft:glow_lichen", "minecraft:cave_vines", "minecraft:cave_vines_plant",
                                        "minecraft:small_dripleaf", "minecraft:big_dripleaf", "minecraft:big_dripleaf_stem",
                                        "minecraft:spore_blossom", "minecraft:hanging_roots", "minecraft:rooted_dirt",
                                        "minecraft:vine", "minecraft:obsidian", "minecraft:kelp", "minecraft:kelp_plant",
                                        "minecraft:seagrass", "minecraft:tall_seagrass", "minecraft:infested_stone",
                                        "minecraft:infested_deepslate"]
    + maybe("minecraft:sulfur", "minecraft:cinnabar"),
    "nerotrees:block/ancestor_keeps": ["#minecraft:coal_ores", "#minecraft:iron_ores", "#minecraft:copper_ores",
                                       "#minecraft:gold_ores", "#minecraft:redstone_ores", "#minecraft:lapis_ores",
                                       "#minecraft:diamond_ores", "#minecraft:emerald_ores", "minecraft:raw_iron_block",
                                       "minecraft:raw_copper_block"]
    + maybe("#c:ores"),
})

# ---- texts ----------------------------------------------------------------------------------------------------

LANG.update({
    "item.nerotrees.ancestor_seed": "Ancestor Seed",
    "item.nerotrees.ancestor_seed.tooltip": "Remembers the tree it came from",
    "tooltip.nerotrees.ancestor": "Grows into the same %s, face and all",
    "tooltip.nerotrees.ancestor_gift": "Keeps the gift of the %s",
    "nerotrees.ancestor.ready": "This tree has lived a long life. Sneak and lay an empty hand on it when you are ready.",
    "nerotrees.ancestor.ask": "It will bloom one last time and open its roots. Lay your hand on it again to let it go.",
    "nerotrees.ancestor.agreed": "The tree closes its eyes. Its roots begin to stir.",
    "nerotrees.ancestor.shallow": "The ground here is too thin for its roots to open",
    "nerotrees.ancestor.opened": "A door has opened between the roots",
    "nerotrees.ancestor.seed_given": "The Heart gives you its seed. Follow the light back up.",
    "nerotrees.ancestor.taken": "The Heart has given its seed. It rests now.",
    "nerotrees.ancestor.far.none": "The roots feel no wild Ancestor near here",
    "nerotrees.ancestor.far.here": "A wild Ancestor sleeps right here",
    "nerotrees.ancestor.far.way": "The roots feel a wild Ancestor to the %s, about %s blocks away",
    "nerotrees.way.north": "north",
    "nerotrees.way.north_east": "north-east",
    "nerotrees.way.east": "east",
    "nerotrees.way.south_east": "south-east",
    "nerotrees.way.south": "south",
    "nerotrees.way.south_west": "south-west",
    "nerotrees.way.west": "west",
    "nerotrees.way.north_west": "north-west",
    "nerotrees.sap_door.pulse": "This door opens with every pulse of sap. Wait for it.",
    "nerotrees.sap_door.loves": "This door remembers something the tree loved: %s",
    "nerotrees.amber.scene.0": "The day it opened its first leaf",
    "nerotrees.amber.scene.1": "The spring it bloomed",
    "nerotrees.amber.scene.2": "A long rain after a dry summer",
    "nerotrees.amber.scene.3": "Friends that grew up beside it",
    "nerotrees.amber.scene.4": "The first gift it gave away",
    "nerotrees.amber.scene.5": "The night it went for a walk",
})

# ---- wild ones --------------------------------------------------------------------------------------------------

# Where one may stand; and where its roots may go on, which is under everything.
TAGS["nerotrees:worldgen/biome/wild_ancestor"] = [
    "#minecraft:is_forest", "#minecraft:is_taiga", "#minecraft:is_savanna", "#minecraft:is_jungle", "minecraft:plains",
    "minecraft:sunflower_plains", "minecraft:meadow", "minecraft:cherry_grove", "minecraft:swamp", "minecraft:snowy_plains"]
TAGS["nerotrees:worldgen/biome/wild_ancestor_roots"] = ["#minecraft:is_overworld"]
# From Minecraft 26.3 a feature is one file; before, a configured feature.
DATA["26.3:data/nerotrees/worldgen/feature/wild_ancestor.json"] = {"type": "nerotrees:wild_ancestor"}
DATA["data/nerotrees/worldgen/configured_feature/wild_ancestor.json"] = {"type": "nerotrees:wild_ancestor", "config": {}}
DATA["data/nerotrees/worldgen/placed_feature/wild_ancestor.json"] = {"feature": "nerotrees:wild_ancestor", "placement": []}
for loader in ("neoforge", "forge"):
    DATA["data/nerotrees/%s/biome_modifier/wild_ancestor.json" % loader] = {
        "type": loader + ":add_features", "biomes": "#nerotrees:wild_ancestor_roots", "features": "nerotrees:wild_ancestor",
        "step": "fluid_springs"}
