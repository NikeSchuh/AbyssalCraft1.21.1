"""Reproduce the original 1.21.1 Cha'garoth basalt and coral atlas. No external images."""
from pathlib import Path
from PIL import Image, ImageDraw
from random import Random

def make(out):
    canvas = Image.new("RGBA", (224, 128))
    d = ImageDraw.Draw(canvas)
    # tex-u, tex-v, width, height, depth, RGB, variation
    cuboids = (
        (0,0,30,7,26,(52,26,34),7), (0,37,22,43,16,(79,28,44),11),
        (80,38,16,22,3,(101,42,45),12),(138,0,24,11,13,(104,46,49),13),
        (122,34,4,17,3,(179,51,60),20),(0,100,14,11,12,(118,45,57),12),
        (55,100,10,9,10,(100,35,51),12),(105,100,12,3,8,(79,29,39),8),
        (155,101,2,2,1,(255,193,119),8),(165,100,3,6,3,(205,110,73),10),
        (141,63,4,4,14,(102,42,58),14),(185,63,3,3,7,(154,53,60),14),
    )
    for u,v,w,h,z,rgb,noise in cuboids:
        gen = Random(53*u + 17*v + 1209)
        faces=((u+z,v,w,z,14), (u+z+w,v,w,z,-8),
                (u,v+z,z,h,-8),(u+z,v+z,w,h,4),
                (u+z+w,v+z,z,h,-9),(u+2*z+w,v+z,w,h,-5))
        for x,y,width,height,lit in faces:
            for i in range(width):
                for j in range(height):
                    jitter = gen.randint(-noise,noise)
                    shade = lit + jitter + (9 if j < height//3 else -2)
                    # Chipped, blocky streaks read clearly at lower mip resolutions.
                    if width > 5 and (i+gen.choice([0,0,1])) % 6 == 0:
                        shade -= 9
                    if j == 0 or i == 0:
                        shade += 5
                    px = tuple(max(0,min(255,c + shade)) for c in rgb)
                    canvas.putpixel((x+i,y+j), (*px,255))
    # Pale leading-edge ribs over red inner seams.
    for y in range(44,59,3):
        d.line([(84,y),(88,y+1),(91,y+2),(96,y+1)],fill=(152,71,63),width=1)
    for x,y in [(128,41),(130,54),(127,47),(128,45),(129,48)]:
        d.point((x,y),fill=(255,127,82))
    d.line([(13,115),(15,116),(16,116),(17,115)],fill=(251,130,97),width=1)
    d.line([(19,115),(20,116),(22,116),(23,115)],fill=(251,130,97),width=1)
    d.rectangle((156,102,157,103),fill=(255,224,153))
    d.point((158,103),fill=(255,240,201))
    out.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out)

if __name__ == "__main__":
    root = Path(__file__).resolve().parents[1]
    make(root / "src/main/resources/assets/abyssalcraft/textures/entity/chagaroth.png")
