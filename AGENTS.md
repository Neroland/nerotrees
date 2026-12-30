# NeroTrees — agent guide

> Distribution: uploads go to CurseForge and GitHub Releases only. Do not add references to any other mod-hosting platform.

NeroTrees is the living trees mod of the Neroland mod family, built on **Neroland Core**: trees that grow from seed to
elder, drink ore through their roots, bear food and get a face only as elders. It never duplicates a sibling: crops and
kitchens are NeroAgriculture's, item networks NeroLogistics', and energy and the HUD notification stack are Core's.
Vanilla trees are never replaced.

**Status: 1.0.2** (`mod_version`; Core pin 1.41.1): twelve species that grow
from a seed to an elder, each with its own wood, leaves, strands and Heart, and leaves that sway around the nearest trees.
Telemetry is opt-out and goes to the NeroTrees Sentry project (EU).

Rules of the tree code:

- **A tree is ordinary blocks plus one Heart.** The Heart's block entity holds everything about it (`heart/TreeData`: numbers,
  ids, a diary of events and days, never a player or a place).
- **`grow/` and `client/mesh/` are pure.** `Grower.plan(Body, growth)` always gives the same body for the same seed and
  site, so the server, the client and the tests work it out for themselves; never send or save the blocks of a tree.
- **Budgets.** All trees together change at most `growthBlocksPerTick` blocks a tick, a tree thinks once in 100 ticks, and
  nothing here loads a chunk. The client moves the 24 nearest trees, at most 3,000 corners each.
- **A species is a data file** (`data/nerotrees/nerotrees/species/`, `species/SpeciesParser`), written by `tools/gen_resources.py`
  from `tools/species.py`. The server sends its species to its clients.
- **Features hook in through `heart/HeartListener`** (`Groves.listen`), `Groves.ticker` and `client/TreeLayer`
  (`ClientTrees.layer`); they never reach into the growth code. State of a feature goes into `TreeData.more` under its own key.
- **A woken tree is never rebuilt.** Heartsap on an ordinary tree leaves its blocks alone: the Heart goes into the ground under
  the trunk and `heart/Woken` lists the blocks. `HeartBlockEntity.woken()` says so; it does not grow, walk, graft or become an
  Ancestor. Ask `Dress.plan`, `LivingBlock.woody` and `LivingBlock.ofTree`, never `instanceof LivingBlock`, for a tree's own
  blocks. `BlockStateMixin` and `BlockMixin` bring what players do to them to the tree.
- **Ties to other mods are data first** (`tools/content/ties.py`: tags, dishes, contracts, prices, stories). `OptionalDataTest` fails
  on an entry that is neither ours, Core's nor Minecraft's and is not `"required": false`; `TieTests` runs with and without the
  other mods (put their jars into the `mods` folder of the GameTest run).
- **A tree that moves is in the journal** (`move/Journal`) from the first tick. The page of a fallen tree goes only once the world with its
  drops is saved (`Moves.saved`). What a walked tree stood on is in its data under `ground` and goes back with `Handling.heal`.
- **A walking tree is solid** (`move/Solid`, through `EntityMixin`) on both sides, in the very shape that is drawn: `move/Legs` (pure)
  says which block goes with which leg, and `client/MovingLook` and `Solid` both ask it. The client moves its own player, the server
  everybody else. Run `:fabric:26.4.1:runClientGameTest` with `NEROTREES_MOVES=1` after a change there.
- **The client draws only what can be seen.** `client/mesh/Veil` knows from which sides thick leaves cover a block, and `Detail`
  how much is drawn from how far; both hold for standing and for walking trees. A layer that moves slowly keeps its own `Canvas`.
- **Enum orders are saved and sent.** `Stage`, `Mood` and `Diary.Event` are append only.

## Repository layout

| Path | What lives there |
|------|------------------|
| `common/src/main/java/za/co/neroland/nerotrees/` | Loader-agnostic code (vanilla + Core APIs only, no loader imports) |
| `common/src/main/resources/` | Shared assets, lang, mixin config, `pack.mcmeta`, mod-list logo |
| `common/src/test/java/` | Plain-JVM JUnit 5 tests, run in every NeoForge cell |
| `fabric/`, `forge/`, `neoforge/` | One branch per loader: entry points, platform and network implementations, manifest templates |
| `common/src/main/resources-26.3/` | The loot tables in the format of Minecraft 26.3 and newer (the base copy is the older format) |
| `neoforge/src/gametest/` | Server GameTests, dev-only: a seed grows to an elder, every species stands whole |
| `fabric/src/gametest/` | Client game tests, dev-only: every species as an elder, with pictures, and the speed check |
| `tools/` | `species.py` (the twelve species), `gen_resources.py` with `content/` (writes all JSON and the lang file; `--check`), `gen_colony_blueprints.py` (the NeroColonies Grovekeeper's Lodge with its tending and morale files; stdlib, `--check`), `ecj.prefs` (analyzer settings), `gen_logo.py` (the logo and its animation; `--gif`), `launch.py` (Run/Debug), `neroland_style.py` (the shared block texture finish, the same file in every mod), the Gradle MCP server |
| `art/` | Logo outputs, `concept/` art and the website / CurseForge descriptions |
| `wiki/` | Player-facing wiki pages, published to the public GitHub wiki |

Common packages so far:

| Package | What lives there |
|---------|------------------|
| (root) | `NeroTreesCommon`: `MOD_ID`, `LOGGER`, the numbered `init()` and the server lifecycle hooks |
| `platform` | `PlatformInfo` (loader facts), `NetworkPlatform` (per-loader payload send) and `Services` (resolved once during init) |
| `network` | `TreeNetwork` (channel `nerotrees:main`, payloads declared once, loaders register them: `SpeciesPayload`), `ClientSink` (where clientbound payloads land; common code never touches client classes) |
| `config` | `NeroTreesConfig` (Core `ConfigSchema`, file `config/nerotrees.properties`: `telemetryEnabled`, and the server keys `growthSpeedPercent`, `growthBlocksPerTick`, `catchUpDays`) |
| `telemetry` | `NeroTreesTelemetry` (opt-out Sentry, EU DSN), `SentryLogAppender` (feeds Core's `RegistrationKnockOn`), `ForeignMixinFailure` |
| `menu` | `MenuOpener` (the only way any NeroTrees GUI is opened) |
| `grow` | Pure: `Shape` (a species' numbers), `Body` (one tree: shape, seed, site), `Grower` (body to `Plan`), `Plan` (its blocks in growing order, the ends of its limbs, its face), `Voxel`, `Cells`, `Stage` |
| `species` | `Species`, `SpeciesParser`, `SpeciesCatalog` (loaded from data packs, synced to clients), `TreeBlocks` (a species' block states) |
| `heart` | `HeartBlockEntity`, `TreeData`, `Diary`, `Mood`, `Growth` (pure sums), `SiteScan` (water, walls, other trees), `GrowthPass` (puts blocks right a few at a time), `Groves` (every loaded tree; look up, place, clear, kill), `HeartListener`, `Dress` (which block belongs where), `Care` (bone meal and water) |
| `block`, `item` | Logs, leaves with a tone, strands, the Heart; seeds |
| `compat` | `Siblings` (what trees ask of Nerospace, NeroTech and NeroSecurity; off for the session after one failure), one `*Bridge` for each, the only class that names its types, `LeafFinishes` (Core's palette), and small stand-ins for vanilla helpers |
| `command` | `/nerotrees grow`, `plant`, `info`, `gallery` (operators) |
| `progression` | `TreeMilestones` (player record gates in `data/nerotrees/neroland_gates/`: written, never read to allow anything; the UUID goes only into `ProgressionGates.open`). Quests and trophies are data from `tools/content/story.py`; no quest depends on a gate a setting can shut |
| `forest` | What the map and the app see: `ForestSource` (tests fake it), `ServerForest`, `GroveView`, `TreeView`, `RoomView`, `GroveHandles` (new at every server start), `GroveWatch`, `RoomVisits` (memory only), `OreSurvey` (loaded chunks only), `SoilReading` (the Ring Lens), `ForestTies` (init and server hooks) |
| `map` | `TreeMapLayers`: `groves` (owner), `trees_nearby` (64 blocks), `ancestor_rooms` (whoever was there), field `ore_for_roots` (measured only); `MapLayerConformance` in the tests |
| `link` | The NeroLink module, schema 1, last in init, contract in `USING-NEROLINK.md`: own groves only, never a place. Raise `SCHEMA_VERSION` when a section changes its shape |
| `client` | Client only: `TreeClient` (start, tick, `/nerotrees-client`), `ClientTrees` (the nearest 24, timing), `ClientTree`, `HeartRenderer`, `TreeLayer` and `Canvas` (for features that draw on a tree), `TreeSettings` (`config/nerotrees-client.properties`, never sent); `client.mesh` (`SwayMesh`, `Sway`; pure), `client.compat` (render-state shims below 1.21.9) |
| `registry` | `ModBlocks`, `ModItems`, `ModBlockEntities`, one holder a family in `registry/content/`, `ModCreativeTab` (id `nerotrees`, title `itemGroup.nerotrees`, through Core's `RegistrationProvider`) |

## Build

Stonecutter produces 60 cells, the same matrix as Neroland Core: Fabric on every `mc_versions` line (1.20 through
1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1), Forge on all
but 1.20.5 (no Forge release exists for it), and NeoForge from 1.20.2. Source is written for 26.x (26.4.1 is the main target); older lines use `//?` blocks,
`legacyRenames` in `stonecutter.gradle.kts` or `common/src/main/resources-<mc>` overlays. Java 25 for 26.x, Java 21
bytecode for 1.20.5-1.21.x, Java 17 for 1.20-1.20.4.

Every build script is Kotlin DSL: `settings.gradle.kts`, `stonecutter.gradle.kts` (the real root script; there is no
root `build.gradle.kts`) and each loader's `build.gradle.kts`, which is the central script for all of its nodes.

The scripts apply the `za.co.neroland.*` convention plugins from
[neroland-gradle](https://github.com/Neroland/neroland-gradle) (`settings`, `controller`, `neoforge`, `forge`, `fabric`)
and hold only what this mod does differently, through the `neroland { }` extension. Change shared build behaviour in
neroland-gradle, not here; plugin and loader-tool versions are pinned there.

Never run a plain `build`: the root `:fabric`, `:forge` and `:neoforge` projects are vestigial containers. Build
the cells explicitly, 26.x first, then 1.21.11 down to 1.20:

```text
./gradlew :neoforge:26.4.1:build :fabric:26.4.1:build :forge:26.4.1:build \
          :neoforge:26.3:build :fabric:26.3:build :forge:26.3:build ...
./gradlew :fabric:26.4.1:ecjCheck
```

All 60 cells must build and `:fabric:26.4.1:ecjCheck` must pass at every gate. `ecjCheck` runs the Eclipse
analyzer with `tools/ecj.prefs` (the same settings VS Code uses) and fails only on errors. Any unit tests in
`common/src/test/java` run as part of every NeoForge cell build.

Neroland Core is resolved from `mavenLocal()` or GitHub Packages; see [USING-CORE.md](USING-CORE.md).

Server GameTests run with `./gradlew :neoforge:26.4.1:runGameTestServer`, client game tests with
`./gradlew :fabric:26.4.1:runClientGameTest` (opens a game window; `NEROTREES_ONLY=heartoak,veinroot` picks species,
`NEROTREES_SPEED=1` only measures five hundred trees). Run both after a change to growth, shapes or the renderer, and look at the
pictures.

## Ground rules

- **POPIA/GDPR.** The one player id stored is a Grovekeeper's Stone's owner (erased, exported, `groveRetentionDays`). A tree's memory
  records events, never who caused them.
  Any player-keyed store needs an owner decision and lands with its erasure, export, retention and `PRIVACY.md` entry in
  the same change. Logs, telemetry, alerts and pushes carry no personal data: no UUIDs, names, coordinates or free text.
- **Neroland Core is the only hard dependency.** No sibling mod in any manifest and no reflection into a sibling.
  Siblings are reached through Core's APIs and buses, optional tags (`"required": false`) and their public APIs behind
  `isModLoaded` plus a `compat/*` façade guarded against `LinkageError`.
- **Server-authoritative everything.** Growth, harvests, walking and ownership resolve on the server. Never use
  nearest-player lookups for ownership or recipients. Every client-to-server payload is validated against the sender and
  rate-limited.
- **Shared content goes in Core.** Anything another Nero mod could use (ores, tools, generic parts) belongs in Neroland
  Core, with its own model rather than a vanilla one.
- **English only for new text**, and every string lives in the lang file. No datagen: JSON is hand-authored or
  produced by Python tools in `tools/`.

## Conventions

- **Core floor is derived, never hardcoded.** `nerolandcore_version_range: "[${nerolandcoreVersion},2.0)"` in
  the NeoForge and Forge builds, `">=${nerolandcore_version} <2.0.0"` in `fabric.mod.json`. Pin
  `nerolandcore_version` to a tagged Core release.
- **Every `SavedData` goes through Core's `SavedDataRecovery`.** A corrupt `.dat` must never become a repeating
  crash. Use Core's guard, never a local copy.
- **Player data routes through Core's `PlayerDataErasure`** (POPIA/GDPR): minimise it, set retention limits,
  support export, erasure and opt-out.
- **Own network channel `nerotrees:main`** (`network/TreeNetwork`); never add to Core's network registry.
- **Platform seam.** Loader facts come from `Services.PLATFORM`, resolved during init and never lazily on a tick
  path.
- **Numbered init.** `NeroTreesCommon.init()` runs fixed, numbered steps; new work fills the reserved slot.
- **One `MenuOpener` for every GUI.** Never call `Player#openMenu` directly.
- **On-screen notices go through Core's shared HUD notification stack** (`NeroNotifications`).
- **Block-entity renderers cull by distance and frustum** and never return a blanket `true` from `shouldRender`.
- **Item highlight tags** (`neroland:highlight/*`) on every item.
- **Gallery.** The operator-only `/nerotrees gallery` (and `clear`) shows every tree, block and item; update it in the same change as every later block, item or tree feature.
- **Config through Core's `ConfigSchema`** (`config/nerotrees.properties`).
- **Opt-out Sentry telemetry** with no personal data. The DSN is a compile-time constant in
  `NeroTreesTelemetry`; it is the NeroTrees project (EU ingest). Keep the placeholder guard so a
  fork that blanks the DSN stays silent.
- **`publish.yml` rules.** Direct-curl CurseForge upload with `max-parallel: 1` and the 4-attempt 5xx retry
  loop. The CurseForge project is 1915871, set in `publish.yml`. No automatic
  dependency-update workflow.
- **Own creative tab** (`registry/ModCreativeTab`, id `nerotrees`, title `itemGroup.nerotrees`). Never add
  items to Core's tab.
- **Never commit, tag or push.** Leave version control to the owner.
- **The wiki is public.** Everything under `wiki/` is published as is; keep private planning material out of it
  and out of the repository. `wiki.yml` runs a guard that fails on such references.
- **`CLAUDE.md` and `AGENTS.md` stay byte-identical.** Update `wiki/`, `CHANGELOG.md` and `PRIVACY.md` in the
  same change as the feature.

## Translation workflow

English is the source language for new and changed text. Community translations are intended to be contributed through Weblate; other-language translations are not required when implementing a feature. Preserve existing translations. This supersedes older instructions that require translating every change.
