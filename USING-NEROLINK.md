# Using NeroLink

NeroTrees registers a link module with Neroland Core's `NeroLinkRegistry`. The **NeroLink** bridge mod serves it to the
NeroLink app; without the bridge the module is registered but nobody reads it. NeroTrees needs no NeroLink classes: it
depends only on Core's `link` API. The module is registered last in `NeroTreesCommon.init()` (step 7), inside a
try/catch, so a link problem never stops the mod loading or reaches a tree.

- **Module id:** `nerotrees`, schema **1**.
- **Switch:** `linkModuleEnabled` in `config/nerotrees.properties` (on by default). When off, sections are empty and no
  event or alert is sent.
- **Scope:** only the groves whose Grovekeeper's Stone belongs to the requesting player. Never another player's grove or
  name, **no coordinates and no world**, and never who hurt a tree.
- **Grove handles:** a grove is addressed by `grove`, a hex handle made from the stone's number and a random salt chosen
  when the server starts. It means nothing after a restart and cannot be turned back into a stone.
- **Stores:** none. The only memory is how many trees of each loaded grove were hurt at the last look. It is cleared by
  Core's `PlayerDataErasure` through NeroTrees' eraser and when the server stops.
- **Requires:** the Core version pinned in `gradle.properties`.

## Snapshot sections

| Section | Contents |
|---|---|
| `groves` | `groves`: one row for each loaded grove of the player, and `count`. Optional param `grove` = a handle limits the rows to that grove. |

A row:

| Field | Meaning |
|---|---|
| `grove` | The handle. |
| `open` | Whether the stone lets everybody cut. |
| `tree_count` | Living trees in the grove. |
| `ripe` | Ripe gifts on all of them. |
| `hurt` | How many of the trees are hurt. |
| `trees` | At most 64 trees, each with `species`, `stage`, `mood`, `ripe` and `unripe` (gifts). |

`stage` and `mood` are the mod's own ids in lower case. A grove shows only while its part of the world is loaded. Unknown
sections, and a request with no player, answer `{}`.

There are no actions.

## Events

| Topic | When | Payload |
|---|---|---|
| `tree_hurt` | A tree in a grove gets hurt. Only to the grove's **owner**. | `{grove, count}` |

The first look after a server start is only noted, so a restart sends nothing.

## Alert

`tree_hurt` (warning) is raised for the owner with the fixed text "A tree in your grove is hurt." and dismissed when none
of their trees is hurt any more. It holds no name, place or handle.
