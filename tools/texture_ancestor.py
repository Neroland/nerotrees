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
    ROOT = steps("#A8683A", "#DB9C60", "#FBD3A0")
    RIB = steps("#7E6458", "#B3978A", "#E2CDBE")
    PATH = steps("#A8743F", "#D9A968", "#F7D89C")
    DRY = steps("#C79A55", "#F2D08A", "#FFF3C8")
    CHAR = steps("#4B4152", "#75687C", "#A89BB0")
    SPARK = steps("#2E8BE0", "#7CCBFF", "#E8FAFF")
    ROCK = steps("#7A6C8C", "#A99BB9", "#D6CCE0")

    def fibres(r, seed, bend=0.9, thick=4):
        """Long strands lying side by side that wind a little; joins itself on every side."""
        t = Tex(wrap=True)
        for x in range(16):
            push = bend * math.sin((x / 16 + g.dice(1, 2, seed)) * 2 * math.pi) \
                + 0.6 * bend * math.sin((x / 8 + g.dice(3, 1, seed)) * 2 * math.pi)
            for y in range(16):
                v = (y + push) % 16
                row = int(v // thick)
                in_row = (v % thick) / thick
                level = 4 if in_row < 0.3 else 3 if in_row < 0.75 else 1
                if g.dice(x // 4, row, seed + 5) > 0.82 and 0.2 < in_row < 0.7:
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
        t = fibres(DRY, 8, 0.6, 4)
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
        """Five pointed shards that lean apart: a light face, a dark face and a bright ridge between them."""
        r = steps(*METALS[metal])
        t = Tex()
        # Foot, tip, half its width, from the back to the front.
        for (fx, fy), (tx, ty), half in (((4.5, 16), (1.5, 6.5), 1.6), ((11.5, 16), (14.6, 5.5), 1.7), ((9.5, 16), (11.2, 2.5), 2.0),
                                         ((6.5, 16), (5.8, 0.4), 2.3), ((8.6, 17), (9.0, 8.4), 1.8)):
            for y in range(int(ty), 16):
                u = (y + 0.5 - ty) / (fy - ty)
                if u < 0:
                    continue
                mid = tx + (fx - tx) * u
                wide = half * min(1, u * 3.2 + 0.18)
                for x in range(16):
                    d = (x + 0.5 - mid) / wide
                    if abs(d) > 1:
                        continue
                    level = 4 if d < -0.25 else 5 if d < 0.2 else 2 if d < 0.65 else 1
                    c = r[level]
                    if 0 <= d - 0.2 and u > 0.75:
                        c = r[1]
                    t.set(x, y, mix(c, WHITE, 0.55) if u < 0.16 or level == 5 and y % 5 < 2 else c)
        t.rim(r[0])
        for x, y in ((3, 1), (13, 3), (1, 11)):
            t.set(x, y, WHITE)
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

    def fern(tone):
        """Five fronds that curl outward, with a light at each tip."""
        r, tip = steps("#2F9A5A", "#5FDB74", "#D2FFA0"), steps(*TONES[tone])
        t = Tex()
        t.draw(0, 1, [".......*........",
                      ".*.....5....*...",
                      "..5...454..45...",
                      "..44...4..344...",
                      ".434..353..43...",
                      "...44..4..34.4..",
                      "..3.4.343.43....",
                      "*....4.4.43.....",
                      ".54.3.4343.3..5*",
                      "..344..4....445.",
                      ".3.244.4.4443...",
                      "....23444433.3..",
                      "...3..24432.....",
                      ".......432......",
                      ".......32......."], dict(keys(r), **{"*": tip[5]}))
        for x, y in ((7, 2), (2, 3), (11, 3), (1, 9), (14, 9)):
            t.set(x, y, tip[3])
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

    def flow(x, y):
        """How far the sap is from here: a stream across, and thin branches that leave it up and down like twigs."""
        turn, x, y = 2 * math.pi / 16, x + 0.5, y + 0.5
        best = abs(y - 8.6 - 1.5 * math.sin(x * turn) - 0.5 * math.sin(x * 2 * turn + 1))
        if y < 9:
            best = min(best, abs(x - 5 - 6 * (y / 9) ** 1.6) + 0.55)
        else:
            best = min(best, abs(x - 5 + 2.4 * math.sin((16 - y) / 7 * math.pi)) + 0.55)
        if y < 8 and x > 9:
            best = min(best, abs((x - 9.5) * 0.75 - (7 - y)) + 0.85 + max(0, x - 13))
        return best

    GOLD = steps("#F08A12", "#FFC63A", "#FFF7C4")

    def sap_vein(shine):
        t = Tex(wrap=True)
        if not shine:
            t.px.update(fibres(ROOT, 11).px)
        for y in range(16):
            for x in range(16):
                d = flow(x, y)
                if d < 0.55:
                    t.set(x, y, mix(GOLD[5], WHITE, 0.5))
                elif d < 1.2:
                    t.set(x, y, GOLD[4])
                elif d < 1.8:
                    t.set(x, y, GOLD[2])
                elif d < 2.5 and not shine:
                    t.set(x, y, mix(ROOT[1], GOLD[0], 0.5))
        for x, y in ((10, 2), (13, 14), (14, 3)):
            t.set(x, y, GOLD[4])
        return t

    ROSE = steps("#FF6F61", "#FFB04A", "#FFF3B0")

    def great_heart(shine):
        """Warm light under a thin skin: rose at the seams, gold inside, white where it beats."""
        t = Tex(wrap=True)
        for y in range(16):
            for x in range(16):
                turn = 2 * math.pi / 16
                w = math.sin((x + 2 * math.sin(y * turn)) * turn) * math.sin((y + 2 * math.sin(x * turn + 1)) * turn)
                level = 5 if abs(w) > 0.55 else 4 if abs(w) > 0.3 else 3 if abs(w) > 0.12 else 1 if abs(w) > 0.035 else 0
                c = ROSE[level] if level else (255, 122, 140)
                if level == 5:
                    c = mix(c, WHITE, 0.6)
                if not shine or level != 1:
                    t.set(x, y, c)
        return t

    def silver_top():
        """The cut end of silver wood: calm pale rings, no sap left in it."""
        t = g.plates(SILVER, (3, 2, 0.42, 0.9), 17)
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.4, y - 7.8) + 0.5 * math.sin(math.atan2(y - 7.8, x - 7.4) * 3)
                if d < 6.4:
                    t.set(x, y, SILVER[2 if d > 5.6 else 5 if int(d) % 2 else 4])
        return t

    MOSS = steps("#3FA64A", "#7DDB5A", "#D8FF9A")

    def glow_moss(shine):
        t = Tex(wrap=True)
        if not shine:
            for y in range(16):
                for x in range(16):
                    n = 0.6 * g.dice(x // 2, y // 2, 71) + 0.4 * g.dice(x, y, 72)
                    t.set(x, y, MOSS[1 if n < 0.26 else 2 if n < 0.5 else 3 if n < 0.76 else 4])
        for x, y, big in ((2, 3, 0), (9, 1, 0), (13, 6, 1), (6, 8, 0), (3, 12, 0), (10, 13, 0), (14, 14, 0), (7, 5, 0)):
            t.set(x, y, (236, 255, 190))
            if big:
                for a, b in ((1, 0), (0, 1), (-1, 0), (0, -1)):
                    t.set(x + a, y + b, MOSS[5] if not shine else (164, 240, 120))
        return t

    def gift_door():
        """The knot of a door that waits for a gift: a small fruit with a leaf."""
        t = Tex()
        t.orb(8, 8.6, 3.6, 3.4, PINK)
        t.draw(8, 3, [".fe", "fed", "b.."], {"f": LEAF[5], "e": LEAF[3], "d": LEAF[2], "b": WOOD[2]})
        t.set(6, 7, WHITE)
        t.set(7, 6, WHITE)
        return t

    block["sap_vein"] = lambda: sap_vein(False)
    block["sap_vein_glow"] = lambda: sap_vein(True)
    block["ancestor_heart"] = lambda: great_heart(False)
    block["ancestor_heart_glow"] = lambda: great_heart(True)
    block["silver_bark_top"] = silver_top
    block["glow_moss"] = lambda: glow_moss(False)
    block["glow_moss_glow"] = lambda: glow_moss(True)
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
        block["glow_fern_%d" % tone] = lambda tone=tone: fern(tone)
        block["glow_cap_%d" % tone] = lambda tone=tone: cap(tone)
    for n in range(len(SCENES)):
        block["amber_scene_%d" % n] = lambda n=n: scene(n)
    block["sap_knot"] = lambda: knot("full")
    block["sap_knot_glow"] = lambda: knot("glow")
    block["sap_knot_empty"] = lambda: knot("empty")
