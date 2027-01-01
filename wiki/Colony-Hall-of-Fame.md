# Colony Hall of Fame

The **Hall of Fame** is a building for [NeroColonies](https://www.curseforge.com/minecraft/mc-mods/nerocolonies). Its
Curator honours the trophies you have earned, and that makes your colony happier. It needs NeroColonies 1.15.0 or
later. Without NeroColonies nothing changes: the building is only data, and NeroTrophies gets no new block or item
from it.

![The three levels of the Hall of Fame](https://raw.githubusercontent.com/Neroland/nerotrophies/main/art/colony/nerotrophies_hall_of_fame.png)

## The building

| Level | Size (W x D x H) | Colony stage | What is new |
| --- | --- | --- | --- |
| Hall of Fame I | 11 x 13 x 13 | Settled | Four Display Pedestals, three Trophy Cabinets and a Record Wall |
| Hall of Fame II | 15 x 17 x 16 | Growing | Six pedestals, three more cabinets and a Season Board |
| Hall of Fame III | 21 x 23 x 21 | Thriving | Seventeen pedestals, and Wall Cabinets along both sides |

![Inside the Hall of Fame](https://raw.githubusercontent.com/Neroland/nerotrophies/main/art/colony/nerotrophies_hall_of_fame_inside.png)

The colony builds it when everything on the bill is in storage: Neroland Core's metals and glass, and the display
blocks, which you craft. A colony can have one Hall of Fame.

## Honouring trophies

The Curator counts the trophies that the **colony's owner** has earned. Each one adds a little morale, up to 3 points
from 20 trophies on. The count is made again every 5 minutes.

Right-click the Curator to see your own trophies, if you own the colony. Nobody else is shown them.

The owner can switch the job off with `/nerocolonies jobs switch trophies off`.

## Good to know

- The hall comes empty. Put your trophies on the pedestals and in the cabinets yourself, like in any trophy room.
  Displaying them is not needed for the morale.
- The [display blocks](Display-Blocks) know no owner, so whoever may use blocks in your colony can take a trophy out
  again.
- The Record Wall and the Season Board work like any others, see [Trophy Seasons](Trophy-Seasons).
- NeroTrophies stores nothing for the building.

## For pack makers

The files are in `data/nerotrophies/nerocolonies/blueprints/` and
`data/nerotrophies/nerocolonies/duties/hall_of_fame.json`. A data pack can replace any of them, for example to change
how much morale the trophies give.
