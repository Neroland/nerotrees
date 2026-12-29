"""The pictures of the dishes made from what trees bear."""


def register(g):
    """``g`` is the running generator; its tables are filled here."""
    Tex, keys, ramp = g.Tex, g.keys, g.ramp

    def platter():
        """A board with bread, a wedge of cheese and honey."""
        t = Tex()
        t.draw(1, 3, [
            "...bdd........",
            "..bdeeed..D...",
            ".bdefeedbDEE..",
            ".bddeedcDEFED.",
            "..cbbbcDEEEEDC",
            "44cAA44CDCDDDC",
            "45555555555543",
            "34444444444432",
            ".233333333332.",
            "..11......11..",
        ], keys(ramp("#A8683A"), ramp("#E08A3C"), ramp("#F6D65A")))
        t.rim((70, 38, 30))
        return t

    def tart():
        """A round crust with four plums on top."""
        t = Tex()
        t.draw(1, 3, [
            "....445544....",
            "..44bdbbdb44..",
            ".45defbdefc54.",
            "45bddcbbddcb54",
            "4bdbbdebbdeb43",
            "44bbdefdbbb443",
            "34455555544433",
            ".343434343432.",
            "..2323232322..",
            "...22222222...",
        ], keys(ramp("#D99A4E"), ramp("#7B4BD0")))
        t.rim((74, 40, 34))
        return t

    g.ITEM["grove_platter"] = platter
    g.ITEM["plum_tart"] = tart
