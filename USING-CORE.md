# Using Neroland Core

NeroTrophies hard-depends on **Neroland Core** and on nothing else. Milestones from the other Nero mods reach
NeroTrophies only through Core's APIs and event buses.

## Version pin and floor

`nerolandcore_version` in `gradle.properties` (currently **1.42.0**) is the Core version NeroTrophies compiles
against. Every manifest derives its floor from it, so the loader refuses a Core older than the one NeroTrophies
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

## Core APIs NeroTrophies uses

| Core API | Used for |
|----------|----------|
| `config.ConfigSchema` / `ConfigManager` / `ConfigValue` | `config/nerotrophies.properties` |
| `registry.RegistrationProvider` | Blocks, items, block entities, menus and the creative tab on every loader |
| `trophy.*` (`TrophyApi`, `TrophyDefinitions`, `AwardSource`) | The trophy format, its registry and the provider NeroTrophies registers |
| `deed.Deeds` / `DeedListener` (1.42.0) | What players did, each time, as reported by the other Nero mods: counted for season challenges |
| `progression`, `event`, `reputation`, `economy` | Triggers for trophies, and optional coins as a reward |
| `data.SavedDataRecovery` | Loading the one saved store, and its backup after an erasure |
| `data.PlayerDataErasure` / `PlayerDataExport` | Erasure, retention and export of a player's record |
| `command.CommandArguments` | Command arguments and suggestions that work on every Minecraft line |
| `link.*` | The `nerotrophies` link module for the companion app |
| `demo.*` | The exhibit in the Nero Mods Demo world |
| `telemetry.RegistrationKnockOn` | Not reporting crashes that another mod's failed registration causes |

NeroTrophies adds nothing to Core's creative tab and nothing to Core's network channel.
