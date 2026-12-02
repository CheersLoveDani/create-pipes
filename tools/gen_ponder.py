#!/usr/bin/env python3
"""Writes the schematics the Ponder scenes play in.

    python tools/gen_ponder.py

Each scene in ponder/PipeScenes.java names one of these files. They are small enough to describe
here block by block, which keeps them readable and reviewable.
"""
import gzip
import struct
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/createpipes/ponder"
DATA_VERSION = 3955  # Minecraft 1.21.1

TAG_END, TAG_INT, TAG_STRING, TAG_LIST, TAG_COMPOUND = 0, 3, 8, 9, 10


def name(text):
    raw = text.encode("utf-8")
    return struct.pack(">H", len(raw)) + raw


def tag_int(key, value):
    return bytes([TAG_INT]) + name(key) + struct.pack(">i", value)


def tag_string(key, value):
    return bytes([TAG_STRING]) + name(key) + name(value)


def tag_list(key, element_type, payloads):
    return bytes([TAG_LIST]) + name(key) + bytes([element_type]) + struct.pack(">i", len(payloads)) + b"".join(payloads)


def compound(key, body):
    return bytes([TAG_COMPOUND]) + name(key) + body + bytes([TAG_END])


def ints(values):
    return [struct.pack(">i", n) for n in values]


def template(size, blocks):
    """blocks: {(x, y, z): (block id, {property: value})}"""
    palette, index, placed = [], {}, []
    for pos, (block, props) in sorted(blocks.items()):
        key = (block, tuple(sorted(props.items())))
        if key not in index:
            index[key] = len(palette)
            body = b""
            if props:
                body += compound("Properties", b"".join(tag_string(k, v) for k, v in sorted(props.items())))
            body += tag_string("Name", block)
            palette.append(body + bytes([TAG_END]))
        placed.append(tag_list("pos", TAG_INT, ints(pos)) + tag_int("state", index[key]) + bytes([TAG_END]))
    body = (
        tag_int("DataVersion", DATA_VERSION)
        + tag_list("size", TAG_INT, ints(size))
        + tag_list("palette", TAG_COMPOUND, palette)
        + tag_list("blocks", TAG_COMPOUND, placed)
        + tag_list("entities", TAG_END, [])
    )
    return compound("", body)


# ---------------------------------------------------------------------- building blocks

SIDES = ("north", "south", "east", "west", "up", "down")


def pipe(kind, sides, **props):
    """A pipe joined on the given sides, e.g. pipe("cobblestone", "ew")."""
    letters = {"n": "north", "s": "south", "e": "east", "w": "west", "u": "up", "d": "down"}
    joined = {letters[c] for c in sides}
    state = {side: str(side in joined).lower() for side in SIDES}
    state["waterlogged"] = "false"
    state.update(props)
    return (f"createpipes:{kind}_pipe", state)


BARREL = ("minecraft:barrel", {"facing": "up", "open": "false"})
CHEST = ("minecraft:chest", {"facing": "north", "type": "single", "waterlogged": "false"})
COG = ("create:cogwheel", {"axis": "x", "waterlogged": "false"})
SHAFT = ("create:shaft", {"axis": "z", "waterlogged": "false"})
LEVER = ("minecraft:lever", {"face": "floor", "facing": "north", "powered": "false"})


def floor(size):
    return {
        (x, 0, z): ("minecraft:white_concrete" if (x + z) % 2 == 0 else "minecraft:snow_block", {})
        for x in range(size)
        for z in range(size)
    }


def source(blocks, x, z, kind="wooden"):
    """Barrel, extraction pipe and the cogwheel that drives it, feeding a line towards -x."""
    blocks[(x, 1, z)] = BARREL
    blocks[(x - 1, 1, z)] = pipe(kind, "ew", facing="east", tier="basic")
    blocks[(x - 1, 2, z)] = COG


def scenes():
    s = {}

    for file, kind in (("wooden_pipe/extraction", "wooden"), ("emerald_pipe/filter", "emerald"),
                       ("wooden_pipe/tiers", "wooden")):
        b = floor(5)
        source(b, 4, 2, kind)
        b[(2, 1, 2)] = pipe("cobblestone", "ew")
        b[(1, 1, 2)] = pipe("cobblestone", "ew")
        b[(0, 1, 2)] = BARREL
        s[file] = (5, b)

    b = floor(5)
    source(b, 4, 2)
    b[(2, 1, 2)] = pipe("cobblestone", "ewn")
    b[(1, 1, 2)] = pipe("cobblestone", "ew")
    b[(0, 1, 2)] = BARREL
    b[(2, 1, 1)] = pipe("cobblestone", "ns")
    b[(2, 1, 0)] = BARREL
    s["pipe/transport"] = (5, b)

    b = floor(7)
    source(b, 6, 2)
    for x in range(1, 5):
        b[(x, 1, 2)] = pipe("cobblestone", "ew")
    b[(0, 1, 2)] = BARREL
    b[(6, 1, 3)] = BARREL
    for x in range(1, 6):
        b[(x, 1, 3)] = pipe("stone", "ew")
    b[(0, 1, 3)] = BARREL
    source(b, 6, 5)
    b[(4, 1, 5)] = pipe("cobblestone", "ew")
    for x in range(1, 4):
        b[(x, 1, 5)] = pipe("quartz", "ew")
    b[(0, 1, 5)] = BARREL
    s["pipe/speed"] = (7, b)

    b = floor(5)
    source(b, 4, 2)
    b[(2, 1, 2)] = pipe("sandstone", "ew")
    b[(1, 1, 2)] = pipe("sandstone", "ew")
    b[(1, 1, 1)] = CHEST
    b[(1, 1, 3)] = CHEST
    b[(0, 1, 2)] = pipe("cobblestone", "eu")
    b[(0, 2, 2)] = BARREL
    s["sandstone_pipe/pipes_only"] = (5, b)

    for file, middle in (("diamond_pipe/sorting", pipe("diamond", "ewns")),
                         ("iron_pipe/output", pipe("iron", "ewns", facing="west", powered="false"))):
        b = floor(5)
        source(b, 4, 2)
        b[(2, 1, 2)] = middle
        b[(1, 1, 2)] = BARREL
        b[(2, 1, 1)] = BARREL
        b[(2, 1, 3)] = BARREL
        s[file] = (5, b)
    s["iron_pipe/output"][1][(2, 2, 1)] = LEVER

    b = floor(5)
    source(b, 4, 2)
    b[(2, 1, 2)] = pipe("clay", "ewn")
    b[(2, 1, 1)] = BARREL
    b[(1, 1, 2)] = pipe("cobblestone", "ew")
    b[(0, 1, 2)] = BARREL
    s["clay_pipe/priority"] = (5, b)

    b = floor(5)
    source(b, 4, 2)
    b[(2, 1, 2)] = pipe("cobblestone", "ew")
    b[(1, 1, 2)] = pipe("void", "e")
    s["void_pipe/disposal"] = (5, b)

    b = floor(5)
    b[(2, 1, 2)] = pipe("obsidian", "w", facing="east")
    b[(2, 2, 2)] = COG
    b[(1, 1, 2)] = pipe("cobblestone", "ew")
    b[(0, 1, 2)] = BARREL
    s["obsidian_pipe/vacuum"] = (5, b)

    b = floor(7)
    source(b, 6, 3)
    b[(4, 1, 3)] = pipe("cobblestone", "ew")
    b[(3, 1, 3)] = pipe("booster", "ew", facing="east", tier="basic")
    b[(3, 1, 2)] = SHAFT
    b[(3, 1, 1)] = SHAFT
    b[(2, 1, 3)] = pipe("cobblestone", "ew")
    b[(1, 1, 3)] = pipe("cobblestone", "ew")
    b[(0, 1, 3)] = BARREL
    s["booster_pipe/boost"] = (7, b)

    b = floor(7)
    source(b, 6, 3)
    b[(4, 1, 3)] = pipe("lapis", "ew", color="blue")
    b[(3, 1, 3)] = pipe("cobblestone", "ew")
    b[(2, 1, 3)] = pipe("daizuli", "ewn", facing="north", color="blue")
    b[(2, 1, 2)] = BARREL
    b[(1, 1, 3)] = pipe("cobblestone", "ew")
    b[(0, 1, 3)] = BARREL
    s["lapis_pipe/colours"] = (7, b)

    b = floor(7)
    b[(6, 1, 3)] = BARREL
    b[(5, 1, 3)] = pipe("provider", "ew", status="linked")
    b[(4, 1, 3)] = pipe("cobblestone", "ew")
    b[(3, 1, 3)] = pipe("logistics", "ewn", status="linked")
    b[(3, 1, 2)] = pipe("sink", "ns", status="linked")
    b[(3, 1, 1)] = BARREL
    b[(2, 1, 3)] = pipe("cobblestone", "ew")
    b[(1, 1, 3)] = pipe("request", "ew", status="linked")
    b[(0, 1, 3)] = BARREL
    s["request_pipe/ordering"] = (7, b)

    b = floor(7)
    b[(6, 1, 3)] = BARREL
    b[(5, 1, 3)] = pipe("provider", "ew", status="linked")
    b[(4, 1, 3)] = pipe("cobblestone", "ew")
    b[(3, 1, 3)] = pipe("crafting", "ewn", status="linked")
    b[(3, 1, 2)] = ("create:millstone", {})
    b[(2, 1, 3)] = pipe("cobblestone", "ew")
    b[(1, 1, 3)] = pipe("supplier", "ew", status="linked")
    b[(0, 1, 3)] = BARREL
    s["crafting_pipe/crafting"] = (7, b)

    b = floor(7)
    b[(6, 1, 3)] = BARREL
    b[(5, 1, 3)] = pipe("provider", "ew", status="linked")
    b[(4, 1, 3)] = pipe("logistics", "ew", status="linked")
    b[(3, 1, 3)] = pipe("logistics", "ewn", status="linked")
    b[(3, 1, 2)] = pipe("booster", "s", facing="north", tier="precision")
    b[(4, 1, 2)] = ("create:shaft", {"axis": "x", "waterlogged": "false"})
    b[(2, 1, 3)] = pipe("logistics", "ew", status="linked")
    b[(1, 1, 3)] = pipe("request", "ew", status="linked")
    b[(0, 1, 3)] = BARREL
    s["booster_pipe/network"] = (7, b)
    lamp = ("minecraft:redstone_lamp", {"lit": "false"})

    b = floor(7)
    source(b, 6, 1)
    b[(4, 1, 1)] = pipe("cobblestone", "ew")
    b[(3, 1, 1)] = pipe("teleport", "e")
    b[(3, 1, 5)] = pipe("teleport", "w")
    b[(2, 1, 5)] = pipe("cobblestone", "ew")
    b[(1, 1, 5)] = BARREL
    s["teleport_pipe/link"] = (7, b)

    b = floor(5)
    source(b, 4, 2)
    b[(2, 1, 2)] = pipe("gate", "ew", powered="false")
    b[(1, 1, 2)] = pipe("cobblestone", "ew")
    b[(0, 1, 2)] = BARREL
    b[(2, 2, 2)] = lamp
    b[(2, 1, 1)] = ("minecraft:redstone_block", {})
    s["gate_pipe/signal"] = (5, b)

    b = floor(5)
    source(b, 4, 2)
    b[(2, 1, 2)] = pipe("cobblestone", "ew")
    b[(1, 1, 2)] = pipe("stripes", "e", powered="false")
    b[(1, 2, 2)] = LEVER
    s["stripes_pipe/work"] = (5, b)

    b = floor(7)
    b[(6, 1, 3)] = BARREL
    b[(5, 1, 3)] = pipe("provider", "ew", status="linked")
    b[(4, 1, 3)] = pipe("firewall", "ew", status="linked")
    b[(3, 1, 3)] = pipe("logistics", "ew", status="linked")
    b[(2, 1, 3)] = pipe("request", "ew", status="linked")
    b[(1, 1, 3)] = BARREL
    s["firewall_pipe/split"] = (7, b)

    b = floor(7)
    b[(6, 1, 3)] = BARREL
    b[(5, 1, 3)] = pipe("provider", "ew", status="linked")
    b[(4, 1, 3)] = pipe("logistics", "ewnu", status="linked")
    b[(4, 1, 2)] = pipe("crafting", "su", status="linked")
    b[(4, 2, 2)] = ("minecraft:furnace", {"facing": "west", "lit": "false"})
    b[(4, 3, 2)] = pipe("satellite", "ds", status="linked")
    b[(4, 3, 3)] = pipe("logistics", "nd", status="linked")
    b[(4, 2, 3)] = pipe("logistics", "ud", status="linked")
    b[(3, 1, 3)] = pipe("logistics", "ew", status="linked")
    b[(2, 1, 3)] = pipe("request", "ew", status="linked")
    b[(1, 1, 3)] = BARREL
    s["satellite_pipe/second_input"] = (7, b)

    b = floor(5)
    source(b, 4, 2)
    b[(2, 1, 2)] = pipe("cobblestone", "ewn")
    b[(2, 1, 1)] = BARREL
    b[(1, 1, 2)] = pipe("cobblestone", "ew")
    b[(0, 1, 2)] = BARREL
    s["pipe_plug/covers"] = (5, b)

    b = floor(7)
    b[(5, 1, 3)] = BARREL
    b[(4, 1, 3)] = pipe("chassis", "ew", status="linked")
    b[(3, 1, 3)] = pipe("logistics", "ewn", status="linked")
    b[(3, 1, 2)] = pipe("cobblestone", "ns")
    b[(3, 1, 1)] = BARREL
    b[(2, 1, 3)] = pipe("request", "ew", status="linked")
    b[(1, 1, 3)] = BARREL
    s["chassis_pipe/modules"] = (7, b)
    return s


def main():
    for file, (size, blocks) in scenes().items():
        height = max(y for _, y, _ in blocks) + 1
        path = OUT / f"{file}.nbt"
        path.parent.mkdir(parents=True, exist_ok=True)
        with gzip.GzipFile(path, "wb", mtime=0) as out:
            out.write(template((size, height, size), blocks))
        print("wrote", file, (size, height, size), len(blocks), "blocks")


if __name__ == "__main__":
    main()
