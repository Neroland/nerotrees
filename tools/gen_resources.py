#!/usr/bin/env python3
"""Write every generated asset and data file of NeroTrees from the families in ``tools/content``.

Standard library only. Deterministic: the same bytes on every run.

Usage, from the repo root:
    python3 tools/gen_resources.py            # write the files
    python3 tools/gen_resources.py --check    # exit 1 if a file is missing, stale or orphaned

Loot tables are written twice: ``common/src/main/resources`` has the format up to Minecraft 26.2, and
``common/src/main/resources-26.3`` the one from 26.3. Recipes are written in the 1.21.2 form; the shared build plugin
rewrites them, the unlocks and the folder names for the older lines.
"""

import argparse
import json
import sys
from pathlib import Path

TOOLS = Path(__file__).resolve().parent
REPO = TOOLS.parent
sys.path.insert(0, str(TOOLS))

import content  # noqa: E402
from content import kit  # noqa: E402

NS = content.NS
BASE = REPO / "common" / "src" / "main" / "resources"
NEW = REPO / "common" / "src" / "main" / "resources-26.3"
ASSETS = BASE / "assets" / NS
DATA = BASE / "data" / NS

# Folders this script owns: a file in one of them that it did not write is an orphan.
OWNED = [ASSETS / "blockstates", ASSETS / "models", ASSETS / "items", BASE / "data", NEW / "data"]


def merged(name, where):
    """One table of all families; an id in two of them is a mistake."""
    out = {}
    for family in where:
        for key, value in getattr(family, name, {}).items():
            if key in out:
                raise SystemExit("%s: %s is in two families" % (name, key))
            out[key] = value
    return out


def joined(name, where):
    out = {}
    for family in where:
        for key, values in getattr(family, name, {}).items():
            out.setdefault(key, []).extend(values)
    return out


def definition(value):
    return value if isinstance(value, dict) else {"model": {"type": "minecraft:model", "model": NS + ":" + value}}


def tag(values):
    return {"replace": False, "values": [v if isinstance(v, dict) else kit.rid(v) for v in values]}


def unlock(name, item):
    return {"parent": "minecraft:recipes/root",
            "criteria": {"has_ingredient": {"conditions": {"items": [{"items": item}]},
                                            "trigger": "minecraft:inventory_changed"}},
            "requirements": [["has_ingredient"]], "rewards": {"recipes": [NS + ":" + name]}}


def expected():
    where = content.families()
    states, models, items = (merged(n, where) for n in ("BLOCKSTATES", "MODELS", "ITEMS"))
    loot, recipes, lang, data = (merged(n, where) for n in ("LOOT", "RECIPES", "LANG", "DATA"))
    tags, highlight = joined("TAGS", where), joined("HIGHLIGHT", where)
    if set(loot) != set(states):
        raise SystemExit("every block needs a blockstate and a loot table: %s" % sorted(set(loot) ^ set(states)))
    if sorted(i for ids in highlight.values() for i in ids) != sorted(items):
        raise SystemExit("every item needs exactly one highlight group")
    for item in items:
        if not {"block.%s.%s" % (NS, item), "item.%s.%s" % (NS, item)} & set(lang):
            raise SystemExit("no name for " + item)

    files = {ASSETS / "lang" / "en_us.json": dict(sorted(lang.items()))}
    for name, state in states.items():
        files[ASSETS / "blockstates" / (name + ".json")] = state
    for name, model in models.items():
        for element in model.get("elements", ()):
            if element.get("shade") is False:   # newer versions have another word for it, the older ones skip that
                element["shade_direction_override"] = "up"
        files[ASSETS / "models" / (name + ".json")] = model
    for name, value in items.items():
        files[ASSETS / "items" / (name + ".json")] = definition(value)
        if value != "item/" + name and "item/" + name not in models:   # before 1.21.4 an item's model is found by its name
            files[ASSETS / "models" / "item" / (name + ".json")] = {"parent": NS + ":" + value}
    for name, tables in loot.items():
        for root, table in zip((DATA, NEW / "data" / NS), tables):
            files[root / "loot_table" / "blocks" / (name + ".json")] = dict(
                table, random_sequence="%s:blocks/%s" % (NS, name))
    for name, (recipe, first) in recipes.items():
        files[DATA / "recipe" / (name + ".json")] = recipe
        files[DATA / "advancement" / "recipes" / recipe["category"] / (name + ".json")] = unlock(name, first)
    for group, ids in highlight.items():
        tags["neroland:item/highlight/" + group] = ids
    for name, values in tags.items():
        space, path = name.split(":")
        files[BASE / "data" / space / "tags" / (path + ".json")] = tag(values)
    for path, value in data.items():
        new = path.startswith("26.3:")
        files[(NEW if new else BASE) / path.removeprefix("26.3:")] = value
    return {path: json.dumps(value, indent=2, ensure_ascii=False) + "\n" for path, value in files.items()}


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--check", action="store_true", help="verify the files on disk; write nothing")
    args = parser.parse_args()
    files = expected()
    problems = []
    for path, text in files.items():
        if path.exists() and path.read_text(encoding="utf-8") == text:
            continue
        if args.check:
            problems.append(("STALE   " if path.exists() else "MISSING ") + path.relative_to(REPO).as_posix())
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(text, encoding="utf-8", newline="\n")
    for folder in OWNED:
        for path in sorted(folder.rglob("*.json")) if folder.is_dir() else []:
            # tools/gen_colony_blueprints.py writes the NeroColonies files.
            if path not in files and "nerocolonies" not in path.parts:
                if args.check:
                    problems.append("ORPHAN  " + path.relative_to(REPO).as_posix())
                else:
                    path.unlink()
    for line in problems:
        print(line)
    print("%d files: %s" % (len(files), "FAILED" if problems else "ok"))
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main())
