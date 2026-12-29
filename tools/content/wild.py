"""Living trees in new chunks: which species grows in which biomes, and the feature that puts them there."""

from . import kit
from .species import maybe

TAGS, DATA = {}, {}


def nerospace(*planets):
    """The biomes of planets, for those who have them, with what they become when somebody makes them green."""
    out = []
    for planet, biomes in planets:
        out += ["nerospace:" + planet] + ["nerospace:%s_%s" % (planet, b) for b in biomes]
        out += ["nerospace:terraformed_%s_%s" % (planet, b) for b in ("hydrated", "rooted", "living")]
    return maybe(*out)


# A tag, its species, how much of the forest's number of trees grows there, and its biomes.
WILD = [
    ("heartoak", "heartoak", 0.85, ["minecraft:forest", "minecraft:flower_forest"] + maybe("minecraft:dappled_forest")),
    ("heartoak_open", "heartoak", 0.2, ["minecraft:plains", "minecraft:sunflower_plains"]),
    ("heartoak_dark", "heartoak", 0.2, ["minecraft:dark_forest"]),
    ("veinroot", "veinroot", 0.85, ["#minecraft:is_hill"]),
    ("larder_tree", "larder_tree", 0.3, ["minecraft:plains", "minecraft:sunflower_plains", "#minecraft:is_savanna"]),
    ("lantern_willow", "lantern_willow", 0.9, ["minecraft:swamp", "minecraft:mangrove_swamp"]),
    ("lantern_willow_banks", "lantern_willow", 0.5, ["minecraft:river"]),
    ("strider_elm", "strider_elm", 0.9, ["minecraft:birch_forest", "minecraft:old_growth_birch_forest"]),
    ("strider_elm_old", "strider_elm", 0.4, ["minecraft:old_growth_pine_taiga", "minecraft:old_growth_spruce_taiga"]),
    ("strider_elm_young", "strider_elm", 0.15, ["minecraft:forest"]),
    ("hollowheart", "hollowheart", 0.35, ["minecraft:dark_forest"] + maybe("minecraft:pale_garden")),
    ("thornguard", "thornguard", 0.5, ["#minecraft:is_badlands", "#minecraft:is_taiga"]),
    ("airbloom", "airbloom", 0.5, ["#minecraft:is_mountain", "minecraft:grove"]),
    ("emberpalm", "emberpalm", 0.8, nerospace(("cindara", ("ember_plains", "sulfur_vents")))),
    ("frostspire", "frostspire", 0.8, nerospace(("glacira", ("methane_shore", "spires")))),
    ("voidbloom", "voidbloom", 0.8, nerospace(("nyxara", ("dayside", "nightside", "twilight_band")))),
    ("chimewood", "chimewood", 0.8, nerospace(("greenxertz", ("fungal_depths", "spore_marsh")))),
]
FEATURE = {"type": "nerotrees:wild_tree"}
KINDS = []
for tag, species, chance, biomes in WILD:
    TAGS["nerotrees:worldgen/biome/wild/" + tag] = biomes
    KINDS.append({"species": "nerotrees:" + species, "biomes": "#nerotrees:wild/" + tag, "chance": chance})
    if species == "veinroot":
        KINDS[-1]["over_ore"] = True
TAGS["nerotrees:worldgen/biome/grows_wild"] = ["#nerotrees:wild/" + w[0] for w in WILD]

# The ground of other worlds. The ores: Minecraft's own, and everybody's.
GROUND = maybe("nerospace:ashstone", "nerospace:permafrost", "nerospace:packed_cryo_ice", "nerospace:nyx_stone",
               "nerospace:xertz_soil", "minecraft:rooted_dirt")
TAGS["nerotrees:block/grows_on"] = GROUND
TAGS["nerotrees:block/shows_ore"] = ["#minecraft:%s_ores" % o for o in (
    "coal", "iron", "copper", "gold", "redstone", "lapis", "diamond", "emerald")] + maybe("#c:ores")

# From Minecraft 26.3 a feature is one file; before, a configured feature.
DATA["26.3:data/nerotrees/worldgen/feature/wild_tree.json"] = dict(FEATURE, kinds=KINDS)
DATA["data/nerotrees/worldgen/configured_feature/wild_tree.json"] = dict(FEATURE, config={"kinds": KINDS})
DATA["data/nerotrees/worldgen/placed_feature/wild_tree.json"] = {"feature": "nerotrees:wild_tree", "placement": []}
for loader in ("neoforge", "forge"):
    DATA["data/nerotrees/%s/biome_modifier/wild_tree.json" % loader] = {
        "type": loader + ":add_features", "biomes": "#nerotrees:grows_wild", "features": "nerotrees:wild_tree",
        "step": "fluid_springs"}

# Whose sap runs in which wood once it is awake. Wood of other mods has that of a Heartoak.
LOGS = {
    "heartoak": ["#minecraft:oak_logs"],
    "strider_elm": ["#minecraft:birch_logs", maybe("#minecraft:poplar_logs")[0]],
    "thornguard": ["#minecraft:spruce_logs"],
    "larder_tree": ["#minecraft:jungle_logs", "#minecraft:acacia_logs"],
    "hollowheart": ["#minecraft:dark_oak_logs", maybe("#minecraft:pale_oak_logs")[0]],
    "lantern_willow": ["#minecraft:mangrove_logs"],
    "airbloom": ["#minecraft:cherry_logs"],
}
for name, logs in LOGS.items():
    TAGS["nerotrees:block/wakes/" + name] = logs

ITEMS = {"paper_bark": "item/paper_bark"}
MODELS = {"item/paper_bark": kit.flat(kit.item("paper_bark"))}
HIGHLIGHT = {"materials": ["paper_bark"]}
RECIPES = {"paper_from_bark": kit.shapeless("minecraft:paper", 1, "misc", ["paper_bark"], "paper_bark")}
LANG = {
    "item.nerotrees.paper_bark": "Paper Bark",
    "item.nerotrees.paper_bark.tooltip": "Birch leaves drop a strip now and then. It makes paper.",
    "nerotrees.wake.no_tree": "The sap finds no tree in this wood.",
    "nerotrees.wake.no_ground": "This tree does not stand on living ground.",
    "nerotrees.wake.awake": "This tree is awake already.",
    "nerotrees.wake.claimed": "This tree stands on somebody else's land.",
}
