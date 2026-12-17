#!/usr/bin/env python3
"""Generate original J'zahar cuboid atlases; requires Pillow."""
from math import ceil, floor
from pathlib import Path
from random import Random
from PIL import Image

OUT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/abyssalcraft/textures/entity'
OUT.mkdir(exist_ok=True, parents=True)
skin = Image.new('RGBA', (256, 128))
glow = Image.new('RGBA', (256, 128))
PARTS = {
    'torso': (0,0,18,30,10,'cloth'), 'robe': (0,47,22,33,14,'cloth'),
    'shoulders': (64,0,28,8,13,'trim'), 'sigil': (190,100,6,8,1,'sigil'),
    'head': (0,97,13,17,12,'cloth'), 'hood': (137,32,17,6,15,'cloth'),
    'mask': (192,0,10,13,2,'mask'), 'eyes': (224,0,2,2,1,'glow'),
    'crest': (217,36,3,9,4,'trim'), 'face': (117,86,1.8,7,2,'tendril'),
    'face_tip': (119,96,1.5,3.5,1.6,'tendril'), 'arms': (78,43,5,29,6,'cloth'),
    'cuff': (102,43,7,8,7,'trim'), 'staff': (162,63,3,49,3,'staff'),
    'prongs': (181,70,3,12,3,'trim'), 'cross': (199,70,8,3,3,'trim'),
    'gem': (226,50,5,5,5,'glow'), 'book': (226,74,11,13,3,'book'),
    'hem': (75,85,5,16,5,'tendril'), 'tips': (98,83,3.5,10,3.5,'tendril'),
}
PALETTE = {
    'cloth': (31, 38, 53), 'trim': (67, 87, 82), 'staff': (75, 58, 46),
    'sigil': (29, 69, 65), 'mask': (80, 122, 116), 'tendril': (40, 62, 70),
    'book': (75, 43, 62), 'glow': (80, 233, 201),
}
rects = set()
r = Random(7832)


def color(base, amount):
    return tuple(max(0, min(255, chan + amount)) for chan in base) + (255,)


for name, (u,v,w,h,d,material) in PARTS.items():
    faces = [(u+d,v,w,d), (u+d+w,v,w,d), (u,v+d,d,h),
             (u+d,v+d,w,h), (u+d+w,v+d,d,h), (u+2*d+w,v+d,w,h)]
    part_pixels = set()
    for face, (fx, fy, fw, fh) in enumerate(faces):
        top = face in (0, 1)
        front = face == 3
        base = PALETTE[material]
        for x in range(floor(fx), ceil(fx+fw)):
            for y in range(floor(fy), ceil(fy+fh)):
                assert 0 <= x < 256 and 0 <= y < 128, name
                assert (x,y) not in rects, (name,x,y)
                part_pixels.add((x,y))
                dx = x - floor(fx)
                dy = y - floor(fy)
                side = dx in (0, ceil(fw)-1)
                edge = side or dy in (0, ceil(fh)-1)
                shade = (13 if top else -9 if face == 5 else 0) + r.choice((0, 0, 0, -3, 5))
                p = color(base, shade)
                if material == 'cloth':
                    stripe = (dx * 7) % max(4, int(fw)) <= 2
                    p = color(base, shade + (11 if stripe else 0) - (12 if side else 0))
                    if not top and name == 'robe' and dy > max(0, ceil(fh)-6):
                        p = color((62, 83, 87), shade - ((dx + dy) % 4) * 4)
                elif material == 'trim':
                    p = color(base, shade + (19 if edge else 0))
                    if dy in (1, 3) and not side:
                        p = color((102, 91, 60), shade)
                elif material == 'mask':
                    p = color(base, shade + (15 if dx in (3, 6) else 0) - (30 if edge else 0))
                    if front and dy in (4, 5, 6) and dx in (1, 2, 3, 6, 7, 8):
                        p = (24, 46, 49, 255)
                elif material == 'tendril':
                    p = color(base, shade + (18 if dx == 1 else 0) - dy // 2)
                elif material == 'glow':
                    p = (182, 255, 227, 255) if dx <= 1 and dy <= 2 else color(base, shade - (30 if edge else 0))
                    glow.putpixel((x,y), p)
                elif material == 'sigil':
                    if dx + dy == 4 or dx - dy == -3 or (dx in (2,3) and dy in (3,4,5)):
                        p = (81, 182, 159, 255)
                elif material == 'staff':
                    p = color((107, 96, 65) if dy % 9 < 2 else base, shade + (11 if dx == 1 else 0))
                elif material == 'book':
                    if face in (0, 1, 4):
                        p = color((167, 146, 115), shade - (14 if x % 2 else 0))
                    elif edge or (dx == 5 and 3 <= dy <= 8):
                        p = color((118, 101, 57), shade)
                skin.putpixel((x,y), p)
    rects.update(part_pixels)
skin.save(OUT / 'jzahar.png')
glow.save(OUT / 'jzahar_glow.png')
print(f'Jzahar: {len(rects)} solid UV pixels; {len([p for p in glow.getdata() if p[3]])} emissive pixels')
