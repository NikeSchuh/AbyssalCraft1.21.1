"""Regenerate the original art, models and assets for the 1.21.1 Transmutator."""
from pathlib import Path
import gzip
import json
import random
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"


def json_write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def png_write(path, im):
    def chunk(name, data):
        return struct.pack(">I", len(data)) + name + data + struct.pack(">I", zlib.crc32(name + data))
    path.parent.mkdir(parents=True, exist_ok=True)
    data = b"".join(b"\x00" + bytes(ch for pixel in row for ch in pixel) for row in im)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", 16, 16, 8, 2, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(data)) + chunk(b"IEND", b""))


def draw(face):
    rng = random.Random(217 + face.count("top"))
    im = [[(31, 47, 49) for _ in range(16)] for _ in range(16)]

    def line(x0, y0, x1, y1, color):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                im[y][x] = color

    for y in range(16):
        for x in range(16):
            ridge = (x + (y // 4) * 2) % 8 == 3
            grout = y % 4 == 0
            c = 28 - (8 if grout or ridge else 0) + rng.randrange(-4, 5)
            im[y][x] = (c + 1, c + 16, c + 11)
    line(1, 0, 14, 0, (75, 110, 97))
    line(0, 1, 0, 14, (66, 94, 88))
    line(1, 15, 14, 15, (11, 23, 24))
    line(15, 1, 15, 14, (15, 28, 29))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        im[y][x] = (127, 165, 142)

    if face == "top":
        line(5, 5, 10, 10, (19, 34, 31))
        for x, y in ((7, 7), (8, 7), (8, 8), (7, 8)):
            im[y][x] = (75, 179, 144)
        for x in range(4, 12):
            im[4][x] = (85, 121, 104)
            im[11][x] = (16, 43, 35)
    if face.startswith("front"):
        line(3, 5, 12, 12, (13, 24, 26))
        line(4, 5, 11, 5, (65, 106, 88))
        line(4, 11, 11, 11, (42, 75, 65))
        line(4, 7, 11, 10, (19, 47, 42))
        active = face.endswith("_on")
        line(5, 8, 10, 9, (74, 164, 121) if active else (38, 67, 55))
        line(6, 8, 9, 8, (139, 247, 185) if active else (41, 79, 63))
        im[3][7] = (105, 229, 167) if active else (108, 146, 115)
    return im


assets = RES / "assets/abyssalcraft"
variants = {}
for active in (False, True):
    suffix = "_on" if active else ""
    front = "front_on" if active else "front_off"
    model_id = "transmutator" + suffix
    json_write(assets / "models/block" / (model_id + ".json"),
               {"parent": "minecraft:block/orientable", "textures": {
                   "front": f"abyssalcraft:block/transmutator_{front}",
                   "side": "abyssalcraft:block/transmutator_side",
                   "top": "abyssalcraft:block/transmutator_top"}})
    for facing, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        variants[f"facing={facing},lit={str(active).lower()}"] = {"model": "abyssalcraft:block/" + model_id}
        if turn:
            variants[f"facing={facing},lit={str(active).lower()}"]["y"] = turn
json_write(assets / "blockstates/transmutator.json", {"variants": variants})
json_write(assets / "models/item/transmutator.json", {"parent": "abyssalcraft:block/transmutator"})
for face in ("front_off", "front_on", "side", "top"):
    png_write(assets / "textures/block" / ("transmutator_" + face + ".png"), draw(face))

base = RES / "data/abyssalcraft"
json_write(base / "recipe/transmutator.json", {
    "type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["CCC", "CGC", "RBR"],
    "key": {"C": {"item": "abyssalcraft:cbrick"}, "G": {"item": "abyssalcraft:transmutationgem"},
            "R": {"item": "abyssalcraft:corblock"}, "B": {"item": "abyssalcraft:liquid_coralium_bucket"}},
    "result": {"id": "abyssalcraft:transmutator", "count": 1},
})
json_write(base / "loot_table/blocks/transmutator.json", {
    "type": "minecraft:block", "pools": [{"rolls": 1.0,
        "entries": [{"type": "minecraft:item", "name": "abyssalcraft:transmutator"}],
        "conditions": [{"condition": "minecraft:survives_explosion"}]}],
})
json_write(ROOT / "docs/transmutator-en_us.json", {"block.abyssalcraft.transmutator": "Transmutator"})
json_write(ROOT / "docs/transmutator-pickaxe-tag.json", {"replace": False, "values": ["abyssalcraft:transmutator"]})

def nbt_text(s):
    data = s.encode()
    return struct.pack(">H", len(data)) + data

def nbt_tag(kind, name, data):
    return bytes([kind]) + nbt_text(name) + data

def nbt_ints(values):
    return b"".join(struct.pack(">i", x) for x in values)

def nbt_list(kind, items):
    return bytes([kind]) + nbt_ints([len(items)]) + b"".join(items)

template = (nbt_tag(3, "DataVersion", nbt_ints([3955]))
            + nbt_tag(9, "size", nbt_list(3, [nbt_ints([4]), nbt_ints([4]), nbt_ints([4])]))
            + nbt_tag(9, "palette", nbt_list(10, [nbt_tag(8, "Name", nbt_text("minecraft:air")) + b"\x00"]))
            + nbt_tag(9, "blocks", nbt_list(10, [
                nbt_tag(9, "pos", nbt_list(3, [nbt_ints([x]), nbt_ints([y]), nbt_ints([z])]))
                + nbt_tag(3, "state", nbt_ints([0])) + b"\x00"
                for x in range(4) for y in range(4) for z in range(4)]))
            + nbt_tag(9, "entities", nbt_list(10, [])) + b"\x00")
target = base / "structure/transmutator_test_room.nbt"
target.parent.mkdir(parents=True, exist_ok=True)
target.write_bytes(gzip.compress(b"\x0A\x00\x00" + template, mtime=0))
