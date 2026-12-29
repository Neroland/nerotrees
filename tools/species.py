"""The living trees as data: their bodies, colours and wood. Every generator reads this file."""

# shape: habit, height, spread, trunk, limbs, cloud, bare, bend, roots, paint
# tones: the shades of the leaves in their order (Paint decides where each goes); bark: dark, middle, light, sap glow
# wood: dark, middle, light of the planks and the cut
SPECIES = {
    "heartoak": dict(
        name="Heartoak", shape=("round", 27, 13, 2.6, 13, 4.6, .34, .45, 8, "mixed"),
        tones=["#4F9A3C", "#63B047", "#7CC653", "#93D45E"],
        bark=("#4A3226", "#6E4B36", "#94694A"), sap="#FFB36B", wood=("#9C6B45", "#C08A5C", "#DBAA78")),
    "veinroot": dict(
        name="Veinroot", shape=("round", 24, 14, 3.0, 11, 4.2, .38, .8, 11, "limbs"),
        tones=["#E2A07C", "#F2C14E", "#D8DCE6", "#5CC8E8", "#5B7BE8", "#E0503E", "#58C98A", "#B07CE8"],
        bark=("#3C3F4A", "#5A5F6E", "#828899"), sap="#FFC857", wood=("#666C7C", "#8A91A3", "#AEB5C6")),
    "larder_tree": dict(
        name="Larder Tree", shape=("round", 20, 14, 2.4, 10, 5.0, .36, .35, 6, "mixed"),
        tones=["#6FB54A", "#8CCB52", "#ABDD63", "#C6E878"],
        bark=("#5C3B22", "#8A5C34", "#B57F4B"), sap="#FFD36E", wood=("#B27B3E", "#D49C57", "#EDBE7C")),
    "lantern_willow": dict(
        name="Lantern Willow", shape=("weeping", 25, 14, 2.3, 13, 3.9, .5, .6, 8, "wheel"),
        tones=["#4FE0E6", "#4FB4F5", "#6D8DF7", "#9A82F5", "#C48BF4", "#F08DDD", "#C48BF4", "#6D8DF7"],
        bark=("#37394F", "#53577A", "#7D83AC"), sap="#8DEBFF", wood=("#626796", "#868CBE", "#ACB2DC")),
    "strider_elm": dict(
        name="Strider Elm", shape=("plates", 29, 14, 1.9, 8, 7.0, .45, .55, 9, "rising"),
        tones=["#F7CC45", "#FBAE40", "#FB8E48", "#F8705C", "#F2608A", "#DF6CB8", "#C184DE"],
        bark=("#6B5B52", "#97857A", "#C2B1A5"), sap="#FFC46B", wood=("#B08B72", "#D1AC92", "#EBCDB5")),
    "hollowheart": dict(
        name="Hollowheart", shape=("hollow", 21, 14, 4.8, 12, 5.0, .55, .25, 10, "mixed"),
        tones=["#2F7A4C", "#3D8F58", "#4EA567", "#64B878"],
        bark=("#3A2C26", "#57433A", "#7B6253"), sap="#FFAE5C", wood=("#6F5243", "#927060", "#B49181")),
    "thornguard": dict(
        name="Thornguard", shape=("torch", 25, 10, 2.2, 13, 2.8, .3, .7, 9, "rising"),
        tones=["#8E2430", "#A92E38", "#C43C40", "#DC5449"],
        bark=("#33232B", "#4E3841", "#75565F"), sap="#FF6B52", wood=("#6E3B41", "#94545A", "#B97578")),
    "airbloom": dict(
        name="Airbloom", shape=("round", 22, 12, 1.8, 11, 4.8, .5, .3, 6, "spreading"),
        tones=["#7FE0C0", "#9BEBCF", "#B9F4DF", "#DAFBEF"],
        bark=("#7C8F90", "#A6B9B8", "#D2E1DE"), sap="#A8FFE8", wood=("#A3BDB5", "#C6DBD3", "#E5F3ED")),
    "emberpalm": dict(
        name="Emberpalm", shape=("palm", 24, 14, 1.5, 15, 3.0, .8, .9, 5, "spreading"),
        tones=["#FFE45C", "#FFBE3D", "#FF9130", "#F9603A", "#EA3C62", "#C93C9C", "#9348D0"],
        bark=("#3B2320", "#64372B", "#96563B"), sap="#FF8A30", wood=("#93472F", "#BC6942", "#E09360")),
    "frostspire": dict(
        name="Frostspire", shape=("spire", 36, 12, 1.7, 12, 3.0, .14, .1, 6, "rising"),
        tones=["#4FE3E0", "#5CC9F2", "#74ADF8", "#9496F8", "#B689F5", "#D982EA", "#F58FD0"],
        bark=("#53708C", "#7D9CB8", "#B0CBDF"), sap="#A8F2FF", wood=("#86A8C4", "#ADCADF", "#D3E7F3")),
    "voidbloom": dict(
        name="Voidbloom", shape=("inverted", 24, 13, 2.0, 11, 3.4, .5, .5, 4, "mixed"),
        tones=["#7C3FE0", "#A03FE4", "#C748DE", "#E064D4", "#D6A2F6", "#54D6EE"],
        bark=("#211A38", "#372C5C", "#574A8A"), sap="#C06BFF", wood=("#4B3C80", "#6B59A8", "#9281CE")),
    "chimewood": dict(
        name="Chimewood", shape=("round", 26, 13, 1.9, 14, 4.0, .4, .55, 7, "wheel"),
        tones=["#F4565C", "#FA9340", "#F8D347", "#75D658", "#44D6C6", "#4E97F4", "#8D6CF2", "#EC62C8"],
        bark=("#4B5F5C", "#73908B", "#A6C3BC"), sap="#9BFFE0", wood=("#7FA79C", "#A5CABF", "#CBE6DD")),
}

SHAPE_KEYS = ("habit", "height", "spread", "trunk", "limbs", "cloud", "bare", "bend", "roots", "paint")


def shape(species):
    data = dict(zip(SHAPE_KEYS, SPECIES[species]["shape"]))
    data["tones"] = len(SPECIES[species]["tones"])
    return data
