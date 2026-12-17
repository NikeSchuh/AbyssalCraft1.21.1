"""Generate original first-tranche mob and drop pixel atlases. No upstream images are inputs."""
from pathlib import Path
from PIL import Image, ImageDraw
from random import Random

ROOT = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/abyssalcraft/textures'
(ROOT / 'entity').mkdir(parents=True, exist_ok=True)
(ROOT / 'item').mkdir(parents=True, exist_ok=True)

def cuboid(image, seed, u, v, w, h, z, color):
    r = Random(seed + u * 61 + v * 31)
    for x, y, width, height, face in [
        (u + z, v, w, z, 17), (u + z + w, v, w, z, -13),
        (u, v + z, z, h, -8), (u + z, v + z, w, h, 5),
        (u + z + w, v + z, z, h, -5), (u + 2*z + w, v + z, w, h, -2)
    ]:
        for i in range(width):
            for j in range(height):
                light = face + r.choice([-6,-3,-1,0,2,4,7])
                if i == 0 or i == width-1:
                    light -= 5
                if j == 0 and height > 2:
                    light += 6
                image.putpixel((x+i, y+j), tuple(max(0, min(255, j + light)) for j in color) + (255,))

def undead(name, seed, skin, garment, belt, accent, mode):
    image = Image.new('RGBA', (64,64))
    for k, (u,v,w,h,z,color) in enumerate([
        (0,0,8,8,8,skin), (16,16,8,12,4,garment),
        (40,16,4,12,4,skin), (32,48,4,12,4,skin),
        (0,16,4,12,4,belt), (16,48,4,12,4,belt)
    ]):
        cuboid(image, seed+k, u,v,w,h,z,color)
    d = ImageDraw.Draw(image)
    d.rectangle((9,13,14,14), fill=tuple(c//2 for c in skin) + (255,))
    d.rectangle((9,11,10,11), fill=accent)
    d.rectangle((13,11,14,11), fill=accent)
    if mode != 'shadow':
        d.point([(8,9),(10,9),(14,8),(15,12),(8,13),(11,12),(12,10)], fill=tuple(min(255,c+23) for c in skin))
        d.line([(20,20),(26,26),(25,30)], fill=belt, width=2)
        d.line([(21,20),(27,26),(26,29)], fill=accent, width=1)
        for x,y in [(45,23),(37,55),(45,24),(36,54),(37,59),(46,25)]:
            d.point((x,y),fill=accent)
    if mode == 'ghoul':
        for y in (22,25,28):
            d.line([(20,y),(22,y-1),(25,y-1),(27,y)], fill=(110,143,130,255))
        d.line([(9,14),(10,13),(12,14),(14,13)], fill=(184,188,153,255))
    if mode == 'shadow':
        d.point([(10,11),(13,11)], fill=(246,239,250,255))
        for x,y in [(20,20),(27,25),(22,28),(44,23),(38,54),(21,30)]:
            d.point((x,y), fill=(51,37,69,255))
    image.save(ROOT/'entity'/f'{name}.png')

undead('abyssalzombie', 172, (44,104,86),(44,80,78),(42,49,62),(162,229,126),'zombie')
undead('depthsghoul', 899, (41,68,72),(35,60,55),(41,43,51),(93,249,221),'ghoul')
undead('shadowcreature', 127, (21,16,32),(24,16,35),(19,15,28),(206,202,255),'shadow')

image = Image.new('RGBA',(128,64))
for i,(u,v,w,h,z,c) in enumerate([
    (0,0,18,9,16,(37,63,40)), (0,26,14,9,13,(35,63,51)),
    (64,0,10,4,8,(43,75,52)),(80,31,6,3,4,(28,53,43)),(82,20,2,2,2,(176,239,79))
]):
    cuboid(image,333+i,u,v,w,h,z,c)
d = ImageDraw.Draw(image)
d.point((85,22),fill=(240,255,170))
rng=Random(34444)
for _ in range(45):
    x,y=rng.randint(13,25),rng.randint(39,45)
    d.point((x,y),fill=(70,96,60))
image.save(ROOT/'entity'/'lessershoggoth.png')

def wyrm(name, seed, bone, membrane, horn, eye):
    im=Image.new('RGBA',(128,64))
    parts=[
        (0,0,8,6,14,bone),(46,0,4,4,7,bone),(0,23,6,5,6,bone),
        (26,23,4,3,4,bone),(24,34,4,1,4,horn),(42,23,1,4,1,horn),(49,23,1,1,2,eye),
        (0,42,11,1,9,membrane),(46,34,12,1,1,horn),(42,44,8,1,6,membrane),
        (70,42,8,1,1,horn),(72,0,3,3,9,bone),(99,0,2,2,8,horn)
    ]
    for i, (u,v,w,h,z,c) in enumerate(parts):
        cuboid(im,seed+i,u,v,w,h,z,c)
    d=ImageDraw.Draw(im)
    d.line([(10,47),(17,44),(23,43)],fill=horn,width=1)
    d.line([(15,49),(19,48),(26,47)],fill=horn,width=1)
    d.line([(49,47),(55,45),(60,44)],fill=horn,width=1)
    d.point([(49,25),(50,25),(8,30),(10,30)],fill=eye)
    # Thin chest stripes read as ribs on the rendered model.
    for y in (3,6,9,12):
        d.line([(15,y),(19,y+1),(21,y)],fill=horn,width=1)
    im.save(ROOT/'entity'/f'{name}.png')

wyrm('asorah',405,(54,95,95),(34,117,129),(145,180,158),(159,255,233))
wyrm('dragonminion',733,(49,73,91),(63,112,150),(128,143,166),(126,230,252))

for num,(name,base,shade,highlight) in enumerate([
    ('corflesh','#42795d','#274c45','#aed779'),
    ('abyssal_ghoul_flesh','#407c78','#244854','#82dfb0'),
    ('shoggothflesh_overworld','#315b42','#263329','#9bcd59')
]):
    icon=Image.new('RGBA',(16,16));d=ImageDraw.Draw(icon)
    pts=[(2,7),(4,6),(4,4),(7,5),(9,2),(12,4),(13,8),(11,10),(10,13),(5,14),(2,12)]
    d.polygon(pts,fill=shade)
    d.polygon([(3,8),(6,7),(6,6),(9,6),(10,4),(12,6),(12,8),(9,10),(9,12),(6,13),(3,11)],fill=base)
    d.point([(5,9),(6,10),(7,8),(10+num%2,7),(9,6),(8,11)],fill=highlight)
    icon.save(ROOT/'item'/f'{name}.png')

image=Image.new('RGBA',(16,16)); d=ImageDraw.Draw(image)
d.polygon([(1,8),(4,5),(6,4),(9,4),(12,5),(14,8),(12,11),(9,12),(6,12),(3,11)],fill='#123339')
d.polygon([(2,8),(6,5),(9,5),(13,8),(10,10),(6,11)],fill='#4e8c85')
d.polygon([(6,6),(9,6),(11,8),(9,10),(6,10),(4,8)],fill='#99e7c2')
d.rectangle((7,6,8,10),fill='#192837')
d.point([(6,7),(5,8),(10,8)],fill='#c7ffe0')
image.save(ROOT/'item'/'eoa.png')
