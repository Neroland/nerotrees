"""The texts of the gallery and of the exhibit in the Nero Mods Demo world."""

STOPS = {
    "lantern_willow": ("Lantern Willow", "Its lantern buds light the shore, brighter at night"),
    "emberpalm": ("Emberpalm", "Its ember nuts burn for twice as long as coal"),
    "veinroot": ("Veinroot", "It drinks ore through its roots: look for its geode pods"),
    "larder_tree": ("A tree with grafts", "Chimewood, Emberpalm and Voidbloom gifts on one Larder Tree"),
    "heartoak": ("Heartoak", "Only elders have a face. Walk past it and it looks at you"),
    "ages": ("From seed to sapling", "Give one some bone meal: it grows a quarter of a day"),
    "ancestor": ("Inside an Ancestor", "The deepest room of its roots, cut open. Under a real one you walk in"),
    "gifts": ("Ripe gifts", "Pick one: every kind of tree bears its own"),
    "machines": ("A grove that runs itself", "Grove Tender, Wander Post and Root Hollow"),
    "barrel": ("Seeds and tools", "Take a seed, plant it in the grass and water it"),
}
LANG = {
    "nerotrees.gallery.title": "NeroTrees Gallery",
    "nerotrees.gallery.grafts": "Larder Tree with three grafts",
    "nerotrees.gallery.woken": "An ordinary oak, woken",
    "nerotrees.gallery.room.heart": "Ancestor: the Heart",
    "nerotrees.gallery.room.geode": "Ancestor: geode hall",
    "nerotrees.gallery.room.moss": "Ancestor: moss garden",
    "nerotrees.gallery.creative_only": "The gallery is for creative mode only.",
    "nerotrees.gallery.no_room": "There is no room for the gallery here. It needs open, flat ground with nothing above it,"
                                 " 100 blocks to each side, and all of it in loaded chunks.",
    "nerotrees.gallery.built": "Built the gallery. Take it away with /nerotrees gallery clear.",
    "nerotrees.gallery.none": "There is no gallery here.",
    "nerotrees.gallery.cleared": "Took the gallery away.",
    "demo.nerotrees.name": "NeroTrees",
    "demo.nerotrees.guide.1": "Living trees that grow from a seed to an elder with a face.",
    "demo.nerotrees.guide.2": "Pick their gifts, and take seeds and tools from the barrel by the entrance.",
    "demo.nerotrees.guide.3": "Look into the deepest room of an Ancestor.",
}
for stop, (title, line) in STOPS.items():
    LANG["demo.nerotrees." + stop + ".title"] = title
    LANG["demo.nerotrees." + stop + ".try"] = line
