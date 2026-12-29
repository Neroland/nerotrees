"""The pictures of ``gen_textures.py`` that belong to no single species: gifts, helpers, tools, the Ancestor and faces."""

import math


def register(g):
    """``g`` is the running generator; its tables are filled here."""
    block, item, entity = g.BLOCK, g.ITEM, g.ENTITY
    Tex, ramp, steps, keys, mix = g.Tex, g.ramp, g.steps, g.keys, g.mix
    MOSS = steps("#4C8A3A", "#7CC653", "#B8EC7C")
    WHITE, STEM, GREY, STONE, METAL, BRASS = g.WHITE, g.STEM, g.GREY, g.STONE, g.METAL, g.BRASS
    SAP, AMBER, OAK, PALE, SILVER, SILVER_WOOD = g.SAP, g.AMBER, g.OAK, g.PALE, g.SILVER, g.SILVER_WOOD

    apple = ramp("#EF4038")
    honey = ramp("#FFB52E")
    melon = ramp("#FFC53A")
    leafy = ramp("#7CC653")
    plum = ramp("#7A5CF0")
    cheese = ramp("#FFE27A")
    glow = steps("#E8A64C", "#FFDC8C", "#FFF6D2")
    thorn = ramp("#E8505A")
    husk = steps("#7A5A3A", "#B58B57", "#E2C48C")
    mint = ramp("#7DEBCB")
    pink = ramp("#FF9CCB")
    ember = ramp("#FF8A30")
    coal = steps("#4A2A2C", "#7C4440", "#B4705C")
    ice = ramp("#9BDDFB")
    void = ramp("#C48BF4")
    cyan = ramp("#54D6EE")
    crystal = ramp("#5BD9D0")
    green = ramp("#9CC46A")
    frame = steps("#3F4660", "#66708E", "#A2ACC8")

    # ---- the gifts as boxes ------------------------------------------------------------------------------------

    def skin(name, side, top, bottom, stem=STEM):
        """The three faces and the stem in the one layout of all gifts; each painter gets a canvas and its size."""
        w, h = g.GIFTS[name]

        def paint():
            t = Tex()
            for painter, x, y, a, b in ((side, 0, 0, w, h), (top, 8, 0, w, w), (bottom, 8, 8, w, w)):
                part = Tex(a, b)
                painter(part, a, b)
                t.paste(part, x, y)
            if stem:
                t.rect(0, 12, 0, 15, stem[4])
                t.rect(1, 12, 1, 15, stem[2])
            return t
        return paint

    def ball(r, low=1):
        """A face of something round: light at the top left, a shade along the bottom and the right."""
        def paint(t, w, h):
            for y in range(h):
                for x in range(w):
                    u, v = (x + 0.5) / w, (y + 0.5) / h
                    light = 1 - (0.45 * u + 0.75 * v)
                    level = 5 if light > 0.74 else 4 if light > 0.45 else 3 if light > 0.12 else 2
                    if y == h - 1 or (x == w - 1 and y > 0):
                        level = max(low, level - 1)
                    t.set(x, y, r[level])
            t.set(1, 1, mix(r[5], WHITE, 0.6))
        return paint

    def under(r):
        def paint(t, w, h):
            t.rect(0, 0, w - 1, h - 1, r[2])
            t.rect(1, 1, w - 2, h - 2, r[1])
            t.rect(w // 2 - 1, h // 2 - 1, w // 2, h // 2, r[2])
        return paint

    def cap(r, middle, leaf=None):
        """A top with a hollow where the stem goes in."""
        def paint(t, w, h):
            ball(r)(t, w, h)
            a, b = w // 2 - 1, h // 2 - 1
            t.rect(a, b, a + 1, b + 1, middle[1])
            t.set(a, b, middle[3])
            if leaf:
                for x, y, l in ((a + 2, b, 4), (a + 3, b, 5), (a + 2, b - 1, 3), (a - 1, b + 1, 3), (a - 2, b + 2, 4)):
                    t.set(x, y, leaf[l])
        return paint

    def with_(base, *more):
        def paint(t, w, h):
            base(t, w, h)
            for f in more:
                f(t, w, h)
        return paint

    def dots(*places):
        def paint(t, w, h):
            for x, y, c in places:
                t.set(x, y, c)
        return paint

    def bands(light, dark):
        def paint(t, w, h):
            for y in range(h):
                for x in range(w):
                    c = light if y % 3 != 2 else dark
                    level = (5 if y % 3 == 0 else 4) if x < 2 else (4 if y % 3 == 0 else 3) if x < w - 2 else 2
                    t.set(x, y, c[level if c is light else max(1, level - 2)])
        return paint

    shell = ["..SSSS..", ".SSqqSS.", "SSqccqSD", "SqccccqD", "SqccccqD", "SSqccqDD", ".SDqqDD.", "..DDDD.."]

    def window(t, w, h):
        """A round stone, broken open: a white rim, and crystals inside."""
        t.plate(0, 0, w - 1, h - 1, STONE)
        for y, row in enumerate(shell):
            for x, c in enumerate(row):
                t.set(x, y, {".": STONE[3], "S": STONE[4], "D": STONE[2], "q": WHITE, "c": (196, 206, 220)}[c])
        t.draw(1, 0, ["5555", "5"], keys(STONE))
        for x, y in ((0, 5), (6, 7), (7, 2), (2, 7)):
            t.set(x, y, STONE[1])

    def metal(t, w, h):
        t.draw(2, 2, [".54.", "5543", "4532", ".32."], keys(GREY))

    def nothing(t, w, h):
        pass

    def ridges(r):
        def paint(t, w, h):
            for y in range(h):
                for x in range(w):
                    light = 5 if x == 1 else 4 if x < w // 2 else 3 if x < w - 1 else 2
                    t.set(x, y, r[light - (1 if y >= h - 2 else 0)])
        return paint

    def facet(r):
        """A crystal: one bright side, one middle and one in shade, with a slanted end."""
        def paint(t, w, h):
            for y in range(h):
                for x in range(w):
                    level = 5 if x == 0 else 4 if x < w / 2 else 3 if x < w - 1 else 2
                    t.set(x, y, r[level])
            t.rect(0, 0, w - 1, 0, r[5])
            t.rect(0, h - 1, w - 1, h - 1, r[2])
            t.set(1, 2, WHITE)
            t.set(1, 3, WHITE)
            t.set(w - 2, h - 3, r[4])
        return paint

    def gift(name, side, top, bottom, unripe, unripe_top=None, stem=STEM):
        block[name] = skin(name, side, top, bottom, stem)
        block[name + "_unripe"] = skin(name, unripe, unripe_top or cap(green, STEM), under(green), stem)

    gift("heartsap_bead", with_(ball(SAP), dots((2, 3, WHITE), (3, 4, SAP[5]), (2, 4, SAP[5]))), cap(SAP, OAK), under(SAP),
         ball(steps("#B98A52", "#DDB878", "#F4DDA6")), cap(steps("#B98A52", "#DDB878", "#F4DDA6"), OAK))
    gift("geode_pod", window, lambda t, w, h: t.plate(0, 0, w - 1, h - 1, STONE, 4), window,
         with_(ball(frame), dots((3, 2, frame[1]), (3, 3, frame[0]), (4, 4, frame[1]), (4, 5, frame[0]))), cap(frame, STEM), stem=frame)
    block["geode_pod_tint"] = skin("geode_pod", metal, metal, metal, None)
    gift("applebread", with_(ball(apple), dots((1, 2, WHITE), (4, 5, husk[4]), (2, 5, husk[5]), (3, 6, husk[4]))),
         cap(apple, OAK, leafy), under(husk), with_(ball(green), dots((4, 3, green[5]))))
    gift("honeycomb_pod", bands(honey, husk), cap(honey, OAK), under(honey), bands(green, STEM))
    gift("sun_melon", with_(ball(melon), *[dots(*[(x, y, ramp("#F0862A")[3 if y < 7 else 2]) for y in range(8)]) for x in (2, 5)]),
         cap(melon, STEM, leafy), under(melon), with_(ball(green), *[dots(*[(x, y, STEM[2]) for y in range(8)]) for x in (2, 5)]))
    gift("night_plum", with_(ball(plum), dots((4, 2, cyan[5]), (3, 5, cyan[4]), (1, 4, WHITE))), cap(plum, OAK, leafy), under(plum), ball(green))
    gift("moon_cheese", with_(ball(cheese), dots((5, 1, cheese[1]), (5, 2, cheese[2]), (6, 2, cheese[1]), (2, 3, cheese[1]), (3, 3, cheese[2]))),
         with_(cap(cheese, husk), dots((1, 5, cheese[1]), (2, 5, cheese[2]), (6, 2, cheese[1]), (5, 6, cheese[2]))), under(cheese),
         ball(steps("#A9B0A0", "#D2D8C6", "#F2F5E8")), cap(steps("#A9B0A0", "#D2D8C6", "#F2F5E8"), husk))
    gift("lantern_bud", with_(ball(glow), dots(*[(x, 0, STEM[4 - x // 2]) for x in range(6)], (0, 1, STEM[4]), (2, 1, STEM[3]), (4, 1, STEM[2]),
                                              (2, 4, WHITE), (3, 4, WHITE), (2, 5, WHITE), (3, 5, WHITE))),
         cap(STEM, STEM), under(glow), with_(ball(ramp("#7FC8E8")), dots(*[(x, 0, STEM[4 - x // 2]) for x in range(6)])))
    gift("amber_bead", with_(ball(AMBER), dots((2, 3, OAK[2]), (3, 3, OAK[3]))), cap(AMBER, OAK), under(AMBER), ball(PALE))
    gift("burr", with_(ball(husk), dots((1, 3, husk[0]), (3, 1, husk[0]), (4, 4, husk[0]), (2, 5, husk[0]), (5, 2, husk[1]), (0, 5, husk[0]),
                                        (3, 3, husk[5]), (1, 2, husk[5]), (4, 3, husk[5]))), cap(husk, STEM), under(husk), ball(green))
    gift("thorn", ridges(thorn), cap(thorn, OAK), under(thorn), ridges(steps("#64506F", "#917A9E", "#C7B3D2")),
         cap(steps("#64506F", "#917A9E", "#C7B3D2"), OAK), stem=OAK)
    gift("air_pod", with_(ball(mint), dots((5, 4, WHITE), (6, 4, mint[5]), (5, 5, mint[5]), (2, 6, mint[5]), (1, 2, WHITE), (2, 1, WHITE))),
         cap(mint, STEM), under(mint), ball(pink), cap(pink, STEM))
    gift("ember_nut", with_(ball(coal), dots((3, 0, ember[4]), (3, 1, ember[5]), (2, 2, ember[4]), (2, 3, ember[3]), (3, 4, ember[5]), (4, 4, ember[4]),
                                             (3, 5, ember[3]), (0, 4, ember[3]), (5, 2, ember[3]))), cap(coal, ember), under(coal), ball(husk), cap(husk, OAK), stem=OAK)

    def cone(r):
        def paint(t, w, h):
            for y in range(h):
                for x in range(w):
                    up = y % 3
                    near = (x + (y // 3) % 2 * 2) % 4
                    t.set(x, y, r[5 if up == 0 else 2 if up == 2 and near == 3 else 4 if x < w - 2 else 3])
            t.set(1, 1, WHITE)
            t.set(2, 4, WHITE)
        return paint
    gift("frost_cone", cone(ice), cap(ice, STEM), under(ice), cone(green))
    gift("void_fruit", with_(ball(void), dots((4, 3, WHITE), (3, 4, cyan[5]), (5, 4, cyan[5]), (4, 4, WHITE), (4, 5, cyan[4]), (1, 6, pink[4]), (2, 7, pink[3]))),
         cap(void, ramp("#5E45AA")), under(void), ball(ramp("#7D6BC4")), cap(ramp("#7D6BC4"), ramp("#5E45AA")), stem=ramp("#8A6FE0"))
    # A chime has the colour of the leaves above it, so its body is grey and takes a colour.
    gift("crystal_chime", facet(crystal), facet(crystal), under(crystal), facet(steps("#7FA79C", "#A5CABF", "#CBE6DD")),
         facet(steps("#7FA79C", "#A5CABF", "#CBE6DD")))
    block["crystal_chime_tint"] = skin("crystal_chime", facet(GREY), facet(GREY), under(GREY), None)

    # ---- the gifts in the hand ---------------------------------------------------------------------------------

    def icon(name):
        def deco(fn):
            def paint():
                t = Tex()
                fn(t)
                return t
            item[name] = paint
            return fn
        return deco

    def leaf_at(t, x, y, r=None):
        t.draw(x, y, [".45.", "4543", "332."], keys(r or leafy))

    @icon("heartsap_bead")
    def _(t):
        for y, half in ((1, 1), (2, 1), (3, 2), (4, 3), (5, 4)):
            for x in range(8 - half, 8 + half):
                t.set(x, y, SAP[5 if x < 8 else 3])
        t.orb(8, 9.5, 5.4, 5.4, SAP)
        t.draw(5, 6, ["**.", "*..", "..."], {"*": WHITE})
        t.draw(8, 10, ["55.", "544", ".44"], keys(SAP))
        t.rim(SAP[0])

    def geode(t):
        t.orb(8, 8.5, 6.6, 6.2, STONE, square=2.6)
        for x, y in ((3, 10), (12, 12), (11, 4), (5, 13)):
            t.set(x, y, STONE[1])

    @icon("geode_pod")
    def _(t):
        geode(t)
        t.draw(4, 5, ["..111...", ".1ddd11.", "1dffedd1", "1dfeeddc", ".1dedcc1", "..1ccc1."], keys(STONE, METAL))
        t.rim(frame[0])

    def geode_metal():
        t = Tex()
        t.draw(5, 6, ["322..", "55433", "54432", ".4321", "..21."], keys([(120,) * 3, (150,) * 3, (178,) * 3, (206,) * 3, (232,) * 3, (255,) * 3]))
        return t
    item["geode_pod_tint"] = geode_metal

    @icon("applebread")
    def _(t):
        t.orb(5.6, 9.2, 4.1, 5.2, apple)
        t.orb(10.4, 9.2, 4.1, 5.2, apple)
        t.rect(6, 5, 9, 12, apple[3])
        t.orb(7.4, 9.0, 5.4, 5.0, apple, rim=False)
        # Where it is bitten one sees that it is bread.
        t.draw(9, 8, ["..dd.", ".defd", "deffe", ".deed", "..dd."], keys(husk, steps("#C98A3E", "#F0C27A", "#FFF0CC")))
        t.draw(4, 6, ["**", "*."], {"*": WHITE})
        t.rect(8, 2, 8, 4, OAK[3])
        leaf_at(t, 9, 1)
        t.rim(apple[0])

    @icon("honeycomb_pod")
    def _(t):
        for i, (y, half) in enumerate(((2, 3), (4, 5), (6, 6), (8, 6), (10, 5), (12, 4))):
            for x in range(8 - half, 8 + half):
                lit = 5 if x < 8 - half + 3 else 4 if x < 9 else 3 if x < 8 + half - 1 else 2
                t.set(x, y, honey[lit])
                t.set(x, y + 1, honey[max(1, lit - 2)])
        t.draw(6, 7, [".11.", "1001", "1001", ".11."], {"1": honey[1], "0": husk[0]})
        t.rect(7, 0, 8, 1, OAK[3])
        t.draw(10, 13, ["5", "4", "3"], keys(honey))
        t.draw(4, 4, ["**"], {"*": WHITE})
        t.rim(husk[0])

    @icon("sun_melon")
    def _(t):
        # A slice with its rind, and rays of light.
        for y in range(4, 14):
            half = int(round(math.sqrt(max(0, 1 - ((y - 4) / 9.5) ** 2)) * 7))
            for x in range(8 - half, 8 + half):
                edge = min(x - (8 - half), 8 + half - 1 - x)
                t.set(x, y, melon[5 if y == 4 else 4 if x < 8 else 3])
                if edge == 0 or y == 13:
                    t.set(x, y, leafy[4 if x < 8 else 2])
                elif edge == 1 or y == 12:
                    t.set(x, y, (255, 246, 206))
        for x, y in ((4, 6), (7, 6), (11, 6), (6, 9), (9, 9)):
            t.set(x, y, ramp("#E2622A")[2])
            t.set(x, y + 1, ramp("#E2622A")[3])
        t.rim(ramp("#8A5A1E")[2])

    @icon("night_plum")
    def _(t):
        t.orb(8, 9, 5.8, 5.8, plum)
        for x, y, c in ((9, 7, WHITE), (6, 11, cyan[5]), (11, 10, cyan[5]), (8, 12, WHITE), (7, 9, plum[5])):
            t.set(x, y, c)
        t.draw(4, 6, [".*", "*."], {"*": WHITE})
        t.rect(8, 2, 8, 3, OAK[3])
        leaf_at(t, 9, 1)
        t.rim(plum[0])

    @icon("moon_cheese")
    def _(t):
        # A crescent of cheese.
        for y in range(16):
            for x in range(16):
                a = math.hypot(x + 0.5 - 7.6, y + 0.5 - 8)
                b = math.hypot(x + 0.5 - 11.2, y + 0.5 - 6.2)
                if a <= 6.8 and b > 4.6:
                    light = 5 if x + y < 9 else 4 if x + y < 15 else 3 if x + y < 20 else 2
                    if a > 5.8:
                        light = max(1, light - 1)
                    t.set(x, y, cheese[light])
        for x, y in ((3, 6), (5, 11), (9, 12)):
            t.draw(x, y, ["12", "23"], keys(cheese))
        t.draw(3, 4, ["*"], {"*": WHITE})
        t.rim(ramp("#C8963A")[1])
        t.draw(11, 3, [".5.", "5*5", ".5."], keys(cheese))

    @icon("lantern_bud")
    def _(t):
        t.orb(8, 9, 4.8, 5.4, glow)
        t.orb(8, 9.6, 2.6, 3.2, [WHITE] * 6, rim=False)
        t.draw(3, 4, ["...4444...", "..454433..", ".45433322.", "54.43.32.2", "4..4..3..2"], keys(ramp("#4FB4F5")))
        t.draw(7, 1, ["44.", ".4.", ".3."], keys(STEM))
        t.set(8, 14, glow[4])
        t.rim(ramp("#C98F3C")[1])

    @icon("amber_bead")
    def _(t):
        t.orb(8, 8.4, 6.0, 5.6, AMBER)
        t.draw(6, 8, ["b.b", ".a.", "bab", ".a.", "b.b"], {"a": OAK[1], "b": OAK[2]})
        t.draw(4, 5, [".**", "*..", "*.."], {"*": WHITE})
        t.draw(9, 11, [".55", "55."], keys(AMBER))
        t.rim(AMBER[0])

    @icon("burr")
    def _(t):
        t.orb(8, 8, 4.8, 4.8, husk)
        for a in range(12):
            x, y = math.sin(a * math.pi / 6), -math.cos(a * math.pi / 6)
            for d in (5.0, 6.0, 7.0):
                t.set(int(8 + x * d), int(8 + y * d), husk[5 if d == 7.0 else 3 if a > 6 or a < 1 else 1])
        for x, y in ((6, 6), (9, 7), (7, 9), (10, 10), (5, 9)):
            t.set(x, y, husk[0])
            t.set(x - 1, y - 1, husk[5])

    @icon("thorn")
    def _(t):
        t.draw(1, 1, ["............5*", "..........5554", "........55443.", "......554443..", ".....554433...", "....554433....",
                      "...554433.....", "..aa4332......", ".bcaa32.......", "bcccaa........", "dcccba........", ".dccb.........", "..db.........."],
               keys(thorn, None, a=OAK[4], b=OAK[2], c=OAK[3], d=OAK[4]))
        t.rim(thorn[0])

    @icon("air_pod")
    def _(t):
        t.orb(8, 8, 6.4, 6.4, mint)
        t.orb(9.4, 9.4, 3.8, 3.8, [mint[4], mint[4], mint[4], mint[5], mint[5], WHITE], rim=False)
        t.draw(3, 4, ["..**", ".*..", "*...", "*..."], {"*": WHITE})
        t.draw(9, 9, [".5.", "5*5", ".5."], keys(pink))
        t.rim(mint[1])

    @icon("ember_nut")
    def _(t):
        t.orb(8, 9, 5.8, 5.6, coal)
        t.draw(4, 5, ["....5...", "...54...", "...45..3", "..5*4.45", "3.4.5*4.", "45..45..", ".4*54...", "...43..."], keys(ember))
        t.draw(6, 1, [".4..", ".54.", "3453"], keys(ember))
        t.rim(coal[0])

    @icon("frost_cone")
    def _(t):
        for i, half in enumerate((1, 3, 4, 5, 5, 5, 4, 4, 3, 2, 1, 1)):
            y = i + 3
            for x in range(8 - half, 8 + half):
                shift = (y // 2) % 2 * 2
                scale = (x + shift) % 4
                lit = 5 if y % 2 == 1 and scale < 2 else 4 if x < 8 else 3 if x < 8 + half - 1 else 2
                if scale == 3 and y % 2 == 0:
                    lit = 1
                t.set(x, y, ice[lit])
        t.draw(4, 5, ["**.", "...", ".**"], {"*": WHITE})
        t.draw(6, 1, [".44.", "..3."], keys(STEM))
        t.rim(ice[0])

    @icon("void_fruit")
    def _(t):
        # It falls upwards: the stem is below.
        t.orb(8, 7, 5.4, 6.0, void)
        for x, y, c in ((9, 6, WHITE), (8, 7, WHITE), (9, 7, cyan[5]), (10, 7, WHITE), (9, 8, WHITE), (6, 10, pink[5]), (7, 4, cyan[5]), (11, 10, cyan[4])):
            t.set(x, y, c)
        t.draw(4, 3, [".**", "*..", "*.."], {"*": WHITE})
        t.draw(6, 12, [".45.", "4.34", "..3."], keys(ramp("#7C5CE0")))
        t.rim(void[0])

    def chime(t, colours):
        for x, y, long, r in ((2, 4, 8, colours[0]), (6, 4, 11, colours[1]), (10, 4, 7, colours[2])):
            t.rect(x, y, x, y + long - 1, r[5])
            t.rect(x + 1, y, x + 1, y + long - 1, r[4])
            t.rect(x + 2, y, x + 2, y + long - 1, r[2])
            t.rect(x, y + long - 1, x + 2, y + long - 1, r[2])
            t.set(x + 1, y + 1, WHITE)
            t.set(x + 1, y + 2, WHITE)
            t.set(x + 1, y - 1, PALE[4])
    item["crystal_chime"] = lambda: _chime()

    def _chime():
        t = Tex()
        t.rect(1, 1, 13, 1, OAK[5])
        t.rect(1, 2, 13, 2, OAK[3])
        chime(t, (ramp("#F4565C"), ramp("#44D6C6"), ramp("#8D6CF2")))
        t.rim(steps("#38406A", "#38406A", "#38406A")[1])
        return t

    # ---- roots, stone and helpers ------------------------------------------------------------------------------

    def cord(t, colour, base):
        """Two roots that wind round each other from edge to edge."""
        for y in range(16):
            a = math.sin(y / 16 * 2 * math.pi)
            for n, off in enumerate((a * 3.4 + 4.5, -a * 3.4 + 11.5)):
                x0 = int(round(off))
                for x, l in ((x0 - 3, 0), (x0 - 2, 5), (x0 - 1, 4), (x0, 3), (x0 + 1, 2), (x0 + 2, 0)):
                    if base:
                        t.set(x, y, colour[l])
                if not base:
                    if y % 8 not in (3,):
                        t.set(x0 - 1 + (y % 4 == 1), y, colour[5 if y % 4 == 0 else 4])
                    t.set(x0 + (y % 4 == 3), y, colour[3])

    def vein_root():
        t = g.plates(steps(*g.SPECIES["veinroot"]["bark"]), (4, 2, 0.4, 0.8), 5)
        for at in list(t.px):
            t.px[at] = mix(t.px[at], (74, 78, 104), 0.55)
        cord(t, steps("#6E7796", "#A3AEC8", "#DDE4F2"), True)
        return t

    def vein_tint():
        t = Tex(wrap=True)
        cord(t, GREY, False)
        return t
    block["vein_root"] = vein_root
    block["vein_root_tint"] = vein_tint
    block["vein_root_top"] = lambda: g.rings(steps(*g.SPECIES["veinroot"]["bark"]), steps(*g.SPECIES["veinroot"]["wood"]), METAL)

    def vein_top_tint():
        t = Tex()
        t.draw(5, 5, [".343.", "34543", "45554", "34543", ".343."], keys(GREY))
        for x, y in ((8, 2), (8, 3), (3, 8), (4, 8), (11, 11), (12, 12)):
            t.set(x, y, GREY[4])
        return t
    block["vein_root_top_tint"] = vein_top_tint

    def spent_stone():
        t = g.plates(steps("#8D90A0", "#B6BAC6", "#DDE0E8"), (2, 3, 0.4, 0.7), 11)
        # Where the ore sat there are empty hollows, with a thread of root in some.
        pit = steps("#8D90A0", "#B6BAC6", "#DDE0E8")
        for x, y, rows in ((2, 2, [".11.", "1002", "1005", ".55."]), (9, 1, [".11", "105", "15."]), (10, 8, [".111.", "10005", "10005", ".555."]),
                           (3, 10, [".11.", "1005", ".55."])):
            t.draw(x, y, rows, keys(pit))
        for x, y in ((3, 4), (4, 3), (11, 10), (12, 9), (13, 9)):
            t.set(x, y, OAK[4])
        return t
    block["spent_stone"] = spent_stone

    def ore_sap():
        """The strips of metal that shine through the bark of a Veinroot; grey, coloured in the game."""
        t = Tex()
        for y in range(16):
            x = 7 + int(round(math.sin(y / 16 * 2 * math.pi) * 2))
            for dx, light in ((-1, 3), (0, 5), (1, 4), (2, 2)):
                t.set(x + dx, y, GREY[light])
        return t
    entity["ore_sap"] = ore_sap

    def wood_side(r=OAK, seed=3):
        return g.plates(r, (3, 2, 0.3, 0.9), seed)

    def hollow_side():
        t = wood_side()
        t.wrap = False
        t.rect(0, 0, 15, 0, PALE[5])
        t.rect(0, 1, 15, 1, PALE[3])
        t.rect(0, 2, 15, 2, OAK[0])
        # Roots reach up round the box.
        for x, top in ((1, 9), (6, 11), (12, 8)):
            for y in range(top, 16):
                b = (y - top) // 3
                t.set(x + b % 2, y, OAK[5])
                t.set(x + 1 + b % 2, y, OAK[3])
                t.set(x + 2 + b % 2, y, OAK[0])
        return t

    def hollow_front():
        t = hollow_side()
        # The mouth where a pipe or a hopper is fed.
        t.orb(8, 8, 4.6, 4.2, [OAK[0]] * 6, low=0, rim=False)
        t.orb(8, 8, 3.8, 3.4, [SAP[1], SAP[2], SAP[2], SAP[3], SAP[4], SAP[5]], rim=False)
        t.orb(8, 8.6, 2.2, 1.8, [SAP[5]] * 6, rim=False)
        return t

    def hollow_top(full):
        t = Tex()
        t.rect(0, 0, 15, 15, OAK[2])
        t.plate(0, 0, 15, 15, PALE)
        t.plate(1, 1, 14, 14, PALE, 3)
        t.rect(2, 2, 13, 13, OAK[0])
        t.rect(3, 4, 13, 13, OAK[1])
        for x, y in ((4, 6), (9, 5), (6, 11), (11, 10)):
            t.rect(x, y, x + 1, y, OAK[2])
        if full:
            for cx, cy, r in ((5, 5, apple), (10.5, 4.8, honey), (8, 8, plum), (4.6, 10.6, melon), (11.2, 10.8, pink), (8, 12, mint)):
                t.orb(cx, cy, 2.5, 2.4, r)
                t.set(int(cx - 1), int(cy - 1), WHITE)
        return t
    block["root_hollow_side"] = hollow_side
    block["root_hollow_front"] = hollow_front
    block["root_hollow_top"] = lambda: hollow_top(False)
    block["root_hollow_top_full"] = lambda: hollow_top(True)
    block["root_hollow_bottom"] = lambda: g.rings(OAK, PALE, SAP)

    def stone_plate(rim=True):
        t = Tex()
        t.plate(0, 0, 15, 15, STONE)
        t.plate(2, 2, 13, 13, STONE, 3 if rim else 2)
        for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
            t.set(x, y, BRASS[4])
        return t

    def tender_side():
        t = wood_side(OAK, 8)
        t.wrap = False
        for y in (0, 13):
            t.rect(0, y, 15, y, STONE[5])
            t.rect(0, y + 1, 15, y + 1, STONE[3])
            t.rect(0, y + 2, 15, y + 2, STONE[1])
        for x in (2, 13):
            t.set(x, 1, BRASS[4])
            t.set(x, 14, BRASS[4])
        return t

    def tender_front(lit):
        t = tender_side()
        light = SAP if lit else steps("#7E93A6", "#A9BDCB", "#D9E6EE")
        t.plate(3, 3, 12, 12, BRASS)
        t.rect(4, 4, 11, 11, light[3])
        t.rect(4, 4, 11, 5, light[4])
        t.rect(4, 4, 6, 7, light[5])
        t.rect(10, 9, 11, 11, light[2])
        t.rect(4, 11, 11, 11, light[2])
        # A little tree behind the glass.
        t.draw(5, 5, ["..44..", ".4543.", "455433", ".3432.", "..a...", "..a...", ".aab.."], keys(leafy if lit else steps("#5E8A62", "#86AE86", "#B4D2AE"), None, a=OAK[2], b=OAK[1]))
        return t

    def tender_glow():
        t = Tex()
        inside = tender_front(True)
        for y in range(4, 12):
            for x in range(4, 12):
                t.set(x, y, inside.get(x, y))
        return t

    def tender_top():
        t = stone_plate()
        t.orb(8, 8, 4.6, 4.6, METAL)
        t.orb(8, 8, 2.2, 2.2, BRASS)
        for x, y in ((8, 2), (2, 8), (13, 8), (8, 13)):
            t.set(x, y, STONE[1])
        return t

    def tender_arm():
        """Mast and arm: brushed metal above, a brass head with water holes below."""
        t = Tex()
        t.rect(0, 0, 15, 7, METAL[3])
        t.rect(0, 0, 15, 0, METAL[5])
        t.rect(0, 1, 15, 2, METAL[4])
        t.rect(0, 6, 15, 6, METAL[2])
        t.rect(0, 7, 15, 7, METAL[1])
        for x in (3, 11):
            t.rect(x, 0, x + 1, 7, BRASS[3])
            t.rect(x, 0, x, 6, BRASS[5])
        t.plate(0, 8, 7, 15, BRASS)
        t.plate(8, 8, 15, 15, BRASS)
        for x, y in ((10, 10), (13, 10), (11, 12), (10, 13), (13, 13)):
            t.set(x, y, cyan[5])
            t.set(x, y + 1, BRASS[0])
        return t
    block["grove_tender_side"] = tender_side
    block["grove_tender_front"] = lambda: tender_front(False)
    block["grove_tender_front_lit"] = lambda: tender_front(True)
    block["grove_tender_front_glow"] = tender_glow
    block["grove_tender_top"] = tender_top
    block["grove_tender_base"] = stone_plate
    block["grove_tender_arm"] = tender_arm

    SWIRL = ["...222222...", ".2255555522.", ".25533333542", "255332222353", "253325555233", "253254443323", "253253*43323",
             "253325533233", "253332222334", ".25433333542", ".2244444442.", "...222222..."]

    def knot(lit):
        t = Tex()
        t.orb(8, 8, 7.8, 7.8, PALE, square=3)
        if lit:
            t.draw(2, 2, SWIRL, {"2": OAK[0], "3": OAK[2], "4": SAP[3], "5": SAP[4], "*": SAP[5]})
        else:
            # Asleep: fresh wood and moss, and the sap in its middle still shows.
            t.draw(2, 2, SWIRL, {"2": OAK[2], "3": PALE[2], "4": MOSS[4], "5": MOSS[5], "*": SAP[4]})
        t.set(8, 8, WHITE if lit else SAP[5])
        return t

    def knot_glow():
        t = Tex()
        t.draw(2, 2, SWIRL, {"2": None, "3": None, "4": SAP[3], "5": SAP[4], "*": SAP[5]})
        t.set(8, 8, WHITE)
        return t
    block["whisper_knot"] = lambda: knot(False)
    block["whisper_knot_lit"] = lambda: knot(True)
    block["whisper_knot_glow"] = knot_glow
    block["whisper_knot_side"] = lambda: wood_side(PALE, 21)

    def post():
        t = wood_side(PALE, 13)
        t.wrap = False
        for y in (1, 11):
            t.rect(0, y, 15, y, BRASS[5])
            t.rect(0, y + 1, 15, y + 1, BRASS[3])
            t.rect(0, y + 2, 15, y + 2, BRASS[1])
        return t

    def post_sign():
        """A board that points: a footprint of root and an arrow."""
        t = Tex()
        t.plate(0, 1, 15, 14, PALE)
        for y in (5, 10):
            t.rect(1, y, 14, y, PALE[2])
            t.rect(1, y + 1, 14, y + 1, PALE[5])
        t.draw(2, 3, ["11.11.11", "11.11.11", "11.11.11", "........", ".222222.", "22222222", "22222222", ".222222.", "..2222.."], {"1": OAK[1], "2": OAK[2]})
        t.draw(10, 3, ["4...", "54..", "554.", "5554", "5543", "543.", "43..", "3..."], keys(ramp("#FF7A30")))
        return t

    def post_top():
        t = g.rings(PALE, PALE, SAP)
        for i in range(16):
            for x, y, l in ((i, 0, 5), (0, i, 4), (i, 15, 1), (15, i, 2)):
                t.set(x, y, BRASS[l])
        return t

    def lamp():
        t = Tex()
        t.plate(0, 0, 15, 15, BRASS)
        t.rect(2, 2, 13, 13, glow[3])
        t.rect(2, 2, 13, 5, glow[4])
        t.rect(2, 2, 6, 9, glow[5])
        t.orb(8, 8, 3.6, 3.6, [WHITE] * 6, rim=False)
        t.rect(2, 13, 13, 13, glow[2])
        return t
    block["wander_post"] = post
    block["wander_post_top"] = post_top
    block["wander_post_sign"] = post_sign
    block["wander_post_lamp"] = lamp

    RUNE = ["....4544....", "..45555444..", ".455.45.444.", "455.4554.444", "45.45.44.434", ".4..4543..4.", ".....54.....", "....4543....",
            "...45.443...", "..45..4.43..", ".45..54..43.", "4....4.....3"]

    def keeper_side():
        t = g.plates(STONE, (2, 3, 0.3, 0.8), 31)
        t.wrap = False
        for x, y, w in ((0, 0, 7), (9, 0, 4), (12, 1, 3), (2, 1, 3)):
            t.rect(x, y, x + w, y, leafy[4])
            t.rect(x, y + 1, x + w - 1, y + 1, leafy[2])
        t.rect(3, 2, 3, 4, leafy[3])
        t.rect(12, 2, 12, 5, leafy[3])
        return t

    def keeper_front(shine):
        t = Tex() if shine else keeper_side()
        if not shine:
            t.plate(1, 1, 14, 15, STONE)
            t.rect(2, 2, 13, 14, STONE[2])
            t.rect(0, 0, 6, 0, leafy[4])
            t.rect(10, 0, 15, 0, leafy[4])
            t.rect(0, 1, 2, 1, leafy[3])
            t.rect(13, 1, 15, 2, leafy[3])
        t.draw(2, 2, RUNE, keys(SAP))
        return t

    def keeper_top():
        t = g.plates(STONE, (3, 3, 0.3, 0.8), 41)
        t.wrap = False
        t.orb(8, 8, 6.4, 6.4, [STONE[1]] * 6, rim=False)
        t.orb(8, 8, 5.4, 5.4, leafy, rim=False)
        t.draw(6, 6, [".45.", "4554", "3443", ".33."], keys(SAP))
        return t
    block["grovekeepers_stone_side"] = keeper_side
    block["grovekeepers_stone_front"] = lambda: keeper_front(False)
    block["grovekeepers_stone_front_glow"] = lambda: keeper_front(True)
    block["grovekeepers_stone_top"] = keeper_top

    # ---- items -------------------------------------------------------------------------------------------------

    @icon("wander_bell")
    def _(t):
        t.draw(5, 0, [".1111.", "1....1", "1....1", ".1..1."], {"1": OAK[3]})
        for i, half in enumerate((2, 3, 4, 4, 4, 5, 5, 6, 7)):
            y = i + 3
            for x in range(8 - half, 8 + half):
                u = (x - 8 + half) / (2 * half)
                t.set(x, y, BRASS[5 if 0.12 < u < 0.32 else 4 if u < 0.45 else 3 if u < 0.75 else 2])
        t.rect(1, 11, 14, 11, BRASS[1])
        t.rect(2, 8, 13, 8, BRASS[2])
        t.draw(6, 5, [".44.", "4543", ".33.", ".aa."], keys(leafy, None, a=OAK[1]))
        t.draw(6, 12, ["3443", ".32."], keys(SAP))
        t.set(5, 5, WHITE)
        t.rim(BRASS[0])

    @icon("ring_slice")
    def _(t):
        for y in range(16):
            for x in range(16):
                u, v = x + 0.5 - 8, (y + 0.5 - 7.2) * 1.25
                d = math.hypot(u, v)
                under_it = math.hypot(u, (y + 0.5 - 9.6) * 1.25)
                if d <= 7.2:
                    if d > 6.2:
                        t.set(x, y, OAK[4 if u + v < 0 else 2])
                    elif d < 1.3:
                        t.set(x, y, SAP[5])
                    elif d < 2.3:
                        t.set(x, y, SAP[3])
                    else:
                        t.set(x, y, PALE[(5 if u + v < 1 else 4) if d < 3.6 or d > 5.0 else 2])
                elif under_it <= 7.2:
                    t.set(x, y, OAK[1 if x % 3 else 0])
        t.set(11, 5, PALE[1])
        t.set(12, 4, PALE[1])
        t.rim(OAK[0])

    @icon("ring_lens")
    def _(t):
        t.orb(6.5, 6.5, 6.4, 6.4, BRASS, rim=False)
        t.orb(6.5, 6.5, 4.9, 4.9, [BRASS[0]] * 6, rim=False)
        t.orb(6.5, 6.5, 4.4, 4.4, [ice[4], ice[4], ice[4], ice[5], ice[5], WHITE], rim=False)
        t.draw(4, 4, [".444.", "4...3", "4.5.3", "4...3", ".333."], keys(SAP))
        t.draw(3, 3, [".**", "*.."], {"*": WHITE})
        for i in range(5):
            t.rect(10 + i, 11 + i, 11 + i, 11 + i, OAK[4])
            t.set(10 + i, 12 + i, OAK[2])
            t.set(11 + i, 10 + i, OAK[5])
        t.rim(OAK[0])

    @icon("grafting_knife")
    def _(t):
        t.draw(1, 1, ["...........4*.", "..........55*.", ".........5544.", "........55443.", ".......55443..", "......55443...", ".....55443....",
                      "....de432.....", "...ddecb......", ".AAB.dcb......", "AFEBB.b.......", "AEDCB.........", "BDCC..........", ".BB..........."],
               keys(METAL, BRASS, OAK))
        leaf_at(t, 11, 9)
        t.set(10, 11, STEM[3])
        t.set(9, 12, STEM[2])
        t.rim((66, 62, 92))

    def graft(tones, bark):
        """A cut branch with three leaves of its tree, its end bound in cord."""
        def paint():
            t = Tex()
            b = steps(*bark)
            for i in range(9):
                t.rect(3 + i, 13 - i, 4 + i, 13 - i, b[4 if i % 3 else 5])
                t.set(3 + i, 14 - i, b[2])
            for n, (x, y) in enumerate(((8, 1), (4, 4), (10, 7))):
                t.draw(x, y, ["...55", ".5*52", "55425", "42243", ".433."], dict(keys(ramp(tones[n * (len(tones) - 1) // 2])), **{"*": WHITE}))
            for x, y in ((3, 11), (4, 12), (5, 13), (4, 10), (5, 11), (6, 12)):
                t.set(x, y, PALE[5 if y < 12 else 3])
            t.rim(mix(b[0], (52, 40, 70), 0.35))
            return t
        return paint
    for name, look in g.SPECIES.items():
        item[name + "_graft"] = graft(look["tones"], look["bark"])
    for name, look in g.GUISES.items():
        item[name + "_graft"] = graft(look["tones"], g.SPECIES[look["like"]]["bark"])

    @icon("ancestor_seed")
    def _(t):
        t.orb(8, 8.6, 5.6, 6.2, SILVER)
        t.draw(4, 4, ["....5...", "...54...", "..54.5..", "..4..45.", ".54*.4..", "..4**54.", "..54*4..", "...454..", "....4..."], keys(SAP))
        t.draw(6, 0, [".45.", "543.", ".3.."], keys(ramp("#D9E9C4")))
        t.draw(4, 5, ["*", "*"], {"*": WHITE})
        t.rim(steps("#6A5F8C", "#6A5F8C", "#6A5F8C")[1])
        for x, y in ((1, 3), (14, 5), (2, 13), (13, 13)):
            t.set(x, y, SAP[4])

    # ---- the Ancestor ------------------------------------------------------------------------------------------

    def silver_bark():
        return g.plates(SILVER, (3, 2, 0.42, 0.9), 17)

    THREAD = ((4, 0, 4), (4, 1, 5), (5, 2, 4), (5, 3, 5), (6, 4, 4), (6, 5, 3), (5, 6, 5), (4, 7, 4), (4, 8, 5), (3, 9, 4), (3, 10, 3), (4, 11, 5),
              (5, 12, 4), (5, 13, 5), (4, 14, 4), (4, 15, 3), (7, 4, 3), (8, 5, 4), (9, 5, 5), (10, 6, 4), (11, 7, 5), (11, 8, 4), (12, 9, 5), (12, 10, 4),
              (11, 11, 3), (11, 12, 5), (10, 13, 4), (10, 14, 5), (11, 15, 4), (11, 0, 5), (12, 1, 4), (12, 2, 3), (13, 3, 4))

    def sap_vein(shine):
        t = Tex(wrap=True) if shine else silver_bark()
        for x, y, l in THREAD:
            if not shine:
                t.set(x + 1, y, SILVER[1])
                t.set(x - 1, y, SAP[2])
        for x, y, l in THREAD:
            t.set(x, y, SAP[l])
        for x, y in ((5, 3), (4, 8), (9, 5), (12, 9)):
            t.set(x, y, mix(SAP[5], WHITE, 0.6))
        return t

    def silver_wood():
        """Four smooth boards with a fine grain."""
        t = Tex(wrap=True)
        for y in range(16):
            row, v = y // 4, y % 4
            for x in range(16):
                t.set(x, y, SILVER_WOOD[5 if v == 0 else 4 if v == 1 else 3 if v == 2 else 1])
            for x0, long in ((2 + row * 5, 4), (10 + row * 3, 3)):
                for x in range(x0, x0 + long):
                    t.set(x, row * 4 + 1 + row % 2, SILVER_WOOD[2 + row % 2])
            t.set(5 + row * 7, y, SILVER_WOOD[1 if v < 3 else 0])
        return t

    def door(state):
        """Roots grown shut over a doorway and tied in the middle by a knot of sap."""
        t = Tex()
        if state != "glow":
            t.rect(0, 0, 15, 15, SILVER[0])
            for n, x0 in enumerate((0, 4, 8, 12)):
                for y in range(16):
                    # Each root leans to the knot in the middle.
                    pull = (3 - abs(y - 7.5) / 2.6) * (1 if x0 < 8 else -1) * (0.6 if x0 in (0, 12) else 0.3)
                    x = x0 + int(round(max(0, pull) if x0 < 8 else min(0, pull)))
                    for i, l in enumerate((5, 4, 2)):
                        t.set(x + i, y, SILVER[l - (1 if (y + n * 5) % 7 == 0 and l > 1 else 0)])
            t.orb(8, 8, 5.0, 5.0, SILVER)
        t.orb(8, 8, 3.4, 3.4, SAP)
        t.draw(6, 6, ["*5", "54"], keys(SAP))
        return t

    def big_heart(shine):
        t = Tex(wrap=True)
        base = g.plates([SAP[2], SAP[3], SAP[3], SAP[4], SAP[4], SAP[5]], (2, 2, 0.5, 1.0), 23)
        if not shine:
            t.px.update(base.px)
        for x, y, l in THREAD:
            t.set(x + 1, y, mix(SAP[5], WHITE, 0.35 if l < 5 else 0.75))
            if l == 5:
                t.set(x + 2, y, SAP[5])
        return t

    def amber(lamp_on):
        t = Tex(wrap=True)
        for y in range(16):
            for x in range(16):
                edge = min(x, y, 15 - x, 15 - y)
                wave = math.sin((x + y * 0.6) / 16 * 2 * math.pi) + 0.6 * math.sin((x - y) / 16 * 4 * math.pi)
                level = 5 if wave > 1.0 else 4 if wave > 0.15 else 3 if wave > -0.9 else 2
                c = AMBER[level]
                if lamp_on:
                    d = math.hypot(x - 7.5, y - 7.5)
                    c = mix(c, (255, 250, 214), max(0, 0.95 - d / 8.5))
                if edge == 0:
                    c = AMBER[5 if x == 0 or y == 0 else 2]
                t.set(x, y, c)
        t.wrap = False
        t.draw(3, 3, [".**", "*..", "*.."], {"*": WHITE})
        for x, y in ((11, 4), (5, 11), (12, 10)):
            t.draw(x, y, ["5.", ".4"], keys(AMBER))
        if lamp_on:
            for a, b in ((0, 0), (12, 0), (0, 12), (12, 12)):
                t.plate(a, b, a + 3, b + 3, SILVER)
            for i in range(4, 12):
                t.set(i, 0, SILVER[5])
                t.set(0, i, SILVER[4])
                t.set(i, 15, SILVER[1])
                t.set(15, i, SILVER[2])
        else:
            # A leaf caught in it long ago.
            t.draw(6, 6, ["...33.", ".3433.", "34333.", ".332..", "2....."], keys(steps("#A4581C", "#C87A2A", "#F0B454")))
        return t
    block["silver_bark"] = silver_bark
    block["silver_bark_top"] = lambda: g.rings(SILVER, SILVER_WOOD, SAP)
    block["silver_wood"] = silver_wood
    block["sap_vein"] = lambda: sap_vein(False)
    block["sap_vein_glow"] = lambda: sap_vein(True)
    block["sap_door"] = lambda: door("shut")
    block["sap_door_glow"] = lambda: door("glow")
    block["ancestor_heart"] = lambda: big_heart(False)
    block["ancestor_heart_glow"] = lambda: big_heart(True)
    block["amber"] = lambda: amber(False)
    block["amber_lamp"] = lambda: amber(True)

    # ---- the face ----------------------------------------------------------------------------------------------

    def grain(t, x0, y0, w, h, base=4):
        """Bark for the lids and the brow, lit from above, with cracks that run along."""
        for y in range(h):
            for x in range(w):
                level = base + (1 if y == 0 else 0) - (1 if y >= h - 3 else 0) - (1 if y == h - 1 else 0)
                t.set(x0 + x, y0 + y, GREY[max(1, min(5, level))])
        for n in range(w // 6):
            x = n * 6 + 2 + n % 2
            y = 2 + (n * 5) % max(1, h - 8)
            for i in range(4 + n % 3):
                if y + i < h - 1:
                    t.set(x0 + x + (i > 2), y0 + y + i, GREY[2])
                    t.set(x0 + x + 1 + (i > 2), y0 + y + i, GREY[5])

    def face():
        t = Tex(64, 64)
        socket = steps("#3A2A34", "#59414A", "#8A6A66")
        t.rect(0, 0, 15, 15, socket[1])
        t.plate(0, 0, 15, 15, socket)
        t.rect(2, 2, 13, 13, socket[0])
        # The eyeball: warm white, darker under the upper lid.
        t.rect(16, 0, 31, 15, (255, 246, 226))
        t.rect(16, 0, 31, 2, (226, 198, 178))
        t.rect(16, 3, 31, 3, (243, 224, 202))
        t.rect(16, 15, 31, 15, (232, 208, 186))
        t.rect(31, 3, 31, 15, (232, 208, 186))
        # The iris: a square with a bright lower half, as light falls through it.
        for y in range(16):
            for x in range(16):
                edge = min(x, y, 15 - x, 15 - y)
                level = 1 if edge == 0 else 3 if y < 6 else 4 if y < 11 else 5
                if edge == 1:
                    level = min(level, 3)
                if 1 < edge and x % 4 == 1 + (y > 8):
                    level = max(2, level - 1)
                t.set(32 + x, y, GREY[level])
        t.draw(48, 0, ["................", ".....111111.....", "....11111111....", "...1111111***...", "...1111111***...", "...1111111***...", "...1111111111...",
                       "...1111111111...", "...1111111111...", "...1111111111...", "...1221111111...", "...1221111111...", "...1111111111...", "....11111111....",
                       ".....111111.....", "................"], {"1": (40, 24, 44), "*": WHITE, "2": (255, 226, 200)})
        # Lids: smooth folds of bark, one below the other.
        for y in range(16):
            for x in range(32):
                fold = (y + (x // 8) % 2) % 5
                t.set(x, 16 + y, GREY[5 if fold == 0 else 3 if fold == 4 else 4])
        grain(t, 32, 16, 32, 16, 3)
        t.rect(32, 16, 63, 17, GREY[5])
        grain(t, 0, 32, 32, 16)
        for x in range(0, 32, 6):
            t.set(x, 32, GREY[3])
            t.set(x + 1, 47, GREY[0])
        grain(t, 32, 32, 32, 16, 3)
        # Leaves for brows and beards: little overlapping scales with light on their tips.
        for y in range(16):
            for x in range(16):
                row = y // 3
                along = (x + row % 2 * 2) % 4
                level = 5 if y % 3 == 0 and along in (1, 2) else 2 if y % 3 == 2 and along in (0, 3) else 4 if along < 3 else 3
                t.set(x, 48 + y, GREY[level])
        # Plain, a little darker along the lower edge.
        t.rect(16, 48, 31, 63, WHITE)
        t.rect(16, 61, 31, 63, GREY[5])
        # The inside of a mouth.
        inside = steps("#3A1F2C", "#5E3140", "#9A5560")
        t.rect(32, 48, 47, 63, inside[0])
        t.rect(32, 58, 47, 63, inside[1])
        t.draw(48, 48, ["................", ".....2222.......", "....222212......", "....221122......", ".222.21122222...", "22222.11.222222.",
                        "221112**1112222.", "222111**111122..", ".2221.**.11222..", "..22.1111.222...", "...22211122.....", "..222211122.....",
                        "..222112222.....", "..22222.2222....", "...222...22.....", "................"],
               {"1": GREY[4], "2": WHITE, "*": (255, 208, 84)})
        return t
    entity["face"] = face
