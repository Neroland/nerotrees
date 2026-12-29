"""Small helpers the families share."""

from . import NS


def rid(name):
    """An id with its namespace; ``#`` marks a tag."""
    mark, name = ("#", name[1:]) if name.startswith("#") else ("", name)
    return mark + (name if ":" in name else NS + ":" + name)


def block(name):
    return "%s:block/%s" % (NS, name)


def item(name):
    return "%s:item/%s" % (NS, name)


def flat(texture):
    """An item model that shows one picture."""
    return {"parent": "minecraft:item/generated", "textures": {"layer0": texture}}


def cube(texture):
    return {"parent": "minecraft:block/cube_all", "textures": {"all": texture}}


def cross(texture):
    return {"parent": "minecraft:block/cross", "textures": {"cross": texture}}


# Loot tables come in two formats: up to Minecraft 26.2, and from 26.3. Each helper gives both.

def _tables(old, new):
    return {"type": "minecraft:block", "pools": old}, {"type": "minecraft:block", "pools": new}


def itself(name):
    entry = {"type": "minecraft:item", "name": rid(name)}
    return _tables([{"conditions": [{"condition": "minecraft:survives_explosion"}], "entries": [entry], "rolls": 1.0}],
                   [{"condition": {"type": "minecraft:survives_explosion"}, "entries": [entry], "rolls": 1}])


def sheared(name, other=None, chance=0.0):
    """The block itself with shears; otherwise now and then something else, or nothing."""
    entry = {"type": "minecraft:item", "name": rid(name)}
    shears = {"predicate": {"items": ["minecraft:shears"]}}
    old = [dict(entry, conditions=[dict(shears, condition="minecraft:match_tool")])]
    new = [dict(entry, condition=dict(shears, type="minecraft:match_tool"))]
    if other:
        extra = {"type": "minecraft:item", "name": rid(other)}
        old.append(dict(extra, conditions=[{"condition": "minecraft:random_chance", "chance": chance}]))
        new.append(dict(extra, condition={"type": "minecraft:random_chance", "chance": chance}))
    return _tables([{"entries": [{"type": "minecraft:alternatives", "children": old}], "rolls": 1.0}],
                   [{"entries": [{"type": "minecraft:alternatives", "children": new}], "rolls": 1}])


def shaped(result, count, category, pattern, key, unlocked_by):
    """``unlocked_by`` is the first thing a player holds on the way to it."""
    return {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern,
            "key": {ch: rid(i) for ch, i in key.items()}, "result": {"id": rid(result), "count": count}}, rid(unlocked_by)


def shapeless(result, count, category, ingredients, unlocked_by):
    return {"type": "minecraft:crafting_shapeless", "category": category, "ingredients": [rid(i) for i in ingredients],
            "result": {"id": rid(result), "count": count}}, rid(unlocked_by)


def core_version():
    """The Neroland Core this mod is built against, as numbers."""
    from pathlib import Path
    text = (Path(__file__).resolve().parents[2] / "gradle.properties").read_text(encoding="utf-8")
    line = next(line for line in text.splitlines() if line.startswith("nerolandcore_version="))
    return tuple(int(n) for n in line.split("=")[1].split(".")[:3])
