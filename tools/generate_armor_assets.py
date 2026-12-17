"""Generate original armor icons, humanoid meshes' texture layers, and recipe data.

Only geometric UV dimensions come from Minecraft's humanoid model; no image is
read by this generator. All pixels are drawn from the hand-selected palettes.
"""
from pathlib import Path
import json
import random
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
ASSETS = RES / "assets/abyssalcraft"
DATA = RES / "data/abyssalcraft"

# dark edge, shade, main metal, rim and inlay for each set
FAMILIES = {
    "abyssalnite": ("Abyssalnite", "abyingot", ("ahelmet", "aplate", "alegs", "aboots"),
                   ("14252c", "255565", "43899a", "84c0c6", "d3eee2")),
    "coralium": ("Refined Coralium", "cingot", ("corhelmet", "corplate", "corlegs", "corboots"),
                 ("102f25", "175b49", "238871", "5dc9a0", "adeac3")),
    "dreadium": ("Dreadium", "dreadiumingot", ("dreadiumhelmet", "dreadiumplate", "dreadiumlegs", "dreadiumboots"),
                 ("2c131d", "602630", "9c3d48", "d46962", "ffe19f")),
    "ethaxium": ("Ethaxium", "ethaxiumingot", ("ethaxiumhelmet", "ethaxiumplate", "ethaxiumlegs", "ethaxiumboots"),
                 ("232921", "63604c", "9e9a72", "dad1a0", "a6e5c4")),
}

PIECES = {
    "helmet": ("Helmet", ("III", "I I")),
    "chestplate": ("Chestplate", ("I I", "III", "III")),
    "leggings": ("Leggings", ("III", "I I", "I I")),
    "boots": ("Boots", ("I I", "I I")),
}

# Distinct outlines read at Minecraft's native 16 px item scale.
# Opaque pixels: a dark outline (1), shade (2), panel (3), rim (4) and inlay (5).
ICONS = {
    "helmet": (
        "................", "................", ".....111111.....", "....14444441....",
        "...1433333341...", "...1433443341...", "...1433533341...", "...1433333341...",
        "...1421111241...", "...124....421...", "...124....421...", "...122....221...",
        "....11....11....", "................", "................", "................",
    ),
    "chestplate": (
        "................", "................", "..111......111..", ".14441....14441.",
        ".143441..144341.", ".14334111143341.", ".14334344343341.", "..124334433421..",
        "....14355341....", "....14333341....", "....14244241....", "....14333341....",
        "....13444431....", ".....111111.....", "................", "................",
    ),
    "leggings": (
        "................", "................", "...1111111111...", "...1444454441...",
        "...1433333341...", "...1433223341...", "...1432112341...", "...1431..1341...",
        "...1431..1341...", "...1421..1241...", "...1431..1341...", "...1431..1341...",
        "...1441..1441...", "....11....11....", "................", "................",
    ),
    "boots": (
        "................", "................", "................", "....111..111....",
        "...1441..1441...", "...1431..1341...", "...1431..1341...", "...1441..1441...",
        "...1431..1341...", "..14331..13341..", ".144331..133441.",
        ".124441..144421.", "..1111....1111..", "................", "................",
        "................",
    ),
}

TOOLTIPS = {
    "abyssalnite.helmet": "Water Breathing while worn",
    "abyssalnite.boots": "Speed I while worn",
    "coralium.helmet": "Water Breathing while worn",
    "coralium.chestplate": "Resistance I while worn",
    "coralium.boots": "Speed I while worn",
    "dreadium.chestplate": "Resistance I while worn",
    "dreadium.boots": "Speed I while worn",
    "ethaxium.helmet": "Night Vision at night; clears poison and hunger",
    "ethaxium.chestplate": "Fire Resistance in heat; occasional Strength",
    "ethaxium.leggings": "Occasional Regeneration while worn",
    "ethaxium.boots": "Speed II; faster and grants Water Breathing in water",
}

def json_file(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n")

def rgb(hex_value):
    return tuple(int(hex_value[i:i+2], 16) for i in (0, 2, 4))

def rgba(color, intensity=1.0, opacity=255):
    return tuple(int(max(0, min(255, v * intensity))) for v in color) + (opacity,)

def png(path, pixels, width, height):
    def chunk(key, data):
        ident = key + data
        return struct.pack(">I", len(data)) + ident + struct.pack(">I", zlib.crc32(ident) & 0xFFFFFFFF)
    flattened = b"".join(b"\x00" + bytes(q for p in row for q in p) for row in pixels)
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
                     + chunk(b"IDAT", zlib.compress(flattened, 9)) + chunk(b"IEND", b""))

TRANSPARENT = (0, 0, 0, 0)

def make_icon(key, piece, palette):
    art = ICONS[piece]
    assert len(art) == 16 and all(len(row) == 16 for row in art)
    rng = random.Random("abyssalcraft-icon:" + key + piece)
    return [[TRANSPARENT if v == "." else rgba(palette[int(v)-1], (.93 + rng.random() * .14)) for v in row]
            for row in art]

def make_layer(key, palette, leggings):
    pixels = [[TRANSPARENT] * 64 for _ in range(32)]
    rand = random.Random(f"abyssalcraft-armor:{key}:{leggings}")
    border, shade, plate, rim, inlay = palette

    def face(x0, y0, width, height, label, surface, clip=None):
        for y in range(height):
            for x in range(width):
                if clip and not clip(x, y, width, height, surface):
                    continue
                edge = x in (0, width - 1) or y in (0, height - 1)
                row = rand.uniform(.94, 1.036)
                color = plate
                if edge:
                    color = shade
                if x == 1 or y == 1:
                    color = rim
                if y == height - 1 or x == width - 1:
                    color = border
                if surface in ("left", "right", "bottom"):
                    row *= .83
                if surface == "back":
                    row *= .97
                if label == "outer_torso":
                    # Shared bevel geometry, distinct embossed center across the chest.
                    if surface == "front" and abs(x - (width - 1) / 2) + abs(y - 4.5) <= 1.5:
                        color = inlay
                    elif 6 <= y <= 8 and (abs(x - (width - 1) / 2) + y) % 4 < 1:
                        color = rim
                if label == "head":
                    if surface == "front" and y == 1 and x in (3, 4):
                        color = inlay
                    if surface == "front" and y in (2, 5) and 1 <= x <= 6:
                        color = shade
                if label in ("outer_leg", "inner_leg") and (y % 4 == 2):
                    color = rim
                if label == "arm" and y in (1, 5) and 0 < x < width - 1:
                    color = rim
                if key == "dreadium" and label in ("outer_torso", "inner_leg") and y % 3 == 2:
                    color = shade
                if key == "ethaxium" and x + y % 3 in (2, 3) and not edge:
                    row *= 1.10
                pixels[y0+y][x0+x] = rgba(color, row)

    def cubenet(u, v, w, h, d, label, clip=None):
        face(u, v+d, d, h, label, "left", clip)
        face(u+d, v+d, w, h, label, "front", clip)
        face(u+d+w, v+d, d, h, label, "right", clip)
        face(u+d+w+d, v+d, w, h, label, "back", clip)
        face(u+d, v, w, d, label, "top", clip)
        face(u+d+w, v, w, d, label, "bottom", clip)

    if leggings:
        cubenet(16, 16, 8, 12, 4, "belt", lambda x, y, w, h, s: s not in ("top", "bottom") and y >= 8)
        cubenet(0, 16, 4, 12, 4, "inner_leg", lambda x, y, w, h, s: s != "bottom" and y < 9)
    else:
        cubenet(0, 0, 8, 8, 8, "head", lambda x, y, w, h, s:
                not (s == "front" and (2 <= x <= 5 and 3 <= y <= 5 or y >= 7)))
        cubenet(16, 16, 8, 12, 4, "outer_torso", lambda x, y, w, h, s: y < 10)
        cubenet(40, 16, 4, 12, 4, "arm", lambda x, y, w, h, s: s != "bottom" and y < 8)
        cubenet(0, 16, 4, 12, 4, "outer_leg", lambda x, y, w, h, s:
                s == "bottom" or (s not in ("top", "bottom") and y >= 7))

    return pixels

def main():
    lang = {}
    trim_values = []
    for key, (title, ingot, ids, colors) in FAMILIES.items():
        palette = tuple(map(rgb, colors))
        for piece, item_id in zip(PIECES, ids):
            part, pattern = PIECES[piece]
            png(ASSETS / "textures/item" / f"{item_id}.png", make_icon(key, piece, palette), 16, 16)
            json_file(ASSETS / "models/item" / f"{item_id}.json", {
                "parent": "minecraft:item/generated", "textures": {"layer0": f"abyssalcraft:item/{item_id}"}
            })
            json_file(DATA / "recipe/armor" / f"{item_id}.json", {
                "type": "minecraft:crafting_shaped", "category": "equipment", "pattern": list(pattern),
                "key": {"I": {"item": f"abyssalcraft:{ingot}"}},
                "result": {"id": f"abyssalcraft:{item_id}", "count": 1},
            })
            lang[f"item.abyssalcraft.{item_id}"] = f"{title} {part}"
            trim_values.append(f"abyssalcraft:{item_id}")
        for i in (1, 2):
            png(ASSETS / "textures/models/armor" / f"{key}_layer_{i}.png",
                make_layer(key, palette, i == 2), 64, 32)
    for k, v in TOOLTIPS.items():
        lang[f"abyssalcraft.armor.{k}"] = v
    language_path = ASSETS / "lang/en_us.json"
    english = json.loads(language_path.read_text()) if language_path.exists() else {}
    english.update(lang)
    json_file(language_path, english)
    trim_path = RES / "data/minecraft/tags/item/trimmable_armor.json"
    trim = json.loads(trim_path.read_text()) if trim_path.exists() else {"replace": False, "values": []}
    trim["values"].extend(value for value in trim_values if value not in trim["values"])
    json_file(trim_path, trim)

if __name__ == "__main__":
    main()
