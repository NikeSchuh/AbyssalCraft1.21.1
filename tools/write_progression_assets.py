#!/usr/bin/env python3
"""Regenerate the original 64x64 HumanoidModel UVs; requires Pillow."""
import random
from pathlib import Path
from PIL import Image, ImageDraw

root = Path(__file__).resolve().parents[1] / "src/main/resources/assets/abyssalcraft/textures/entity"
root.mkdir(parents=True, exist_ok=True)
for sheared in (False, True):
    sprite = Image.new("RGBA", (64, 64))
    brush = ImageDraw.Draw(sprite)
    rng = random.Random(7552)
    palette = [(51, 56, 76), (74, 81, 102), (99, 110, 125)] if sheared else [
        (50, 44, 71), (83, 73, 110), (111, 102, 142)]
    # Vanilla humanoid-model box UVs: head, trunk, arms and legs, with separate second sides.
    for u, v, w, h, d, piece in (
        (0, 0, 8, 8, 8, "head"), (16, 16, 8, 12, 4, "body"),
        (40, 16, 4, 12, 4, "arm"), (0, 16, 4, 12, 4, "leg"),
        (32, 48, 4, 12, 4, "arm"), (16, 48, 4, 12, 4, "leg"),
    ):
        for index, (x, y, width, height) in enumerate((
            (u + d, v, w, d), (u + d + w, v, w, d),
            (u, v + d, d, h), (u + d, v + d, w, h),
            (u + d + w, v + d, d, h), (u + d + w + d, v + d, w, h),
        )):
            brush.rectangle((x, y, x + width - 1, y + height - 1), fill=palette[1])
            for yy in range(height):
                for xx in range(width):
                    color = palette[0 if xx == 0 or yy == height - 1 else rng.choices((0, 1, 2), (1, 7, 2))[0]]
                    if piece == "body" and index == 3 and abs(xx - 2 - yy // 4) <= 1:
                        color = (41, 54, 68) if yy >= 1 else (101, 105, 127)
                    if piece == "leg" and yy >= height - 4:
                        color = (38, 35, 61) if yy != height - 4 else (61, 58, 84)
                    brush.point((x + xx, y + yy), fill=color)
    brush.rectangle((9, 10, 14, 14), fill=(44, 39, 67))
    for x in (9, 10, 13, 14):
        brush.point((x, 11), fill=(157, 225, 188))
    brush.line((10, 14, 13, 14), fill=(107, 100, 133))
    filename = "remnant_sheared.png" if sheared else "remnant.png"
    sprite.save(root / filename, optimize=True)
