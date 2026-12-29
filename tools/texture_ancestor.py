"""The pictures of what an Ancestor and the rooms in its roots are made of."""

import math

METALS = {"coal": ("#4A4F63", "#767E98", "#B4BCD4"), "iron": ("#B97C5C", "#EDB795", "#FFE9DA"),
          "copper": ("#C2562C", "#F58B53", "#FFD0A6"), "gold": ("#D08A12", "#FFCB3D", "#FFF3A6"),
          "redstone": ("#B3162A", "#F43E48", "#FFA59C"), "lapis": ("#2947C6", "#4F7CF6", "#B2CEFF"),
          "diamond": ("#1FA3AE", "#4FE3DE", "#D0FFF8"), "emerald": ("#12934A", "#35D874", "#BFFFCF"),
          "quartz": ("#BFA9B4", "#F1E4E8", "#FFFFFF"), "amethyst": ("#7A49C9", "#B07EF4", "#E9D0FF")}
TONES = (("#12918C", "#3ADFCB", "#CFFFF2"), ("#C93A86", "#FF7FBF", "#FFDDF0"), ("#D98A18", "#FFC94A", "#FFF6B8"),
         ("#6A4BD0", "#A38AFB", "#E6DCFF"), ("#4C9A2A", "#93E052", "#E8FFC0"))


def register(g):
    Tex, steps, mix, keys, WHITE = g.Tex, g.steps, g.mix, g.keys, g.WHITE
    SAP, AMBER, SILVER = g.SAP, g.AMBER, g.SILVER
    block, item = g.BLOCK, g.ITEM
    ROOT = steps("#8E4F2B", "#C67F48", "#F0B878")
    RIB = steps("#7E6458", "#B3978A", "#E2CDBE")
    PATH = steps("#A8743F", "#D9A968", "#F7D89C")
    DRY = steps("#B08A5A", "#DDBD88", "#F8E6BE")
    CHAR = steps("#4B4152", "#75687C", "#A89BB0")
    SPARK = steps("#2E8BE0", "#7CCBFF", "#E8FAFF")
    ROCK = steps("#7A6C8C", "#A99BB9", "#D6CCE0")

    def fibres(r, seed, bend=1.6, thick=4):
        """Long strands lying side by side that wind a little; joins itself on every side."""
        t = Tex(wrap=True)
        for x in range(16):
            push = bend * math.sin((x / 16 + g.dice(1, 2, seed)) * 2 * math.pi) \
                + 0.6 * bend * math.sin((x / 8 + g.dice(3, 1, seed)) * 2 * math.pi)
            for y in range(16):
                v = (y + push) % 16
                row = int(v // thick)
                in_row = (v % thick) / thick
                level = 4 if in_row < 0.3 else 3 if in_row < 0.62 else 2 if in_row < 0.85 else 0
                if g.dice(x // 3, row, seed + 5) > 0.8 and 0.2 < in_row < 0.7:
                    level += 1 if g.dice(row, x // 3, seed) > 0.5 else -1
                t.set(x, y, r[max(0, min(5, level + (1 if row % 2 else 0)))])
        return t

    def root_rib():
        t = g.plates(RIB, (2, 1, 0.4, 1.1), 41)
        return t

    def root_path():
        """Smooth from many steps, with a line of grain and some moss."""
        t = Tex(wrap=True)
        for y in range(16):
            for x in range(16):
                n = g.dice(x // 4 + (y // 4) % 2 * 9, y // 4, 3)
                level = 4 if y % 4 == 0 else 2 if y % 4 == 3 else 3
                t.set(x, y, PATH[min(5, level + (1 if n > 0.7 else 0))])
        for x, y in ((3, 3), (11, 7), (6, 11), (14, 15)):
            t.set(x, y, PATH[0])
            t.set(x + 1, y, PATH[1])
        moss = steps("#5E9A3C", "#8CC957", "#C6EE86")
        for x, y in ((1, 9), (2, 9), (2, 10), (9, 2), (10, 2), (10, 3), (13, 12), (5, 5)):
            t.set(x, y, moss[3 if (x + y) % 2 else 4])
        return t

    CRACKS = ((3, 0), (4, 1), (4, 2), (5, 3), (5, 4), (6, 5), (7, 5), (7, 6), (6, 7), (6, 8), (5, 9), (5, 10), (4, 11), (3, 12), (3, 13),
              (3, 14), (3, 15), (8, 6), (9, 7), (10, 7), (11, 8), (11, 9), (12, 10), (12, 11), (13, 12), (12, 2), (11, 3), (10, 4), (13, 1))

    def cracked():
        t = fibres(DRY, 8, 0.7, 4)
        for x, y in CRACKS:
            t.set(x + 1, y, DRY[5])
            t.set(x, y, mix(DRY[0], (110, 62, 40), 0.6))
        return t

    def charred():
        t = g.plates(CHAR, (4, 2, 0.36, 0.9), 19)
        for x, y in ((3, 5), (4, 6), (11, 2), (12, 11), (6, 13)):
            t.set(x, y, AMBER[3])
        for x, y in ((4, 5), (11, 3), (12, 12)):
            t.set(x, y, AMBER[1])
        return t

    BOLT = ((8, 0), (7, 1), (7, 2), (6, 3), (5, 4), (6, 5), (8, 5), (7, 5), (9, 6), (9, 7), (8, 8), (7, 9), (6, 10), (6, 11), (7, 12), (8, 13),
            (9, 14), (8, 15), (4, 5), (3, 6), (2, 7), (10, 8), (11, 9), (12, 10), (13, 10))

    def scar(shine):
        t = Tex(wrap=True) if shine else charred()
        if not shine:
            for x, y in BOLT:
                t.set(x + 1, y, SPARK[1])
                t.set(x - 1, y, SPARK[0])
        for n, (x, y) in enumerate(BOLT):
            t.set(x, y, SPARK[5 if n % 3 else 4])
            if n < 18 and n % 4 == 1:
                t.set(x, y, WHITE)
        return t

    def geode(metal):
        r = steps(*METALS[metal])
        t = g.plates(ROCK, (3, 3, 0.5, 0.6), 29)
        for x, y, big in ((2, 2, 1), (9, 1, 0), (12, 6, 1), (5, 8, 1), (1, 12, 0), (10, 11, 1), (6, 14, 0)):
            t.draw(x, y, [".5.", "543", "432", ".1."] if big else ["54", "31"], keys(r))
            t.set(x + 1, y + 1 if big else y, WHITE)
        return t

    def crystal(metal):
        r = steps(*METALS[metal])
        t = Tex()
        for x, top, wide in ((2, 9, 2), (4, 4, 3), (7, 1, 3), (10, 6, 3), (13, 10, 2)):
            for y in range(top, 16):
                for i in range(wide):
                    if y == top and i != wide // 2 or y == top + 1 and wide == 3 and i == 2 and top % 2:
                        continue
                    t.set(x + i, y, r[5 if i == 0 else 3 if i == 1 and wide == 3 else 1])
            t.set(x + wide // 2, top, WHITE)
            t.set(x + 0, top + 3, WHITE)
        t.rim(r[0])
        return t

    def strand(tone, end):
        r = steps(*TONES[tone])
        t = Tex()
        for x0, beads, long in ((4, (3, 9), 13), (8, (1, 7, 13), 16), (12, (5, 11), 11)):
            for y in range(long if end else 16):
                t.set(x0, y, r[2 if y % 3 else 3])
            for y in beads:
                if y + 2 > (long if end else 16):
                    continue
                t.draw(x0 - 1, y, ["54.", "432", ".2."], keys(r))
        if end:
            t.orb(8.5, 13.4, 2.6, 2.6, r)
            t.set(8, 12, WHITE)
        return t

    def cap(tone):
        r = steps(*TONES[tone])
        stem = steps("#C9B8A2", "#F0E3CF", "#FFFDF4")
        t = Tex()
        t.rect(7, 8, 8, 15, stem[3])
        t.rect(7, 8, 7, 15, stem[5])
        t.rect(3, 12, 3, 15, stem[4])
        t.rect(12, 11, 12, 15, stem[3])
        t.draw(3, 3, ["...5555...", "..554444..", ".55444433.", "5544443333", "4433332222", ".11.11.11."], keys(r))
        t.draw(1, 10, [".555.", "54443", "33222"], keys(r))
        t.draw(10, 9, [".554.", "54433", "32221"], keys(r))
        for x, y in ((6, 4), (9, 5), (5, 6), (2, 11), (12, 10)):
            t.set(x, y, WHITE)
        return t

    LEAF = steps("#3F8F3A", "#6CC24E", "#B9F07F")
    PINK = steps("#C94484", "#FF8CC0", "#FFE0EF")
    BLUE = steps("#2F7FD0", "#6CC0FA", "#D6F3FF")
    WOOD = steps("#6A3A1E", "#96592F", "#C48A54")
    SCENES = (
        # Its first leaf, a bloom, rain, friends, a gift, a walk.
        ["........", "..ee.ff.", ".edeffee", ".cdd.ed.", "...c.c..", "....b...", "....b...", "..bbbb.."],
        ["..FE.FE.", ".FDEFED.", "..E**E..", ".FE**EF.", ".EDFEDE.", "..E.bE..", "....b...", "...bb..."],
        ["..FFF...", ".FEEEFF.", "EEDDDDEE", "........", ".F..F..F", "F..F..F.", "..F..F..", "........"],
        ["..ee....", ".eeed.ff", ".eedffee", "..dd.eed", "..bb.dd.", "..bb.bb.", "..bb.bb.", ".bbbbbb."],
        ["...bb...", "..eb.e..", ".eeffee.", "...55...", "..5443..", "..4433..", "..3322..", "...22..."],
        [".eeee...", "eeffee..", ".eddde..", "..bbb...", "..bbb...", ".bb.bb..", "bb...bb.", "b.....bb"])

    def scene(n):
        t = Tex(wrap=True)
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                edge = min(x, y, 15 - x, 15 - y)
                c = mix(AMBER[5], (255, 247, 205), max(0, 0.9 - d / 9)) if edge > 1 else AMBER[4 if x < 2 or y < 2 else 2]
                if edge == 0:
                    c = AMBER[3 if x == 0 or y == 0 else 1]
                t.set(x, y, c)
        for a, b in ((0, 0), (14, 0), (0, 14), (14, 14)):
            t.rect(a, b, a + 1, b + 1, SILVER[4])
            t.set(a + 1, b + 1, SILVER[1])
        colours = {"b": WOOD[2], "c": LEAF[1], "d": LEAF[2], "e": LEAF[3], "f": LEAF[5], "D": PINK[2], "E": PINK[3], "F": PINK[5],
                   "2": SAP[0], "3": SAP[1], "4": SAP[2], "5": WHITE, "*": AMBER[4]}
        if n == 2:
            colours.update(D=BLUE[1], E=BLUE[2], F=BLUE[3])
        t.wrap = False
        t.draw(4, 4, SCENES[n], colours)
        return t

    def knot(state):
        t = Tex()
        if state != "glow":
            t.px.update(fibres(ROOT, 11).px)
            t.orb(8, 8, 6.4, 6.4, ROOT)
            t.orb(8, 8, 4.6, 4.6, [RIB[0]] * 2 + [RIB[1]] * 4 if state == "empty" else SAP)
        if state == "empty":
            t.rect(6, 6, 9, 10, mix(RIB[0], (70, 40, 40), 0.4))
            return t
        t.orb(8, 8, 3.9, 3.9, SAP)
        t.draw(6, 5, ["**5", "*5.", "5.."], keys(SAP))
        return t

    def gift_door():
        """The knot of a door that waits for a gift: a small fruit with a leaf."""
        t = Tex()
        t.orb(8, 8.6, 3.6, 3.4, PINK)
        t.draw(8, 3, [".fe", "fed", "b.."], {"f": LEAF[5], "e": LEAF[3], "d": LEAF[2], "b": WOOD[2]})
        t.set(6, 7, WHITE)
        t.set(7, 6, WHITE)
        return t

    block["root_wood"] = lambda: fibres(ROOT, 11)
    block["root_rib"] = root_rib
    block["root_path"] = root_path
    block["cracked_wood"] = cracked
    block["charred_wood"] = charred
    block["scar_vein"] = lambda: scar(False)
    block["scar_vein_glow"] = lambda: scar(True)
    block["sap_door_gift"] = gift_door
    for metal in METALS:
        block["geode_" + metal] = lambda metal=metal: geode(metal)
        block["crystal_" + metal] = lambda metal=metal: crystal(metal)
    for tone in range(len(TONES)):
        block["glow_strand_%d" % tone] = lambda tone=tone: strand(tone, False)
        block["glow_strand_%d_end" % tone] = lambda tone=tone: strand(tone, True)
        block["glow_cap_%d" % tone] = lambda tone=tone: cap(tone)
    for n in range(len(SCENES)):
        block["amber_scene_%d" % n] = lambda n=n: scene(n)
    block["sap_knot"] = lambda: knot("full")
    block["sap_knot_glow"] = lambda: knot("glow")
    block["sap_knot_empty"] = lambda: knot("empty")
