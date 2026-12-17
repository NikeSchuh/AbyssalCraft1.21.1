"""Regenerate authored JSON and pixel art for the NeoForge 1.21.1 ritual tranche.

No source assets are read by this tool. Block surfaces reference Minecraft's built-in textures.
"""
from pathlib import Path
import json
import struct
import zlib

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "src/main/resources"
ASSET = RES / "assets/abyssalcraft"
DATA = RES / "data/abyssalcraft"
MODEL = ASSET / "models"
BOOKS = {
    "necronomicon": ("Necronomicon", (112, 56, 76), (232, 153, 117)),
    "necronomicon_cor": ("Abyssal Wasteland Necronomicon", (37, 91, 87), (118, 229, 198)),
    "necronomicon_dre": ("Dreadlands Necronomicon", (106, 34, 57), (225, 85, 110)),
    "necronomicon_omt": ("Omothol Necronomicon", (51, 56, 109), (191, 157, 253)),
    "abyssalnomicon": ("Abyssalnomicon", (44, 37, 62), (240, 219, 148)),
}
BLOCK_MATERIALS = {
    "stone": ("Stone", "cobblestone"),
    "darkstone": ("Darkstone", "deepslate_bricks"),
    "abyssal_stone": ("Abyssal Stone", "warped_wart_block"),
    "coralium_stone": ("Coralium Stone", "prismarine"),
    "dreadstone": ("Dreadstone", "nether_bricks"),
    "elysian_stone": ("Elysian Stone", "stone_bricks"),
    "ethaxium": ("Ethaxium", "purpur_block"),
    "dark_ethaxium": ("Dark Ethaxium", "polished_blackstone_bricks"),
}

def put(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n")

def tint(color, mult):
    return tuple(int(min(255, v * mult)) for v in color)

def icon(name, cover, glow):
    atlas = [[(0,0,0,0) for _ in range(16)] for _ in range(16)]
    def dot(x, y, color):
        atlas[y][x] = (*color, 255)
    def rect(x0, y0, x1, y1, color):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                dot(x,y,color)
    if name == "transmutationgem":
        for y in range(3,14):
            for x in range(3,14):
                r = abs(x-8) + abs(y-8)
                if r <= 5:
                    shade = .42 if r == 5 else .98 if x + y < 15 else .73
                    dot(x,y,tint(glow,shade))
        for p in [(7,6),(7,7),(8,6),(6,7)]:
            dot(*p,(255,239,210))
    else:
        rect(3,2,12,14,(31,23,36))
        rect(4,3,11,11,cover)
        rect(4,12,11,13,(175,148,104))
        rect(4,12,11,12,(230,202,145))
        rect(4,3,4,11,tint(cover,1.35))
        rect(11,3,11,11,tint(cover,.68))
        rect(5,3,10,3,tint(cover,1.20))
        for x,y in [(7,5),(8,5),(6,6),(9,6),(6,7),(9,7),(7,8),(8,8),(8,9)]:
            dot(x,y,glow)
        dot(7,7,tint(glow,.55))
        dot(8,6,tint(glow,.55))
        for p in [(5,4),(10,4),(5,10),(10,10)]:
            dot(*p,tint(glow,.73))
    path = ASSET / "textures/item" / (name + ".png")
    path.parent.mkdir(parents=True, exist_ok=True)
    def chunk(name,data):
        return struct.pack(">I",len(data))+name+data+struct.pack(">I",zlib.crc32(name+data))
    buf = b"".join(b"\0" + bytes(ch for pixel in row for ch in pixel) for row in atlas)
    path.write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR",struct.pack(">IIBBBBB",16,16,8,6,0,0,0))
                     + chunk(b"IDAT",zlib.compress(buf)) + chunk(b"IEND",b""))
    put(MODEL/"item"/(name + ".json"),
        {"parent":"minecraft:item/generated","textures":{"layer0":"abyssalcraft:item/"+name}})

def block(name, texture, kind, top=None):
    if kind == "altar":
        parts = [([1,0,1],[15,3,15]),([4,3,4],[12,11,12]),([1,11,1],[15,16,15])]
    elif kind == "source":
        parts = [([2,0,2],[14,3,14]),([4,3,4],[12,9,12]),([5,9,5],[11,14,11])]
    else:
        parts = [([2,0,2],[14,3,14]),([5,3,5],[11,12,11]),([3,12,3],[13,16,13])]
    element = lambda start, end, cap: {"from":start, "to":end, "faces":{
       face: {"texture":"#top" if face == "up" and cap else "#side"}
       for face in ["north","east","south","west","up","down"]}}
    model = {"parent":"minecraft:block/block",
             "textures":{"particle":f"minecraft:block/{texture}", "side":f"minecraft:block/{texture}",
                         "top":f"minecraft:block/{top or texture}"},
             "elements":[element(a,b,i==len(parts)-1) for i,(a,b) in enumerate(parts)]}
    put(MODEL/"block"/(name+".json"),model)
    put(MODEL/"item"/(name+".json"),{"parent":"abyssalcraft:block/"+name})
    put(ASSET/"blockstates"/(name+".json"),{"variants":{"":{"model":"abyssalcraft:block/"+name}}})
    put(DATA/"loot_table/blocks"/(name+".json"),{"type":"minecraft:block","pools":[{
        "rolls":1.0,
        "entries":[{"type":"minecraft:item","name":"abyssalcraft:"+name}],
        "conditions":[{"condition":"minecraft:survives_explosion"}]}]})

def shaped(result, pattern, ingredients, recipe_id=None):
    put(DATA/"recipe"/((recipe_id or result)+".json"),{
        "type":"minecraft:crafting_shaped", "category":"misc","pattern":pattern,
        "key":{key:{"item":value} for key,value in ingredients.items()},
        "result":{"id":"abyssalcraft:"+result,"count":1},
    })

def ac(name):
    return "abyssalcraft:"+name

translations = {}
for b,(display,col,glow) in BOOKS.items():
    icon(b,col,glow)
    translations[f"item.abyssalcraft.{b}"] = display
icon("transmutationgem",(100,68,124),(176,106,237))
translations["item.abyssalcraft.transmutationgem"] = "Transmutation Gem"

mineable = []
for k,(label, tex) in BLOCK_MATERIALS.items():
    for role in ["altar","pedestal"]:
        name = f"ritual_{role}_{k}"
        block(name,tex,role)
        mineable.append(ac(name))
        translations[f"block.abyssalcraft.{name}"] = f"{label} Ritual {role.title()}"

block("energypedestal","polished_blackstone_bricks","pedestal","sea_lantern")
block("cthulhustatue","polished_deepslate","source","prismarine")
mineable.extend([ac("energypedestal"),ac("cthulhustatue")])
translations.update({
    "block.abyssalcraft.energypedestal": "Energy Pedestal",
    "block.abyssalcraft.cthulhustatue": "Cthulhu Statue",
})
# This fragment is to be merged into the game's mineable/pickaxe tag by the coordinator.
put(ROOT/"docs/ritual-pickaxe-tag.json",{"replace":False,"values":mineable})

shaped("necronomicon",["RRI","RBR","RRI"],
       {"R":"minecraft:rotten_flesh","I":"minecraft:iron_ingot","B":"minecraft:book"})
for out,book,skin in zip(list(BOOKS)[1:4],list(BOOKS)[:3],
                        ["skin_abyssalwasteland","skin_dreadlands","skin_omothol"]):
    shaped(out,["SS","SB"],{"S":ac(skin),"B":ac(book)})
shaped("abyssalnomicon",["EGE","SBS","ESE"],{
    "E":ac("ethaxiumingot"),"G":ac("gatekeeperessence"),"S":ac("eldritchscale"),"B":ac("necronomicon_omt")})
# Temporary survival recipe until shoggoth lairs and their statue loot are ported.
shaped("cthulhustatue",[" S ","GSG","BBB"],
       {"S":ac("shadowgem"),"G":"minecraft:gold_ingot","B":"minecraft:cobbled_deepslate"})
shaped("energypedestal",["MCM","MSM","MMM"],
       {"M":ac("monolithstone"),"C":ac("cpearl"),"S":ac("shadowgem")})
# Playable alternative until Monolith Stone generates in Overworld shoggoth lairs.
shaped("energypedestal",["MCM","MSM","MMM"],
       {"M":"minecraft:polished_deepslate","C":ac("cpearl"),"S":ac("shadowgem")},
       "energypedestal_polished_deepslate")

translations.update({
 "abyssalcraft.ritual.guide.title":"Necronomicon • Book tier %s • %s/%s PE",
 "abyssalcraft.ritual.guide.circle":"Circle: one center block, four blocks 3 away in the cardinal directions, and four at ±2/±2. Same material and height. Sneak-use the book on the center.",
 "abyssalcraft.ritual.guide.pedestal":"Offer one item per pedestal. Offer the catalyst at the altar, then use the book on the altar. Empty-hand use retrieves the item. An Energy Pedestal within 3 blocks of a Statue collects PE; use the book on it to draw PE.",
 "abyssalcraft.ritual.guide.0":"Cobblestone circle in the Overworld. Transmutation Gem (300 PE): Coralium Pearl at the altar; offer 2 Diamonds, 2 Ender Pearls and 4 Blaze Powder. Oblivion Catalyst (5,000 PE): Eye of Ender at the altar; offer 4 Redstone and 4 Oblivion Shards. Use the Catalyst, Coralium Pearls and Blaze Rods to craft a Gateway Key.",
 "abyssalcraft.ritual.guide.1":"Abyssal Cobblestone circle in the Wasteland. Asorah (1,000 PE): leave the altar empty; offer 4 Gold Ingots, a Transmutation Gem, a Water Bucket and an Enchanting Table. Dreadlands Key (10,000 PE): Gateway Key at the altar; offer a Transmutation Gem, Dreadlands Infused Powerstone and the Eye of the Abyss from Asorah.",
 "abyssalcraft.ritual.guide.2":"Dreadstone Cobblestone circle in the Dreadlands. Omothol Key (20,000 PE): Dreadlands Key at the altar; offer 2 Dreadium Ingots, Dreadstone Cobblestone and a Transmutation Gem.",
 "abyssalcraft.ritual.guide.3":"Ethaxium Brick circle in Omothol. This build has no Omothol-only rituals yet.",
 "abyssalcraft.ritual.guide.4":"The Abyssalnomicon holds up to 100,000 Potential Energy and can power lower-tier rites. This build has no final-tier rites yet.",
 "abyssalcraft.ritual.tooltip.pe":"Potential Energy: %s / %s PE",
 "abyssalcraft.ritual.tooltip.guide":"Use in the air to read the ritual guide.",
 "abyssalcraft.ritual.charge":"Drew %s PE. Book: %s/%s PE. Stored: %s PE.",
 "abyssalcraft.ritual.charge_none":"No PE transferred (%s). Book: %s/%s PE. Stored: %s PE.",
 "abyssalcraft.ritual.buffer":"Stored Potential Energy: %s / %s PE",
 "abyssalcraft.ritual.pedestal_book":"Use the book at the central altar, not at an offering pedestal.",
 "abyssalcraft.ritual.occupied":"Holding %s. Use an empty hand to retrieve it first.",
 "abyssalcraft.ritual.placed":"Offered %s",
 "abyssalcraft.ritual.formation_tier":"Requires book tier %s and a circle in %s.",
 "abyssalcraft.ritual.formation_ring":"Place all eight matching stones with clear space above, then try again.",
 "abyssalcraft.ritual.formed":"Ritual circle formed.",
 "abyssalcraft.ritual.invalid_ring":"The altar needs eight intact offering pedestals of its tier.",
 "abyssalcraft.ritual.no_match":"No ritual matches the altar and pedestal offerings. Read your book in the air.",
 "abyssalcraft.ritual.wrong_tier":"Requires ritual tier %s in %s.",
 "abyssalcraft.ritual.not_enough_energy":"This ritual requires %s PE. Your book has %s PE.",
 "abyssalcraft.ritual.missing_output":"This build is missing the ritual output: %s",
 "abyssalcraft.ritual.missing_summon":"The creature could not appear. Clear the space above the altar and try again.",
 "abyssalcraft.ritual.completed":"Ritual completed: %s",
 "abyssalcraft.ritual.name.transmutation":"Transmutation Gem",
 "abyssalcraft.ritual.name.oblivion":"Oblivion Catalyst",
 "abyssalcraft.ritual.name.asorah":"Summon Asorah",
 "abyssalcraft.ritual.name.dreadlands_gateway":"Dreadlands Gateway Key",
 "abyssalcraft.ritual.name.omothol_gateway":"Omothol Gateway Key",
})
put(ROOT/"docs/ritual-en_us.json",translations)
