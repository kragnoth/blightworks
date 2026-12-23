"""Builds the Ponder structure files in src/main/resources/assets/blightworks/ponder/.

Run from the repo root:  python3 tools/gen_ponder_schematics.py   (needs: pip install nbtlib)
Layer y=0 is Create's usual white concrete / snow block checkerboard base plate.
"""
import os
import nbtlib
from nbtlib import Compound, List, Int, String

OUT = "src/main/resources/assets/blightworks/ponder"
DATA_VERSION = 3955  # 1.21.1

SHAFT_Y = ("create:shaft", {"axis": "y", "waterlogged": "false"})
SHAFT_Z = ("create:shaft", {"axis": "z", "waterlogged": "false"})


def gear(axis="x"):
    return ("blightworks:low_gear", {"axis": axis, "link_neg": "false", "link_pos": "false"})


def low_shaft(axis="z", neg=False, pos=False):
    return ("blightworks:low_shaft", {"axis": axis, "link_neg": str(neg).lower(), "link_pos": str(pos).lower()})


def belt(facing="east"):
    return ("blightworks:low_belt", {"facing": facing})


def grinder(support="down"):
    return ("blightworks:grinder_head", {"axis": "z", "support": support})


def build(path, size, blocks):
    sx, sy, sz = size
    world = {}
    for x in range(sx):
        for z in range(sz):
            world[(x, 0, z)] = ("minecraft:white_concrete", {}) if (x + z) % 2 == 0 else ("minecraft:snow_block", {})
    world.update(blocks)
    palette, index, out = [], {}, []
    for pos in sorted(world, key=lambda p: (p[1], p[2], p[0])):
        name, props = world[pos]
        key = (name, tuple(sorted(props.items())))
        if key not in index:
            index[key] = len(palette)
            entry = Compound({"Name": String(name)})
            if props:
                entry["Properties"] = Compound({k: String(v) for k, v in props.items()})
            palette.append(entry)
        out.append(Compound({"pos": List[Int]([Int(c) for c in pos]), "state": Int(index[key])}))
    root = Compound({
        "DataVersion": Int(DATA_VERSION),
        "size": List[Int]([Int(c) for c in size]),
        "palette": List[Compound](palette),
        "blocks": List[Compound](out),
        "entities": List[Compound]([]),
    })
    full = os.path.join(OUT, path + ".nbt")
    os.makedirs(os.path.dirname(full), exist_ok=True)
    nbtlib.File(root).save(full, gzipped=True)
    print("wrote", full, len(out), "blocks")


# 1) building and powering a belt; direct pair at the back
build("low_belt/connect", (5, 2, 5), {
    (4, 0, 2): SHAFT_Y,
    (4, 1, 2): gear("x"),
    (1, 1, 2): belt(), (2, 1, 2): belt(), (3, 1, 2): belt(),
    (0, 1, 2): low_shaft("z"),
    (1, 1, 0): low_shaft("z", pos=True),
    (2, 1, 0): low_shaft("z", neg=True),
})

# 2) lengthening with the connector, shortening with the wrench (x=4 starts empty)
build("low_belt/modify", (5, 2, 5), {
    (0, 0, 2): SHAFT_Y,
    (0, 1, 2): gear("x"),
    (1, 1, 2): belt(), (2, 1, 2): belt(),
    (3, 1, 2): low_shaft("z"),
})

# 3) grinder at the end of a belt (y=2 above the head stays free for the funnel)
build("grinder_head/grinding", (5, 3, 5), {
    (4, 0, 2): SHAFT_Y,
    (4, 1, 2): gear("x"),
    (2, 1, 2): belt(), (3, 1, 2): belt(),
    (1, 1, 2): low_shaft("z"),
    (0, 1, 2): grinder(),
    (0, 1, 3): SHAFT_Z, (0, 1, 4): SHAFT_Z,
})

# 4) two heads on the arm of a bearing; the barrel on top shows up later
PLANKS = ("minecraft:oak_planks", {})
build("grinder_head/contraption", (7, 4, 7), {
    (3, 0, 3): SHAFT_Y,
    (3, 1, 3): ("create:mechanical_bearing", {"facing": "up"}),
    (2, 2, 3): PLANKS, (3, 2, 3): PLANKS, (4, 2, 3): PLANKS,
    (1, 2, 3): grinder("east"), (5, 2, 3): grinder("west"),
    (3, 3, 3): ("minecraft:barrel", {"facing": "up", "open": "false"}),
})
