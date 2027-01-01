# Changelog

All notable changes to NeroTrophies are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [0.12.0] - 2027-01-01

### Added

- The **Hall of Fame** for NeroColonies 1.15.0 and later: a stepped pyramid with a trophy cup on top, in three levels. Its
  Curator honours the trophies that the colony's owner has earned, which raises the colony's morale.

### Changed

- Built against NeoForge 26.4.1.9-beta on Minecraft 26.4.1.

## [0.11.0] - 2027-01-01

### Added

- Trophy Seasons: every 28 days a new season brings up to twelve challenges, three new ones each week. Each has three
  steps and every step is worth a point. Join on a Season Board; nothing is counted before you do.
- Bronze, silver and gold season medals with your name and the season's number, and four season trims for cabinets.
- Crews of two to six players. The best three scores of a crew count, and the best crew of a season wins the Crew Cup.
- The Season Board: the days left and the leading players on the wall, and a screen with your challenges, your crew and the
  standings.
- The Record Wall: join up to several blocks into one big screen with the server's best season, crews and challenge records.
  Your name is only ever shown there if you switch it on.
- 45 challenges for Minecraft and the other Nero mods. A season picks from the mods that are installed. Packs can add their
  own with JSON.
- `/nerotrophies season`: see the season, and for operators start, stop or correct one and remove a record.
- A `season` section for the NeroLink app.
- Season settings: length, number of challenges, crews, and switching seasons off altogether.
- The gallery and the demo world show the boards, medals, cups and trims.

### Changed

- Requires Neroland Core 1.42.0.
- While you take part in a season your record also holds your season progress, crew and medals. `/nerotrophies export` shows
  it, `/neroland data eraseme` erases it, and the counts go when the season ends. See PRIVACY.md.
- Updated NeoForge and Forge to their latest versions.

### Fixed

- Crash reports reach Neroland now. They were announced but never switched on. They are anonymous, and
  `telemetryEnabled=false` turns them off.
- Crashes that another mod causes are no longer reported as NeroTrophies'.
- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

## [0.10.0] - 2026-12-28

### Changed

- Block textures have new, slightly brighter shading. Every block keeps its own colours. The cabinet
  glass, the spotlight beam and the glow on silver, gold and nero trophies are unchanged.
- Requires Neroland Core 1.39.2.
- For contributors: block textures are finished by `tools/neroland_style.py` (`--check`).
- For contributors: the Run, Debug and Server tasks in the workspace now build the Neroland mods they need before the game
  starts, through `tools/launch.py`, and the Fabric jars Gradle asks for whichever loader you start. They also cover
  Minecraft 26.4.1.

## [0.9.0] - 2026-12-24

### Added

- A NeroTrophies exhibit in Neroland Core's demo world (Singleplayer, Nero Mods Demo) on Minecraft 26.3 and newer: the
  four tiers, joined Trophy Cabinets, a trophy wall and the finishes, each with a short sign. Every trophy there has a
  blank name plate.

### Changed

- Requires Neroland Core 1.37.3.
- Updated the Neroland build plugins to 0.6.1.
- Rewritten store page description: shorter, current, with a first-hour guide.

### Fixed

- The creative inventory no longer crashes when a Forge client joins a server without NeroTrophies.

## [0.8.2] - 2026-12-24

### Fixed

- Forge 26.4 and 26.4.1: the game no longer crashes on launch with "missing corresponding provider registration" for
  one of this mod's particles.
- **Forge 26.4 and 26.4.1:** the trophy item shows its sprite again instead of the missing-model cube.

### Changed

- Crash reports name two tags differently (`mc_side` and `build`), because Sentry reserves the old names. They carry
  the same values as before.
- Requires Neroland Core 1.37.1.
- Dependencies: NeoForge 26.4.1.5-beta, Forge 1.20.6-50.2.17, 1.21.1-52.1.22, 1.21.11-61.2.6, 26.1.2-64.1.8,
  26.2-65.1.10, 26.3-66.1.13 and 26.4.1-68.0.2, Fabric API 0.170.0 for 26.3 and 0.170.1 for 26.4.1.

## [0.8.1] - 2026-12-20

### Fixed

- The Minecraft 26.4 builds compile again.

## [0.8.0] - 2026-12-20

### Added

- Minecraft 26.4.1 on NeoForge, Fabric and Forge.

### Changed

- The Minecraft 26.4 builds now declare 26.4 only; 26.4.1 has its own builds.
- Requires Neroland Core 1.37.0.
- Updated NeoForge for 26.4 to 26.4.0.34-beta and Forge for 26.4 to 26.4-67.0.8.

## [0.7.4] - 2026-12-17

### Added

- Gallery images in `art/gallery/`, taken by the new `captureGallery` Gradle task (a Fabric 26.4 client game test that
  builds the gallery scene and saves 1920x1080 screenshots; see `art/gallery/README.md`).

### Changed

- Builds against Neroland Core 1.35.2. Neroland Core 1.35.2 or newer is now required.

## [0.7.3] - 2026-12-17

### Fixed

- Forge 1.21 and newer: advancement-based trophies were not awarded. Forge reads mixin configs only from the jar manifest, which did not name them, so these mixins never ran there. The jar now lists them (Neroland convention plugins 0.6.0).

### Changed

- Dependencies: Neroland Core 1.35.2.

## [0.7.2] - 2026-12-14

### Changed

- Build: Gradle 9.9.4 and the Neroland convention plugins 0.5.0 (Stonecutter 0.10.1, Fabric Loom 1.20.2,
  ForgeGradle 7.0.42).
- Dependencies: NeoForge 26.4.0.31-beta, Forge 26.2-65.1.8, Fabric API 0.155.5+26.1.2, Fabric API 0.161.2+26.2, Fabric
  API 0.169.4+26.3, Fabric API 0.169.4+26.4, Neroland Core 1.35.1, Sentry 8.68.0.
- CI: every GitHub Action now follows its latest major tag, so fixes and minor updates arrive without a change here.
- Tooling: markdownlint 0.42.2 for the local Gradle helper server.

## [0.7.1] - 2026-12-11

### Fixed

- Fabric 26.4: the game could crash while creating or loading a world, because the `/nerotrophies gallery` command
  used a check that Minecraft 26.4 no longer accepts. It now uses Minecraft's own operator check; who may use the
  gallery is unchanged (operators, as a player in creative mode).

### Changed

- Dependencies: Forge 26.4-67.0.4 and NeoForge 26.4.0.19-beta.

## [0.7.0] - 2026-12-11

### Changed

- Dependencies: Neroland Core 1.33.0, Forge 26.4-67.0.2 and NeoForge 26.4.0.16-beta.
- The Boomtown trophy (`nerocolonies/population_50`) shows Neroland Core's Capacity Module
  (`nerolandcore:capacity_module`) as its icon. The module moved from NeroColonies into Core, and the old
  `nerocolonies:capacity_module` id no longer exists.
- Build: the main development target is now Minecraft 26.4 (settings plugin 0.4.0); older lines are backports.

## [0.6.2] - 2026-12-10

### Fixed

- Minecraft 26.4: trophies show their tier sprite again. 26.4 moved item model `select` properties into a client
  registry, so `nerotrophies:trophy_tier` was never registered and the trophy item model failed to load. Each loader
  now registers the property there on 26.4; older versions are unchanged.
- Minecraft 26.4: creating or loading a world no longer stops on "Preparing for world creation". 26.4 rejects
  Brigadier's own suggestion providers when it builds the command tree, and the trophy tab completion used one. It now
  goes through Neroland Core's `CommandArguments.suggest`, which picks the right kind for each Minecraft version.

### Changed

- Dependencies: Neroland Core 1.32.0.
- Store page: drop the out-of-date alpha and beta labels.
- Store page: the NeroLink app is out of beta, so the description now links to the app instead of the beta sign-up.

## [0.6.1] - 2026-12-10

### Fixed

- Crash reporting could crash the game: when another mod logged an error whose exception chain loops back on
  itself, the log listener followed the loop until the stack overflowed and the log call threw. It now walks each
  chain once, stops after 64 exceptions, and never lets its own failure reach the code that was logging.
- The check that skips other mods' mixin failures stops after 32 causes, so a looping cause chain cannot hang it.

### Changed

- Dependencies: Neroland Core 1.31.1.

## [0.6.0] - 2026-12-08

### Added

- Minecraft 26.4 on NeoForge, Fabric and Forge.
- The code is updated for the Minecraft 26.4 API (block sound sets, menu slot sections, the new screen, command permission and client registry calls).

### Changed

- Dependencies: Forge 26.4-67.0.0, NeoForge 26.4.0.4-beta, Fabric API 0.169.3+26.4, Neroland Core 1.31.0, Forge 26.2-65.1.7, Forge 26.3-66.1.11, the Neroland convention plugins 0.3.0.

## [0.5.0] - 2026-12-05

### Changed

- Award cards (trophy earned, collection complete, and the retroactive summary) now appear in the top-left corner
  instead of the vanilla toast corner. They go through Neroland Core's shared HUD notification stack, so they
  stack with other Nero mods' notifications, such as NeroQuests' unlock cards, instead of overlapping them. The
  card looks the same; the stack's corner, card count and on/off switch are Neroland Core client settings.
- Requires Neroland Core 1.28.0.
- Build: NeoForge 21.1.268, 26.1.2.130, 26.2.0.95 and 26.3.0.119; Forge 26.3-66.1.9; Fabric API 0.92.13+1.20.1,
  0.116.19+1.21.1, 0.141.7+1.21.11, 0.155.4+26.1.2, 0.161.1+26.2 and 0.169.0+26.3.

## [0.4.3] - 2026-12-03

### Changed

- Build: the Gradle scripts use neroland-gradle 0.2.0. Maven Central dependencies are fetched through Google's
  mirror first, so release builds stall less often when Maven Central is slow (`-Pneroland.centralMirror=false`
  turns the mirror off).
- The GitHub wiki copy of each page now opens with a link to the same page on nerolandmc.net (wiki publish workflow only; the mod is unchanged).

## [0.4.2] - 2026-12-02

### Changed

- Build: the Gradle scripts now apply the shared Neroland convention plugins (`za.co.neroland.*`, neroland-gradle
  0.1.0) and keep only what NeroTrophies does differently. The jars' contents are unchanged.

## [0.4.1] - 2026-12-01

### Changed

- Build: every Gradle script is now Kotlin DSL (`settings.gradle.kts`, `stonecutter.gradle.kts` and each loader's
  `build.gradle.kts`). The conversion is one to one: the jars, their contents and the build tasks are unchanged. The
  unused root `build.gradle` is gone.

## [0.4.0] - 2026-11-27

### Added

- Builds for Minecraft 1.21.3, 26.1 and 26.1.1 on Fabric, Forge and NeoForge, and for NeoForge 1.20.2 and 1.20.3,
  matching Neroland Core's cells.

### Changed

- The Cindara, Glacira, Big Cheese and Stargazer trophies use the Neroland Core ids for their ore icons and
  the mined-block stat (`nerolandcore:`), since every Nero ore moved to Core 1.25.0.
- Requires Neroland Core 1.25.0 or newer.

## [0.3.1]

### Added

- Minecraft 1.20 through 1.20.4 on Fabric and Forge, and 1.20.4 on NeoForge.
- Minecraft 1.20.5 on NeoForge 20.5.21-beta, with Neroland Core 1.24.0 or newer.

## [0.3.0] — 2026-11-26

### Added

- Minecraft 1.20.5 on Fabric and 1.20.6 on Fabric, Forge and NeoForge.

### Changed

- Requires Neroland Core 1.23.0 or newer.

## [0.2.0] — 2026-11-22

### Added

- Four NeroPower trophies on its record gates: **Breeder** (silver, `neropower:first_breed`), **Spin-Up** (bronze,
  `neropower:turbine_spinup`), **Full Ring** (gold, `neropower:smes_charged`) and **Glass Tomb** (silver,
  `neropower:first_vitrified`). The catalogue is now 218 trophies (80 bronze, 79 silver, 45 gold, 14 nero).
- Your trophy record now appears in Neroland Core's `/neroland data exportme` (Core 1.20.1): the
  `/nerotrophies export` document without your UUID and without raw claim tokens (`has_claim_token` instead).

### Changed

- Builds against Neroland Core 1.20.1 (was 1.20.0), so Core 1.20.1 or later is required.

### Fixed

- Crash reports no longer go silent when another mod starts Sentry: NeroTrophies now reports through its own
  isolated Sentry client instead of the shared global one. Same opt-out, filtering and scrubbing; no new data.

## [0.1.1] — 2026-11-26

### Added

- **62 trophies on the record gates and stats the sibling mods now open** (each lights up from that mod's next release):
  NeroPower Criticality (nero) and Deep Reserves; NeroSecurity Fortress (nero); NeroRuins Temple Cleared and six ruin
  discoveries; Nerospace Liftoff, Crewed Launch, Rover Driver and Station Builder; NeroFactions Outpost Finder,
  Contractor and seven faction Regalia; NeroCreatures Tamer, Beastmaster and Complete Bestiary; NeroAgriculture Bumper
  Crop, Breadbasket and Worldshaper; NeroArcade High Score and Arcade Legend; NeroColonies First Export, Bustling and
  Boomtown; NeroCompanion Soulbound (nero); NeroDecor Light Show, Wired Up and Master Electrician; NeroEvents Storm
  Survivor and War Victor; a NeroLink category (Linked Up, Second Screen, Remote Operator, Always Connected and the
  hidden Read the Manual); NeroMaps Shared Bearings, Surveyor, Explorer and World Charted (nero); NeroNotes On the
  Charts, Chart Topper (nero), Prolific and Hit Factory; NeroEconomy Self-Made (nero) and Read the Fine Print; and
  NeroQuests Daily Grind, Groundwork Done, Industrialist, Space Racer, Quest Veteran, Quest Master and The Whole Book
  (nero).
- **Ruin Survey** collection: set foot in every family of ruin.

### Changed

- The catalogue is now 214 trophies (bronze 79, silver 77, gold 44, nero 14; 17 hidden) and 21 collections.
- **Nero Standard** now includes the seven new nero trophies.
- Retargeted to the new record gates: Event Horizon (store items in a Singularity Vault), Storm Chaser (every
  world's weather, Europa included), Air Mail (send your first drone), Network Online (a storage network comes
  online), Into the Soundforge (also credited to players already inside), Encrypted (write an encrypted keycard) and
  Arcade Apprentice (NeroArcade's Insert Coin chapter).
- The four boss trophies now say what actually earns them: scan the boss and help bring it down in a summoned fight.

## [0.1.0] — 2026-11-21

### Changed

- Hovering a gauge now shows what it is, how much, and the rate.

- Transitioning to stable versions: the alpha/beta label is dropped from the version number, so this release is **0.1.0** (previously 0.1.0-beta.1). Nothing else changes with the version label.

## [0.1.0-beta.1] — 2026-11-17

First feature release. Requires **Neroland Core 1.20.0** (the release that adds Core's trophy API).

### Added

- **Trophy engine.** NeroTrophies is Neroland Core's trophy provider. Trophies are defined in JSON under
  `data/<namespace>/neroland_trophies/` and collections under `data/<namespace>/neroland_trophy_collections/`;
  any mod or datapack can add more, and other mods can award one directly through Core's `TrophyApi.award`.
  Awards are recorded once, each with a random claim token, and are followed by collection completion (with its
  cabinet trim and optional completion trophy), the optional coin reward, the chat announcement and the toast.
- **Six trigger types:** `advancement`, `nero_event` (player-scoped progression gates, material milestones,
  reputation and currency crossings), `stat`, `item_obtained`, `block_placed` and `dimension_visited`. Ids are
  matched as strings, so trophies for mods that aren't installed cost nothing and are skipped quietly.
- **Retroactive awards:** on login, datapack reload and `/nerotrophies reload`, players are re-checked within a
  per-tick budget, so trophies added later are awarded for work already done (silently, without coins).
- **Four tiers** — bronze, silver, gold and nero — each with its own model, toast, sound and particles.
- **Starter catalogue:** 152 trophies across Neroland Core, vanilla Minecraft and every Neroland mod (bronze 63,
  silver 52, gold 30, nero 7; 16 hidden until earned) and 20 collections, including cross-mod ones. Each lights
  up only when its mod is installed.
- **One trophy item and block** that renders any trophy: a tier base, a miniature of the trophy's icon and a
  nameplate engraved with the earner's gamertag. The item stores only the trophy id and its claim token.
- **Display blocks:** Display Pedestal (slow turntable, comparator output by tier), Trophy Cabinet and Wall
  Cabinet (join side by side, bind to a collection, show ghost outlines for missing trophies and the collection's
  trim), Trophy Plaque (title and earner) and Trophy Spotlight. The pedestal, cabinets and plaque hold **any
  item**, one per slot, kept whole with all its components (only genuine trophies count toward a collection; a
  plain item gives comparator output 1; very large items reach other clients as their plain item). Pedestals and
  cabinets take a colour finish from dyes or Core materials, and from NeroDecor's colour tools when NeroDecor is
  installed.
- **Trophy Book:** a tab per mod, progress bars, tier filters, collections, hidden trophies shown as "???", and
  re-claim. Opens from the item or a keybind.
- **Re-claim:** mints a new token so a lost copy becomes a dull replica (no name, never counted by a cabinet);
  there is only ever one genuine copy. 10-minute cooldown; never pays coins.
- **Award feedback:** award toast for a trophy, a completed collection and a login summary; tier sounds
  (original, with subtitles) and particles.
- **NeroLink:** a `nerotrophies` link module (schema 1) that serves only the asking player's own trophies,
  collections and counts, plus trophy-earned and collection-completed events (push category `nerotrophies`, off by
  default; the message names the trophy only).
- **`/nerotrophies gallery`** (creative, players only): a walkable hall with a bay per mod, a tier row, a genuine
  trophy beside its replica, a cabinet per collection in empty, partial and complete states, every finish and trim,
  and a demo plate for the toast and sound. Gallery copies use a placeholder name, award nothing and count for
  nothing. `/nerotrophies gallery clear` restores the area exactly, even after a restart.
- A "Hall of Fame" NeroQuests chapter, shipped as data (used only when NeroQuests is installed).
- Commands: `/nerotrophies list`, `announce on|off`, `showname on|off`, `export`, `gallery`, `gallery clear`;
  operator `list <player>`, `award`, `revoke`, `reload`; admin `export <player>`.
- Config: `announceTiers`, `reclaimCooldownSeconds`, `retroPlayersPerTick`, `retroChecksPerTick`,
  `retroMillisPerTick`, `pollIntervalTicks`, `rewardsEnabled`, `coinsBronze|Silver|Gold|Nero`.
- Tools: a trophy-data validator, an asset checker and a wiki catalogue generator, all run in CI; generators for
  textures, models, sounds and particles.

### Fixed (pre-release review)

- **Old progress never pays or announces.** Until a player's retroactive pass for the session has finished (after
  login, a datapack reload, a definition change or `/nerotrophies reload`), every trophy a live trigger finds for them
  is recorded as retroactive: no coins, no announcement, no push, counted in the login summary. Previously a
  dimension check or periodic statistics visit inside the 40-tick login delay could award old progress as live.
- **Erase and rejoin cannot farm coins.** A player whose record is erased while online is awarded nothing more that
  session; at their next login the progress the game still holds comes back as retroactive, without coins.
- **Erasure always cleans the quarantine.** The store's backup is refreshed, and any quarantined `.corrupt` copy of a
  damaged store deleted, even when the live store has no record for the player.
- **Large exports work.** `/nerotrophies export` splits the JSON into chunks of at most 32 KiB measured as the text
  travels (UTF-8, NBT's modified UTF-8 and escaped JSON), safely below the 65,535-byte limit of a click-to-copy
  value; multibyte names and very large records no longer break the export.
- **Gold trophies can't be handed over.** *Half a Million* and *Orbital Power* now need the item crafted, not just
  held, and *Void Harvest* is silver. The validator rejects `item_obtained` above silver.
- **Bounded record packets.** The Book's `record` payload stays under 768 KiB and the collection list sent with every
  award under 192 KiB, so a pack at Core's definition limits gets a truncated Book instead of a multi-megabyte packet.
- **Cheaper name sync.** Each player's visible-set pass looks only at the chunks within view instead of every loaded
  display on the server.

### Known limitations

- With `rewardsEnabled` on, a trophy that can be triggered live again (re-entering a dimension, re-crossing a currency
  or reputation value, re-opening an erased player gate) pays again after the player erases their record, because
  erasure removes the record of what was paid.
- `/nerotrophies revoke` does not stick while the player still meets the trophy's trigger: it can be awarded again.
- Creative mode can copy a trophy with its stamp; the copy shows the same earner.
- Trophies for milestones that a mod doesn't report per player yet are not shipped (see "Catalogue scope").
  Threshold events and progression gates that only open for a recorded machine owner are not used.
- Dyeing a pedestal or cabinet works on a plain right-click (vanilla skips sneak-use while an item is held).
- A renamed trophy item loses its custom name when placed.
- The toast's gold and nero sheen always plays; there is no reduced-motion option yet.
- The gallery is capped at 96 blocks long.

### Privacy

- One store (`trophy_state`) holds everything NeroTrophies knows about a player: UUID, earned trophy ids and award
  times, claim tokens, completed collections and trims, which rewards were paid, the last-known gamertag and the
  `announce` / `showname` toggles. Trophy items, blocks, cabinets and chunks hold a trophy id and a token only.
- Erasure through Neroland Core (`/neroland data eraseme` or an operator's erase) removes the whole record and its
  tokens, refreshes the store's backup at once, tells every connected player to forget the name in the same tick and
  fires `TrophyEvents.RecordErased`. Every copy of that player's trophies then shows no name, wherever it is.
- Core's `dataRetentionDays` erases the records of players inactive for longer, through the same eraser.
- `/nerotrophies export` sends your own record to your chat as click-to-copy JSON, never to a file or the log. It now
  also lists coin rewards paid for trophies that were revoked later.
- `/nerotrophies showname off` hides your name on all your trophies and from announcements without erasing anything.
- Logs carry counts and trophy ids only; crash reports carry no personal data and stay opt-out.
- Verified by a server game test on Fabric 26.3 (`:fabric:26.3:runGameTest`): real block-entity, item, player and
  chunk data hold no UUID or name, and after erasure no store file on disk (primary, backup or quarantine) does.

### Catalogue scope

- The catalogue aims for at least six trophies per Neroland mod. A few ship fewer for now: NeroLink 0, NeroQuests 3,
  NeroMaps 4, NeroArcade 5 and NeroNotes 5. More arrive when those mods expose the events.

## [0.0.1-alpha.1]

### Added

- Project scaffold: one entry point per loader (Fabric, NeoForge, Forge) across 27 builds (Minecraft 1.21.1,
  1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1.2, 26.2 and 26.3).
- Hard dependency on Neroland Core 1.20.0 (accepts any Core from 1.20.0 below 2.0).
- The NeroTrophies creative tab (empty for now).
- `config/nerotrophies.properties` with the `telemetryEnabled` opt-out.
- Anonymous, opt-out crash reporting, inert in this build (no reporting project is configured yet).
