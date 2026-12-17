#!/usr/bin/env python3
"""Build original Omothol templates and worldgen descriptors deterministically.

No upstream structure template, model, sound, or texture is an input.
"""
from pathlib import Path
import gzip
import json
import struct

OUT = Path(__file__).resolve().parents[1] / "src/main/resources"
NS = "abyssalcraft"
STONE = NS + ":omotholstone"
RAW = NS + ":ethaxium"
ETH = NS + ":ethaxiumbrick"
CARVED = NS + ":chiseled_ethaxium_brick"
RIFT = "minecraft:crying_obsidian"
GOLD = "minecraft:waxed_weathered_copper"
BLACK = "minecraft:polished_blackstone_bricks"
TILE = "minecraft:polished_deepslate"
GLASS = "minecraft:cyan_stained_glass"
AIR = "minecraft:cave_air"
LAMP = "minecraft:soul_lantern"
JP = "minecraft:jigsaw"
ALTAR = NS + ":jzahar_sanctum_altar"

class Schematic:
    def __init__(self, x, y, z):
        self.size = x, y, z
        self.blocks = {}

    def block(self, x, y, z, block, props=None, nbt=None):
        assert all(0 <= v < l for v, l in zip((x, y, z), self.size)), (x,y,z,block,self.size)
        self.blocks[x,y,z] = (block, tuple(sorted((props or {}).items())), nbt)

    def box(self, xa, ya, za, xb, yb, zb, block, props=None):
        for x in range(xa, xb+1):
            for y in range(ya, yb+1):
                for z in range(za, zb+1):
                    self.block(x,y,z,block(x,y,z) if callable(block) else block, props)

    def anchor(self, x, y, z):
        self.block(x,y,z,JP,{"orientation":"north_up"},
                   {"id":JP, "name":NS+":omothol_anchor", "target":"minecraft:empty",
                    "pool":"minecraft:empty", "final_state":"minecraft:air", "joint":"aligned"})

    def stairs(self, xa, y, z, xb, facing):
        self.box(xa,y,z,xb,y,z,"minecraft:polished_blackstone_brick_stairs",
                 {"facing":facing,"half":"bottom","shape":"straight","waterlogged":"false"})

    def cache(self,x,y,z,facing,table):
        self.block(x,y,z,"minecraft:chest",{"facing":facing,"type":"single","waterlogged":"false"},
                   {"id":"minecraft:chest","LootTable":NS+":chests/"+table})

    def sign(self,x,y,z,rotation,*lines):
        # Four translatable vanilla sign components; no custom block entity.
        messages = [json.dumps({"translate":f"sign.abyssalcraft.{key}"},separators=(",",":")) for key in lines]
        messages += ['{"text":""}'] * (4-len(messages))
        self.block(x,y,z,"minecraft:warped_sign",{"rotation":str(rotation),"waterlogged":"false"},
                   {"id":"minecraft:sign", "is_waxed":True,
                    "front_text":{"messages":messages,"color":"light_blue","has_glowing_text":True}})

    def encode(self):
        def i(v): return struct.pack(">i", v)
        def s(v): return struct.pack(">H",len(v.encode()))+v.encode()
        def t(k,n,d): return bytes([k])+s(n)+d
        def c(*parts): return b"".join(parts)+b"\x00"
        def l(k,parts):
            parts = tuple(parts)
            return bytes([k])+i(len(parts))+b"".join(parts)
        def value(name, v):
            if isinstance(v, str): return t(8,name,s(v))
            if isinstance(v, bool): return t(1,name,bytes([int(v)]))
            if isinstance(v, dict): return t(10,name,kv(sorted(v.items())))
            if isinstance(v, list): return t(9,name,l(8,map(s,v)))
            raise TypeError(v)
        def kv(values): return c(*(value(n,v) for n,v in values))
        palette = []
        ids = {}
        blocks = []
        for pos,(name,properties,entity) in sorted(self.blocks.items(),key=lambda entry: (entry[0][1],entry[0][2],entry[0][0])):
            key = name,properties
            if key not in ids:
                ids[key] = len(palette)
                tags = [t(8,"Name",s(name))]
                if properties: tags.append(t(10,"Properties",kv(properties)))
                palette.append(c(*tags))
            tags = [t(9,"pos",l(3,map(i,pos))),t(3,"state",i(ids[key]))]
            if entity: tags.append(t(10,"nbt",kv(sorted(entity.items()))))
            blocks.append(c(*tags))
        return gzip.compress(t(10,"",c(t(3,"DataVersion",i(3955)),t(9,"size",l(3,map(i,self.size))),
            t(9,"palette",l(10,palette)),t(9,"blocks",l(10,blocks)),t(9,"entities",l(10,[])))),
            compresslevel=9,mtime=0)

def brick(x,y,z):
    return NS+":cracked_ethaxium_brick" if (13*x + 7*y + 19*z)%23 in (0,5,11) else ETH

def temple():
    s = Schematic(49,26,57)
    for y in range(7):
        skirt = max(0,5-y)
        s.box(3+skirt,y,6+skirt,45-skirt,y,54-skirt,STONE if y<5 else TILE)
    # Front and far plinth access: walkable if one side above the underlying island edge.
    for y in range(1,7):
        s.box(20,0,y,28,y-1,y,STONE)
        s.stairs(20,y,y,28,"south")
        s.box(20,0,56-y,28,y-1,56-y,STONE)
        s.stairs(20,y,56-y,28,"north")
    s.box(17,6,7,31,6,53,TILE)
    s.box(6,7,12,42,19,51,AIR)
    s.box(10,7,6,38,7,12,STONE)
    # Keep the whole approach on floor Y=6. Only the decorative edge blocks rise.
    s.box(16,7,6,32,12,12,AIR)
    for z in (12,51):
        s.box(7,7,z,41,20,z,brick)
    for x in (7,41):
        s.box(x,7,12,x,20,51,brick)
    s.box(20,7,12,28,14,12,AIR)
    s.box(20,7,51,28,12,51,AIR)
    s.box(7,7,28,7,13,32,AIR)
    s.box(41,7,28,41,13,32,AIR)
    # Foundation inlays and a long central sightline.
    for x in (17,31):
        for z in range(8,51):
            s.block(x,6,z,CARVED if z%4==0 else BLACK)
    for x in range(13,36):
        for z in range(30,43):
            if (abs(x-24)+abs(z-38)) in (7,8,10):
                s.block(x,6,z,CARVED if (x+z)%2 else GOLD)
    for x in (9,39):
        for z in range(15,50,5):
            s.box(x,7,z,x+1,19,z+1,BLACK)
            s.box(x,7,z,x+1,7,z+1,CARVED)
            s.box(x,19,z,x+1,19,z+1,CARVED)
            s.block(x + (2 if x == 9 else -1),8,z,LAMP)
    # Ribs and floating lanterns over the combat space favor tall moves.
    for z in (17,22,29,35,42,47):
        for i in range(17):
            x=8+i
            y=19+min(4,i//3)
            for x1 in (x,48-x):
                s.block(x1,y,z,ETH)
                s.block(x1,y+1,z,BLACK)
        s.block(24,22,z,LAMP,{"hanging":"true"})
    for x,z in [(7,12),(41,12),(7,51),(41,51)]:
        s.box(x-1,7,z-1,x+1,22,z+1,BLACK)
        s.box(x-1,22,z-1,x+1,22,z+1,CARVED)
        s.box(x,23,z,x,24,z,RIFT)
        s.block(x,25,z,LAMP)
    for x in (12,17,31,36):
        s.box(x,11,51,x,16,51,GLASS)
        s.block(x,17,51,CARVED)
    for x in (19,29):
        s.block(x,7,25,LAMP)
        s.block(x,7,37,LAMP)
    s.cache(11,7,48,"east","omothol_sanctum")
    s.cache(37,7,48,"west","omothol_sanctum")
    # Accessible veins remain outside the arena: harvesting does not change the dodge floor.
    for x in (4, 44):
        for z in range(19, 47, 2):
            s.block(x,6,z,RAW)
    s.anchor(24,7,28)
    s.block(24,7,25,ALTAR,{"facing":"south"})
    s.sign(21,7,23,8,"gatekeeper","altar_right_click","keep_aisle_clear")
    s.sign(27,7,23,8,"gatekeeper","altar_right_click","keep_aisle_clear")
    # The boss origin is (24,7,37); at least 11 blocks of vertical clearance.
    for x in range(21,28):
        for z in range(34,41):
            assert s.blocks[x,6,z][0] != AIR
            for y in range(7,18):
                assert s.blocks[x,y,z][0] == AIR
    for z in range(13,25):
        for y in (7,8,9):
            assert s.blocks[24,y,z][0] == AIR
    return s

def city():
    s = Schematic(49,20,49)
    for y in range(6):
        skirt=max(0,4-y)
        s.box(2+skirt,y,2+skirt,46-skirt,y,46-skirt,STONE if y<5 else TILE)
    # Four clearly lit gateways and a continuous cross through town.
    for v in range(1,6):
        s.stairs(21,v,v,27,"south")
        s.stairs(21,v,48-v,27,"north")
        for z in range(21,28):
            s.block(v,v,z,"minecraft:polished_blackstone_brick_stairs",{"facing":"east","half":"bottom","shape":"straight","waterlogged":"false"})
            s.block(48-v,v,z,"minecraft:polished_blackstone_brick_stairs",{"facing":"west","half":"bottom","shape":"straight","waterlogged":"false"})
    s.box(21,6,6,27,11,42,AIR)
    s.box(6,6,21,42,11,27,AIR)
    s.box(21,5,6,27,5,42,BLACK)
    s.box(6,5,21,42,5,27,BLACK)
    for i in range(7,42):
        for a,b in [(21,i),(27,i),(i,21),(i,27)]:
            s.block(a,5,b,CARVED if i%5==1 else GOLD)
    for x,z,height in [(8,8,14),(33,8,12),(8,32,11),(33,32,15)]:
        s.box(x,6,z,x+7,height,z+8,brick)
        s.box(x+1,6,z+1,x+6,height-1,z+7,AIR)
        # Each ruin opens toward the nearest arm of the public street.
        doorz=z+8 if z<20 else z
        s.box(x+2,6,doorz,x+5,9,doorz,AIR)
        s.block(x+1,6,z+2,LAMP)
        s.block(x+6,10,z,RIFT)
        s.box(x,10,z+3,x,11,z+5,GLASS)
        s.box(x+2,height+1,z+2,x+5,height+1,z+6,BLACK)
        s.block(x+3,height+2,z+4,LAMP)
        s.cache(x+4,6,z+6,"north","omothol_city")
        # Exposed, diamond-harvestable nodes in each storehouse, not under road tiles.
        s.box(x+2,6,z+2,x+5,7,z+3,RAW)
        for c in (0,7):
            s.box(x+c,6,z,x+c,height,z,BLACK)
            s.box(x+c,6,z+8,x+c,height,z+8,BLACK)
        for dx in (1,6):
            s.block(x+dx,10,doorz,CARVED)
    for x,z in [(19,19),(29,19),(19,29),(29,29),(21,7),(27,41),(7,27),(41,21)]:
        s.box(x,6,z,x,8,z,CARVED)
        s.block(x,9,z,LAMP)
    for x,z in [(22,22),(26,22),(22,26),(26,26)]:
        s.block(x,5,z,RIFT)
    s.anchor(24,6,24)
    s.sign(19,6,23,12,"omothol","ethaxium_storehouses")
    s.sign(29,6,25,4,"omothol","ethaxium_storehouses")
    return s

def save(path,data):
    p=OUT/path
    p.parent.mkdir(parents=True,exist_ok=True)
    p.write_bytes(data if isinstance(data,bytes) else (json.dumps(data,indent=2,ensure_ascii=False)+"\n").encode())

RES="data/"+NS
for id, schem, support in [("jzahar_temple",temple(),21),("omothol_city",city(),20)]:
    save(f"{RES}/structure/{id}.nbt",schem.encode())
    save(f"{RES}/worldgen/template_pool/{id}.json",{
        "fallback":"minecraft:empty","elements":[{"weight":1,"element":{
           "element_type":"minecraft:single_pool_element","location":NS+":"+id,
           "processors":"minecraft:empty","projection":"rigid"}}]})
    save(f"{RES}/worldgen/structure/{id}.json",{
        "type":NS+":grounded_omothol_structure","biomes":"#"+NS+":has_structure/omothol_landmark",
        "step":"surface_structures","terrain_adaptation":"none",
        "spawn_overrides":{"monster":{"bounding_box":"piece","spawns":[]}},
        "start_pool":NS+":"+id,"support_radius":support})
    if id=="jzahar_temple":
        placement={"type":"minecraft:concentric_rings","distance":0,"spread":1,"count":1,"salt":77415871,
                   "preferred_biomes":"#"+NS+":has_structure/omothol_landmark"}
    else:
        placement={"type":"minecraft:random_spread","spacing":14,"separation":6,"salt":828524731,
                   "exclusion_zone":{"other_set":NS+":jzahar_temple","chunk_count":7}}
    save(f"{RES}/worldgen/structure_set/{id}.json",{"structures":[{"structure":NS+":"+id,"weight":1}],"placement":placement})
save(f"{RES}/tags/worldgen/biome/has_structure/omothol_landmark.json",{"values":[NS+":omothol"]})
for id, items in [
    ("omothol_city", ["minecraft:gold_ingot","minecraft:amethyst_shard","abyssalcraft:cingot","minecraft:bread"]),
    ("omothol_sanctum", ["minecraft:gold_ingot","minecraft:golden_apple","abyssalcraft:cpearl","minecraft:obsidian"]),
]:
    save(f"{RES}/loot_table/chests/{id}.json",{"type":"minecraft:chest","pools":[{
        "rolls":2, "entries":[{"type":"minecraft:item","name":x,"weight":2 if i==1 else 4} for i,x in enumerate(items)]
    }, {
        # The world provides enough ritual material even if the player is still
        # using weaker tools. City crates are guaranteed; veins can be mined.
        "rolls":1, "entries":[{"type":"minecraft:item","name":RAW,
            "functions":[{"function":"minecraft:set_count","count":4}]}]
    }]})
AS="assets/"+NS
save(f"{AS}/blockstates/jzahar_sanctum_altar.json",{"variants":{
    f"facing={d}":{"model":NS+":block/jzahar_sanctum_altar",**({"y":r} if r else {})}
    for d,r in (("north",0),("east",90),("south",180),("west",270))}})
save(f"{AS}/models/block/jzahar_sanctum_altar.json",{
    "parent":"minecraft:block/orientable_with_bottom","textures":{
        "top":"minecraft:block/respawn_anchor_top_on","bottom":NS+":block/ethaxiumbrick",
        "front":NS+":block/chiseled_ethaxium_brick","side":NS+":block/ethaxiumbrick"}})
save(f"{AS}/lang/en_us.omothol.json",{
    "block.abyssalcraft.jzahar_sanctum_altar":"Altar of the Gatekeeper",
    "sign.abyssalcraft.gatekeeper":"GATEKEEPER",
    "sign.abyssalcraft.altar_right_click":"Use the altar.",
    "sign.abyssalcraft.keep_aisle_clear":"Keep aisle clear.",
    "sign.abyssalcraft.omothol":"OMOTHOL",
    "sign.abyssalcraft.ethaxium_storehouses":"Stone stores",
    "message.abyssalcraft.sanctum_altar.outside":"The altar answers only in Omothol.",
    "message.abyssalcraft.sanctum_altar.active":"J’zahar still waits in the sanctum.",
    "message.abyssalcraft.sanctum_altar.conquered":"The Gatekeeper's trial has been overcome.",
    "message.abyssalcraft.sanctum_altar.peaceful":"The sanctum remains still on Peaceful difficulty.",
    "message.abyssalcraft.sanctum_altar.missing":"The Gatekeeper encounter is unavailable.",
    "message.abyssalcraft.sanctum_altar.blocked":"Clear the center of the arena and try again.",
    "message.abyssalcraft.sanctum_altar.awakened":"J’zahar has answered. Keep the central aisle clear.",
})
