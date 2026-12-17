#!/usr/bin/env python3
# SPDX-License-Identifier: LGPL-3.0-only
"""Author original Dreadlands room tiles. No extracted resources are used."""
from pathlib import Path
import gzip
import json
import struct

DOC = Path(__file__).resolve().parents[1]
OUT = DOC / "src/main/resources/data/abyssalcraft"
STONE = "abyssalcraft:dreadstone"
BRICK = "abyssalcraft:dreadbrick"
CARVED = "abyssalcraft:chiseled_dreadstone_brick"
CRACKED = "abyssalcraft:cracked_dreadstone_brick"
BLACK = "minecraft:polished_blackstone_bricks"
TILE = "minecraft:deepslate_tiles"
PILLAR = "minecraft:polished_blackstone"
AIR = "minecraft:cave_air"
LAMP = "minecraft:soul_lantern"
RED_LAMP = "minecraft:shroomlight"

def tileblock(x,y,z):
    return CRACKED if (x * 7 + y * 13 + z * 17) % 29 in (0,1,3,7) else BRICK

class Tile:
    def __init__(self, width, height):
        self.size = width, height, width
        self.data = {}

    def block(self, x, y, z, name, props=None, nbt=None):
        assert all(0 <= v < l for v, l in zip((x,y,z),self.size)), (x,y,z,self.size)
        self.data[x,y,z] = name,tuple(sorted((props or {}).items())),nbt

    def box(self, xa, ya, za, xb, yb, zb, block, props=None):
        for y in range(ya,yb+1):
            for z in range(za,zb+1):
                for x in range(xa,xb+1):
                    self.block(x,y,z,block(x,y,z) if callable(block) else block, props)

    def loot(self,x,y,z,facing,table):
        self.block(x,y,z,"minecraft:chest",{"facing":facing,"type":"single","waterlogged":"false"},
                   {"id":"minecraft:chest", "LootTable":"abyssalcraft:chests/"+table})

    def sign(self,x,y,z,rot,*lines):
        values = ['{"text":""}'] * 4
        for i,k in enumerate(lines):
            values[i] = json.dumps({"translate":f"sign.abyssalcraft.dread_lair.{k}"},separators=(",",":"))
        self.block(x,y,z,"minecraft:crimson_sign",{"rotation":str(rot),"waterlogged":"false"},
                   {"id":"minecraft:sign","is_waxed":True,
                    "front_text":{"color":"orange","has_glowing_text":True,"messages":values}})

    def encode(self):
        def i(v): return struct.pack(">i", v)
        def s(v): return struct.pack(">H",len(v.encode()))+v.encode()
        def t(k,n,d): return bytes([k])+s(n)+d
        def c(*parts): return b"".join(parts)+b"\x00"
        def l(k,parts):
            parts=tuple(parts)
            return bytes([k])+i(len(parts))+b"".join(parts)
        def kv(vs): return c(*(value(n,v) for n,v in sorted(vs.items())))
        def value(name,v):
            if isinstance(v,str): return t(8,name,s(v))
            if isinstance(v,bool): return t(1,name,bytes([int(v)]))
            if isinstance(v,int): return t(2,name,struct.pack(">h",v))
            if isinstance(v,dict): return t(10,name,kv(v))
            if isinstance(v,list): return t(9,name,l(8,map(s,v)))
            raise TypeError(v)
        palette=[]; ids={}; blocks=[]
        for pos,(name,props,nbt) in sorted(self.data.items(),key=lambda kv:(kv[0][1],kv[0][2],kv[0][0])):
            key=name,props
            if key not in ids:
                ids[key]=len(palette)
                tags=[t(8,"Name",s(name))]
                if props: tags.append(t(10,"Properties",kv(dict(props))))
                palette.append(c(*tags))
            tags=[t(9,"pos",l(3,map(i,pos))),t(3,"state",i(ids[key]))]
            if nbt: tags.append(t(10,"nbt",kv(nbt)))
            blocks.append(c(*tags))
        root = t(10,"",c(t(3,"DataVersion",i(3955)),t(9,"size",l(3,map(i,self.size))),
                          t(9,"palette",l(10,palette)),t(9,"blocks",l(10,blocks)),t(9,"entities",l(10,[]))))
        return gzip.compress(root,compresslevel=9,mtime=0)

def small(name):
    t = Tile(19,9)
    t.box(0,0,0,18,8,18,tileblock)
    t.box(1,1,1,17,7,17,AIR)
    t.box(7,0,1,11,0,17,TILE)
    t.box(1,0,7,17,0,11,TILE)
    # Pilasters and inset lanterns leave identical unobstructed cardinal sockets.
    for x,z in [(3,3),(15,3),(3,15),(15,15)]:
        t.box(x,1,z,x,7,z,BLACK)
        t.block(x,2,z,CARVED)
        t.block(x + (1 if x==3 else -1),1,z,LAMP)
    for x,z in [(1,5),(5,1),(13,1),(17,5),(1,13),(5,17),(13,17),(17,13)]:
        t.block(x,3,z,RED_LAMP)
    if name=="entry":
        for x,z in [(6,6),(12,6),(6,12),(12,12)]: t.block(x,0,z,CARVED)
        t.sign(5,1,6,0,"undercroft","return_by_ladder")
        t.sign(13,1,12,8,"undercroft","return_by_ladder")
    elif name=="gallery":
        for x in (4,14):
            t.box(x,4,1,x,4,5,BLACK)
            t.box(x,4,13,x,4,17,BLACK)
        for z in (5,13):
            for x in (2,6,12,16): t.block(x,1,z,"minecraft:decorated_pot")
    elif name=="tomb":
        for x,z in [(3,5),(13,4),(3,12),(13,13)]:
            t.box(x,1,z,x+2,1,z+2,BLACK)
            t.box(x,2,z+1,x+2,2,z+1,"minecraft:polished_blackstone_slab",{"type":"bottom","waterlogged":"false"})
            t.block(x+1,2,z,CARVED)
            t.block(x+1,3,z,"minecraft:skeleton_skull",{"rotation":"0","powered":"false"})
    elif name=="store":
        for x,z in [(3,5),(14,5),(3,13),(14,13)]:
            t.block(x,0,z,CARVED)
            t.box(x-1,1,z,x-1,3,z,BLACK)
            t.loot(x,1,z,"south" if z<9 else "north","chagaroth_supply")
        t.sign(5,1,6,0,"provisions")
    elif name=="forge":
        for x,z in [(3,3),(13,13)]:
            t.box(x-1,0,z-1,x+3,0,z+3,BLACK)
            t.box(x,0,z,x+2,0,z+2,"minecraft:magma_block")
            t.block(x+1,1,z+1,"minecraft:campfire", {"facing":"north","lit":"true","signal_fire":"false","waterlogged":"false"})
            t.loot(x+2,1,z+2,"north","chagaroth_forge")
        t.sign(5,1,6,0,"cinder_forge","mind_the_coals")
    elif name=="watch":
        # A capped optional encounter. The bright lanes remain usable even before a fight.
        t.block(4,1,4,BLACK)
        t.block(4,2,4,"minecraft:spawner",None,{
          "id":"minecraft:mob_spawner","Delay":55,"MinSpawnDelay":220,"MaxSpawnDelay":480,
          "SpawnCount":2,"MaxNearbyEntities":4,"RequiredPlayerRange":10,"SpawnRange":3,
          "SpawnData":{"entity":{"id":"abyssalcraft:depthsghoul"}}
        })
        t.loot(3,1,6,"south","chagaroth_watch")
        t.sign(5,1,6,0,"ghoul_watch")
    for d in range(1,18):
        for i in range(8,11):
            for y in (1,2,3):
                assert t.data[d,y,i][0]==AIR and t.data[i,y,d][0]==AIR,(name,d,i,y)
    return t

def arena():
    t = Tile(41,15)
    t.box(0,0,0,40,14,40,tileblock)
    t.box(1,1,1,39,13,39,AIR)
    t.box(1,0,1,39,0,39,TILE)
    # Decorative rings are flush with the combat floor.
    for x in range(1,40):
        for z in range(1,40):
            r2=(x-20)**2+(z-20)**2
            if 24 <= r2 <= 31: t.block(x,0,z,CARVED)
            if 128 <= r2 <= 141: t.block(x,0,z,"minecraft:cut_copper")
            if x in (2,38) or z in (2,38): t.block(x,0,z,BLACK)
            if x%9==2 and z%9==2: t.block(x,14,z,RED_LAMP)
    for i in range(3,38,5):
        for x,z in [(0,i),(i,0),(40,i),(i,40)]:
            t.box(x,2,z,x,9,z,CARVED)
            t.block(x,5,z,RED_LAMP)
    # Four corner refuge bays. Fixtures are in the outer ring, not in attack lanes.
    for x,z in [(2,2),(38,2),(2,38),(38,38)]:
        t.block(x,1,z,LAMP)
        t.block(x,0,z,CARVED)
    # One seal, exactly ten squares west of the true center and facing the open basin.
    t.block(10,1,20,"abyssalcraft:chagaroth_lair_seal",{"facing":"east","spent":"false"})
    t.sign(7,1,17,4,"chagaroth","activate_seal","keep_moving")
    t.sign(7,1,23,4,"chagaroth","activate_seal","keep_moving")
    for x in range(3,38):
        for z in range(3,38):
            for y in range(1,14):
                if (y,x,z) not in [(1,10,20),(1,7,17),(1,7,23)]:
                    assert t.data[x,y,z][0]==AIR,(x,y,z)
    return t

def save(path,data):
    p=OUT/path
    p.parent.mkdir(parents=True,exist_ok=True)
    p.write_bytes(data if isinstance(data,bytes) else (json.dumps(data,indent=2,ensure_ascii=False)+"\n").encode())

for name in ("entry","gallery","tomb","store","forge","watch","boss"):
    save(f"structure/dread_lair/{name}.nbt",(arena() if name=="boss" else small(name)).encode())

save("worldgen/structure/chagaroth_lair.json",{
    "type":"abyssalcraft:procedural_dread_lair",
    "biomes":"#abyssalcraft:has_structure/chagaroth_lair",
    "step":"underground_structures","terrain_adaptation":"none",
    "spawn_overrides":{"monster":{"bounding_box":"piece","spawns":[]}}
})

def entry(name,weight,min_count=1,max_count=1):
    result={"type":"minecraft:item","name":name,"weight":weight}
    if max_count>1:
        result["functions"]=[{"function":"minecraft:set_count","count":{
            "type":"minecraft:uniform","min":min_count,"max":max_count}}]
    return result

for title,rolls,loot in [
    ("supply",3,[entry("minecraft:cooked_beef",4,2,4),entry("minecraft:bread",3,2,5),
                  entry("minecraft:arrow",4,4,12),entry("minecraft:golden_apple",1)]),
    ("forge",3,[entry("minecraft:iron_ingot",4,2,5),entry("minecraft:coal",3,3,8),
                 entry("abyssalcraft:dreadfragment",2,1,3),entry("minecraft:gold_ingot",2,1,4)]),
    ("watch",4,[entry("minecraft:golden_apple",1),entry("minecraft:lapis_lazuli",3,3,7),
                 entry("minecraft:arrow",4,4,10),entry("abyssalcraft:dreadfragment",3,1,4)]),
]:
    save(f"loot_table/chests/chagaroth_{title}.json",{
        "type":"minecraft:chest","pools":[{"rolls":rolls,"entries":loot}]})

lang={
 "undercroft":"Dread Undercroft", "return_by_ladder":"Exit: ladder", "provisions":"Lair provisions",
 "cinder_forge":"Cinder Forge", "mind_the_coals":"Mind the coals", "ghoul_watch":"Ghoul Watch",
 "chagaroth":"CHA'GAROTH", "activate_seal":"Use the seal", "keep_moving":"Keep moving",
}
(DOC/"en_us.dread_lair.json").write_text(json.dumps({f"sign.abyssalcraft.dread_lair.{k}":v for k,v in lang.items()},indent=2)+"\n")
