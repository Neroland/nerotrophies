#!/usr/bin/env python3
"""Generate NeroTrophies' colony building for NeroColonies: the Hall of Fame (a mod building).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``. NeroTrophies ships one
chain there, levels I to III, with a duty file (NeroColonies 1.15.0 and later: a Curator honours the trophies that the
colony's owner has earned, which raises morale). All of it is data.

- Level I: 11 x 13, a small stepped pyramid with a trophy cup on top: four pedestals, three cabinets, a Record Wall.
- Level II: 15 x 17, one step higher, with more pedestals and a second row of cabinets behind the Record Wall.
- Level III: 21 x 23, four steps and a great cup, with a gallery of pedestals and wall cabinets along the sides.

The display blocks hold whatever players put in them and know no owner. They are placed empty. Never placed: a trophy,
because a trophy is earned.

The rules checked (``check``): only ``nerotrophies:`` blocks from the safe list, Neroland Core's plain cubes,
NeroColonies' planning table and air; every property and value one the block has; NeroColonies' size limits; a full floor;
a south entrance; every floor cell reachable on foot; block light of at least 1 on every roofed standing cell; no floating
block; upgrades never shrink, keep every fitting in its place and have a rising bill; and display names in ``en_us``.

Coordinates are plot cells: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where the
entrance is. Layer 0 is the floor. The plot of the chain is its top level's footprint; a lower level stands centred on X
and flush with the plot's south edge, as NeroColonies places an upgrade. Standard library only.
"""
import json
import math
import os
import sys
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common", "src", "main", "resources")

OWN = "nerotrophies"
MOD = "NeroTrophies"
BUILDING = "hall_of_fame"
DATA = os.path.join(RES, "data", OWN, "nerocolonies")
OUT_DIR = os.path.join(DATA, "blueprints")
LANG = os.path.join(RES, "assets", OWN, "lang", "en_us.json")
BLOCKSTATES = os.path.join(RES, "assets", OWN, "blockstates")
ITEMS = os.path.join(RES, "assets", OWN, "items")

AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
CLEAR_UP_TO = 3                # unset cells up to this layer are air (clears the level below on upgrade)
LEVELS = (1, 2, 3)
MAX_MORALE_BONUS = 10          # NeroColonies' MoraleBonusRules.MAX_BONUS


def ns(s):
    return OWN + ":" + s


def core(s):
    return "nerolandcore:" + s


def colony(s):
    return "nerocolonies:" + s


def rng(a, b):
    return range(min(a, b), max(a, b) + 1)


def block_id(state):
    return state.split("[")[0]


def props_of(state):
    if "[" not in state:
        return {}
    inner = state[state.index("[") + 1:-1]
    return dict(kv.split("=", 1) for kv in inner.split(",") if kv)


def bid_of(level):
    return "%s_%d" % (BUILDING, level)


SIDES = ("north", "east", "south", "west")
# Neroland Core's plain full cubes: no block entity, nothing that moves, spreads or ticks.
ALLOY = core("nero_alloy_block")
STARSTEEL = core("starsteel_block")
FERRO = core("ferronickel_block")
IRIDIUM = core("iridium_block")
GLASS = core("plasma_glass_block")      # a steady block light of 4
CRYSTAL = core("void_crystal_block")    # a steady block light of 6
CORE_BLOCKS = {"nero_alloy_block", "starsteel_block", "plasma_glass_block", "void_crystal_block", "ferronickel_block",
               "iridium_block"}

# --------------------------------------------------------------------------- blocks

PEDESTAL = ns("display_pedestal")
CABINET = ns("trophy_cabinet")
WALL_CABINET = ns("wall_cabinet")
PLAQUE = ns("trophy_plaque")
RECORDS = ns("record_wall")
SEASONS = ns("season_board")
SPOT = ns("trophy_spotlight")
TABLE = colony("planning_table")
FIXTURES = {PEDESTAL, CABINET, WALL_CABINET, PLAQUE, RECORDS, SEASONS, TABLE}

LIGHTS = {CRYSTAL: 6, GLASS: 4, SPOT: 14}
# Floors a light may be set into, and the light itself.
FLOORS = (STARSTEEL, IRIDIUM, FERRO)
FLOOR_LIGHT = GLASS

YESNO = ("true", "false")
# Every NeroTrophies or NeroColonies block the building may place, with the properties it may set and their values.
SAFE = {
    PEDESTAL: {"facing": SIDES, "glow": ("0",)},
    CABINET: {"facing": SIDES, "glow": ("0",), "left": YESNO, "right": YESNO, "trim": ("plate",)},
    WALL_CABINET: {"facing": SIDES, "glow": ("0",), "left": YESNO, "right": YESNO, "trim": ("plate",)},
    PLAQUE: {"facing": SIDES, "glow": ("0",)},
    RECORDS: {"facing": SIDES, "left": YESNO, "right": YESNO, "up": YESNO, "down": YESNO, "sample": ("false",)},
    SEASONS: {"facing": SIDES},
    SPOT: {"facing": ("down",)},
    TABLE: {},
}

# --------------------------------------------------------------------------- the chain

CX = 10                        # the middle column: the door and the cup
SOUTH = 20                     # the front wall of every level; the porch stands before it
# Each level's footprint in plot cells: (x0, z0, x1, z1). Centred on X, flush with the south edge.
FOOTPRINTS = {1: (5, 10, 15, 22), 2: (3, 6, 17, 22), 3: (0, 0, 20, 22)}
HEIGHT = {1: 13, 2: 16, 3: 21}
# The steps of the pyramid, from the ground up: half the width, lowest and highest wall layer.
STEPS = {1: ((5, 1, 4), (3, 5, 6)), 2: ((7, 1, 4), (5, 5, 6), (3, 7, 8)),
         3: ((10, 1, 5), (8, 6, 7), (6, 8, 9), (4, 10, 11))}

NAMES = {1: "Hall of Fame I", 2: "Hall of Fame II", 3: "Hall of Fame III"}
STAGE = {1: "settled", 2: "growing", 3: "thriving"}
CATEGORY = "landmark"
PRIORITY = 78
ROLES = ()
CAPACITY = {"housing": 0, "storage": 0, "jobs": 0}
MORALE_BONUS = {}
DUTY = {"kind": "trophies"}
EXTRA_FILES = {}


class B:
    """A voxel grid of one level, set in plot coordinates. Unset cells at or below CLEAR_UP_TO are air."""

    def __init__(self, level):
        self.level = level
        self.x0, self.z0, self.x1, self.z1 = FOOTPRINTS[level]
        self.w = self.x1 - self.x0 + 1
        self.d = self.z1 - self.z0 + 1
        self.h = HEIGHT[level]
        self.c = {}

    def set(self, px, y, pz, s):
        x, z = px - self.x0, pz - self.z0
        if not (0 <= x < self.w and 0 <= z < self.d and 0 <= y < self.h):
            raise SystemExit("%s: plot cell (%d,%d,%d) outside %dx%dx%d"
                             % (bid_of(self.level), px, y, pz, self.w, self.h, self.d))
        self.c[(x, y, z)] = s

    def get(self, px, y, pz):
        return self.c.get((px - self.x0, y, pz - self.z0), AIR)

    def box(self, x0, x1, y0, y1, z0, z1, s):
        """Fills a box; ``s`` is a state, or a function of (x, y, z) that may answer None to leave the cell."""
        for x in rng(x0, x1):
            for y in rng(y0, y1):
                for z in rng(z0, z1):
                    v = s(x, y, z) if callable(s) else s
                    if v is not None:
                        self.set(x, y, z, v)

    def walls(self, x0, x1, y0, y1, z0, z1, s):
        """The four walls of a room, in the same terms as :meth:`box`."""
        def edge(x, y, z):
            if x in (x0, x1) or z in (z0, z1):
                return s(x, y, z) if callable(s) else s
            return None
        self.box(x0, x1, y0, y1, z0, z1, edge)


def pyramid(b, level):
    """The stepped shell: each step a wall with a flat ledge on top, a cream edge and a lamp on every corner."""
    steps = STEPS[level]
    cz = SOUTH - steps[0][0]
    for i, (half, low, high) in enumerate(steps):
        inner = steps[i + 1][0] if i + 1 < len(steps) else -1
        for dx in rng(-half, half):
            for dz in rng(-half, half):
                ring = max(abs(dx), abs(dz))
                x, z = CX + dx, cz + dz
                if ring == half:
                    along = min(abs(dx), abs(dz))
                    for y in rng(low, high):
                        b.set(x, y, z, wall_block(i, half, along, y))
                if ring > inner:
                    b.set(x, high + 1, z, FERRO if ring == half else GLASS if inner < 0 and ring == 1 else STARSTEEL)
        for dx in (-half, half):
            for dz in (-half, half):
                b.set(CX + dx, high + 2, cz + dz, CRYSTAL)


def wall_block(step, half, along, y):
    """The block of a wall cell ``along`` blocks off the middle of its side."""
    if along == half:
        return FERRO
    if step:
        return GLASS if along <= half - 2 else IRIDIUM
    if y == 1:
        return FERRO
    return GLASS if along % 4 in (2, 3) and y in (2, 3) and along < half - 1 else IRIDIUM


def cup(b, level, y):
    """The trophy cup on top: a foot, a stem, a bowl with two handles and a light inside."""
    cz = SOUTH - STEPS[level][0][0]
    wide = 2 if level == 3 else 1
    b.box(CX - wide, CX + wide, y, y, cz - wide, cz + wide, ALLOY)
    if level == 3:
        y += 1
        b.box(CX - 1, CX + 1, y, y, cz - 1, cz + 1, FERRO)
    stem = y + (2 if level == 3 else 1)
    b.box(CX, CX, y + 1, stem, cz, cz, FERRO)
    low = stem + 1
    b.box(CX - 1, CX + 1, low, low, cz - 1, cz + 1, FERRO)
    deep = {1: 1, 2: 3, 3: 3}[level]
    top = low + deep
    for dx in rng(-wide, wide):
        for dz in rng(-wide, wide):
            rim = max(abs(dx), abs(dz)) == wide
            corner = abs(dx) == wide and abs(dz) == wide and level == 3
            for yy in rng(low + 1, top):
                if not corner and (rim or yy < top):
                    b.set(CX + dx, yy, cz + dz, FERRO if rim else CRYSTAL)
    b.set(CX, low + (deep + 1) // 2, cz + wide, CRYSTAL)   # the gem on its front
    for side in (-1, 1):
        for yy in {low + 1, top}:
            b.set(CX + side * (wide + 1), yy, cz, FERRO)
        if level > 1:
            b.box(CX + side * (wide + 2), CX + side * (wide + 2), low + 1, top, cz, cz, FERRO)


def porch(b, level):
    """Two pylons and a lintel before the door, with the door behind them."""
    tall = {1: 4, 2: 5, 3: 6}[level]
    for side in (-1, 1):
        xs = sorted((CX + side * 2, CX + side * 3))
        b.box(xs[0], xs[1], 1, tall, SOUTH + 1, SOUTH + 2, lambda x, y, z: FERRO if y in (1, tall) else STARSTEEL)
        b.set(CX + side * 2, tall - 1, SOUTH + 2, CRYSTAL)
        b.set(CX + side * 3, tall + 1, SOUTH + 2, CRYSTAL)
    b.box(CX - 1, CX + 1, tall, tall, SOUTH + 1, SOUTH + 2, FERRO)
    b.box(CX - 1, CX + 1, tall + 1, tall + 1, SOUTH + 1, SOUTH + 2, STARSTEEL)
    b.box(CX - 1, CX + 1, 1, tall - 1 if level < 2 else 4, SOUTH, SOUTH, AIR)
    b.set(CX, tall - 1, SOUTH + 1, SPOT + "[facing=down]")
    if level == 1:
        b.box(CX - 1, CX + 1, 4, 4, SOUTH, SOUTH, GLASS)


def pedestals(level):
    """Where the pedestals of a level stand, and the way they look."""
    out = [(CX - 4, 13, "east"), (CX - 4, 17, "east"), (CX + 4, 13, "west"), (CX + 4, 17, "west")]
    if level > 1:
        out += [(CX - 4, 9, "east"), (CX + 4, 9, "west")]
    if level > 2:
        out += [(x, z, way) for x, way in ((1, "east"), (19, "west")) for z in (4, 8, 12, 16)]
        out += [(CX - 4, 2, "south"), (CX, 2, "south"), (CX + 4, 2, "south")]
    return out


def joined(block, i, last, facing, flip):
    """A cabinet ``i`` of a row ``0..last``; ``flip`` when its left neighbour has the higher number."""
    lo, hi = i > 0, i < last
    left, right = (hi, lo) if flip else (lo, hi)
    word = ("false", "true")
    return "%s[facing=%s,glow=0,left=%s,right=%s,trim=plate]" % (block, facing, word[left], word[right])


def screen(b, level):
    """The wall in the middle: cabinets and the Record Wall on its front, the Season Board and more cabinets behind."""
    word = ("false", "true")
    top = {1: 4, 2: 5, 3: 6}[level]
    b.box(CX - 2, CX + 2, 1, top, 11, 11, lambda x, y, z: FERRO if abs(x - CX) == 2 or y == top else STARSTEEL)
    if level > 1:
        b.set(CX - 2, top + 1, 11, CRYSTAL)
        b.set(CX + 2, top + 1, 11, CRYSTAL)
    for i in rng(0, 2):
        x = CX - 1 + i
        b.set(x, 1, 12, joined(CABINET, i, 2, "south", True))
        for y in (2, 3):
            b.set(x, y, 12, "%s[down=%s,facing=south,left=%s,right=%s,sample=false,up=%s]"
                  % (RECORDS, word[y == 3], word[i > 0], word[i < 2], word[y == 2]))
        if level > 1:
            b.set(x, 1, 10, joined(CABINET, i, 2, "north", False))
    b.set(CX - 3, 2, 11, PLAQUE + "[facing=west,glow=0]")
    b.set(CX + 3, 2, 11, PLAQUE + "[facing=east,glow=0]")
    if level > 1:
        b.set(CX, 3, 10, SEASONS + "[facing=north]")


def spot(b, x, z):
    """A spotlight under the ceiling above a cell."""
    for y in rng(2, b.h - 1):
        if b.get(x, y + 1, z) != AIR:
            b.set(x, y, z, SPOT + "[facing=down]")
            return


def design(level):
    """One level of the hall, in plot coordinates."""
    b = B(level)
    b.h = HEIGHT[level]
    x0, z0, x1, z1 = FOOTPRINTS[level]
    half = STEPS[level][0][0]
    inlay = {1: half - 2, 2: half - 2, 3: half - 4}[level]
    for x in rng(x0, x1):
        for z in rng(z0, z1):
            b.set(x, 0, z, ALLOY if abs(x - CX) == 2 and z > 12 else STARSTEEL if abs(x - CX) < 2 and z > 12
                  or max(abs(x - CX), abs(z - SOUTH + half)) == inlay else FERRO)
    pyramid(b, level)
    cup(b, level, STEPS[level][-1][2] + 2)
    porch(b, level)
    if level > 1:                                          # columns under the corners of a step
        step, low = STEPS[level][level - 1][:2]
        for x in (CX - step, CX + step):
            for z in (SOUTH - half - step, SOUTH - half + step):
                b.box(x, x, 1, low - 1, z, z, lambda x, y, z: FERRO if y in (1, low - 1) else CRYSTAL if y == 3
                      else IRIDIUM)
    for x, z, way in pedestals(level):
        spot(b, x, z)
        b.set(x, 1, z, PEDESTAL + "[facing=%s,glow=0]" % way)
    screen(b, level)
    spot(b, CX, 14)
    b.set(CX + 3, 1, 19, TABLE)
    if level == 3:
        for z in (6, 10, 14):                              # cabinets on the side walls, two by two
            for i in (0, 1):
                b.set(1, 2, z + i, joined(WALL_CABINET, i, 1, "east", False))
                b.set(19, 2, z + i, joined(WALL_CABINET, i, 1, "west", True))
        for x in (CX - 2, CX + 2):                         # benches at the back
            b.box(x, x, 1, 1, 5, 7, FERRO)
        for x in (2, 5, 15, 18):                           # lamps along the square in front
            b.box(x, x, 1, 1, 22, 22, FERRO)
            b.set(x, 2, 22, CRYSTAL)
    return b


def check_data():
    """The pedestals keep their place and only ever get more."""
    bad = []
    for level in (1, 2):
        if not set(pedestals(level)) < set(pedestals(level + 1)):
            bad.append("pedestals: level %d does not add to level %d" % (level + 1, level))
    return bad


# --------------------------------------------------------------------------- materials

def materials_for(states, lower_states):
    """The bill. Fittings are priced for what this level adds over the level below, one item each. Lights and glass one for
    one; bulk building blocks at 45 % (rounded up), as NeroColonies prices its own. Largest first."""
    def tally(cells):
        out = {}
        for s in cells:
            bid = block_id(s)
            if bid == AIR:
                continue
            out[bid] = out.get(bid, 0) + 1
        return out
    counts = tally(states)
    before = tally(lower_states)
    out = []
    for bid, n in counts.items():
        if bid in FIXTURES:
            cnt = n - before.get(bid, 0)
        elif bid in LIGHTS:
            cnt = n
        else:
            cnt = max(1, int(math.ceil(n * 0.45)))
        if cnt > 0:
            out.append((bid, cnt))
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def cells(b):
    grid = dict(b.c)
    for x in range(b.w):
        for z in range(b.d):
            for y in range(1, CLEAR_UP_TO + 1):
                grid.setdefault((x, y, z), AIR)
    return grid


def to_doc(level, b, lower_states):
    W, D = b.w, b.d
    grid = cells(b)
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(b.h):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.%s.%s" % (OWN, bid_of(level)), "category": CATEGORY, "stage": STAGE[level],
           "priority": PRIORITY + level, "max": 1, "level": level}
    if level < 3:
        doc["upgrade_to"] = "%s:%s" % (OWN, bid_of(level + 1))
    doc["unlocks"] = []
    doc["roles"] = list(ROLES)
    doc["capacity"] = dict(CAPACITY)
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(grid.values(), lower_states)
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  %s: [' % json.dumps(k))
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


def listed(key, rows):
    """A list with one short line for each entry."""
    lines = ['  %s: [' % json.dumps(key)]
    for i, row in enumerate(rows):
        lines.append("    %s%s" % (json.dumps(row), "," if i < len(rows) - 1 else ""))
    lines.append("  ]")
    return "\n".join(lines)


def duty_text():
    """The job the building gives (NeroColonies 1.15.0 and later)."""
    parts = [listed("buildings", ["%s:%s" % (OWN, bid_of(level)) for level in LEVELS]),
             '  "kind": %s' % json.dumps(DUTY["kind"])]
    for key, value in DUTY.items():
        if key == "kind":
            continue
        parts.append(listed(key, value) if isinstance(value, list) else "  %s: %s" % (json.dumps(key), json.dumps(value)))
    return "{\n" + ",\n".join(parts) + "\n}\n"


def morale_text():
    rows = [{"building": "%s:%s" % (OWN, bid_of(level)), "bonus": MORALE_BONUS[level]} for level in LEVELS]
    return "{\n" + listed("buildings", rows) + "\n}\n"


def data_files():
    """Every data file beside the blueprints: path under the mod's NeroColonies folder, then its text."""
    out = {os.path.join(DATA, "duties", BUILDING + ".json"): duty_text()}
    if MORALE_BONUS:
        out[os.path.join(DATA, "morale", BUILDING + ".json")] = morale_text()
    out.update(EXTRA_FILES)
    return out


# --------------------------------------------------------------------------- checks

ALLOWED_NS = (OWN, "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
STAGES = ("settled", "growing", "thriving")
STEP = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def dims(doc):
    L = doc["layers"]
    return len(L[0][0]), len(L[0]), len(L)


def passable(s):
    return s is None or block_id(s) in MOD_AIR


def stand_fn(g, W, D):
    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1:
            return False
        if not passable(g.get((x, y, z))) or not passable(g.get((x, y + 1, z))):
            return False
        below = g.get((x, y - 1, z))
        return below is not None and block_id(below) not in MOD_AIR
    return stand


def standing_cells(doc, g):
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    return [(x, y, z) for x in range(W) for z in range(D) for y in range(1, Hh) if stand(x, y, z)]


def walk(doc):
    """Cells a walker reaches from the south edge, stepping up or down one block. Every block is in the way."""
    g = grid_of(doc)
    W, D, _ = dims(doc)
    stand = stand_fn(g, W, D)
    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in seen:
                    continue
                if dy == 1 and not passable(g.get((x, y + 2, z))):
                    continue
                if stand(*n):
                    seen.add(n)
                    q.append(n)
    return seen, g


def light_at(lights, x, y, z):
    """Block light at a cell: the brightest light less its Manhattan distance (occlusion ignored; walls
    are thin)."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def lights_of(g):
    return [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]


def dark_cells(doc, g):
    """Every roofed cell a mob could stand on, reachable or not, whose feet get no block light."""
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    lights = lights_of(g)
    out = []
    for x in range(W):
        for z in range(D):
            for y in range(1, Hh - 1):
                if not stand(x, y, z):
                    continue
                roofed = any(g.get((x, yy, z)) is not None and block_id(g[(x, yy, z)]) not in MOD_AIR
                             for yy in range(y + 2, Hh))
                if roofed and light_at(lights, x, y, z) < 1:
                    out.append((x, y, z))
    return out


def light_up(level, b, lower_states):
    """Sets lights into the floor until no roofed standing cell is dark, each time under the open cell nearest the
    darkest one (never under a fitting)."""
    for _ in range(200):
        doc = to_doc(level, b, lower_states)
        g = grid_of(doc)
        dark = dark_cells(doc, g)
        if not dark:
            return doc
        lights = lights_of(g)
        x, y, z = min(dark, key=lambda c: (light_at(lights, *c), c))
        spots = [(abs(fx - x) + abs(fz - z), fx, fz) for fx in range(1, b.w - 1) for fz in range(1, b.d - 1)
                 if b.c.get((fx, 1, fz), AIR) == AIR and b.c.get((fx, 0, fz)) in FLOORS]
        if not spots:
            break
        _, fx, fz = min(spots)
        b.c[(fx, 0, fz)] = FLOOR_LIGHT
    raise SystemExit("%s: could not light every roofed cell" % bid_of(level))


def item_known(item):
    nsp, name = item.split(":", 1)
    if nsp == OWN:
        return os.path.exists(os.path.join(ITEMS, name + ".json"))
    return nsp == "nerolandcore" and name in CORE_BLOCKS or nsp == "nerocolonies" and item in SAFE


def check(bid, doc, lang, all_docs):
    problems = []
    pal = doc["palette"]
    W, D, Hh = dims(doc)
    if doc.get("stage") not in STAGES:
        problems.append("stage %r (settled, growing or thriving; never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if doc.get("roles") != list(ROLES):
        problems.append("roles %r, not %r" % (doc.get("roles"), ROLES))
    if W > MAX_W or D > MAX_W or Hh > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, Hh, MAX_W, MAX_W, MAX_H))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        if b in MOD_AIR:
            continue
        nsp, name = b.split(":", 1)
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp == OWN:
            if not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                    and os.path.exists(os.path.join(ITEMS, name + ".json"))):
                problems.append("unknown %s block or block without an item: %s" % (MOD, b))
            elif b not in SAFE:
                problems.append("%s block %s is not safe for a colony to place" % (MOD, b))
            else:
                for p, v in props_of(s).items():
                    if p not in SAFE[b]:
                        problems.append("%s has no property %s" % (b, p))
                    elif v not in SAFE[b][p]:
                        problems.append("%s: %s=%s is not a value" % (b, p, v))
        elif nsp == "nerolandcore" and name not in CORE_BLOCKS:
            problems.append("unchecked Neroland Core block %s" % b)
        elif nsp == "nerocolonies" and b not in SAFE:
            problems.append("unchecked NeroColonies block %s" % b)
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
        elif not item_known(m["item"]):
            problems.append("unknown material %s" % m["item"])
        if m.get("count", 0) <= 0:
            problems.append("material %s with no count" % m["item"])
    if not any(m["item"].startswith(OWN + ":") for m in doc.get("materials", [])):
        problems.append("no %s material on the bill" % MOD)
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith(OWN + ":"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td, _ = dims(target)
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    dark = dark_cells(doc, g)
    if dark:
        problems.append("%d roofed standing cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    seen, g = walk(doc)
    if not seen:
        problems.append("no south (+Z) entrance")
    cut_off = [c for c in standing_cells(doc, g) if c[1] == 1 and c not in seen]
    if cut_off:
        problems.append("%d floor cells cannot be reached on foot, e.g. %d,%d,%d" % ((len(cut_off),) + cut_off[0]))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    return problems


def fittings(doc):
    return sum(1 for s in grid_of(doc).values() if block_id(s) in FIXTURES)


def fitting_cells(level, doc):
    """Every fitting of a level, in plot cells."""
    x0, z0 = FOOTPRINTS[level][:2]
    return {(x + x0, y, z + z0): s for (x, y, z), s in grid_of(doc).items() if block_id(s) in FIXTURES}


def check_chain(docs):
    """The top level fills the plot; each level keeps every fitting of the one below in its place (an upgrade never
    replaces a block entity) and has a higher bill."""
    problems = []
    for level in LEVELS[1:]:
        doc, below = docs[bid_of(level)], docs[bid_of(level - 1)]
        here = fitting_cells(level, doc)
        for cell, state in fitting_cells(level - 1, below).items():
            if here.get(cell) != state:
                problems.append("%s: %s at plot cell %r moved or changed" % (bid_of(level), block_id(state), cell))
        if sum(m["count"] for m in doc["materials"]) <= sum(m["count"] for m in below["materials"]):
            problems.append("%s: the bill does not rise" % bid_of(level))
        a, b = FOOTPRINTS[level - 1], FOOTPRINTS[level]
        if a[3] != b[3] or a[0] + a[2] != b[0] + b[2]:
            problems.append("%s: not centred on the level below and flush with its south edge" % bid_of(level))
    return problems


def check_morale():
    if not MORALE_BONUS:
        return []
    bonuses = [MORALE_BONUS[level] for level in LEVELS]
    if any(not 1 <= v <= MAX_MORALE_BONUS for v in bonuses) or any(b <= a for a, b in zip(bonuses, bonuses[1:])):
        return ["morale: bonuses %r must rise per level, 1 to %d" % (bonuses, MAX_MORALE_BONUS)]
    return []


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def summary(docs):
    print("%-20s %-8s %-9s %-8s %5s %s" % ("id", "cat", "stage", "WxDxH", "bill", "fittings"))
    for bid in sorted(docs):
        d = docs[bid]
        W, D, Hh = dims(d)
        print("%-20s %-8s %-9s %-8s %5d %d" % (
            bid, d["category"], d["stage"], "%dx%dx%d" % (W, D, Hh), sum(x["count"] for x in d["materials"]),
            fittings(d)))


def build():
    docs = {}
    lower_states = []
    for level in LEVELS:
        doc = light_up(level, design(level), lower_states)
        docs[bid_of(level)] = doc
        lower_states = list(grid_of(doc).values())
    return docs


def main(argv):
    check_only = "--check" in argv
    docs = build()
    texts = {os.path.join(OUT_DIR, bid + ".json"): dumps(doc) for bid, doc in docs.items()}
    extra = data_files()
    drift = 0
    if check_only:
        for path, text in sorted(list(texts.items()) + list(extra.items())):
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT %s" % os.path.relpath(path, ROOT))
                drift += 1
        if os.path.isdir(OUT_DIR):
            for f in sorted(os.listdir(OUT_DIR)):
                if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                    print("DRIFT %s (no longer generated)" % os.path.relpath(os.path.join(OUT_DIR, f), ROOT))
                    drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        for path in extra:
            os.makedirs(os.path.dirname(path), exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                os.remove(os.path.join(OUT_DIR, f))
        for path, text in list(texts.items()) + list(extra.items()):
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        print("wrote %d blueprints and %d data files" % (len(docs), len(extra)))
    for path in list(texts) + list(extra):
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                json.load(f)
    lang = load_lang()
    names = {"blueprint.%s.%s" % (OWN, bid_of(level)): NAMES[level] for level in LEVELS}
    missing = 0
    for k, v in sorted(names.items()):
        if lang.get(k) != v:
            print("LANG en_us needs %s: %s"
                  % (json.dumps(k), json.dumps(v)))
            missing += 1
    summary(docs)
    failed = drift + missing
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chain(docs) + check_morale() + check_data():
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(docs), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
