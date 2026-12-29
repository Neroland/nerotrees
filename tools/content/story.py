"""Milestones, the quest chapter Deep Roots, the trophies, and the texts of the map, the companion app and the Lodge."""

from species import SPECIES

NS = "nerotrees:"
DATA = {}
LANG = {}

NAMES = {k: " ".join(w.capitalize() for w in k.split("_")) for k in SPECIES}

# ---- record gates: written for quests and trophies, never read to allow anything -------------------------------------

GATES = {
    "first_seed": "First Living Seed Planted", "forest_keeper": "All Twelve Species Planted",
    "first_gift": "First Gift Picked", "first_pod": "First Geode Pod Picked", "first_graft": "First Graft",
    "first_cross": "First Cross Planted", "first_grove": "First Grove", "first_walk": "A Tree Came Walking",
    "first_elder": "First Elder", "woken_tree": "An Ordinary Tree Woken", "read_rings": "Rings Read",
    "first_ancestor": "First Ancestor Opened", "heart_reached": "An Ancestor's Heart Reached"}
GATES.update({"planted_" + k: NAMES[k] + " Planted" for k in SPECIES})
for name, title in GATES.items():
    DATA["data/nerotrees/neroland_gates/%s.json" % name] = {"scope": "player", "title": title}

# ---- the chapter Deep Roots ---------------------------------------------------------------------------------------

CHAPTER = "deep_roots"


def gate(name):
    return {"type": "neroquests:gate_open", "gate": NS + name}


def craft(item, count=1):
    return {"type": "neroquests:craft_item", "item": NS + item, "count": count}


# id: (title, text, icon, after, objectives, XP, gift, x, y)
QUESTS = {
    "first_seed": ("Something Alive", "Get a living seed and plant it in open ground with room above. Its Heart starts to beat at the "
                   "foot of the trunk.", "heartoak_seed", [], [gate("first_seed")], 20, ("larder_tree_seed", 1), 0, 0),
    "first_gift": ("It Gives Back", "A grown tree that feels well hangs gifts among its leaves. Pick a ripe one.",
                   "sun_melon", ["first_seed"], [gate("first_gift")], 30, ("applebread", 4), 2, 0),
    "read_rings": ("Between the Rings", "Craft a Ring Lens and look at a living tree through it. It tells you how it feels and what "
                   "it remembers.", "ring_lens", ["first_seed"], [craft("ring_lens"), gate("read_rings")], 30,
                   ("ring_slice", 1), 0, 2),
    "woken_tree": ("Good Morning", "Heartsap wakes an ordinary tree. Use it on the trunk: it stays the tree it was, but its sap starts to glow.",
                   "heartoak_log", ["first_gift"], [gate("woken_tree")], 40, ("glow_moss", 8), 2, -2),
    "drinker": ("Roots in the Rock", "Plant a Veinroot over ore. Its roots go down and drink what they find.", "veinroot_seed",
                ["first_gift"], [gate("planted_veinroot")], 40, ("root_path", 16), 4, -2),
    "first_pod": ("Harvest of Stone", "A Veinroot that has found ore bears Geode Pods. Pick one.", "geode_stone",
                  ["drinker"], [gate("first_pod")], 60, ("geode_stone", 8), 6, -3),
    "first_grove": ("Mind the Grove", "Craft a Grovekeeper's Stone and set it among your trees. From then on they are yours to "
                    "look after.", "grovekeepers_stone", ["first_gift"], [craft("grovekeepers_stone"), gate("first_grove")], 50,
                    ("grove_ribbon", 4), 4, 0),
    "tender": ("Helping Hands", "Craft a Grove Tender. It waters, feeds and picks for you.", "grove_tender",
               ["first_grove"], [craft("grove_tender")], 60, ("root_hollow", 1), 6, -1),
    "first_graft": ("Two in One", "Cut a graft with a Grafting Knife and tie it to another grown tree.", "grafting_knife",
                    ["read_rings"], [craft("grafting_knife"), gate("first_graft")], 50, ("moonwheel_graft", 1), 2, 2),
    "first_cross": ("A Tree of Your Own", "Two different trees that bloom side by side can have a child. Plant its seed.",
                    "moonwheel_leaves", ["first_graft"], [gate("first_cross")], 80, ("amber", 2), 4, 2),
    "bell": ("Ring for Company", "Some elders can get up and walk. Craft a Wander Bell and ring it near one of them.",
             "wander_bell", ["first_grove"], [craft("wander_bell")], 60, ("wander_post", 2), 6, 1),
    "warm_and_cold": ("Fire and Frost", "Plant an Emberpalm and a Frostspire.", "emberpalm_seed", ["first_grove"],
                      [gate("planted_emberpalm"), gate("planted_frostspire")], 60, ("amber_lamp", 2), 8, 0),
    "music": ("Music in the Leaves", "Plant a Chimewood and craft a Whisper Knot to hear what your trees have to say.",
              "crystal_chime", ["first_cross"], [gate("planted_chimewood"), craft("whisper_knot")], 60,
              ("crystal_chime", 2), 6, 3),
    "forest_keeper": ("All Twelve", "Plant every one of the twelve living species.", "voidbloom_seed",
                      ["warm_and_cold", "music"], [gate("forest_keeper")], 150, ("amber", 6), 10, 2),
    "first_elder": ("A Face in the Bark", "Look after a tree until it is an elder, and pick a gift from it or read it with a "
                    "Ring Lens. Only elders have a face.", "silver_bark", ["first_grove"], [gate("first_elder")], 100,
                    ("silver_wood", 16), 8, -2),
    "first_ancestor": ("The Old One Lets Go", "An elder that has lived a hundred days as one may become an Ancestor, if you "
                       "agree. Wild ones stand far out in the world.", "root_rib", ["first_elder"], [gate("first_ancestor")],
                       200, ("glow_cap", 6), 10, -2),
    "heart_reached": ("Deep Roots", "Go down through the rooms below an Ancestor until you stand before its Heart. Your own "
                      "or a wild one: every one of them has a story to tell.", "ancestor_heart", ["first_elder"],
                      [gate("heart_reached")], 400, ("amber_lamp", 8), 12, 0),
}
for name, (title, text, icon, after, objectives, xp, (item, count), x, y) in QUESTS.items():
    key = "quest.nerotrees.%s.%s" % (CHAPTER, name)
    LANG[key + ".title"] = title
    LANG[key + ".desc"] = text
    DATA["data/nerotrees/neroquests/quests/%s/%s.json" % (CHAPTER, name)] = {
        "title": key + ".title", "description": key + ".desc", "icon": NS + icon,
        "prerequisites": ["%s%s/%s" % (NS, CHAPTER, a) for a in after], "objectives": objectives,
        "rewards": [{"type": "neroquests:xp", "amount": xp},
                    {"type": "neroquests:item", "item": NS + item, "count": count}],
        "scope": "player"}
LANG["chapter.nerotrees.deep_roots.title"] = "Deep Roots"
DATA["data/nerotrees/neroquests/chapters/%s.json" % CHAPTER] = {
    "title": "chapter.nerotrees.deep_roots.title", "icon": NS + "heartoak_seed",
    "quests": [{"quest": "%s%s/%s" % (NS, CHAPTER, k), "x": v[7], "y": v[8]} for k, v in QUESTS.items()]}

# ---- eight trophies and their collection ----------------------------------------------------------------------------

TROPHIES = [
    ("green_thumb", "Green Thumb", "Plant a living seed.", "heartoak_seed", "bronze", "first_seed"),
    ("stone_fruit", "Stone Fruit", "Pick a Geode Pod from a tree that drinks ore.", "geode_stone", "silver", "first_pod"),
    ("matchmaker", "Matchmaker", "Plant the seed of two different trees.", "moonwheel_leaves", "silver", "first_cross"),
    ("grovekeeper", "Grovekeeper", "Set a Grovekeeper's Stone among your trees.", "grovekeepers_stone", "bronze", "first_grove"),
    ("face_to_face", "Face to Face", "Meet an elder that you may pick or read.", "silver_bark", "silver", "first_elder"),
    ("twelve_of_twelve", "Twelve of Twelve", "Plant all twelve living species.", "voidbloom_seed", "gold", "forest_keeper"),
    ("under_the_roots", "Under the Roots", "Stand before the Heart of an Ancestor.", "ancestor_heart", "gold", "heart_reached"),
]
for i, (name, title, text, icon, tier, trigger) in enumerate(TROPHIES):
    DATA["data/nerotrees/neroland_trophies/%s.json" % name] = {
        "schema": 1, "icon": NS + icon, "tier": tier,
        "trigger": {"type": "nero_event", "event": "gate", "gate": NS + trigger}, "hidden": False,
        "title": "trophy.nerotrees.%s.title" % name, "description": "trophy.nerotrees.%s.description" % name,
        "requires_mod": "nerotrees", "category": "nerotrees", "order": 10 * (i + 1)}
DATA["data/nerotrees/neroland_trophies/forest_legend.json"] = {
    "schema": 1, "icon": NS + "amber", "tier": "nero", "hidden": False, "title": "trophy.nerotrees.forest_legend.title",
    "description": "trophy.nerotrees.forest_legend.description", "requires_mod": "nerotrees", "category": "nerotrees",
    "order": 200}
for name, title, text in [t[:3] for t in TROPHIES] + [
        ("forest_legend", "Forest Legend", "Earn every other NeroTrees trophy.")]:
    LANG["trophy.nerotrees.%s.title" % name] = title
    LANG["trophy.nerotrees.%s.description" % name] = text
LANG["collection.nerotrees.living_forest.title"] = "Living Forest"
LANG["collection.nerotrees.living_forest.description"] = "Know the living trees, from the first seed to the oldest Heart."
DATA["data/nerotrees/neroland_trophy_collections/living_forest.json"] = {
    "schema": 1, "icon": NS + "heartoak_leaves", "title": "collection.nerotrees.living_forest.title",
    "description": "collection.nerotrees.living_forest.description", "trim": "neon_pink",
    "members": [NS + t[0] for t in TROPHIES], "trophy": NS + "forest_legend", "requires_mod": "nerotrees"}

# ---- the map and reading the ground -----------------------------------------------------------------------------------

LANG.update({
    "map.nerotrees.groves": "Your Groves",
    "map.nerotrees.trees_nearby": "Living Trees Nearby",
    "map.nerotrees.ancestor_rooms": "Ancestor Rooms",
    "map.nerotrees.ore_for_roots": "Ore for Roots",
    "map.nerotrees.grove": "Your Grove",
    "map.nerotrees.grove.trees": "Trees: %s",
    "map.nerotrees.grove.open": "Guests may pick",
    "map.nerotrees.grove.closed": "Closed to guests",
    "map.nerotrees.grove.hurt": "Hurt: %s",
    "map.nerotrees.tree": "Living Tree",
    "map.nerotrees.ripe": "Ripe gifts: %s",
    "message.nerotrees.soil.rich": "Plenty of ore for roots down here",
    "message.nerotrees.soil.fair": "Some ore for roots down here",
    "message.nerotrees.soil.poor": "Hardly any ore for roots down here",
    "message.nerotrees.soil.none": "No ore for roots down here",
})
for hall, title in {"hollow": "Hollow", "geode": "Geode Hall", "larder": "Larder", "pool": "Root Pool", "scar": "Scar Gallery",
                    "dry": "Dry Hall", "moss": "Moss Hall", "amber": "Amber Hall", "hub": "Crossing",
                    "heart": "Heart Chamber", "burrow": "Burrow"}.items():
    LANG["map.nerotrees.room." + hall] = title
for mood, title in {"thriving": "Thriving", "content": "Content", "thirsty": "Thirsty", "wounded": "Hurt",
                    "dreaming": "Dreaming"}.items():
    LANG["map.nerotrees.mood." + mood] = title

# ---- the building for NeroColonies (its blueprints come from tools/gen_colony_blueprints.py) -------------------------

LANG.update({"blueprint.nerotrees.grovekeepers_lodge_%d" % n: "Grovekeeper's Lodge " + "I" * n for n in (1, 2, 3)})
