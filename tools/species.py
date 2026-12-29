"""The living trees as data: their bodies, colours and wood. Every generator reads this file."""

# shape: habit, height, spread, trunk, limbs, cloud, bare, bend, roots, paint
# tones: the shades of the leaves in their order (Paint decides where each goes); bark: dark, middle, light, sap glow
# wood: dark, middle, light of the planks and the cut
SPECIES = {
    "heartoak": dict(
        name="Heartoak", shape=("round", 27, 14, 3.0, 13, 5.0, .42, .45, 7, "mixed"),
        tones=["#58A842", "#63B047", "#7CC653", "#93D45E"],
        bark=("#64402A", "#9A6640", "#C6905A"), sap="#FFB36B", wood=("#9C6B45", "#C08A5C", "#DBAA78")),
    "veinroot": dict(
        name="Veinroot", shape=("round", 25, 14, 3.4, 8, 4.6, .46, .7, 8, "limbs"),
        tones=["#E2A07C", "#F2C14E", "#D8DCE6", "#5CC8E8", "#5B7BE8", "#E0503E", "#58C98A", "#B07CE8"],
        bark=("#5A6278", "#8590A8", "#B6C1D4"), sap="#FFC857", wood=("#666C7C", "#8A91A3", "#AEB5C6")),
    "larder_tree": dict(
        name="Larder Tree", shape=("round", 22, 14, 2.9, 7, 5.4, .45, .35, 6, "mixed"),
        tones=["#6FB54A", "#8CCB52", "#ABDD63", "#C6E878"],
        bark=("#6A4526", "#9C6C3C", "#C8955A"), sap="#FFD36E", wood=("#B27B3E", "#D49C57", "#EDBE7C"),
        # The branches with the other foods: honeycomb, sun melon, night plum, and the light leaves among them.
        extra=["#F7BE38", "#FF8B78", "#AE82EE", "#FFE0A6"]),
    "lantern_willow": dict(
        name="Lantern Willow", shape=("weeping", 26, 14, 2.8, 13, 4.6, .54, .5, 7, "wheel"),
        tones=["#4FE0E6", "#4FB4F5", "#6D8DF7", "#9A82F5", "#C48BF4", "#F08DDD", "#C48BF4", "#6D8DF7"],
        bark=("#3E6478", "#5A8CA2", "#8CBCCB"), sap="#8DEBFF", wood=("#626796", "#868CBE", "#ACB2DC")),
    "strider_elm": dict(
        name="Strider Elm", shape=("plates", 31, 14, 2.8, 9, 7.0, .56, .3, 5, "rising"),
        tones=["#F7CC45", "#FBAE40", "#FB8E48", "#F8705C", "#F2608A", "#DF6CB8", "#C184DE"],
        bark=("#80624C", "#B59070", "#E0C4A0"), sap="#FFC46B", wood=("#B08B72", "#D1AC92", "#EBCDB5")),
    "hollowheart": dict(
        name="Hollowheart", shape=("hollow", 24, 14, 4.7, 9, 5.4, .54, .2, 8, "mixed"),
        tones=["#3C8C58", "#4A9E66", "#5CB276", "#78C78A"],
        bark=("#5C3C2C", "#8E6048", "#BC8E6A"), sap="#FFAE5C", wood=("#6F5243", "#927060", "#B49181")),
    "thornguard": dict(
        name="Thornguard", shape=("torch", 25, 13, 2.7, 8, 2.9, .42, .6, 7, "rising"),
        tones=["#B92B38", "#C93338", "#E94C3C", "#FA7448"],
        bark=("#533F66", "#7C6090", "#AE92C2"), sap="#FF6B52", wood=("#6E3B41", "#94545A", "#B97578")),
    "airbloom": dict(
        name="Airbloom", shape=("round", 24, 13, 2.4, 16, 3.7, .52, .3, 5, "spreading"),
        tones=["#3FD3C4", "#66E4CC", "#92F0D8", "#AEE6FF", "#FFBCE2"],
        bark=("#77AFB0", "#A6D8D2", "#E2FBF5"), sap="#A8FFE8", wood=("#A3BDB5", "#C6DBD3", "#E5F3ED")),
    "emberpalm": dict(
        name="Emberpalm", shape=("palm", 24, 14, 2.3, 13, 3.0, .8, .8, 6, "spreading"),
        tones=["#FFE45C", "#FFBE3D", "#FF9130", "#F9603A", "#EA3C62", "#C93C9C", "#9348D0"],
        bark=("#6A2E1E", "#AA4E2C", "#DC7E46"), sap="#FF8A30", wood=("#93472F", "#BC6942", "#E09360")),
    "frostspire": dict(
        name="Frostspire", shape=("spire", 36, 12, 2.3, 6, 3.0, .34, .1, 6, "rising"),
        tones=["#4FE3E0", "#5CC9F2", "#74ADF8", "#9496F8", "#B689F5", "#D982EA", "#F58FD0"],
        bark=("#5C86A8", "#8CB6D2", "#C4E2F0"), sap="#A8F2FF", wood=("#86A8C4", "#ADCADF", "#D3E7F3")),
    "voidbloom": dict(
        name="Voidbloom", shape=("inverted", 25, 12, 2.2, 11, 4.2, .40, .4, 6, "mixed"),
        tones=["#7C3FE0", "#A03FE4", "#C748DE", "#E064D4", "#D6A2F6", "#54D6EE"],
        bark=("#4A33A0", "#7254CC", "#A78CF2"), sap="#C06BFF", wood=("#4B3C80", "#6B59A8", "#9281CE")),
    "chimewood": dict(
        name="Chimewood", shape=("round", 25, 14, 2.6, 13, 4.4, .56, .5, 6, "wheel"),
        tones=["#F4565C", "#FA9340", "#F8D347", "#75D658", "#44D6C6", "#4E97F4", "#8D6CF2", "#EC62C8"],
        bark=("#3F8068", "#5CAB8A", "#93D6B2"), sap="#9BFFE0", wood=("#7FA79C", "#A5CABF", "#CBE6DD")),
}

# The looks a tree takes on by itself: only their leaves are their own, the rest is that of ``like``.
GUISES = {
    "moonwheel": dict(name="Moonwheel", like="larder_tree", tones=["#C9C6F2", "#D9D3F8", "#E9DFFB", "#FBF0D8"]),
}
# What each species bears: the name of the block that hangs in its crown
GIFTS = {
    "heartoak": "heartsap_bead", "veinroot": "geode_pod", "larder_tree": "applebread", "lantern_willow": "lantern_bud",
    "strider_elm": "burr", "hollowheart": "amber_bead", "thornguard": "thorn", "airbloom": "air_pod",
    "emberpalm": "ember_nut", "frostspire": "frost_cone", "voidbloom": "void_fruit", "chimewood": "crystal_chime",
}

SHAPE_KEYS = ("habit", "height", "spread", "trunk", "limbs", "cloud", "bare", "bend", "roots", "paint")


def shape(species):
    data = dict(zip(SHAPE_KEYS, SPECIES[species]["shape"]))
    data["tones"] = len(SPECIES[species]["tones"])
    return data
