# Using Neroland Core

NeroTrees hard-depends on **Neroland Core** and on nothing else. Features of the other Nero mods
reach NeroTrees only through Core's APIs and event buses, or through a sibling's public API behind `isModLoaded` and a
`compat/*` façade.

## Version pin and floor

`nerolandcore_version` in `gradle.properties` (currently **1.40.0**) is the Core version NeroTrees compiles
against. Every manifest derives its floor from it, so the loader refuses a Core older than the one NeroTrees
was built against:

- NeoForge / Forge: `versionRange = "[${nerolandcoreVersion},2.0)"`
- Fabric: `"nerolandcore": ">=${nerolandcore_version} <2.0.0"`

Pin a **tagged** Core release, never a working-tree version.

## Resolving Core

Core is consumed per cell as `za.co.neroland.nerolandcore:nerolandcore-<loader>-<mc>:<version>`, resolved
from:

1. `mavenLocal()` — run Core's `publishToMavenLocal` for local development, or
2. GitHub Packages (`NerolandCoreGitHubPackages` in `stonecutter.gradle.kts`) — needs `gpr.user` / `gpr.key`
   Gradle properties, or `GITHUB_ACTOR` / `GITHUB_TOKEN` in the environment (CI has both).

## Core APIs NeroTrees uses

| Core API | Used for |
|----------|----------|
| `config.ConfigSchema` / `ConfigManager` / `ConfigValue` | `config/nerotrees.properties` |
| `registry.RegistrationProvider` | Cross-loader registration of the creative tab |
| `progression.ProgressionGates` | The player record gates in `data/nerotrees/neroland_gates/`: written for quests and trophies, never read to allow anything |
| `map.MapLayerProvider` / `MapLayerRegistry` | Own groves, living trees nearby, visited Ancestor rooms, and the measured field `ore_for_roots` |
| `map.MapEvents` | Says which chunks a player measured with the Ring Lens |
| `link.NeroLinkRegistry` / `LinkAlerts` | The module for the companion app, see [USING-NEROLINK.md](USING-NEROLINK.md) |
| `platform.EnergyLookup` | An Emberpalm fills the machines beside it |
| `palette.PaletteRegistry` | The colours of the leaves |
| `telemetry.RegistrationKnockOn` | Leaves out crash reports that another mod's failed registration started |

NeroTrees adds nothing to Core's creative tab and nothing to Core's network channel: its payloads go on its own
`nerotrees:main` channel.
