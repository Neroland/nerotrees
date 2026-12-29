# NeroTrees — agent guide

> Distribution: uploads go to CurseForge and GitHub Releases only. Do not add references to any other mod-hosting platform.

NeroTrees is the living trees mod of the Neroland mod family, built on **Neroland Core**: trees that grow from seed to
elder, drink ore through their roots, bear food and get a face only as elders. It never duplicates a sibling: crops and
kitchens are NeroAgriculture's, item networks NeroLogistics', and energy and the HUD notification stack are Core's.
Vanilla trees are never replaced.

**Status: 1.0.0-alpha.1** (`mod_version`; Core pin 1.40.0): the empty frame. It registers the creative tab, the settings
file and opt-out telemetry (placeholder DSN, so nothing is sent), and declares no payloads, blocks or items.

## Repository layout

| Path | What lives there |
|------|------------------|
| `common/src/main/java/za/co/neroland/nerotrees/` | Loader-agnostic code (vanilla + Core APIs only, no loader imports) |
| `common/src/main/resources/` | Shared assets, lang, mixin config, `pack.mcmeta`, mod-list logo |
| `common/src/test/java/` | Plain-JVM JUnit 5 tests, run in every NeoForge cell |
| `fabric/`, `forge/`, `neoforge/` | One branch per loader: entry points, platform and network implementations, manifest templates |
| `tools/` | `ecj.prefs` (analyzer settings), `gen_logo.py` (the logo and its animation; `--gif`), `launch.py` (Run/Debug), `neroland_style.py` (the shared block texture finish, the same file in every mod), the Gradle MCP server |
| `art/` | Logo outputs, `concept/` art and the website / CurseForge descriptions |
| `wiki/` | Player-facing wiki pages, published to the public GitHub wiki |

Common packages so far:

| Package | What lives there |
|---------|------------------|
| (root) | `NeroTreesCommon`: `MOD_ID`, `LOGGER`, the numbered `init()` and the server lifecycle hooks |
| `platform` | `PlatformInfo` (loader facts), `NetworkPlatform` (per-loader payload send) and `Services` (resolved once during init) |
| `network` | `TreeNetwork` (channel `nerotrees:main`, payloads declared once, loaders register them; none yet), `ClientSink` (where clientbound payloads land; common code never touches client classes) |
| `config` | `NeroTreesConfig` (Core `ConfigSchema`, file `config/nerotrees.properties`; only `telemetryEnabled` so far) |
| `telemetry` | `NeroTreesTelemetry` (opt-out Sentry, placeholder DSN), `SentryLogAppender` (feeds Core's `RegistrationKnockOn`), `ForeignMixinFailure` |
| `menu` | `MenuOpener` (the only way any NeroTrees GUI is opened) |
| `registry` | `ModCreativeTab` (id `nerotrees`, title `itemGroup.nerotrees`, through Core's `RegistrationProvider`) |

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

## Ground rules

- **POPIA/GDPR.** The mod stores no player data today. A tree's memory may record events, never who caused them.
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
- **Gallery.** When the first block or item arrives, add an operator-only `/nerotrees gallery` (and `clear`) that
  shows it, and update the gallery in the same change as every later block, item or tree feature.
- **Config through Core's `ConfigSchema`** (`config/nerotrees.properties`).
- **Opt-out Sentry telemetry** with no personal data. The DSN is a compile-time constant in
  `NeroTreesTelemetry`; it is still the placeholder, so the build sends nothing. Keep the placeholder guard so a fork
  stays silent.
- **`publish.yml` rules.** Direct-curl CurseForge upload with `max-parallel: 1` and the 4-attempt 5xx retry
  loop. The CurseForge project id is the `CURSEFORGE_PROJECT_ID` secret (not created yet). No automatic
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
