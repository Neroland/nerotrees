"""Reading a tree: the Ring Lens, Ring Slices and the Whisper Knot. Also the texts of the settings screen."""

from . import kit

KNOT = "whisper_knot"

# A knot looks out of the trunk it sits on; its model looks north.
TURNS = {"north": {}, "east": {"y": 90}, "south": {"y": 180}, "west": {"y": 270}, "up": {"x": 270}, "down": {"x": 90}}


def box(low, high, front, side, glow=False):
    """A box of a knot. Its back is never seen."""
    x0, y0, z0 = low
    x1, y1, z1 = high
    faces = {"north": {"uv": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "texture": front}}
    for face, uv in (("up", [x0, 0, x1, z1 - z0]), ("down", [x0, 0, x1, z1 - z0]),
                     ("east", [0, 16 - y1, z1 - z0, 16 - y0]), ("west", [0, 16 - y1, z1 - z0, 16 - y0])):
        faces[face] = {"uv": uv, "texture": side}
    out = {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": faces}
    if glow:
        out["light_emission"] = 15
        out["shade"] = False
    return out


def knot(front, lit):
    """A round knot with a hollow in the middle that the sap glows out of."""
    textures = {"front": kit.block(front), "side": kit.block(KNOT + "_side"), "particle": kit.block(KNOT + "_side")}
    elements = [box((4, 2, 13), (12, 14, 16), "#front", "#side"), box((2, 4, 13), (4, 12, 16), "#front", "#side"),
                box((12, 4, 13), (14, 12, 16), "#front", "#side"),
                # The rim stands out a little further.
                box((5, 10, 12), (11, 12, 13), "#front", "#side"), box((5, 4, 12), (11, 6, 13), "#front", "#side"),
                box((4, 5, 12), (6, 11, 13), "#front", "#side"), box((10, 5, 12), (12, 11, 13), "#front", "#side")]
    if lit:
        textures["glow"] = kit.block(KNOT + "_glow")
        shine = box((2, 2, 11.98), (14, 14, 11.98), "#glow", "#glow", glow=True)
        shine["faces"] = {"north": shine["faces"]["north"]}
        elements.append(shine)
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": textures, "elements": elements}


MODELS = {
    "block/" + KNOT: knot(KNOT, False),
    "block/" + KNOT + "_lit": knot(KNOT + "_lit", True),
    "item/" + KNOT: {"parent": kit.block(KNOT + "_lit"), "display": {
        "gui": {"rotation": [18, 200, 0], "translation": [1.5, 0, 0], "scale": [0.95, 0.95, 0.95]},
        "fixed": {"rotation": [0, 180, 0], "translation": [0, 0, -5], "scale": [1, 1, 1]}}},
    "item/ring_lens": dict(kit.flat(kit.item("ring_lens")), parent="minecraft:item/handheld"),
    "item/ring_slice": kit.flat(kit.item("ring_slice")),
}

BLOCKSTATES = {KNOT: {"variants": {
    "facing=%s,powered=%s" % (way, on): dict({"model": kit.block(KNOT + ("_lit" if on == "true" else ""))}, **turn)
    for way, turn in TURNS.items() for on in ("false", "true")}}}

ITEMS = {"ring_lens": "item/ring_lens", "ring_slice": "item/ring_slice", KNOT: "item/" + KNOT}

LOOT = {KNOT: kit.itself(KNOT)}

RECIPES = {
    "ring_lens": kit.shaped("ring_lens", 1, "equipment", [" G ", "GAG", " S "],
                            {"G": "minecraft:gold_ingot", "A": "minecraft:amethyst_shard", "S": "minecraft:stick"},
                            "minecraft:amethyst_shard"),
    KNOT: kit.shaped(KNOT, 2, "redstone", [" R ", "RLR", " R "],
                     {"R": "minecraft:redstone", "L": "#nerotrees:living_logs"}, "minecraft:redstone"),
}

TAGS = {"minecraft:block/mineable/axe": [KNOT]}

HIGHLIGHT = {"tools": ["ring_lens"], "materials": ["ring_slice"], "machines": [KNOT]}

EVENTS = {
    "planted": "Planted", "sprouted": "Came out of the ground", "sapling": "Became a sapling", "matured": "Grown up",
    "elder": "Became an elder", "ancestor": "Became an Ancestor", "bloom": "Bloomed", "drought": "A dry time",
    "water": "Found water again", "watered": "Got watered", "cut": "Got cut", "fire": "Burned",
    "lightning": "Struck by lightning", "healed": "Healed", "graft": "Got a branch of %s", "ore": "Drank %s",
    "walk": "Went for a walk", "fed": "Got fed", "happy": "A happy time", "neighbour": "%s moved in next door",
    "woken": "Woke up",
}

WHY = {
    "wounded": "It is hurt", "dry": "It has no water", "low_water": "Its water runs low", "shaded": "It stands in the dark",
    "cramped": "It has too little room", "night": "It is night", "alone": "No other living tree is near",
    "watered": "It has plenty of water", "sun": "It gets good light", "room": "It has room to grow",
    "company": "It has company",
}

NEED = {
    "wounded": "Do not cut it, and keep it wet. It heals by itself.",
    "dry": "Put water next to its roots, or wait for rain.",
    "low_water": "Water within reach of its roots helps.",
    "shaded": "Clear what blocks the sky, or light it up.",
    "cramped": "Clear the blocks around its crown.",
}

LANG = {
    "item.nerotrees.ring_lens": "Ring Lens",
    "item.nerotrees.ring_lens.tooltip": "Use it on a living tree to see how it feels, or on the ground to find ore for roots",
    "item.nerotrees.ring_slice": "Ring Slice",
    "item.nerotrees.ring_slice.tooltip": "Use it to read the rings",
    "tooltip.nerotrees.slice": "%s, %s, %s days old",
    "tooltip.nerotrees.slice.blank": "The rings of no tree in particular",
    "block.nerotrees.whisper_knot": "Whisper Knot",
    "block.nerotrees.whisper_knot.tooltip": "Sits on a living tree and gives a redstone signal for one thing. Use it to choose what",
    "nerotrees.whisper.alone": "This knot is not on a living tree. It hears nothing.",
    "nerotrees.whisper.ripe": "Listens for: a ripe gift",
    "nerotrees.whisper.thirsty": "Listens for: thirst",
    "nerotrees.whisper.hurt": "Listens for: wounds",
    "nerotrees.whisper.elder": "Listens for: becoming an elder",
    "nerotrees.whisper.ready": "Listens for: old enough to become an Ancestor",
    "nerotrees.whisper.warning": "Listens for: a warning from the grove",
    "nerotrees.reading.title": "%s, %s",
    "nerotrees.reading.now": "Now",
    "nerotrees.reading.now.hover": "How the tree feels and what it needs",
    "nerotrees.reading.memories": "Memories",
    "nerotrees.reading.memories.hover": "What the tree has lived through",
    "nerotrees.reading.more": "More memories",
    "nerotrees.reading.lived": "%s days old, %s rings",
    "nerotrees.reading.quiet": "Day %s: a quiet season",
    "nerotrees.reading.entry": "Day %s: %s",
    "nerotrees.reading.times": "%s (x%s)",
    "nerotrees.reading.nothing": "Nothing has happened yet.",
    "nerotrees.reading.feels": "It feels",
    "nerotrees.reading.grafts": "Branches of: %s",
    "nerotrees.reading.cross": "Leaves of %s, gifts of %s",
    "nerotrees.next.days": "%s in about %s days",
    "nerotrees.next.blooms": "%s in about %s days, after %s more blooms",
    "nerotrees.next.ancestor": "Old enough to become an Ancestor in about %s days. It only does so if you choose it.",
    "nerotrees.next.ready": "Old enough to become an Ancestor, if you choose it.",
    "nerotrees.next.never": "It has nothing left to become.",
    "nerotrees.screen.done": "Done",
    "nerotrees.screen.done.hover": "Close this",
    "nerotrees.settings.title": "How you see living trees",
    "nerotrees.settings.mine": "Only for your own screen",
    "nerotrees.settings.reduced_motion": "Reduced motion",
    "nerotrees.settings.reduced_motion.hover": "Leaves and faces hardly move",
    "nerotrees.settings.leaves": "Moving leaves",
    "nerotrees.settings.leaves.hover": "Off is faster: trees keep their leaf blocks only",
    "nerotrees.settings.faces": "Faces",
    "nerotrees.settings.faces.hover": "Off hides the faces of elders and Ancestors",
    "nerotrees.settings.distance": "Distance: %s%%",
    "nerotrees.settings.distance.hover": "How far away trees still move",
}
LANG.update(("nerotrees.event." + k, v) for k, v in EVENTS.items())
LANG.update(("nerotrees.why." + k, v) for k, v in WHY.items())
LANG.update(("nerotrees.need." + k, v) for k, v in NEED.items())
