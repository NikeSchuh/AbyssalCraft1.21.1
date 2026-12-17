#!/usr/bin/env python3
"""Generate the original plains turf GameTest room; no legacy structure assets."""
from gzip import compress
from pathlib import Path
from struct import pack

N, Y = 25, 10
OUTPUT = Path(__file__).resolve().parents[1] / 'src/main/resources/data/abyssalcraft/structure/dread_plague_test_ground.nbt'


def string(s):
    buf = s.encode('utf-8')
    return pack('>H', len(buf)) + buf


def tag(kind, name, data):
    return bytes([kind]) + string(name) + data


def number(value):
    return pack('>i', value)


def entries(kind, seq):
    return bytes([kind]) + number(len(seq)) + b''.join(seq)


def compound(*seq):
    return b''.join(seq) + b'\x00'


def main():
    blocks = [
        compound(tag(9, 'pos', entries(3, [number(x), number(y), number(z)])),
                 tag(3, 'state', number(int(y == 0))))
        for x in range(N) for y in range(Y) for z in range(N)
    ]
    nbt = tag(10, '', compound(
        tag(3, 'DataVersion', number(3955)),
        tag(9, 'size', entries(3, [number(N), number(Y), number(N)])),
        tag(9, 'palette', entries(10, [compound(tag(8, 'Name', string(block)))
                                        for block in ('minecraft:air', 'minecraft:grass_block')])),
        tag(9, 'blocks', entries(10, blocks)),
        tag(9, 'entities', entries(10, [])),
    ))
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_bytes(compress(nbt, mtime=0))


if __name__ == '__main__':
    main()
