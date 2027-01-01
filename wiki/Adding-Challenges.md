# Adding Challenges

The challenges of a [Trophy Season](Trophy-Seasons) are JSON files in a data pack or a mod. A running season keeps the
challenges it started with, so a changed file counts from the next season on.

## A challenge

`data/<namespace>/neroland_seasons/challenges/<path>.json`

```json
{
  "icon": "minecraft:leather_boots",
  "stat_type": "minecraft:custom",
  "stats": ["minecraft:walk_one_cm", "minecraft:sprint_one_cm"],
  "per": 100,
  "steps": [3000, 15000, 50000],
  "daily": 10000
}
```

| Field | Needed | What it is |
|-------|--------|------------|
| `icon` | yes | An item id |
| `steps` | yes | Three rising numbers: how much each step needs |
| `deed` | one of the two | The id of a deed a mod reports (below) |
| `stat_type` and `stats` | one of the two | A vanilla statistic type and up to 64 of its entries, added up |
| `per` | no | How much of what is counted makes one. 100 turns a distance in centimetres into blocks |
| `daily` | no | The most that counts in one day (UTC). 0, the default, means no limit |
| `requires_mods` | no | Mod ids that must be installed, or the challenge is never drawn |
| `title` | no | A lang key. The default is `season.<namespace>.<path>` |

Pick steps that a player reaches in an evening, in a week and in a season. Set `daily` where somebody could do the
whole challenge at a farm in an hour.

To take a shipped challenge out, name it or its mod in `seasonExclude` (see [Config](Config)).

## A fastest time

`data/<namespace>/neroland_seasons/times/<path>.json` adds a row to the Hall of Records: the shortest time reported
with one deed.

```json
{
  "icon": "minecraft:clock",
  "requires_mods": ["mymod"],
  "deed": "mymod:dungeon_cleared"
}
```

The default title key is `season.<namespace>.time.<path>`.

## Reporting deeds from a mod

A deed is something a player did, reported every time it happens. It goes through Neroland Core, so your mod does not
need NeroTrophies:

```java
Deeds.report(player, Identifier.fromNamespaceAndPath("mymod", "dungeon_cleared"), 1);
Deeds.reportTimed(player, Identifier.fromNamespaceAndPath("mymod", "dungeon_cleared"), 1, ticks);
```

- Report on the server thread, for the player who really did it. Never guess by who stands nearest.
- Do not report things an operator handed out, or anything in a display or demo.
- Never rename a deed's id: data packs use it.
- Core stores nothing. NeroTrophies counts a deed only for players who joined the season, and ignores creative and spectator mode.
