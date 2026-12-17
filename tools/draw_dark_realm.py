#!/usr/bin/env python3
"""Regenerate original Dark Realm RGBA pixels; input is just authored palettes and geometry."""
from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1] / "src/main/resources/assets/abyssalcraft/textures"
entities = root / "entity"
items = root / "item"
entities.mkdir(parents=True, exist_ok=True)
items.mkdir(parents=True, exist_ok=True)

specs = {
    "shadowboss": ((33, 22, 46), (46, 31, 63), (128, 83, 163), (238, 185, 255), 3),
    "shadowbeast": ((42, 21, 44), (61, 28, 63), (148, 77, 132), (255, 139, 217), 2),
    "shadowmonster": ((28, 22, 44), (42, 33, 61), (103, 71, 150), (204, 161, 255), 1),
    "shadowghoul": ((22, 27, 44), (36, 45, 70), (81, 115, 145), (145, 209, 250), 0),
}

for name, (base, mid, light, glow, rank) in specs.items():
    img = Image.new("RGBA", (64, 64))
    ink = ImageDraw.Draw(img)
    eyes = Image.new("RGBA", (64, 64))
    emissive = ImageDraw.Draw(eyes)
    # Vanilla humanoid faces: head, torso, legs, arms; original pixel colors and motifs.
    for rect in [(0, 0, 31, 15), (16, 16, 39, 31), (0, 16, 15, 31), (40, 16, 55, 31)]:
        ink.rectangle(rect, fill=base)
    ink.rectangle((8, 0, 15, 7), fill=mid)
    ink.polygon([(8, 9), (15, 9), (15, 13), (13, 15), (10, 15), (8, 13)], fill=mid)
    ink.line((9, 8, 14, 8), fill=light)
    ink.line((10, 13, 13, 13), fill=base)
    ink.line((10, 14, 13, 14), fill=light)
    for x0 in (9, 13):
        ink.rectangle((x0, 10, x0 + 1, 11), fill=glow)
        emissive.line((x0, 10, x0 + 1, 10), fill=glow)
    ink.line((19, 20, 19, 28), fill=mid)
    ink.line((28, 20, 28, 28), fill=mid)
    ink.polygon([(20, 21), (22, 20), (25, 20), (27, 21), (26, 29), (21, 29)], fill=mid)
    for x in (4, 44):
        ink.line((x, 20, x + 3, 21), fill=light)
        ink.line((x + 1, 23, x + 1, 27), fill=mid)
        ink.rectangle((x, 28, x + 3, 30), fill=mid)
    if rank == 3:
        # Split crown across front and side faces. Ribbed cuirass and a rising aura sigil.
        for x in (8, 9, 11, 13, 14, 15):
            ink.point((x, 8), fill=glow if x in (8, 11, 15) else light)
        ink.line((1, 8, 7, 8), fill=light)
        ink.line((16, 8, 22, 8), fill=light)
        ink.polygon([(23, 21), (25, 23), (23, 26), (21, 23)], fill=glow)
        emissive.point((23, 23), fill=glow)
        for y in (22, 24, 27):
            ink.line((20, y, 22, y), fill=light)
            ink.line((25, y, 27, y), fill=light)
    elif rank == 2:
        for x in (8, 9, 14, 15):
            ink.point((x, 8), fill=light)
        for y in (22, 24, 26):
            ink.line((21, y, 26, y), fill=light)
        emissive.line((10, 14, 13, 14), fill=glow)
    elif rank == 1:
        ink.line((8, 9, 10, 9), fill=light)
        ink.line((14, 9, 15, 9), fill=light)
        ink.line((20, 22, 26, 27), fill=light)
    else:
        ink.line((9, 12, 14, 13), fill=light)
        ink.line((21, 22, 26, 23), fill=light)
        ink.line((24, 24, 24, 27), fill=light)
    img.save(entities / f"{name}.png")
    eyes.save(entities / f"{name}_eyes.png")

blade = Image.new("RGBA", (16, 16))
d = ImageDraw.Draw(blade)
d.polygon([(1, 13), (3, 11), (4, 11), (5, 9), (7, 8), (9, 4), (13, 1),
           (15, 0), (15, 4), (13, 8), (9, 9), (7, 11), (6, 12), (4, 12), (3, 15), (1, 15)], fill="#181127")
d.polygon([(6, 10), (7, 8), (9, 6), (11, 3), (14, 1), (14, 4), (12, 7), (9, 8), (8, 10)], fill="#8f56be")
d.line([(7, 9), (10, 6), (12, 3), (14, 2)], fill="#f1cafe", width=1)
d.line([(4, 9), (6, 11), (7, 13)], fill="#df9de9", width=1)
d.line([(2, 14), (3, 13), (4, 12)], fill="#6a4786", width=1)
d.point((2, 14), fill="#aef3ed")
blade.save(items / "soulreaper.png")
