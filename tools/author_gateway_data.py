#!/usr/bin/env python3
"""Authored replacement visuals for gateway blocks, using only vanilla texture references."""
from pathlib import Path
import json
root = Path(__file__).resolve().parents[1] / "src/main/resources"
def save(path, value):
    path = root / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8")
assets = "assets/abyssalcraft"
for key, tex in [("gatewaykey", "blaze_rod"), ("gatewaykeydl", "echo_shard"), ("gatewaykeyjzh", "amethyst_shard")]:
    save(f"{assets}/models/item/{key}.json",
         {"parent":"minecraft:item/handheld","textures":{"layer0":f"minecraft:item/{tex}"}})
save(f"{assets}/models/item/portal_anchor.json", {"parent":"abyssalcraft:block/portal_anchor"})
save(f"{assets}/models/block/portal_anchor.json", {
    "parent":"minecraft:block/cube_bottom_top",
    "textures":{"bottom":"minecraft:block/polished_blackstone", "side":"minecraft:block/polished_blackstone_bricks",
                "top":"minecraft:block/crying_obsidian"},
})
save(f"{assets}/models/block/gateway_field.json", {
    "render_type":"minecraft:translucent",
    "ambientocclusion":False,
    "textures":{"particle":"minecraft:block/nether_portal","arc":"minecraft:block/nether_portal"},
    "elements":[
        {"from":[1,0,6],"to":[15,15,10],"shade":False,
         "faces":{side:{"texture":"#arc"} for side in ["down", "up", "north", "south", "east", "west"]}},
    ],
})
save(f"{assets}/blockstates/portal_anchor.json", {"variants":{"":{"model":"abyssalcraft:block/portal_anchor"}}})
save(f"{assets}/blockstates/gateway_field.json", {"variants":{
    "axis=x":{"model":"abyssalcraft:block/gateway_field"},
    "axis=z":{"model":"abyssalcraft:block/gateway_field","y":90},
}})
# The lead merges this fragment with other workers' en_us entries.
save(f"{assets}/lang/en_us.json", {
    "item.abyssalcraft.gatewaykey":"Gateway Key",
    "item.abyssalcraft.gatewaykeydl":"Dreadlands Infused Gateway Key",
    "item.abyssalcraft.gatewaykeyjzh":"Omothol Forged Gateway Key",
    "block.abyssalcraft.portal_anchor":"Portal Anchor",
    "block.abyssalcraft.gateway_field":"Abyssal Gateway",
    "dimension.abyssalcraft.abyssal_wasteland":"Abyssal Wasteland",
    "dimension.abyssalcraft.dreadlands":"Dreadlands",
    "dimension.abyssalcraft.omothol":"Omothol",
    "dimension.abyssalcraft.dark_realm":"Dark Realm",
    "dimension.minecraft.overworld":"Overworld",
    "message.abyssalcraft.gateway_open":"A gateway to %s opens.",
    "message.abyssalcraft.gateway_wrong_realm":"This key does not open a gateway from here.",
    "message.abyssalcraft.gateway_needs_space":"The gateway needs a clear space above a solid block.",
    "message.abyssalcraft.gateway_exit_blocked":"There is no safe exit for this gateway.",
    "message.abyssalcraft.omothol_fall":"You fall through Omothol into the Dark Realm.",
    "biome.abyssalcraft.abyssal_wastelands":"Abyssal Wastelands",
    "biome.abyssalcraft.abyssal_desert":"Abyssal Desert",
    "biome.abyssalcraft.abyssal_swamp":"Abyssal Swamp",
    "biome.abyssalcraft.abyssal_plateau":"Abyssal Plateau",
    "biome.abyssalcraft.dreadlands":"Dreadlands",
    "biome.abyssalcraft.dreadlands_forest":"Dreadlands Forest",
    "biome.abyssalcraft.dreadlands_mountains":"Dreadlands Mountains",
    "biome.abyssalcraft.dreadlands_ocean":"Dreadlands Ocean",
    "biome.abyssalcraft.omothol":"Omothol",
    "biome.abyssalcraft.dark_realm":"Dark Realm",
    "biome.abyssalcraft.darklands":"Darklands",
})
save("data/abyssalcraft/recipe/gatewaykey.json", {
    "type":"minecraft:crafting_shaped","category":"equipment",
    "pattern":[" CP", " BC", "B  "],
    "key":{"C":{"item":"abyssalcraft:cpearl"},"P":{"item":"abyssalcraft:oc"},"B":{"item":"minecraft:blaze_rod"}},
    "result":{"id":"abyssalcraft:gatewaykey","count":1},
})
# Empty portal anchors can be crafted, but a key can also open a first gate on a solid block.
save("data/abyssalcraft/recipe/portal_anchor.json", {
    "type":"minecraft:crafting_shaped","category":"misc",
    "pattern":[" # ", "#O#"],
    "key":{"#":{"item":"minecraft:polished_blackstone"},"O":{"item":"minecraft:crying_obsidian"}},
    "result":{"id":"abyssalcraft:portal_anchor","count":1},
})
save("data/abyssalcraft/loot_table/blocks/portal_anchor.json", {
    "type":"minecraft:block","pools":[{"rolls":1.0,
      "entries":[{"type":"minecraft:item","name":"abyssalcraft:portal_anchor"}],
      "conditions":[{"condition":"minecraft:survives_explosion"}]}],
})
