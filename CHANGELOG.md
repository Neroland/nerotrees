# Changelog

All notable changes to NeroTrees are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

### Added

- Twelve living trees that grow from a seed to an elder by themselves, block by block, each with its own wood, leaves and
  shape: Heartoak, Veinroot, Larder Tree, Lantern Willow, Strider Elm, Hollowheart, Thornguard, Airbloom, Emberpalm,
  Frostspire, Voidbloom and Chimewood.
- Trees need light and water, have a mood, and make up for the days they were not loaded.
- The leaves of the trees around you sway in the wind. `/nerotrees-client` sets reduced motion and the distance.
- Saplings and mature trees fall as one when you cut the trunk: they tip away from you and leave their wood in a line. Sneak
  to take one log. A tree with something built on it stays up, and elders never fall. Settings: `treesFall`,
  `fallingTreeDamage` (0 by default).
- Elders of the Strider Elm, Lantern Willow and Chimewood can walk. Call one with the Wander Bell, or join two Wander Posts
  with the bell to send it along a route. A Strider Elm carries up to 256 blocks built on it, with everything in them, and
  posts load and unload its chests. Settings: `treesWalk`, `wanderReach`, `wanderPostStaySeconds`.
- `/nerotrees plant`, `grow` and `info` for operators, and settings for how fast trees grow.

## [1.0.0-alpha.1] - 2026-12-29

### Added

- The first version of NeroTrees: a mod that loads on Minecraft 1.20 to 26.4.1 for NeoForge, Forge and Fabric, with
  its creative tab, logo and settings file. It adds no trees, blocks or items yet.
- Requires Neroland Core 1.40.0.
