#!/usr/bin/env python3
"""Writes the empty structure templates the in-game tests build inside.

    python tools/gen_test_structures.py

The tests place every block themselves, so a template is just a size. Writing the
NBT by hand keeps the files tiny and avoids needing the game to make them.
"""
import gzip
import struct
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/data/createpipes/structure"
DATA_VERSION = 3955  # Minecraft 1.21.1

TAG_END, TAG_INT, TAG_STRING, TAG_LIST, TAG_COMPOUND = 0, 3, 8, 9, 10


def name(text):
    raw = text.encode("utf-8")
    return struct.pack(">H", len(raw)) + raw


def tag_int(key, value):
    return bytes([TAG_INT]) + name(key) + struct.pack(">i", value)


def tag_list(key, element_type, payloads):
    return bytes([TAG_LIST]) + name(key) + bytes([element_type]) + struct.pack(">i", len(payloads)) + b"".join(payloads)


def template(size):
    air = bytes([TAG_STRING]) + name("Name") + name("minecraft:air") + bytes([TAG_END])
    body = (
        tag_int("DataVersion", DATA_VERSION)
        + tag_list("size", TAG_INT, [struct.pack(">i", n) for n in size])
        + tag_list("palette", TAG_COMPOUND, [air])
        + tag_list("blocks", TAG_END, [])
        + tag_list("entities", TAG_END, [])
    )
    return bytes([TAG_COMPOUND]) + name("") + body + bytes([TAG_END])


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for file, size in (("empty", (9, 4, 5)), ("empty_large", (33, 3, 33))):
        with gzip.GzipFile(OUT / f"{file}.nbt", "wb", mtime=0) as out:
            out.write(template(size))
        print("wrote", file, size)


if __name__ == "__main__":
    main()
