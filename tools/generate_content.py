"""Generate the AbyssalCraft content slice. No legacy asset bytes are used."""
from pathlib import Path
import itertools,json,random,struct,zlib,sys
ROOT=Path(__file__).resolve().parents[1]
R=ROOT/'src/main/resources'
A=R/'assets/abyssalcraft'
D=R/'data/abyssalcraft'
JAVA=ROOT/'src/main/java/com/shinoow/abyssalcraft/content'
JAVA.mkdir(parents=True,exist_ok=True)
BLOCKS={}
ITEMS={}
PALETTES={
 'dark':(52,46,74),'abyss':(73,98,68),'dread':(112,47,51),'elysian':(89,131,144),
 'cor':(57,117,128),'eth':(184,175,132),'omothol':(98,81,120),'mono':(54,48,53),
 'dark_wood':(87,67,103),'dark_leaf':(75,58,115),'red_wood':(115,50,53),
 'red_leaf':(154,58,61),'stone':(119,119,124),'gold':(227,176,57),'sand':(113,131,82),
 'dirt':(92,50,48),'red_grass':(134,67,64),'white':(174,184,179),'amber':(187,112,58),
}
def block(id,name,pal,h=1.65,r=12,style='rock',drop=None,level=0,xp=None,base=None,tool='pickaxe',light=0):
 assert id not in BLOCKS
 BLOCKS[id]=dict(name=name,pal=pal,h=h,r=r,style=style,drop=drop,level=level,xp=xp,base=base,tool=tool,light=light)
def stone(id,name,pal,cobble,h,r,level=0):
 block(id,name,pal,h,r,drop=cobble,level=level)
 block(cobble,name+' Cobblestone' if name.endswith('stone') else name+' Cobblestone',pal,h,r,style='cobble',level=level)
stone('darkstone','Darkstone','dark','darkstone_cobble',1.65,12)
stone('abystone','Abyssal Stone','abyss','abyssalcobblestone',1.8,12,2)
BLOCKS['abyssalcobblestone']['name']='Abyssal Cobblestone'
stone('dreadstone','Dreadstone','dread','dreadstonecobblestone',2.5,20,3)
stone('elysian_stone','Elysian Stone','elysian','elysian_cobblestone',2.5,20,3)
BLOCKS['elysian_cobblestone']['name']='Elysian Cobblestone'
stone('cstone','Coralium Stone','cor','coraliumcobblestone',1.5,10)
BLOCKS['coraliumcobblestone']['name']='Coralium Cobblestone'
for spec in [('omotholstone','Omothol Stone','omothol',10,12,3),('monolithstone','Monolith Stone','mono',6,24,0),
 ('ethaxium','Ethaxium','eth',100,1200,3)]:
 id,name,pal,h,r,l=spec;block(id,name,pal,h,r,level=l)
for id,name,pal,source,variants,level in [
 ('darkstone_brick','Darkstone Bricks','dark','darkstone',('chiseled_darkstone_brick','cracked_darkstone_brick'),'0'),
 ('abybrick','Abyssal Stone Bricks','abyss','abystone',('chiseled_abyssal_stone_brick','cracked_abyssal_stone_brick'),'2'),
 ('dreadbrick','Dreadstone Bricks','dread','dreadstone',('chiseled_dreadstone_brick','cracked_dreadstone_brick'),'3'),
 ('elysian_stone_brick','Elysian Stone Bricks','elysian','elysian_stone',('chiseled_elysian_stone_brick','cracked_elysian_stone_brick'),'3'),
 ('cstonebrick','Coralium Stone Bricks','cor','cstone',('chiseled_coralium_stone_brick','cracked_coralium_stone_brick'),'0'),
 ('ethaxiumbrick','Ethaxium Bricks','eth','ethaxium',('chiseled_ethaxium_brick','cracked_ethaxium_brick'),'3')]:
 t=BLOCKS[source];block(id,name,pal,t['h'],t['r'],style='brick',level=int(level),base=source)
 for style,variant in zip(('chiseled','cracked'),variants):
  block(variant,style.title()+' '+name,pal,t['h'],t['r'],style=style,level=int(level),base=id)
block('dsglow','Glowing Darkstone Bricks','dark',1.65,12,style='glow',base='darkstone_brick',light=12)
for id,name,base,style in [
 ('darkstoneslab1','Darkstone Slab','darkstone','slab'),
 ('darkbrickslab1','Darkstone Brick Slab','darkstone_brick','slab'),('dbstairs','Darkstone Brick Stairs','darkstone_brick','stairs'),
 ('darkcobbleslab1','Darkstone Cobblestone Slab','darkstone_cobble','slab'),('dcstairs','Darkstone Cobblestone Stairs','darkstone_cobble','stairs'),
 ('abyslab1','Abyssal Stone Brick Slab','abybrick','slab'),('abystairs','Abyssal Stone Brick Stairs','abybrick','stairs'),
 ('dreadbrickslab1','Dreadstone Brick Slab','dreadbrick','slab'),('dreadbrickstairs','Dreadstone Brick Stairs','dreadbrick','stairs'),
 ('cstonebrickslab1','Coralium Stone Brick Slab','cstonebrick','slab'),('cstonebrickstairs','Coralium Stone Brick Stairs','cstonebrick','stairs'),
 ('ethaxiumbrickslab1','Ethaxium Brick Slab','ethaxiumbrick','slab'),('ethaxiumbrickstairs','Ethaxium Brick Stairs','ethaxiumbrick','stairs')]:
 t=BLOCKS[base];block(id,name,t['pal'],t['h'],t['r'],style=style,base=base,level=t['level'])
for id,name,pal,h,r,drop,l,xp,base in [
 ('abyore','Abyssalnite Ore','elysian',3,6,None,2,None,None),
 ('coraliumore','Coralium Ore','cor',3,6,'coralium',2,(0,2),None),
 ('coraliumstone','Coralium Infused Stone','cor',3,6,'cpearl',3,(2,5),None),
 ('abycorore','Abyssal Coralium Ore','cor',3,6,'coralium',3,(0,2),'abystone'),
 ('abydreadore','Dreadlands Abyssalnite Ore','elysian',2.5,20,None,3,None,'dreadstone'),
 ('dreadore','Dreaded Abyssalnite Ore','dread',2.5,20,None,3,None,'dreadstone'),
 ('abyssal_abyssalnite_ore','Abyssal Abyssalnite Ore','elysian',3,6,None,2,None,'abystone'),
 ('abypcorore','Pearlescent Coralium Ore','white',8,10,'cpearl',3,(2,5),'abystone'),
 ('abylcorore','Liquified Coralium Ore','cor',10,12,None,3,None,'abystone'),
 ('abyiroore','Abyssal Iron Ore','amber',3,6,'minecraft:raw_iron',2,None,'abystone'),
 ('abygolore','Abyssal Gold Ore','gold',3,6,'minecraft:raw_gold',2,None,'abystone'),
 ('abydiaore','Abyssal Diamond Ore','cor',3,6,'minecraft:diamond',3,(3,7),'abystone'),
 ('abynitore','Abyssal Nitre Ore','white',3,6,'nitre',2,(0,2),'abystone'),
 ('nitreore','Nitre Ore','white',3,6,'nitre',2,(0,2),None)]:
 block(id,name,pal,h,r,style='ore',drop=drop,level=l,xp=xp,base=base)
for id,name,pal in [('abyblock','Block of Abyssalnite','elysian'),('corblock','Block of Refined Coralium','cor'),
 ('dreadiumblock','Block of Dreadium','dread'),('ethaxiumblock','Block of Ethaxium','eth')]:
 block(id,name,pal,5,9,style='metal',level=2)
block('psdl','Dreadlands Infused Powerstone','dread',50,1200,style='glow',level=3,light=9)
block('dreadlandsdirt','Dreadlands Dirt','dirt',.5,.5,style='soil',tool='shovel')
block('dreadgrass','Dreadlands Grass','red_grass',.6,.6,style='grass',drop='dreadlandsdirt',tool='shovel')
block('abyssalsand','Abyssal Sand','sand',.5,.5,style='sand',tool='shovel')
block('abyssalsandglass','Abyssal Sand Glass','abyss',.3,.3,style='glass',tool=None)
for log,leaves,plank,sapling,prefix,wood,leaf,base in [
 ('dltlog','dltleaves','dltplank','dltsapling','Darklands Oak','dark_wood','dark_leaf','content_darklands_oak'),
 ('dreadlog','dreadleaves','dreadplanks','dreadsapling','Dreadwood','red_wood','red_leaf','content_dreadwood')]:
 block(log,prefix+' Log',wood,2,2,style='log',tool='axe')
 block(leaves,prefix+' Leaves',leaf,.2,.2,style='leaves',tool='hoe',drop=sapling)
 block(plank,prefix+' Planks',wood,2,3,style='plank',tool='axe',base=log)
 block(sapling,prefix+' Sapling',leaf,0,0,style='sapling',tool=None,base=base)
for id,name,base,style in [('dltstairs','Darklands Oak Stairs','dltplank','stairs'),
 ('dltslab1','Darklands Oak Slab','dltplank','slab'),('dreadwood_stairs','Dreadwood Stairs','dreadplanks','stairs'),
 ('dreadwood_slab1','Dreadwood Slab','dreadplanks','slab')]:
 t=BLOCKS[base];block(id,name,t['pal'],2,3,style=style,base=base,tool='axe')
block('shoggothblock','Shoggoth Ooze','abyss',.65,2.0,style='soil',tool='shovel')

def item(id,name,pal,style,stacks=64,tier=None,kind=None):
 assert id not in ITEMS and id not in BLOCKS
 ITEMS[id]=dict(name=name,pal=pal,style=style,stacks=stacks,tier=tier,kind=kind)
for id,name,p,s in [
 ('abyingot','Abyssalnite Ingot','elysian','ingot'),('cingot','Refined Coralium Ingot','cor','ingot'),
 ('dreadiumingot','Dreadium Ingot','dread','ingot'),('ethaxiumingot','Ethaxium Ingot','eth','ingot'),
 ('nugget_abyssalnite','Abyssalnite Nugget','elysian','nugget'),('nugget_coralium','Refined Coralium Nugget','cor','nugget'),
 ('nugget_dreadium','Dreadium Nugget','dread','nugget'),('nugget_ethaxium','Ethaxium Nugget','eth','nugget'),
 ('coralium','Coralium Gem','cor','gem'),('cpearl','Coralium Pearl','cor','orb'),
 ('cchunk','Chunk of Coralium','cor','gem'),('cbrick','Coralium Brick','cor','ingot'),('ethbrick','Ethaxium Brick','eth','ingot'),
 ('platec','Coralium Plate','cor','plate'),('dreadplate','Dreadium Plate','dread','plate'),
 ('dreadshard','Dreaded Shard of Abyssalnite','dread','shard'),('dreadfragment','Dread Fragment','dread','gem'),
 ('nitre','Nitre','white','dust'),('sulfur','Sulfur','gold','dust'),('lifecrystal','Life Crystal','dread','gem'),
 ('shadowfragment','Shadow Fragment','dark','shard'),('shadowshard','Shadow Shard','omothol','shard'),
 ('shadowgem','Shadow Gem','dark','gem'),('oblivionshard','Oblivion Shard','omothol','shard'),
 ('oc','Oblivion Catalyst','omothol','orb'),('dreadkey','Dread Plagued Gateway Key','dread','key'),
 ('ghoul_flesh','Ghoul Flesh','abyss','hide'),('omotholflesh','Omothol Ghoul Flesh','omothol','hide'),
 ('dreaded_ghoul_flesh','Dreaded Ghoul Flesh','dread','hide'),('shadow_ghoul_flesh','Shadow Ghoul Flesh','dark','hide'),
 ('shoggothflesh_abyssal','Abyssal Shoggoth Flesh','abyss','hide'),('shoggothflesh_dreaded','Dreaded Shoggoth Flesh','dread','hide'),
 ('shoggothflesh_omothol','Omothol Shoggoth Flesh','omothol','hide'),('shoggothflesh_shadow','Shadow Shoggoth Flesh','dark','hide'),
 ('skin_abyssalwasteland','Skin of the Abyssal Wasteland','abyss','hide'),('skin_dreadlands','Skin of the Dreadlands','dread','hide'),
 ('skin_omothol','Skin of Omothol','omothol','hide'),('eldritchscale','Eldritch Scale','mono','hide'),
 ('essence_abyssalwasteland','Abyssal Wasteland Essence','abyss','orb'),('essence_dreadlands','Dreadlands Essence','dread','orb'),
 ('essence_omothol','Omothol Essence','omothol','orb'),('gatekeeperessence','Essence of the Gatekeeper','omothol','gem')]:
 item(id,name,p,s,1 if id=='dreadkey' else 64)
for n in range(2,10):item(f'ccluster{n}',f'Coralium Gem Cluster ({n})','cor','cluster')
TIERS={
 'ABYSSALNITE': (1261,10,4,12,'abyingot','Abyssalnite','elysian',('apick','aaxe','ashovel','asword','ahoe')),
 'CORALIUM': (1800,12,5,13,'cingot','Refined Coralium','cor',('corpick','coraxe','corshovel','corsword','corhoe')),
 'DREADIUM': (2300,14,6,14,'dreadiumingot','Dreadium','dread',('dreadiumpickaxe','dreadiumaxe','dreadiumshovel','dreadiumsword','dreadiumhoe')),
 'ETHAXIUM': (2800,16,8,20,'ethaxiumingot','Ethaxium','eth',('ethaxiumpickaxe','ethaxiumaxe','ethaxiumshovel','ethaxiumsword','ethaxiumhoe')),
}
for tier,(uses,speed,damage,enchant,ingot,name,pal,ids) in TIERS.items():
 for id,kind in zip(ids,('pickaxe','axe','shovel','sword','hoe')):
  item(id,name+' '+kind.title(),pal,kind,tier=tier,kind=kind)

def dump(path,obj):
 path.parent.mkdir(parents=True,exist_ok=True)
 path.write_text(json.dumps(obj,indent=2,ensure_ascii=False)+'\n')
def ns(id): return id if ':' in id else f'abyssalcraft:{id}'
def tex(id): return 'abyssalcraft:block/'+id
def model(id): return 'abyssalcraft:block/'+id
MAP={
 'dark':'COLOR_BLACK','abyss':'COLOR_GREEN','dread':'COLOR_RED','elysian':'COLOR_LIGHT_BLUE',
 'cor':'COLOR_CYAN','eth':'SAND','omothol':'COLOR_PURPLE','mono':'COLOR_BLACK',
 'dark_wood':'COLOR_PURPLE','dark_leaf':'COLOR_PURPLE','red_wood':'COLOR_RED','red_leaf':'COLOR_RED',
 'stone':'STONE','gold':'GOLD','sand':'SAND','dirt':'DIRT','red_grass':'COLOR_RED','white':'COLOR_LIGHT_GRAY',
 'amber':'COLOR_ORANGE'
}
SOUNDS={'log':'WOOD','plank':'WOOD','leaves':'GRASS','sapling':'GRASS','soil':'GRAVEL',
        'grass':'GRASS','sand':'SAND','glass':'GLASS','metal':'METAL'}
def java():
 s=(ROOT/'tools/content_class.java.in').read_text()+'\n'
 for tier,(uses,speed,dmg,enchant,ingot,*_) in TIERS.items():
  s+=f'    private static final Tier {tier} = new MaterialTier({uses}, {speed}.0F, {dmg}.0F, {enchant}, "{ingot}");\n'
 s+='\n    static {\n'
 for id,t in BLOCKS.items():
  style=t['style'];sound=SOUNDS.get(style,'WOOD' if t['tool']=='axe' else 'STONE')
  c='true' if t['tool']=='pickaxe' else 'false'
  p=f'properties(MapColor.{MAP[t["pal"]]}, {t["h"]}F, {t["r"]}F, SoundType.{sound}, {c}, {t["light"]})'
  if style in ('leaves','sapling','glass'):p+='.noOcclusion()'
  if style=='leaves': p+='.randomTicks()'
  if style=='sapling': p+='.noCollission().randomTicks()'
  expr={
   'log':f'new RotatedPillarBlock({p})',
   'leaves':f'new ContentLeaves({p})',
   'sapling':f'new ContentSapling("{t["base"]}", {p})',
   'stairs':f'new ContentStairs(block("{t["base"]}"), {p})',
   'slab':f'new SlabBlock({p})',
   'sand':f'new ColoredFallingBlock(new ColorRGBA(0xFF718352), {p})',
   'glass':f'new ContentGlass({p})',
  }.get(style,f'new Block({p})')
  if t['xp']:expr=f'new DropExperienceBlock(UniformInt.of({t["xp"][0]}, {t["xp"][1]}), {p})'
  s+=f'        block("{id}", () -> {expr});\n'
 for id,t in ITEMS.items():
  kind=t['kind'];tier=t['tier']
  p='new Item.Properties()'+('.stacksTo(1)' if t['stacks']==1 else '')
  if kind:
   clazz=kind.title()+'Item'
   damage,speed={'pickaxe':('1.0F','-2.8F'),'axe':('5.0F','-3.0F'),'shovel':('1.5F','-3.0F'),
    'sword':('3','-2.4F'),'hoe':('-2.0F','-1.0F')}[kind]
   expr=f'new {clazz}({tier}, {p}.attributes({clazz}.createAttributes({tier}, {damage}, {speed})))'
  else:expr=f'new Item({p})'
  s+=f'        addItem("{id}", () -> {expr});\n'
 s+='''        TABS.register("content", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.abyssalcraft.content"))
                .icon(() -> item("abyingot").getDefaultInstance())
                .displayItems((parameters, output) -> TAB_ITEMS.forEach(ref -> output.accept(ref.get())))
                .build());
    }
}
'''
 (JAVA/'Content.java').write_text(s)
java()

def png(file,pixels,w=16,h=16):
 def chunk(name,data):return struct.pack('>I',len(data))+name+data+struct.pack('>I',zlib.crc32(name+data)&0xffffffff)
 scan=b''.join(b'\x00'+bytes(v for pixel in pixels[y*w:(y+1)*w] for v in pixel) for y in range(h))
 file.parent.mkdir(parents=True,exist_ok=True)
 file.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,6,0,0,0))
                  +chunk(b'IDAT',zlib.compress(scan,9))+chunk(b'IEND',b''))
def tone(base,m):
 return tuple(max(0,min(255,round(c*m))) for c in base)
def block_texture(id,t,variant=''):
 rng=random.Random('abyssalcraft-content:'+id+variant)
 style=t['style'];primary=PALETTES[t['pal']];color=primary
 if style=='ore': color=PALETTES[BLOCKS[t['base']]['pal']] if t['base'] else PALETTES['stone']
 if style=='grass' and variant in ('side','bottom'):color=PALETTES['dirt']
 if style=='log' and variant=='top':color=tone(primary,1.24)
 cells=[(rng.randrange(16),rng.randrange(16),rng.uniform(.8,1.05)) for _ in range(13)]
 ore=[(rng.randrange(2,14),rng.randrange(2,14)) for _ in range(5)]
 pixels=[]
 for y in range(16):
  for x in range(16):
   pattern=min(cells,key=lambda p:(p[0]-x)**2+(p[1]-y)**2)[2]
   m=pattern+rng.uniform(-.12,.1);rgb=color;a=255
   if style in ('brick','cracked','chiseled','glow'):
    xx=(x+4*(y//5))%8
    if y%5==0 or xx==0:m=.48
    elif y%5==1 or xx==1:m+=.19
    if style=='cracked' and (x-2*y)%13 in (0,1):m*=.69
    if style=='chiseled' and abs(7.5-x)+abs(7.5-y) in (4,5):m+=.38
    if style=='glow' and (xx,y%5) in ((3,2),(4,2),(4,3)):
     rgb=(134,119,226) if id=='dsglow' else (224,99,111);m=1.0
   if style=='cobble':
    nearer=sorted(((p[0]-x)**2+(p[1]-y)**2 for p in cells))
    if nearer[1]-nearer[0]<7:m*=.68
   if style=='metal':
    m+=.18*(x<3 or y<3)-.19*(x>12 or y>12)
   if style=='ore':
    dist=min(abs(px-x)+abs(py-y) for px,py in ore)
    if dist<=2: rgb=tone(primary,1.4);m=.82+.19*(dist<2)+rng.uniform(-.13,.14)
   if style=='leaf' or style=='leaves':
    if rng.random()<.19:a=0
    m+=.18*(x+y)%3 / 3
   if style=='log':
    if variant=='top':m+=.17*(max(abs(7.5-x),abs(7.5-y))%3<1.6)-.31*(x in (0,15) or y in (0,15))
    else:m+=.17*(x%5==0)-.21*(x%6==1)
   if style=='plank':
    m+=.20*(y%4==1)-.37*(y%4==0 or x==(3*(y//4))%16)
   if style=='grass' and (variant=='top' or (variant=='side' and y<rng.choice([3,3,4,5]))):rgb=primary;m+=.13
   if style=='sapling':
    a=255 if ((x-7.5)**2/20+(y-6)**2/17<1 and rng.random()<.86) or x in (7,8) and 7<=y<=14 else 0
    if y>=7 and x in (7,8):rgb=(96,70,53);m=.91
   if style=='glass':
    if x not in (0,15) and y not in (0,15):
     m+=.38*(x+y in (12,13,16));a=105 if x+y in (12,13,16) else 32
   pixels.append((*tone(rgb,m),a))
 png(A/'textures/block'/f'{id}{("_"+variant) if variant else ""}.png',pixels)
def item_texture(id,t):
 rng=random.Random('abyssalcraft-content:'+id);base=PALETTES[t['pal']];style=t['style'];px=[]
 def shaft(x,y):return abs(x+y-15.5)<1.9 and 4<=x<=12 and 4<=y<=12
 for y in range(16):
  for x in range(16):
   X=x-7.5;Y=y-7.5
   rgb=base;edge=False
   if style=='ingot':
    z=(x+2*y)/3; keep=4<=y<=11 and 2<=x<=14 and 4<=z<=11
    edge=y in (4,11) or x in (2,14)
   elif style=='plate':
    keep=2<=x<=13 and 3<=y<=12 and abs(X)+abs(Y)<9;edge=x in (2,13) or y in (3,12)
   elif style=='nugget':
    keep=abs(X)+abs(Y)*1.1<4.2;edge=abs(X)+abs(Y)>3
   elif style=='gem' or style=='shard':
    keep=(abs(X+(y-7)*.30)*1.28+abs(Y)*.84)<(6.7 if style=='gem' else 5.0)
    edge=(abs(X+(y-7)*.30)*1.28+abs(Y)*.84)>4.4
   elif style=='orb':
    keep=X**2+Y**2<34;edge=X**2+Y**2>24
   elif style=='hide':
    keep=abs(X)+abs(Y)*.68<6.2 and rng.random()>.06;edge=abs(X)+abs(Y)*.68>5
   elif style=='dust':
    keep=abs(X)*.65+abs(Y-.9)<4.4 and rng.random()>.145;edge=abs(X)>4
   elif style=='cluster':
    n=int(id[-1]);circles=[(5,8,3),(10,7,3),(8,5,3),(6,11,2),(10,11,2),(4,5,2),(11,4,2),(4,11,2),(8,9,2)]
    dis=min((x-u)**2+(y-v)**2-r**2 for u,v,r in circles[:n])
    keep=dis<=0;edge=dis>-2
   elif style=='key':
    keep=shaft(x,y) or (x-12)**2+(y-3)**2<7 or (3<=x<=6 and 9<=y<=13)
    if (x-12)**2+(y-3)**2<2:keep=False
   else:
    # Each tool gets a unique silhouette and a common handle. It is not a recolor of the upstream art.
    handle=shaft(x,y) or (2<=x<=4 and 11<=y<=13);head=False
    if style=='pickaxe':head=9<=x<=14 and 1<=y<=7 and ((x-11)**2+(y-4)**2<13 and abs(x-y-8)<2.7 or y<3)
    if style=='axe':head=9<=x<=14 and 1<=y<=7 and abs(x-10.5)+abs(y-4)*.52<4.0
    if style=='shovel':head=9<=x<=14 and 1<=y<=7 and abs(x-11.3)*.65+abs(y-3.4)*.62<2.8
    if style=='hoe':head=10<=x<=14 and 2<=y<=7 and (y<=3 or x>12)
    if style=='sword':head=7<=x<=14 and 1<=y<=8 and (abs(x+y-15)<2.4 or abs(x-y)<1.2 and abs(x-7)<2)
    if handle and not head:rgb=(111,76,45)
    keep=handle or head
   m=1.03+.25*(x+y<14)+rng.uniform(-.12,.14)
   if edge:m*=.69
   if style in ('gem','shard','orb') and (x-6)**2+(y-5)**2<=3:m+=.38
   px.append((*tone(rgb,m),255 if keep else 0))
 png(A/'textures/item'/f'{id}.png',px)

def block_json(id,t):
 style=t['style'];base=t['base'];texture=id if style not in ('slab','stairs') else base
 bmodel=A/'models/block'
 if style in ('slab','stairs','log','grass'):
  rotation={}
  if style=='log':
   block_texture(id,t);block_texture(id,t,'top')
   dump(bmodel/f'{id}.json',{'parent':'minecraft:block/cube_column','textures':{'side':tex(id),'end':tex(id+'_top')}})
   dump(bmodel/f'{id}_horizontal.json',{'parent':'minecraft:block/cube_column_horizontal','textures':{'side':tex(id),'end':tex(id+'_top')}})
   rotation={'axis=x':{'model':model(id+'_horizontal'),'x':90,'y':90},
             'axis=y':{'model':model(id)},'axis=z':{'model':model(id+'_horizontal'),'x':90}}
  if style=='grass':
   for v in ('side','top'):block_texture(id,t,v)
   dump(bmodel/f'{id}.json',{'parent':'minecraft:block/cube_bottom_top','textures':{
    'side':tex(id+'_side'),'top':tex(id+'_top'),'bottom':tex(t['drop'])}})
   rotation={'':{'model':model(id)}}
  if style=='slab':
   for name,parent in [(id,'slab'),(id+'_top','slab_top')]:
    dump(bmodel/f'{name}.json',{'parent':'minecraft:block/'+parent,'textures':dict.fromkeys(('bottom','top','side'),tex(texture))})
   rotation={'type=bottom':{'model':model(id)},'type=top':{'model':model(id+'_top')},'type=double':{'model':model(base)}}
  if style=='stairs':
   for postfix,parent in [('', 'stairs'),('_inner','inner_stairs'),('_outer','outer_stairs')]:
    dump(bmodel/f'{id}{postfix}.json',{'parent':'minecraft:block/'+parent,'textures':dict.fromkeys(('bottom','top','side'),tex(texture))})
   for face,half,shape in itertools.product(('east','south','west','north'),('bottom','top'),
    ('straight','inner_left','inner_right','outer_left','outer_right')):
    rot=('east','south','west','north').index(face)*90
    if shape.endswith('left'):rot-=90
    if shape!='straight' and half=='top':rot+=90
    m=model(id if shape=='straight' else id+'_'+shape.split('_')[0])
    rotation[f'facing={face},half={half},shape={shape}']={'model':m,'uvlock':True}
    if half=='top':rotation[f'facing={face},half={half},shape={shape}']['x']=180
    if rot%360:rotation[f'facing={face},half={half},shape={shape}']['y']=rot%360
  dump(A/'blockstates'/f'{id}.json',{'variants':rotation})
 else:
  if style=='sapling':
   spec={'parent':'minecraft:block/cross','textures':{'cross':tex(id)},'render_type':'minecraft:cutout'}
  else:
   spec={'parent':'minecraft:block/cube_all','textures':{'all':tex(id)}}
   if style=='leaves':spec['render_type']='minecraft:cutout_mipped'
   if style=='glass':spec['render_type']='minecraft:translucent'
  dump(bmodel/f'{id}.json',spec)
  dump(A/'blockstates'/f'{id}.json',{'variants':{'':{'model':model(id)}}})
  block_texture(id,t)
 if style=='sapling':
  dump(A/'models/item'/f'{id}.json',{'parent':'minecraft:item/generated','textures':{'layer0':tex(id)}})
 else:
  dump(A/'models/item'/f'{id}.json',{'parent':model(id)})
SILK={'condition':'minecraft:match_tool','predicate':{'predicates':{
 'minecraft:enchantments':[{'enchantments':'minecraft:silk_touch','levels':{'min':1}}]}}}
def give(id,func=None):
 o={'type':'minecraft:item','name':ns(id)}
 if func:o['functions']=func
 return o
def loot(id,t):
 drop=t['drop']
 spec=give(id)
 if drop:
  fun=[]
  if id in ('coraliumore','abycorore','abynitore','nitreore','abypcorore'):
   fun.append({'function':'minecraft:set_count','count':{'type':'minecraft:uniform','min':1,'max':2 if id=='abypcorore' else 3}})
  if t['style']=='ore':
   fun.append({'function':'minecraft:apply_bonus','enchantment':'minecraft:fortune','formula':'minecraft:ore_drops'})
  fun.append({'function':'minecraft:explosion_decay'})
  if t['style']=='leaves':
   shears={'condition':'minecraft:match_tool','predicate':{'items':'minecraft:shears'}}
   spec={'type':'minecraft:alternatives','children':[{**give(id),'conditions':[
        {'condition':'minecraft:any_of','terms':[SILK,shears]}]},
      {**give(drop),'conditions':[{'condition':'minecraft:random_chance','chance':.05},
         {'condition':'minecraft:survives_explosion'}]}]}
  else:spec={'type':'minecraft:alternatives','children':[
    {**give(id),'conditions':[SILK]},give(drop,fun)]}
 if t['style']=='slab':
  spec['functions']=[{'function':'minecraft:set_count','count':2,'conditions':[
    {'condition':'minecraft:block_state_property','block':ns(id),'properties':{'type':'double'}}]},
    {'function':'minecraft:explosion_decay'}]
 pool={'rolls':1,'entries':[spec]}
 if not drop and t['style']!='slab':pool['conditions']=[{'condition':'minecraft:survives_explosion'}]
 dump(D/'loot_table/blocks'/f'{id}.json',{'type':'minecraft:block','pools':[pool]})
names={'itemGroup.abyssalcraft.content':'AbyssalCraft Materials'}
for id,t in BLOCKS.items():
 block_json(id,t);loot(id,t);names['block.abyssalcraft.'+id]=t['name']
for id,t in ITEMS.items():
 item_texture(id,t)
 dump(A/'models/item'/f'{id}.json',{'parent':'minecraft:item/'+('handheld' if t['kind'] else 'generated'),
  'textures':{'layer0':'abyssalcraft:item/'+id}})
 names['item.abyssalcraft.'+id]=t['name']
dump(A/'lang'/'en_us.json',names)

def tags(reg,id,values):
 n,p=ns(id).split(':',1)
 dump(R/'data'/n/f'tags/{reg}'/f'{p}.json',{'replace':False,'values':[v if v.startswith('#') else ns(v) for v in values]})
for tool in ('pickaxe','axe','shovel','hoe'):
 tags('block',f'minecraft:mineable/{tool}',[id for id,t in BLOCKS.items() if t['tool']==tool])
tags('block','minecraft:needs_iron_tool',[id for id,t in BLOCKS.items() if t['level']==2])
tags('block','minecraft:needs_diamond_tool',[id for id,t in BLOCKS.items() if t['level']==3])
tags('block','minecraft:logs',['dltlog','dreadlog'])
tags('block','minecraft:logs_that_burn',['dltlog','dreadlog'])
tags('block','minecraft:leaves',['dltleaves','dreadleaves'])
tags('block','minecraft:planks',['dltplank','dreadplanks'])
tags('block','minecraft:dirt',['dreadlandsdirt','dreadgrass'])
tags('block','minecraft:saplings',['dltsapling','dreadsapling'])
tags('block','minecraft:sand',['abyssalsand'])
tags('item','minecraft:logs',['dltlog','dreadlog'])
tags('item','minecraft:logs_that_burn',['dltlog','dreadlog'])
tags('item','minecraft:leaves',['dltleaves','dreadleaves'])
tags('item','minecraft:planks',['dltplank','dreadplanks'])
tags('item','minecraft:saplings',['dltsapling','dreadsapling'])
for _,(_,_,_,_,ingot,*__) in TIERS.items():
 tags('block',f'incorrect_for_{ingot}_tool',['#minecraft:incorrect_for_diamond_tool'])
for mat,ing,nu,bl,ore in [
 ('abyssalnite','abyingot','nugget_abyssalnite','abyblock',['abyore','abydreadore','abyssal_abyssalnite_ore']),
 ('refined_coralium','cingot','nugget_coralium','corblock',['coraliumore','abycorore','abypcorore','abylcorore']),
 ('dreadium','dreadiumingot','nugget_dreadium','dreadiumblock',['dreadore']),
 ('ethaxium','ethaxiumingot','nugget_ethaxium','ethaxiumblock',[])]:
 for reg,prefix,vals in [('item','ingots',[ing]),('item','nuggets',[nu]),('item','storage_blocks',[bl]),
  ('block','storage_blocks',[bl]),('block','ores',ore),('item','ores',ore)]:
  if vals:tags(reg,'c:'+prefix+'/'+mat,vals)

def recipe(id,kind,**props):dump(D/'recipe/content'/f'{id}.json',{'type':'minecraft:'+kind,**props})
def ing(v):return {'item':ns(v)} if not v.startswith('#') else {'tag':v[1:]}
def result(r,n):return {'id':ns(r),'count':n}
def shaped(id,pattern,key,out,n=1,category='building'):
 recipe(id,'crafting_shaped',category=category,pattern=pattern,key={k:ing(v) for k,v in key.items()},result=result(out,n))
def shapeless(id,items,out,n=1,category='misc'):
 recipe(id,'crafting_shapeless',category=category,ingredients=list(map(ing,items)),result=result(out,n))
def furnace(id,src,out,xp=.1):
 for kind,time in [('smelting',200),('blasting',100)]:
  recipe(id+'_from_'+kind,kind,category='blocks' if out in BLOCKS else 'misc',
         ingredient=ing(src),result=result(out,1),experience=xp,cookingtime=time)
for id,t in BLOCKS.items():
 style=t['style'];base=t['base'];drop=t['drop']
 if style=='rock' and drop:furnace(id,drop,id)
 if style=='brick':shaped(id,['##','##'],{'#':base},id,4)
 if style=='plank':shapeless(id,[base],id,4,'building')
 if style=='slab':
  shaped(id,['###'],{'#':base},id,6)
  if t['tool']=='pickaxe':recipe(id+'_stonecutting','stonecutting',ingredient=ing(base),result=result(id,2))
 if style=='stairs':
  shaped(id,['#  ','## ','###'],{'#':base},id,4)
  if t['tool']=='pickaxe':recipe(id+'_stonecutting','stonecutting',ingredient=ing(base),result=result(id,1))
 if style=='chiseled':
  slab=next((k for k,v in BLOCKS.items() if v['style']=='slab' and v['base']==base),None)
  if slab:shaped(id,['#','#'],{'#':slab},id)
 if style=='cracked':furnace(id,base,id)
for id,nugget,storage in [('abyingot','nugget_abyssalnite','abyblock'),('cingot','nugget_coralium','corblock'),
  ('dreadiumingot','nugget_dreadium','dreadiumblock'),('ethaxiumingot','nugget_ethaxium','ethaxiumblock')]:
 shaped(storage,['###']*3,{'#':id},storage)
 shapeless(id+'_from_block',[storage],id,9)
 shaped(id+'_from_nuggets',['###']*3,{'#':nugget},id)
 shapeless(nugget,[id],nugget,9)
for i in range(2,10):
 shapeless(f'ccluster{i}',['coralium']*i,f'ccluster{i}')
 shapeless(f'coralium_from_cluster{i}',[f'ccluster{i}'],'coralium',i)
shaped('coraliumstone',['###','CCC','###'],{'#':'minecraft:stone','C':'ccluster3'},'coraliumstone')
shaped('coraliumstone_compressed',['###','#C#','###'],{'#':'minecraft:stone','C':'ccluster9'},'coraliumstone')
for id,src,out in [
 ('abyingot_overworld','abyore','abyingot'),('abyingot_abyss','abyssal_abyssalnite_ore','abyingot'),
 ('abyingot_dreadlands','abydreadore','abyingot'),('dreadiumingot_ore','dreadore','dreadiumingot'),
 ('cingot_ore','abylcorore','cingot'),('cingot_chunk','cchunk','cingot'),
 ('cbrick_from_stone','cstone','cbrick'),('ethbrick_from_stone','ethaxium','ethbrick'),
 ('abyssalsandglass','abyssalsand','abyssalsandglass')]:
 furnace(id,src,out,.7 if 'ingot' in id else .1)
shaped('cchunk',['###','#S#','###'],{'#':'ccluster9','S':'abystone'},'cchunk')
shapeless('shadowfragment_from_shard',['shadowshard'],'shadowfragment',4)
shaped('shadowshard',['##','##'],{'#':'shadowfragment'},'shadowshard')
shaped('shadowgem',['##','##'],{'#':'shadowshard'},'shadowgem')
shaped('oblivionshard',[' # ','#G#',' # '],{'#':'shadowgem','G':'transmutationgem'},'oblivionshard',category='misc')
shaped('ethaxiumingot_crystal',['###','#C#','###'],{'#':'ethbrick','C':'lifecrystal'},'ethaxiumingot')
shaped('ethaxiumingot_catalyst',[' # ','#C#',' # '],{'#':'ethbrick','C':'oc'},'ethaxiumingot')
shaped('psdl_port_route',[' A ','APA',' A '],{'A':'abyssalcobblestone','P':'cpearl'},'psdl',category='misc')
shapeless('dsglow',['darkstone_brick','minecraft:glowstone_dust'],'dsglow',1,'building')
for _,(_,_,_,_,ingot,_,_,names_) in TIERS.items():
 for id,pat in zip(names_,(['###',' | ',' | '],['##','#|',' |'],['#','|','|'],['#','#','|'],['##',' |',' |'])):
  shaped(id,pat,{'#':ingot,'|':'minecraft:stick'},id,category='equipment')
# Compatibility milestone: replace missing historical hides until fur and structure loot are ported.
for region,stone in [('abyssalwasteland','abyssalcobblestone'),('dreadlands','dreadstonecobblestone'),('omothol','omotholstone')]:
 shapeless('skin_'+region+'_port_route',['minecraft:leather',stone],'skin_'+region)
# Single-sapling growth is backed by the same configured feature used by optional biome additions.
for key,log,leaf,base in [('content_darklands_oak','dltlog','dltleaves',5),('content_dreadwood','dreadlog','dreadleaves',6)]:
 const=lambda n:{'type':'minecraft:constant','value':n}
 provider=lambda name:{'type':'minecraft:simple_state_provider','state':{'Name':ns(name)}}
 feature={'type':'minecraft:tree','config':{'ignore_vines':True,'force_dirt':False,
  'dirt_provider':provider('minecraft:dirt'),'minimum_size':{'type':'minecraft:two_layers_feature_size','limit':1,'lower_size':0,'upper_size':1},
  'trunk_provider':provider(log),'trunk_placer':{'type':'minecraft:straight_trunk_placer','base_height':base,'height_rand_a':2,'height_rand_b':0},
  'foliage_provider':provider(leaf),'foliage_placer':{'type':'minecraft:blob_foliage_placer','radius':const(2),'offset':const(0),'height':3},
  'decorators':[]}}
 dump(D/'worldgen/configured_feature'/f'{key}.json',feature)
dump(ROOT/'content_manifest.json',{'upstream':'3301772d65f114341e743e5afc51ac1befa27cfe','blocks':BLOCKS,'items':ITEMS,
 'external':{'transmutationgem':'ritual worker'}})
