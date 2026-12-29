"""Trees that fall and walk: the Wander Bell, the Wander Post, and what they say."""

from . import kit

SIDES = ("north", "south", "west", "east")


def part(start, end, texture, uv=None, glow=0, top=None):
    faces = {}
    for side in SIDES + ("up", "down"):
        faces[side] = {"texture": top if top and side in ("up", "down") else texture}
        if uv and side in uv:
            faces[side]["uv"] = uv[side]
    out = {"from": start, "to": end, "faces": faces}
    if glow:
        out.update({"shade": False, "light_emission": glow})
    return out


def post(lit):
    thin = {s: [0, 2, 2, 14] for s in ("west", "east")}
    thin.update({s: [1, 0, 15, 2] for s in ("up", "down")})
    thin.update({"north": [0, 0, 16, 16], "south": [16, 0, 0, 16]})
    lamp = {s: [0, 0, 16, 16] for s in SIDES + ("up", "down")}
    cap = {s: [0, 0, 16, 2] for s in SIDES}
    cap.update({"up": [2, 2, 14, 14], "down": [2, 2, 14, 14]})
    return {"parent": "minecraft:block/block",
            "textures": {"pole": kit.block("wander_post"), "top": kit.block("wander_post_top"),
                         "sign": kit.block("wander_post_sign"), "lamp": kit.block("wander_post_lamp"),
                         "particle": kit.block("wander_post")},
            "elements": [part([6, 0, 6], [10, 11, 10], "#pole", top="#top"),
                         part([2.5, 1.5, 4.5], [13.5, 11, 6], "#sign", thin),
                         part([5.5, 11, 5.5], [10.5, 15, 10.5], "#lamp", lamp, 15 if lit else 0),
                         part([5, 15, 5], [11, 16, 11], "#pole", cap, top="#top")]}


MODELS = {"block/wander_post": post(False), "block/wander_post_lit": post(True),
          "item/wander_bell": kit.flat(kit.item("wander_bell"))}
TURNS = {"north": 0, "east": 90, "south": 180, "west": 270}
BLOCKSTATES = {"wander_post": {"variants": {
    "facing=%s,lit=%s" % (way, str(lit).lower()): dict(
        {"model": kit.block("wander_post_lit" if lit else "wander_post")}, **({"y": turn} if turn else {}))
    for way, turn in TURNS.items() for lit in (False, True)}}}
ITEMS = {"wander_post": "block/wander_post", "wander_bell": "item/wander_bell"}
LOOT = {"wander_post": kit.itself("wander_post")}
RECIPES = {
    "wander_bell": kit.shaped("wander_bell", 1, "equipment", [" S ", "GGG", "GAG"],
                              {"S": "#nerotrees:living_logs", "G": "minecraft:gold_ingot", "A": "minecraft:amethyst_shard"},
                              "#nerotrees:living_logs"),
    "wander_post": kit.shaped("wander_post", 2, "misc", ["GLG", " W ", " W "],
                              {"G": "minecraft:gold_nugget", "L": "minecraft:lantern", "W": "#nerotrees:living_logs"},
                              "#nerotrees:living_logs"),
}
TAGS = {"minecraft:block/mineable/axe": ["wander_post"], "nerotrees:block/goes_along": [],
        # Nothing that lives on a tree is carried off.
        "nerotrees:block/holds_still": [{"id": "nerocreatures:wild_nest", "required": False}]}
HIGHLIGHT = {"tools": ["wander_bell"], "machines": ["wander_post"]}

NOTICES = {
    "nobody": "No elder that can walk is near enough to hear the bell",
    "not_yours": "This tree is part of a grove that belongs to somebody else",
    "built_on": "Something is built on it. Only a Strider Elm carries what you build",
    "too_heavy": "It can carry 256 blocks, and more are built on it",
    "tied": "What is built on it also stands on the ground",
    "pictures": "Take the paintings and item frames off it first",
    "no_place": "There is no place with room for it here",
    "no_way": "No way here is wide enough for it",
    "claimed": "The land on its way belongs to somebody who has not allowed it",
    "held": "It has been told to stay where it is",
    "away": "Part of its way is not loaded",
    "nest": "Something nests on it. It stays until the nest is empty and gone",
    "off": "Walking trees are turned off on this server",
}
LANG = {
    "block.nerotrees.wander_post": "Wander Post",
    "block.nerotrees.wander_post.tooltip": "Elders walk from post to post. Join two with a Wander Bell",
    "item.nerotrees.wander_bell": "Wander Bell",
    "item.nerotrees.wander_bell.tooltip": "Calls an elder that can walk, or joins two Wander Posts",
    "entity.nerotrees.moving_tree": "Moving Tree",
    "notice.nerotrees.post.first": "Now ring the bell at the next Wander Post",
    "notice.nerotrees.post.joined": "The two Wander Posts are joined",
    "notice.nerotrees.post.far": "The two Wander Posts are too far apart",
    "notice.nerotrees.post.claimed": "This Wander Post stands on land that belongs to somebody else",
    "notice.nerotrees.post.none": "Trees only rest here",
    "notice.nerotrees.post.load": "A Strider Elm fills up here from the containers beside the post",
    "notice.nerotrees.post.unload": "A Strider Elm unloads here into the containers beside the post",
}
LANG.update({"notice.nerotrees.walk." + key: text for key, text in NOTICES.items()})
