# Changelog

All notable changes to NeroTrees are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

### Fixed

- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

## [1.0.2] - 2026-12-30

### Fixed

- The Wander Bell no longer says that there is no room where there is plenty. An elder also comes to sand, sandstone, stone
  and other firm ground, and to somebody who flies. It still prefers soft ground, and never stands on a roof.
- A walking tree keeps its shape: its legs no longer come apart from its trunk or show holes, no root ends hang under the
  ground, and it no longer jerks back and forth.
- A walking tree is solid. You can't walk through its trunk, legs and boughs any more. It pushes aside who stands in its way
  and carries who stands on it.

### Changed

- Requires Neroland Core 1.41.1.

## [1.0.1] - 2026-12-30

### Fixed

- Forge: a hopper or pipe under a Grove Tender no longer pulls out its Heartsap, axe, fertiliser and seeds. It takes only
  what the machine gathered, as on Fabric and NeoForge.

### Changed

- Built against newer Forge versions for Minecraft 1.21.1, 1.21.11, 26.1.2, 26.2, 26.3 and 26.4.1,
  Nerospace 2.25.0, NeroTech 0.22.0 and NeroSecurity 0.19.0.

## [1.0.0] - 2026-12-29

### Added

- Twelve living trees that grow from a seed to an elder by themselves, block by block, each with its own wood, leaves and
  shape: Heartoak, Veinroot, Larder Tree, Lantern Willow, Strider Elm, Hollowheart, Thornguard, Airbloom, Emberpalm,
  Frostspire, Voidbloom and Chimewood.
- Trees need light and water, have a mood, and make up for the days they were not loaded.
- The leaves of the trees around you sway in the wind. `/nerotrees-client` sets reduced motion and the distance.
- Every mature tree bears a gift of its own that ripens again after picking, and does a job for the land around it.
- Veinroots grow roots to nearby ore, drink it and bear it as Geode Pods. The ore turns to Spent Stone, which slowly fills again.
- The Larder Tree's five foods, the Root Hollow that gathers a tree's gifts for hoppers and pipes, the Grafting Knife with
  up to four grafts on one tree, and seeds crossed from two trees.
- Saplings and mature trees fall as one when you cut the trunk: they tip away from you and leave their wood in a line. Sneak
  to take one log. A tree with something built on it stays up, and elders never fall. Settings: `treesFall`,
  `fallingTreeDamage` (0 by default). After a crash, a tree that was falling still gives everything it had.
- The bark of every species has three pictures, and grafted boughs of a Larder Tree show the green of the fruit they bear.
- Elders of the Strider Elm, Lantern Willow and Chimewood can walk. Call one with the Wander Bell, or join two Wander Posts
  with the bell to send it along a route. A Strider Elm carries up to 256 blocks built on it, with everything in them, and
  posts load and unload its chests. The ground is left as it was. Settings: `treesWalk`, `wanderReach`, `wanderPostStaySeconds`.
- Living trees grow wild in new chunks, from saplings to rare elders, each species in its own biomes. The setting
  `wildTreeOneInChunks` makes them rarer or turns them off.
- Heartsap wakes an ordinary tree, also one from another mod: use it on the trunk. It keeps its shape and its wood, its sap
  glows, it has moods, gets a face when it is old enough and gives a small gift now and then: an oak apples, a cherry petals.
- The leaves of ordinary trees have small gifts, one for each kind. The setting `ordinaryLeafGifts` turns them off.
- Rootweb: trees whose roots touch share water, help the young and the hurt, and warn each other with a flash of sap.
- Grove Tender: a machine that waters, feeds and mends every living tree within 16 blocks, and in timber mode fells grown
  trees and plants the next. It runs on Neroland energy or Heartsap.
- Grovekeeper's Stone: the trees around it are yours, and strangers cannot cut them. It stores your player id; see
  `PRIVACY.md`. The setting `groveRetentionDays` says how long for owners who do not come back.
- Grove Ribbon: tie it to a tree, and no Grove Tender fells it.
- The Ancestor Tree: an elder that has lived 100 days as one lets go when you agree (sneak and touch it twice with an empty
  hand). Its bark turns silver, and over a Minecraft day its roots open into tunnels and rooms that tell its life: a geode
  hall, a larder, a pool hall, a scar gallery, a dry hall, a moss garden and an amber hall. The lowest room holds the Heart,
  which gives an Ancestor Seed.
- Wild Ancestors stand in new parts of the world, very rarely. Sneak and touch an elder with an empty hand, and it points
  to the nearest. The setting `wildAncestorChunks` says how far apart they stand, or turns them off.
- `/nerotrees plant`, `grow` and `info` for operators, and settings for how fast trees grow.
- Elders have a face of their own: twelve characters that open their eyes when you come near, look at you, blink and
  show how the tree feels. Leaves, sounds and small particles follow the mood of every tree.
- Ring Slice: fell a living tree, cut its trunk with an axe and keep a slice with the rings of its life. It shows what happened
  to the tree, never who did it.
- Ring Lens: read the rings, the mood and the needs of a living tree without hurting it.
- Whisper Knot: hangs on a living tree and gives a redstone signal for the one thing you choose.
- A settings screen, from the mod list or with `/nerotrees-client settings`: reduced motion, moving leaves, faces and
  distance.
- Milestones for quests and trophies, from the first seed to an Ancestor's Heart. They never lock anything.
- With NeroQuests, the chapter *Deep Roots*: 17 quests from the first seed to an Ancestor's Heart. With NeroTrophies, eight
  trophies and the collection *Living Forest*.
- With a map mod that reads Neroland Core's layers: your groves, living trees nearby, the rooms of an Ancestor as a floor plan
  once you walked into them, and how much ore the ground holds for roots where you used the Ring Lens on it.
- With NeroLink, the companion app shows your own groves: how the trees feel, what is ripe, and a message when one is hurt. The
  setting `linkModuleEnabled` turns it off.
- With NeroColonies, the Grovekeeper's Lodge: a building in three levels where Nerans keep a Grove Tender supplied and carry
  the gifts it gathers to the colony's storage.
- An elder helps the crops within 10 blocks grow. The setting `elderCropBoostPercent` says how much, or turns it off.
- An Emberpalm that stands by lava, magma or a fire fills the machines and batteries beside its trunk with Neroland energy.
  The setting `emberpalmEnergyPerTick` says how much.
- Two dishes from the garden: Grove Platter and Night Plum Tart.
- Any fertiliser feeds a living tree, not only bone meal.
- The colours of the leaves are in the shared palette, for every Neroland mod that paints or dyes.
- With Nerospace, an Airbloom makes the ground of an airless world friendlier (`airbloomTerraforms`). With NeroTech, it takes
  pollution out of the air (`airbloomScrubs`), Heartsap and Ember Nuts are fuel for the Bio Generator, Heartsap and Amber
  make resin, and Frost Cones make Cryo Coolant.
- With NeroAgriculture, both dishes can be cooked in a kitchen. With NeroStorage, tree seeds go into the Seed Pouch, and a
  Crate Dolly leaves the Heart of a tree alone.
- With NeroFactions, six contracts ask for what trees give. With NeroEconomy, it has a price. With NeroRuins, old seeds lie in
  vaults, and now and then a relic lies among the deepest roots of an Ancestor.
- With NeroCreatures, a healthy grove raises the balance of the wild around it, and creatures nest on the boughs of elders.
  A tree with a nest stays where it is.
- With NeroShips, a hull of living logs closes small holes by itself.
- With NeroEvents, two stories: The Blight and The Great Bloom.
- `/nerotrees gallery` builds a show of every tree, block and item for operators in creative mode, and `gallery clear` takes it
  away. NeroTrees also has an exhibit in the Nero Mods Demo world on Minecraft 26.3 and newer.

### Changed

- Requires Neroland Core 1.41.0.

## [1.0.0-alpha.1] - 2026-12-29

### Added

- The first version of NeroTrees: a mod that loads on Minecraft 1.20 to 26.4.1 for NeoForge, Forge and Fabric, with
  its creative tab, logo and settings file. It adds no trees, blocks or items yet.
- Anonymous crash reports, which you can turn off with `telemetryEnabled=false`.
- Requires Neroland Core 1.40.0.
