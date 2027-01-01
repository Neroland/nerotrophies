# NeroTrophies

NeroTrophies is the cross-mod achievement layer of the Neroland mod family. It listens for milestones from every Nero
mod, awards **trophies** defined in JSON, and gives you trophy blocks, pedestals and cabinets so your base becomes a
record of what you have done across the whole family. Every genuine trophy carries the name of the player who earned
it.

## Requirements

- Minecraft 26.4.1, 26.4 and 26.3 (also built for 26.2, 26.1.2, 1.21.11, 1.21.10, 1.21.8, 1.21.5, 1.21.4 and 1.21.1)
- NeoForge, Forge or Fabric (Fabric also needs Fabric API)
- Minecraft 1.20 through 1.20.6 on Fabric, 1.20 through 1.20.4 and 1.20.6 on Forge, and 1.20.2 through 1.20.6 on NeoForge, then 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 and 26.4.1 on all three loaders. Minecraft 1.20.5 on NeoForge requires loader 20.5.21-beta. NeoForge 1.20.1 uses the Forge 1.20.1 jar.
- **Neroland Core 1.42.0 or newer** (below 2.0). Core is the only required mod.
- Optional: any other Nero mod, whose trophies light up when it is installed, and the NeroLink bridge mod for the
  companion app

Trophies never gate gameplay. They are a record and a cosmetic: nothing in any mod needs a trophy.

## Pages

**Playing**

- [Getting Started](Getting-Started)
- [Trophy Book](Trophy-Book): your record, claiming and re-claiming, your privacy switches
- [Tiers](Tiers): bronze, silver, gold and nero
- [Display Blocks](Display-Blocks): the trophy, pedestal, cabinets, plaque and spotlight
- [Collections](Collections): sets of trophies that unlock cabinet trims
- [Trophy Seasons](Trophy-Seasons): weekly challenges, medals, crews and the Hall of Records
- [Colony Hall of Fame](Colony-Hall-of-Fame): a building for NeroColonies where your trophies raise morale
- [Demo World](Demo-World): walk through a ready-made trophy hall

**The catalogue**

- [Core and Vanilla](Catalogue-Core-and-Vanilla)
- [Space and Tech](Catalogue-Space-and-Tech): Nerospace, Nerotech, NeroPower, NeroLogistics
- [Society](Catalogue-Society): NeroEconomy, NeroFactions, NeroColonies, NeroSecurity, NeroEvents, NeroQuests
- [Life and World](Catalogue-Life-and-World): NeroCreatures, NeroAgriculture, NeroCompanion, NeroRuins
- [Play and Craft](Catalogue-Play-and-Craft): NeroDecor, NeroNotes, NeroArcade, NeroMaps, NeroLink

**Running a server**

- [Commands](Commands)
- [Config](Config)
- [Link Module](Link-Module): what the companion app can read
- [Privacy](Privacy)

**Making a pack or a mod**

- [Adding Trophies](Adding-Trophies): the JSON format, and awarding trophies from your own mod
- [Adding Challenges](Adding-Challenges): challenges and fastest times for Trophy Seasons

## Privacy in one paragraph

NeroTrophies keeps one record per player who has earned a trophy: trophy ids, award times, claim tokens, completed
collections, the last-known gamertag and three switches. While you take part in a Trophy Season it also holds your counts, which are
deleted when the season ends. Trophy items and blocks never hold a name or a UUID. Your
gamertag shows on your trophies to players who can see them; `/nerotrophies showname off` hides it everywhere at once.
`/nerotrophies export` shows your data, and Neroland Core's `/neroland data eraseme` removes it, after which every
trophy you earned shows no name. The full text is on [Privacy](Privacy) and in the mod's `PRIVACY.md`.

## Crash reports

NeroTrophies can send anonymous, NeroTrophies-only crash reports. They carry no IP, name, UUID, position or world
data. Set `telemetryEnabled=false` in `config/nerotrophies.properties` to opt out (takes effect on restart).
