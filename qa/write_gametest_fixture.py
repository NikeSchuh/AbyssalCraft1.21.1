#!/usr/bin/env python3
"""Regenerate the original 3×3×3 air-only GameTest structure."""
import gzip
import struct
from pathlib import Path

OUT = Path(__file__).resolve().parents[1] / "src/main/resources/data/abyssalcraft/structure/port_smoke_empty.nbt"


def utf(s):
    data = s.encode("utf-8")
    return struct.pack(">H", len(data)) + data


def tag(kind, name, data):
    return bytes([kind]) + utf(name) + data


def number(v):
    return struct.pack(">i", v)


def array(kind, data):
    return bytes([kind]) + number(len(data)) + b"".join(data)


def compound(*data):
    return b"".join(data) + b"\x00"


def main():
    blocks = [
        compound(tag(9, "pos", array(3, [number(x), number(y), number(z)])),
                 tag(3, "state", number(0)))
        for x in range(3) for y in range(3) for z in range(3)
    ]
    nbt = tag(10, "", compound(
        tag(3, "DataVersion", number(3955)),
        tag(9, "size", array(3, [number(3)] * 3)),
        tag(9, "palette", array(10, [compound(tag(8, "Name", utf("minecraft:air")))])),
        tag(9, "blocks", array(10, blocks)),
        tag(9, "entities", array(10, [])),
    ))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_bytes(gzip.compress(nbt, mtime=0))


if __name__ == "__main__":
    main()
