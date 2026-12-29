"""What NeroTrees brings to the other Neroland mods, as data they read when they are installed: tags, dishes, contracts,
prices, events and stories. Nothing here is needed by NeroTrees itself."""

import species as living

from . import NS, kit
from .species import maybe

NAMES = list(living.SPECIES)
SEEDS = [n + "_seed" for n in NAMES]
MODELS, ITEMS, RECIPES, LANG, DATA = {}, {}, {}, {}, {}
HIGHLIGHT = {"materials": []}

# ---- two dishes: on a crafting table one at a time, in a NeroAgriculture kitchen for the whole table ------------------

MEALS = {
    "grove_platter": ("Grove Platter", "Applebread, moon cheese and honey, all from the same garden",
                      {"applebread": 1, "moon_cheese": 1, "honeycomb_pod": 1}, 3, 200, "Three gifts of three grown trees"),
    "plum_tart": ("Night Plum Tart", "Clears your eyes at dusk", {"night_plum": 2, "minecraft:wheat": 2, "minecraft:egg": 1}, 3,
                  240, "What a Larder Tree bears at night, on a crust"),
}
for name, (title, tooltip, parts, serves, time, hint) in MEALS.items():
    MODELS["item/" + name] = kit.flat(kit.item(name))
    ITEMS[name] = "item/" + name
    HIGHLIGHT["materials"].append(name)
    LANG["item.nerotrees." + name] = title
    LANG["item.nerotrees.%s.tooltip" % name] = tooltip
    LANG["meal.nerotrees.%s.hint" % name] = hint
    RECIPES[name] = kit.shapeless(name, 1, "misc", [i for i, n in parts.items() for _ in range(n)], next(iter(parts)))
    DATA["data/nerotrees/neroagriculture/meals/%s.json" % name] = {
        "result": kit.rid(name), "serves": serves, "time": time,
        "ingredients": [{"item": kit.rid(i), "count": n} for i, n in parts.items()]}

# ---- tags --------------------------------------------------------------------------------------------------------------

TAGS = {
    "nerotrees:item/tree_foods": list(MEALS),
    "c:item/foods": list(MEALS),
    "forge:item/foods": list(MEALS),
    "neroagriculture:item/meals": list(MEALS),
    # NeroAgriculture's fertilisers feed trees, in a hand and in a Grove Tender; an elder helps its crops along.
    "nerotrees:item/fertiliser": maybe("#neroagriculture:fertilisers"),
    "nerotrees:block/elders_help": ["#minecraft:crops"] + maybe(
        "neroagriculture:alien_crop", "neroagriculture:engineered_food_crop", "neroagriculture:prospora_crop",
        "neroagriculture:resource_crop"),
    # NeroTech: Heartsap boils to resin, and burns in a Bio Generator with the nuts of an Emberpalm.
    "nerotech:item/bio_fuels": maybe("#neroland:heartsap") + ["ember_nut"],
    "nerotech:item/inputs/resin_source": maybe("#neroland:heartsap") + ["amber_bead"],
    "neroland:block/living_logs": ["#nerotrees:living_logs"],
    # NeroShips: a hull of this closes its own holes. A Heart is no hull.
    "neroland:block/living_wood": [n + s for n in NAMES for s in ("_log", "_wood")],
    "nerostorage:item/pouch/seeds": ["#nerotrees:seeds"],
    # The Heart is the tree: nothing carries it away.
    "nerostorage:block/dolly_blacklist": [n + "_heart" for n in NAMES],
    "neroruins:item/loot/seeds_ancient": ["heartoak_seed", "veinroot_seed", "hollowheart_seed", "ancestor_seed"],
    # What may lie among the deepest roots of an Ancestor beside its own finds.
    "nerotrees:item/old_relics": maybe("#neroruins:relics"),
    "neroeconomy:item/never_commodity": ["ring_slice", "ancestor_seed"],
}

# ---- NeroTech: Frost Cones chill coolant ------------------------------------------------------------------------------

DATA["data/nerotrees/recipe/compat/nerotech/reacting_cryo_coolant_from_frost_cones.json"] = {
    "type": "nerotech:reacting",
    "conditions": [{"type": "forge:mod_loaded", "modid": "nerotech"}],
    "forge:condition": {"type": "forge:mod_loaded", "modid": "nerotech"},
    "neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": "nerotech"}],
    "fabric:load_conditions": [{"condition": "fabric:all_mods_loaded", "values": ["nerotech"]}],
    "items": [{"ingredient": "nerotrees:frost_cone", "count": 4}, {"ingredient": "nerolandcore:heartsap", "count": 1}],
    "fluid_in": {"id": "minecraft:water", "amount": 1000},
    "fluid_out": {"id": "nerotech:cryo_coolant", "amount": 1000},
    "energy": 40, "time": 400}

# ---- NeroFactions: what the Terraforming Authority and the Free Colonists ask for ------------------------------------------

CONTRACTS = {
    "terraforming_authority/tree_seeds": ("deliver", "#nerotrees:seeds", 4, 45, 25, 0),
    "terraforming_authority/heartsap": ("deliver", "nerolandcore:heartsap", 8, 55, 35, 1),
    "terraforming_authority/air_pods": ("deliver", "nerotrees:air_pod", 12, 60, 40, 2),
    "free_colonists/tree_foods": ("deliver", "#nerotrees:tree_foods", 16, 45, 25, 0),
    "free_colonists/grove_platter": ("craft", "nerotrees:grove_platter", 4, 50, 30, 1),
    "miner_union/ember_nuts": ("deliver", "nerotrees:ember_nut", 24, 45, 30, 1),
}
for path, (kind, target, count, reputation, credits, tier) in CONTRACTS.items():
    DATA["/".join(("data/nerotrees/nerofactions", "contracts", path + ".json"))] = {
        "faction": "nerofactions:" + path.split("/")[0], "type": kind, "target": target, "count": count,
        "reputation": reputation, "credits": credits, "min_tier": tier, "max_tier": 4, "weight": 1}

# ---- NeroEconomy: prices -------------------------------------------------------------------------------------------------

PRICES = {"applebread": (4, 64), "honeycomb_pod": (5, 48), "sun_melon": (4, 48), "night_plum": (4, 48), "moon_cheese": (9, 32),
          "lantern_bud": (3, 64), "amber_bead": (8, 32), "burr": (3, 64), "thorn": (3, 64), "air_pod": (5, 48),
          "ember_nut": (5, 64), "frost_cone": (4, 48), "void_fruit": (10, 24), "crystal_chime": (9, 24)}


def ware(name, price, demand, kind, house, sector):
    return {"item": kit.rid(name), "reference_price": price, "npc_daily_demand": demand, "class": kind, "house": house,
            "sector": sector, "required": False}


DATA["data/nerotrees/neroeconomy/commodities/nerotrees.json"] = {"commodities": [
    ware(n, price, demand, "farmable", "growers", "farming") for n, (price, demand) in PRICES.items()]
    + [ware(n, 40, 4, "rare", "growers", "farming") for n in SEEDS]
    + [ware("grove_platter", 26, 16, "crafted", "growers", "farming"),
       ware("plum_tart", 14, 24, "crafted", "growers", "farming")]}

# ---- NeroEvents: two stories, told with its own kinds of event -----------------------------------------------------------


def loot(name, *pools):
    """A chest table in both formats. A pool is its rolls and (item, weight, least, most)."""
    old, new = [], []
    for rolls, wares in pools:
        count = [{"type": "minecraft:uniform", "min": lo, "max": hi} for _, _, lo, hi in wares]
        base = [{"type": "minecraft:item", "name": kit.rid(i), "weight": w} for i, w, _, _ in wares]
        old.append({"rolls": rolls, "bonus_rolls": 0, "entries": [
            dict(b, functions=[{"function": "minecraft:set_count", "count": c}]) for b, c in zip(base, count)]})
        new.append({"rolls": rolls, "entries": [
            dict(b, modifier={"type": "minecraft:set_count", "count": c}) for b, c in zip(base, count)]})
    for prefix, made in ("", old), ("26.3:", new):
        DATA["%sdata/nerotrees/loot_table/%s.json" % (prefix, name)] = {
            "type": "minecraft:chest", "pools": made, "random_sequence": "%s:%s" % (NS, name)}


CARE = [("minecraft:bone_meal", 20, 4, 8), ("nerolandcore:heartsap", 12, 1, 3), ("sun_melon", 10, 2, 4)]
loot("events/spores", (2, [("minecraft:bone_meal", 20, 1, 3), ("minecraft:rotten_flesh", 10, 1, 2),
                           ("nerolandcore:heartsap", 4, 1, 1), ("amber_bead", 8, 1, 2)]))
loot("events/cure", (2, CARE), (1, [(s, 1, 1, 1) for s in SEEDS]))
loot("events/blossoms", (2, [(g, 10, 1, 3) for g in ("applebread", "honeycomb_pod", "lantern_bud", "burr", "night_plum")]))
loot("events/harvest", (2, [(g, 10, 2, 5) for g in ("applebread", "honeycomb_pod", "air_pod", "ember_nut", "crystal_chime")]),
     (1, CARE), (1, [(s, 1, 1, 1) for s in SEEDS]))


def event(name, kind, category, severity, title, todo, announce, short, radius, ticks, payload, credits, xp, **more):
    key = "event.nerotrees." + name.replace("/", ".")
    LANG[key + ".title"], LANG[key + ".what_to_do"] = title, todo
    LANG[key + ".announce"], LANG[key + ".todo"] = announce, short
    DATA["data/nerotrees/neroevents/events/%s.json" % name] = dict({
        "type": "neroevents:" + kind, "category": category, "severity": severity,
        "display": {"title": key + ".title", "what_to_do": key + ".what_to_do", "announce": key + ".announce"},
        "weight": 0, "cooldown_ticks": 0, "announce_ticks": 400, "duration_ticks": ticks, "location_public": True,
        "bounds": {"kind": "radius", "radius": radius}, "payload": payload,
        "rewards": {"budget": credits + xp, "lines": [{"kind": "currency", "amount": credits}, {"kind": "xp", "amount": xp}]}},
        **more)


def pod(table, tier, budget):
    return {"tier": tier, "pod_drop_height": 80, "loot_table": "nerotrees:events/" + table, "loot_rolls": 3,
            "pod_loot_budget": budget}


event("blight/spores", "meteor_shower", "hazard", "HAZARD", "Blight Spores",
      "Break the spore clumps before they take root.",
      "Grey spores drift over %1$s and come down in %2$s min, %3$s.", "Break the spore clumps. %s left",
      96, 9600, {"meteor_count": 14, "soft_landing_only": True, "fall_blocks_per_tick": 0.8,
                 "pocket_loot_table": "nerotrees:events/spores"}, 100, 100, destructive=True)
event("blight/loggers", "scavengers", "raid", "COMBAT", "Loggers in the Grey Wood",
      "A crew wants to fell everything the Blight touched. Drive it off.",
      "A crew with saws is on its way in %1$s, %2$s min, %3$s.", "Drive the crew off. %s left",
      48, 12000, {"mode": "raid", "waves": 3, "base_count": 4, "per_player": 2, "max_alive": 20}, 150, 150)
event("blight/cure", "supply_drop", "reward", "REWARD", "The Cure",
      "Open the pod: sap, meal and young seeds for the wood.",
      "A pod with a cure for the trees comes down in %1$s in %2$s min, %3$s.", "Find the pod with the cure. %s left",
      48, 12000, pod("cure", 2, 250), 100, 150)
event("bloom/blossoms", "supply_drop", "reward", "REWARD", "The First Blossoms",
      "The wind carries gifts from a far grove. Find them.",
      "Petals fill the air of %1$s. Something lands in %2$s min, %3$s.", "Find what the wind brought. %s left",
      64, 12000, pod("blossoms", 1, 150), 50, 100)
event("bloom/gleaners", "scavengers", "raid", "COMBAT", "Gleaners",
      "Others have smelled the blossoms too. Hold the glade.",
      "Gleaners come for the harvest in %1$s in %2$s min, %3$s.", "Hold the glade. %s left",
      48, 12000, {"mode": "raid", "waves": 2, "base_count": 4, "per_player": 2, "max_alive": 16}, 100, 150)
event("bloom/harvest", "supply_drop", "reward", "REWARD", "The Great Harvest",
      "Open the pod and plant what you find.",
      "The harvest of the Great Bloom lands in %1$s in %2$s min, %3$s.", "Bring the harvest in. %s left",
      48, 12000, pod("harvest", 3, 400), 150, 200)


def story(name, title, summary, weight, cooldown, budget, steps):
    key = "story.nerotrees." + name
    LANG[key + ".title"], LANG[key + ".summary"] = title, summary
    made = []
    for step, happens, title, intro, branches in steps:
        LANG["%s.%s.title" % (key, step)] = title
        chapter = {"id": step, "events": ["nerotrees:" + happens], "title": "%s.%s.title" % (key, step)}
        if intro:
            LANG["%s.%s.intro" % (key, step)] = intro
            chapter.update(intro="%s.%s.intro" % (key, step), interlude_ticks=1800)
        if branches:
            chapter["branches"] = [dict({"min_score": score} if score else {}, next=to) for score, to in branches]
        made.append(chapter)
    DATA["data/nerotrees/neroevents/chains/%s.json" % name] = {
        "display": {"title": key + ".title", "summary": key + ".summary"}, "weight": weight, "cooldown_ticks": cooldown,
        "chain_budget": budget, "conditions": {"min_online": 1}, "steps": made}


story("the_blight", "The Blight", "Grey spores fall on the woods, and somebody means to profit from it.", 3, 216000, 900, [
    ("spores", "blight/spores", "Grey Rain", None, [(20, "cure"), (0, "loggers")]),
    ("loggers", "blight/loggers", "The Saws",
     "The spores took hold, and a crew of loggers smells cheap wood.", [(40, "cure")]),
    ("cure", "blight/cure", "Green Again", "The wood holds on. Help is on its way.", None)])
story("the_great_bloom", "The Great Bloom", "Once in a long while every tree flowers at the same time.", 3, 216000, 900, [
    ("blossoms", "bloom/blossoms", "Petals on the Wind", None, [(0, "gleaners")]),
    ("gleaners", "bloom/gleaners", "Uninvited Guests",
     "So many flowers are seen from far away, and not only by friends.", [(40, "harvest")]),
    ("harvest", "bloom/harvest", "Harvest Home", "The glade is yours, and the trees are generous.", None)])

LANG["nerotrees.sap_door.shut"] = "The roots do not know you"
