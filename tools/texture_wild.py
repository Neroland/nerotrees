"""The pictures of what grows wild and what looks after a grove."""


def register(g):
    """``g`` is the running generator; its tables are filled here."""
    Tex, steps, keys, ramp = g.Tex, g.steps, g.keys, g.ramp

    def paper_bark():
        """A curl of birch bark: white outside, warm inside, with the dark dashes of the tree."""
        t = Tex()
        out = steps("#B9AFA6", "#EFE9DF", "#FFFFFF")
        warm = steps("#C98F5C", "#F2C48E", "#FFE3BC")
        t.draw(1, 2, [
            "........4555..",
            ".....445555544",
            "...44555k55543",
            ".4455555555432",
            "45555kk5554322",
            "5554555554cba2",
            "555555554dcba.",
            "25k5555cdddb..",
            ".25555cdeec...",
            "..255cdeed....",
            "...2cdeec.....",
            "....bddb......",
        ], keys(out, warm, k=(92, 78, 88)))
        t.rim((120, 96, 92))
        return t

    def grove_ribbon():
        """A bow with two ends."""
        t = Tex()
        t.draw(1, 2, [
            ".444......444.",
            "45554....45543",
            "455543..455432",
            "45444345544432",
            "44333255333321",
            ".433325542321.",
            "...33245423...",
            "..45432.4543..",
            ".45443...4543.",
            ".4543.....4543",
            "45432.....2543",
            "4322.......232",
        ], keys(ramp("#FF5C8A")))
        t.rim((122, 24, 72))
        return t

    g.ITEM["paper_bark"] = paper_bark
    g.ITEM["grove_ribbon"] = grove_ribbon
