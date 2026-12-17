#!/usr/bin/env python3
"""Generate the original Cha'garoth lair for Minecraft 1.21.1.

The layout, block order and palettes below are authored for this port. No
legacy structure was unpacked or used as a binary, layout or palette source.
"""
import gzip
import json
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1] / "src/main/resources"
NS = "abyssalcraft"
X, Y, Z = 33, 35, 41
BLOCKS = {}
SHELL = "abyssalcraft:dreadbrick"
BROKEN = "abyssalcraft:cracked_dreadstone_brick"
CARVED = "abyssalcraft:chiseled_dreadstone_brick"
RAW = "abyssalcraft:dreadstone"
AIR = "minecraft:cave_air"
BASALT = "minecraft:polished_basalt"
BLACK = "minecraft:polished_blackstone_bricks"
LIGHT = "minecraft:soul_lantern"

def setb(x,y,z,block,props=None,nbt=None):
    if not (0 <= x < X and 0 <= y < Y and 0 <= z < Z):
        raise ValueError(f"{(x,y,z)} lies outside {(X,Y,Z)}")
    BLOCKS[x,y,z] = (block, tuple(sorted((props or {}).items())), nbt)

def fill(x0,y0,z0,x1,y1,z1,block,props=None):
    for x in range(x0,x1+1):
        for y in range(y0,y1+1):
            for z in range(z0,z1+1):
                setb(x,y,z,block(x,y,z) if callable(block) else block, props)

def brick(x,y,z):
    return BROKEN if (x*37 + y*71 + z*109) % 29 in {1,8,11,16,19,23} else SHELL

# Basalt-rooted foundation, sealed stone envelope and deliberately empty room.
fill(2,0,24,30,1,39,RAW)
fill(3,1,25,29,12,39,brick)
fill(4,2,26,28,11,38,AIR)
fill(4,1,26,28,1,38,BLACK)
for x in (4,28):
    for z in range(26,39):
        setb(x,1,z,CARVED)
for x in range(5,28):
    for z in (26,38):
        setb(x,1,z,CARVED)
# Recessed boss dais, physically linked to floor, and room columns kept outside
# the central dodge lanes. The boss spawns at (16,2,32); clearance is 9 m tall.
for x in range(13,20):
    for z in range(29,36):
        setb(x,1,z, CARVED if x in (13,19) or z in (29,35) else BLACK)
for x,z in [(7,28),(25,28),(7,36),(25,36)]:
    fill(x,2,z,x,11,z,BASALT)
    setb(x,2,z,CARVED)
    setb(x,11,z,CARVED)
for z in (27,32,37):
    for x in (5,27):
        setb(x,2,z,LIGHT)
for z in (26,38):
    for x in (10,16,22):
        setb(x,10,z,LIGHT,{"hanging":"true"})
for i in range(5):
    setb(13+2*i,9,38,"minecraft:redstone_block")
    setb(13+2*i,8,38,"minecraft:red_stained_glass")
# A side cache is supplementary; no key or upgrade bypass appears in it.
setb(6,2,35,"minecraft:chest",{"facing":"east","type":"single","waterlogged":"false"},
     {"id":"minecraft:chest","LootTable":"abyssalcraft:chests/chagaroth_lair"})

# Landing foyer beneath stairs. Keep the seal outside the fighting room so a
# player can trigger it while seeing the arena, and keep both side lanes clear.
fill(10,0,20,22,1,26,RAW)
fill(11,1,21,21,8,25,brick)
fill(12,2,21,20,7,24,AIR)
fill(14,2,25,18,7,25,AIR)
fill(14,2,26,18,7,26,AIR)
# Room-foyer seam closes all other parts of the shell.
for x in (12,20):
    for z in (22,24):
        setb(x,2,z,LIGHT)
for x in (13,19):
    fill(x,2,24,x,7,24,BASALT)
setb(16,2,22,"abyssalcraft:chagaroth_lair_seal",{"facing":"south","spent":"false"})
setb(16,1,22,CARVED)
for x in (14,15,17,18):
    setb(x,2,22,"abyssalcraft:dreadbrickstairs",
         {"facing":"north","half":"bottom","shape":"straight","waterlogged":"false"})

# Continuous and roofed descending staircase. Only the narrow tunnel is
# excavated; unlisted blocks are structure void, not another giant air cube.
for z in range(8,22):
    y = 24-z
    fill(12,y-2,z,20,y+5,z,brick)
    fill(13,y,z,19,y+4,z,AIR)
    for x in range(14,19):
        setb(x,y,z,"abyssalcraft:dreadbrickstairs",
             {"facing":"north","half":"bottom","shape":"straight","waterlogged":"false"})
    if z % 4 == 0:
        setb(13,y,z,LIGHT)
        setb(19,y,z,LIGHT)
    if z in (11,17,20):
        for x in (12,20):
            fill(x,y,z,x,y+4,z,BASALT)
# Make the lower staircase seam visible from the foyer instead of leaving a cap.
fill(14,4,21,18,7,21,AIR)

# Blunt watchtower, tall enough to serve as a landmark from the surface.
# Its front arch is on a low stepped plinth and the stairs begin inside.
fill(10,13,2,22,16,9,RAW)
fill(11,16,2,21,28,8,brick)
fill(12,17,3,20,26,7,AIR)
fill(14,17,2,18,23,2,AIR)
fill(14,17,8,18,21,8,AIR)
fill(14,16,1,18,16,1,"abyssalcraft:dreadbrickstairs",
     {"facing":"south","half":"bottom","shape":"straight","waterlogged":"false"})
fill(14,15,0,18,15,0,"abyssalcraft:dreadbrickstairs",
     {"facing":"south","half":"bottom","shape":"straight","waterlogged":"false"})
fill(14,14,0,18,14,1,RAW)
fill(14,15,1,18,15,1,RAW)
for x in (11,21):
    for z in (2,8):
        fill(x,17,z,x,30,z,BASALT)
        setb(x,30,z,CARVED)
for x in (13,19):
    fill(x,17,2,x,24,2,CARVED)
    setb(x,17,1,LIGHT)
for x in range(12,21):
    if x % 2 == 0:
        for z in (2,8):
            setb(x,29,z,CARVED)
for z in (3,5,7):
    for x in (11,21):
        setb(x,29,z,CARVED)
# The tower lintel and three beacon-like lantern marks are vanilla light,
# not a copied custom texture or model.
for x in (13,16,19):
    setb(x,26,2,"minecraft:redstone_lamp",{"lit":"true"})
    setb(x,26,3,"minecraft:redstone_block")
fill(12,27,3,20,27,7,BLACK)
fill(14,28,4,18,28,6,CARVED)
fill(16,29,5,16,32,5,BASALT)
setb(16,33,5,"minecraft:shroomlight")
setb(16,34,5,CARVED)

# Ensure the tower shell does not overwrite the stair at z=8.
for x in range(14,19):
    setb(x,16,8,"abyssalcraft:dreadbrickstairs",
         {"facing":"north","half":"bottom","shape":"straight","waterlogged":"false"})
# Include headroom through foyer, and a guaranteed full floor under the boss.
for x in range(14,19):
    for z in (23,24,25,26,27):
        for y in range(2,7):
            setb(x,y,z,AIR)
assert BLOCKS[16,2,22][0] == "abyssalcraft:chagaroth_lair_seal"
for x in range(14,19):
    for z in range(30,35):
        assert BLOCKS[x,1,z][0] != AIR
        for y in range(2,10):
            assert BLOCKS[x,y,z][0] == AIR

# Minimal NBT writer. All compounds/lists are insertion-order stable.
BYTE, INT, STRING, LIST, COMPOUND = 1,3,8,9,10
def i(n):return struct.pack(">i",n)
def text(s):
    v=s.encode("utf-8")
    return struct.pack(">H",len(v))+v
def label(name,kind,v):return bytes([kind])+text(name)+v
def compound(*parts):return b"".join(parts)+b"\x00"
def seq(kind,parts):return bytes([kind])+i(len(parts))+b"".join(parts)
def xyz(v):return seq(INT,[i(n) for n in v])
def compound_string_map(values):
    return compound(*(label(key,STRING,text(val)) for key,val in values))

def serialize():
    palette=[]; lookup={}; serialized=[]
    # Stable y/z/x order makes source artifacts reproducible across machines.
    for pos,(block,props,nbt) in sorted(BLOCKS.items(),key=lambda entry:(entry[0][1],entry[0][2],entry[0][0])):
        key=(block,props)
        if key not in lookup:
            lookup[key]=len(palette)
            tags=[label("Name",STRING,text(block))]
            if props:tags.append(label("Properties",COMPOUND,compound_string_map(props)))
            palette.append(compound(*tags))
        tags=[label("pos",LIST,xyz(pos)),label("state",INT,i(lookup[key]))]
        if nbt:tags.append(label("nbt",COMPOUND,compound_string_map(sorted(nbt.items()))))
        serialized.append(compound(*tags))
    data=compound(
        label("DataVersion",INT,i(3955)), label("size",LIST,xyz((X,Y,Z))),
        label("palette",LIST,seq(COMPOUND,palette)), label("blocks",LIST,seq(COMPOUND,serialized)),
        label("entities",LIST,seq(COMPOUND,[])),
    )
    return gzip.compress(bytes([COMPOUND])+text("")+data,compresslevel=9,mtime=0)

def save(path,data):
    p=ROOT/path
    p.parent.mkdir(parents=True,exist_ok=True)
    p.write_bytes(data if isinstance(data,bytes) else (json.dumps(data,indent=2)+"\n").encode())
region=f"data/{NS}"
save(f"{region}/structure/chagaroth_lair.nbt",serialize())
save(f"{region}/worldgen/structure/chagaroth_lair.json",{
    "type":"minecraft:jigsaw","biomes":"#abyssalcraft:has_structure/chagaroth_lair",
    "step":"underground_structures","terrain_adaptation":"none",
    "spawn_overrides":{"monster":{"bounding_box":"piece","spawns":[]}},
    "start_pool":"abyssalcraft:chagaroth_lair","size":1,"start_height":{"absolute":-13},
    "project_start_to_heightmap":"WORLD_SURFACE_WG","max_distance_from_center":40,
    "use_expansion_hack":False,"liquid_settings":"ignore_waterlogging",
})
save(f"{region}/worldgen/template_pool/chagaroth_lair.json",{
    "fallback":"minecraft:empty","elements":[{"weight":1,"element":{
        "element_type":"minecraft:single_pool_element","location":"abyssalcraft:chagaroth_lair",
        "processors":"minecraft:empty","projection":"rigid"}}],
})
save(f"{region}/worldgen/structure_set/chagaroth_lair.json",{
    "structures":[{"structure":"abyssalcraft:chagaroth_lair","weight":1}],
    "placement":{"type":"minecraft:random_spread","spacing":24,"separation":9,"salt":64381712},
})
save(f"{region}/tags/worldgen/biome/has_structure/chagaroth_lair.json",{
    "replace":False,"values":["abyssalcraft:dreadlands","abyssalcraft:dreadlands_forest","abyssalcraft:dreadlands_mountains"],
})
save(f"{region}/loot_table/chests/chagaroth_lair.json",{
    "type":"minecraft:chest","pools":[{"rolls":4,"entries":[
        {"type":"minecraft:item","name":"minecraft:cooked_beef","weight":4,
         "functions":[{"function":"minecraft:set_count","count":{"type":"minecraft:uniform","min":1,"max":4}}]},
        {"type":"minecraft:item","name":"minecraft:golden_apple","weight":1},
        {"type":"minecraft:item","name":"minecraft:gold_ingot","weight":3},
        {"type":"minecraft:item","name":"minecraft:redstone","weight":3},
        {"type":"minecraft:item","name":"minecraft:iron_ingot","weight":5},
    ]}],
})
asset=f"assets/{NS}"
save(f"{asset}/blockstates/chagaroth_lair_seal.json",{
    "variants":{
        f"facing={facing},spent={s}":{"model":f"abyssalcraft:block/chagaroth_lair_seal_{model}","y":rotation}
        for facing,rotation in [("north",0),("east",90),("south",180),("west",270)]
        for s,model in [("false","dormant"),("true","spent")]
    },
})
for model,top in [("dormant","minecraft:block/redstone_block"),("spent","minecraft:block/polished_blackstone")]:
    save(f"{asset}/models/block/chagaroth_lair_seal_{model}.json",{
        "parent":"minecraft:block/cube_bottom_top",
        "textures":{"bottom":"minecraft:block/chiseled_polished_blackstone","side":"minecraft:block/gilded_blackstone","top":top},
    })
save(f"{asset}/lang/en_us.lair.json",{
    "block.abyssalcraft.chagaroth_lair_seal":"Cha'garoth's Lair Seal",
    "structure.abyssalcraft.chagaroth_lair":"Cha'garoth's Lair",
    "message.abyssalcraft.lair_seal.outside":"The seal only responds in the Dreadlands.",
    "message.abyssalcraft.lair_seal.spent":"The lair seal is spent.",
    "message.abyssalcraft.lair_seal.peaceful":"The seal stays dormant on Peaceful difficulty.",
    "message.abyssalcraft.lair_seal.blocked":"The chamber is obstructed. Clear the central dais and try again.",
    "message.abyssalcraft.lair_seal.missing":"Nothing answers the seal.",
    "message.abyssalcraft.lair_seal.awakened":"Cha'garoth awakens in the chamber.",
})
print(f"Authored {len(BLOCKS)} placed/cleared cells in {X} × {Y} × {Z}.")
