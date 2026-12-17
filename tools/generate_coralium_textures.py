"""Generate original small textures; no upstream or Minecraft asset inputs."""
from pathlib import Path
from PIL import Image, ImageDraw
from math import sin, cos, pi
import sys
a=Path(sys.argv[1]) if len(sys.argv)>1 else Path('src/main/resources/assets/abyssalcraft/textures')
for name in ['coralium_still','coralium_flow']:
 n=16 if name.endswith('still') else 32
 im=Image.new('RGBA',(n,n))
 for y in range(n):
    for x in range(n):
        xx=2*pi*x/n; yy=2*pi*y/n
        q=sin(xx+2*yy)*cos(3*xx-yy)+.46*sin(2*yy)+.2*cos(4*xx+2*yy)
        shimmer=13*max(0,sin(xx-3*yy))**8
        im.putpixel((x,y),(int(26+6*q),int(147+23*q+shimmer),int(153+20*q+shimmer),230))
 im.save(a/'block'/f'{name}.png')
im=Image.new('RGBA',(16,16));d=ImageDraw.Draw(im)
d.polygon([(3,4),(12,4),(12,6),(11,12),(10,13),(5,13),(4,11),(3,6)],fill='#263641')
d.polygon([(4,5),(11,5),(10,11),(9,12),(6,12),(5,11)],fill='#86acb0')
d.rectangle((5,7,10,9),fill='#269b9b')
d.rectangle((5,6,10,7),fill='#65d9c0')
d.rectangle((6,11,9,11),fill='#bfd2cf')
d.line((3,4,12,4),fill='#c5d2ce',width=1)
d.point((10,5),fill='#e8f4e3')
im.save(a/'item/liquid_coralium_bucket.png')
