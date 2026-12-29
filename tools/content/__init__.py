"""Everything the generators write, one file for each family of content.

A family is a module in this folder. ``tools/gen_resources.py`` reads all of them; it may define any of these, all by id:

    BLOCKSTATES   block -> blockstate JSON
    MODELS        "block/<name>" or "item/<name>" -> model JSON
    ITEMS         item -> the name of its item model ("item/<name>" by default), or a whole item definition
    LOOT          block -> what it drops: ``kit.itself(item)``, ``kit.sheared(item, other, chance)`` or a pair of tables
    RECIPES       recipe -> ``kit.shaped(...)`` or ``kit.shapeless(...)``
    TAGS          "<namespace>:<kind>/<path>" -> a list of ids; the same tag may appear in several families
    HIGHLIGHT     "machines", "materials" or "tools" -> items (every item needs exactly one)
    LANG          key -> English text
    DATA          path below ``common/src/main/resources`` -> JSON, for everything else; ``26.3:`` before it: only from there

Ids without a namespace are NeroTrees' own.
"""

import importlib
import pkgutil

NS = "nerotrees"


def families():
    """All families, in the order of their file names."""
    names = sorted(m.name for m in pkgutil.iter_modules(__path__) if m.name != "kit")
    return [importlib.import_module(__name__ + "." + name) for name in names]
