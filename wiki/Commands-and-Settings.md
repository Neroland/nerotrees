# Commands and Settings

## For operators

| Command | What it does |
|---------|--------------|
| `/nerotrees plant <species> <stage>` | Puts a tree of that age where you look |
| `/nerotrees grow <stage>` | Brings the tree you look at to that age |
| `/nerotrees info` | Tells about the tree you look at |
| `/nerotrees gallery` | In creative mode: builds a show of all twelve elders, every block and every item around you |
| `/nerotrees gallery clear` | Takes the show away again |

The gallery needs open, flat ground, about 100 blocks to each side, and a view distance of at least 8. It is built through air
only, and its trees belong to nobody and do not age.

## On your own computer

| Command | What it does |
|---------|--------------|
| `/nerotrees-client settings` | Opens the settings screen; the mod list has it too |
| `/nerotrees-client reduced-motion on` or `off` | Leaves hang still |
| `/nerotrees-client faces on` or `off` | Whether the faces of elders are drawn |
| `/nerotrees-client distance <percent>` | How far away leaves still move: 0, 50, 75, 100, 150 or 200 |
| `/nerotrees-client timing` | What the moving leaves cost |

These are kept in `config/nerotrees-client.properties` and never sent to a server.

## Settings of a server

`config/nerotrees.properties`:

| Setting | Default | Values | What it does |
|---------|---------|--------|--------------|
| `growthSpeedPercent` | `100` | 1 to 10000 | How fast living trees grow. 100: an elder after 30 days |
| `growthBlocksPerTick` | `40` | 1 to 400 | The most blocks all living trees together change in one tick; lower it on a slow server |
| `catchUpDays` | `7` | 0 to 100 | How many days a tree makes up for when its part of the world was not loaded |
| `giftSpeedPercent` | `100` | 1 to 10000 | How fast gifts ripen. 100: a day and a half on a content tree |
| `oreSpeedPercent` | `100` | 1 to 10000 | How fast roots drink ore. 100: a block in ten minutes |
| `oreYieldPercent` | `100` | 0 to 1000 | How much an ore gives. 100: 2 raw iron for an iron ore |
| `oreRefillDays` | `3` | 0 to 1000 | Days until a Spent Stone is ore again. 0: never |
| `thornguardHoldsStrangers` | `false` | `true`, `false` | Whether Thornguards on protected land hold players who are not let in |
| `wildTreeOneInChunks` | `6` | 0 to 1000 | One living tree in so many chunks of a fitting forest. 0: none |
| `wildAncestorChunks` | `48` | 0 to 1000 | How far apart wild Ancestors stand, at least 18. 0: none |
| `treesFall` | `true` | `true`, `false` | Whether young trees fall as one |
| `fallingTreeDamage` | `0` | 0 to 20 | Half hearts a falling tree takes |
| `treesWalk` | `true` | `true`, `false` | Whether elders can walk |
| `wanderReach` | `64` | 16 to 128 | How far away a Wander Bell is heard, in blocks |
| `wanderPostStaySeconds` | `300` | 10 to 86400 | How long a tree stays at a Wander Post |
| `ordinaryLeafGifts` | `true` | `true`, `false` | The [small gifts](Leaf-Traits.md) of ordinary leaves |
| `groveRetentionDays` | `365` | 1 to 3650 | After so many days without its owner, a Grovekeeper's Stone forgets them |
| `elderCropBoostPercent` | `50` | 0 to 300 | How much faster crops near an elder grow. 0: off |
| `emberpalmEnergyPerTick` | `8` | 0 to 1000 | Energy an Emberpalm by a fire gives a tick; an elder twice as much. 0: off |
| `airbloomScrubs` | `3` | 0 to 1000 | With NeroTech: how much pollution an Airbloom takes away every five seconds; an elder three times as much. 0: off |
| `airbloomTerraforms` | `true` | `true`, `false` | With Nerospace: whether an Airbloom changes the ground of an airless world |
| `linkModuleEnabled` | `true` | `true`, `false` | Whether the companion app may show players their own groves |

One setting in the same file is yours alone, also on a server:

| Setting | Default | What it does |
|---------|---------|--------------|
| `telemetryEnabled` | `true` | Sends anonymous crash reports about errors in NeroTrees, see [Privacy](Privacy.md). Takes effect on restart |
