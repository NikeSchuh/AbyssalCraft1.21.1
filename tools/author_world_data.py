#!/usr/bin/env python3
"""Regenerate the authored 1.21.1 dimension, biome, and ore registry entries.

The generator uses modern Minecraft registry schemas and vanilla resource
references. It does not import any old AbyssalCraft textures, models, or files.
"""
from pathlib import Path
import json

root = Path(__file__).resolve().parents[1] / "src/main/resources"
data = root / "data/abyssalcraft"

def save(folder, key, value):
    path = data / folder / f"{key}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n", encoding="utf-8")

def state(key): return {"Name": key}
def spawn(key, weight, low, high):
    return {"type": key, "weight": weight, "minCount": low, "maxCount": high}
ZOMBIE = spawn("abyssalcraft:abyssalzombie", 35, 2, 4)
GHOUL = spawn("abyssalcraft:depthsghoul", 22, 1, 3)
ENDERMAN = spawn("minecraft:enderman", 26, 1, 3)
def palette(sky, fog, grass, foliage):
    return {"sky_color": int(sky, 16), "fog_color": int(fog, 16),
            "grass_color": int(grass, 16), "foliage_color": int(foliage, 16),
            "water_color": 0x375B62, "water_fog_color": 0x172C33,
            "mood_sound": {"sound": "minecraft:ambient.cave", "tick_delay": 6000,
                           "block_search_extent": 8, "offset": 2.0}}

specs = {
    # name, fog, leaf palette, local ores, optional placed tree
    "abyssal_wastelands": ("6B8C79", "536C5A", "637D59", "517557", ["abyssal_coralium"], None),
    "abyssal_desert": ("938F6D", "686544", "8B8458", "857958", ["abyssal_coralium"], None),
    "abyssal_swamp": ("5E796D", "3A5550", "577766", "537060", ["abyssal_coralium"], None),
    "abyssal_plateau": ("7B9391", "5E7771", "606D56", "57705E", ["abyssal_coralium"], None),
    "dreadlands": ("7C343B", "60282C", "894345", "7A3837", ["dread_abyssalnite"], None),
    "dreadlands_forest": ("673944", "51252D", "8E4443", "7A3237", ["dread_abyssalnite"], "dreadwood"),
    "dreadlands_mountains": ("67454C", "532F36", "835855", "784041", ["dread_abyssalnite"], None),
    "dreadlands_ocean": ("5B343F", "432530", "773742", "72363C", ["dread_abyssalnite"], None),
    "omothol": ("192E31", "273E42", "55736B", "4C7069", [], None),
    "dark_realm": ("1A1627", "191326", "382F4D", "302949", [], None),
    "darklands": ("565B68", "4F5664", "575B77", "48536B", [], "darklands_oak"),
}
for name, (sky, fog, grass, leaves, ores, tree) in specs.items():
    mob = (
        [ZOMBIE, GHOUL] if name.startswith("abyssal_") else
        [ENDERMAN] if name in {"omothol", "dark_realm"} else
        []
    )
    features = [[] for _ in range(11)]
    features[6] = [f"abyssalcraft:{x}" for x in ores]
    if tree:
        features[9] = [f"abyssalcraft:{tree}"]
    save("worldgen/biome", name, {
        "carvers": {}, "downfall": 0.2 if "swamp" not in name else 0.8,
        "temperature": 0.48 if "dark" in name else 0.77,
        "effects": palette(sky, fog, grass, leaves), "features": features,
        "has_precipitation": False, "spawn_costs": {},
        "spawners": {"monster": mob},
    })

def abs_y(y): return {"absolute": y}
def ore(key, block, target_kind, target, min_y, max_y, count, size):
    save("worldgen/configured_feature", key, {
        "type": "minecraft:ore",
        "config": {"discard_chance_on_air_exposure": 0.08, "size": size,
                   "targets": [{"state": state(f"abyssalcraft:{block}"),
                                "target": {"predicate_type": f"minecraft:{target_kind}", **target}}]},
    })
    save("worldgen/placed_feature", key, {
        "feature": f"abyssalcraft:{key}", "placement": [
            {"type": "minecraft:count", "count": count},
            {"type": "minecraft:in_square"},
            {"type": "minecraft:height_range", "height": {
                "type": "minecraft:uniform", "min_inclusive": abs_y(min_y), "max_inclusive": abs_y(max_y)}},
            {"type": "minecraft:biome"},
        ],
    })

ore("overworld_coralium", "coraliumore", "tag_match", {"tag": "minecraft:stone_ore_replaceables"}, 3, 43, 7, 7)
ore("overworld_abyssalnite", "abyore", "tag_match", {"tag": "minecraft:deepslate_ore_replaceables"}, -50, 9, 5, 6)
ore("abyssal_coralium", "abycorore", "block_match", {"block": "abyssalcraft:abystone"}, 3, 49, 8, 8)
ore("dread_abyssalnite", "abydreadore", "block_match", {"block": "abyssalcraft:dreadstone"}, -20, 54, 7, 8)

save("neoforge/biome_modifier", "starter_ores", {
    "type": "neoforge:add_features",
    "biomes": "#minecraft:is_overworld",
    "features": ["abyssalcraft:overworld_coralium", "abyssalcraft:overworld_abyssalnite"],
    "step": "underground_ores",
})
for k,count in (("darklands_oak", 4), ("dreadwood", 3)):
    save("worldgen/placed_feature", k, {
        "feature": f"abyssalcraft:content_{k}",
        "placement": [{"type":"minecraft:count","count":count}, {"type":"minecraft:in_square"},
                      {"type":"minecraft:heightmap","heightmap":"MOTION_BLOCKING"},
                      {"type":"minecraft:biome"}],
    })

def gradient(lo, hi, a, b):
    return {"type":"minecraft:y_clamped_gradient", "from_y":lo, "to_y":hi, "from_value":a, "to_value":b}
def binary(kind, a, b):
    return {"type": f"minecraft:{kind}", "argument1":a, "argument2":b}
def scaled_noise(key, xz, y, gain):
    n = {"type":"minecraft:noise", "noise": f"abyssalcraft:{key}", "xz_scale":xz,"y_scale":y}
    return binary("mul",float(gain),n)
def conditional(condition, following):
    return {"type":"minecraft:condition", "if_true":condition,"then_run":following}
def block_rule(key):
    return {"type":"minecraft:block", "result_state":state(key)}
def vertical_gradient(name, floor, ceiling):
    return {"type":"minecraft:vertical_gradient","random_name":f"abyssalcraft:{name}",
            "true_at_and_below":abs_y(floor),"false_at_and_above":abs_y(ceiling)}
def biome_rule(keys, block):
    return conditional({"type":"minecraft:biome","biome_is":[f"abyssalcraft:{x}" for x in keys]},block_rule(block))
SURFACE = {"type":"minecraft:stone_depth","offset":0,"add_surface_depth":False,"secondary_depth_range":0,"surface_type":"floor"}
save("worldgen/noise", "realm_continents", {"firstOctave":-9,"amplitudes":[1.0,1.0,0.5]})
save("worldgen/noise", "realm_detail", {"firstOctave":-5,"amplitudes":[1.0,0.6,0.2]})
save("worldgen/noise", "realm_climate", {"firstOctave":-8,"amplitudes":[1.0,0.65]})

realms = {
    # Dimension min_y, total height, low/high terrain Y, rock, fluid, sea level, biome, terrain amplitude.
    "abyssal_wasteland": (0, 224, 29, 100, "abystone", "minecraft:water", 45,
                         [(0.0, "abyssal_wastelands"), (-0.55, "abyssal_swamp"),
                          (0.48, "abyssal_desert"), (0.86, "abyssal_plateau")], 1.0),
    "dreadlands": (-32, 256, 20, 124, "dreadstone", "minecraft:water", 43,
                   [(0.0, "dreadlands"), (-0.30, "dreadlands_forest"),
                    (0.46, "dreadlands_mountains"), (-0.74, "dreadlands_ocean")], 1.28),
    "omothol": (0, 224, 42, 101, "omotholstone", "minecraft:air", 0, [(0.0, "omothol")], 1.0),
    "dark_realm": (0, 224, 33, 99, "darkstone", "minecraft:air", 0, [(0.0, "dark_realm")], 0.72),
}
for name,(min_y,height,lo,hi,base,fluid,sea,biomes,amp) in realms.items():
    isotropic = binary("add", gradient(lo,hi,0.95,-0.95),
                        binary("add", scaled_noise("realm_continents",1,0,amp),
                               scaled_noise("realm_detail",1.3,1.0,.22)))
    if name == "omothol":
        # Islands occupy a suspended band. Low columns vanish instead of bridging the void.
        lower = gradient(25,57,-1.7,.58)
        upper = gradient(63,104,.58,-1.5)
        islands = binary("mul",0.75,{"type":"minecraft:end_islands"})
        isotropic = binary("add", binary("min",lower,upper), islands)
    noise = {"type": "minecraft:interpolated", "argument": isotropic}
    climate = {"type": "minecraft:cache_2d", "argument": {
        "type":"minecraft:noise","noise":"abyssalcraft:realm_climate","xz_scale":1.0,"y_scale":0.0}}
    router = {key:0.0 for key in ["barrier","fluid_level_floodedness","fluid_level_spread","lava",
              "vegetation","continents","erosion","depth","ridges",
              "vein_toggle","vein_ridged","vein_gap"]}
    router.update(temperature=climate, initial_density_without_jaggedness=isotropic, final_density=noise)
    rules = []
    if name != "omothol":
        rules.append(conditional(vertical_gradient("bedrock_" + name,min_y,min_y+5),block_rule("minecraft:bedrock")))
    if name == "abyssal_wasteland":
        rules.append(conditional(SURFACE,biome_rule(["abyssal_swamp"],"minecraft:mud")))
        rules.append(conditional(SURFACE,biome_rule(["abyssal_desert"],"minecraft:sand")))
    if name == "dreadlands":
        rules.append(conditional(SURFACE,biome_rule(["dreadlands_forest", "dreadlands"],"abyssalcraft:dreadgrass")))
    rules.append(block_rule(f"abyssalcraft:{base}"))
    save("worldgen/noise_settings",name,{
        "aquifers_enabled":False,"default_block":state(f"abyssalcraft:{base}"),
        "default_fluid":state(fluid),"disable_mob_generation":False,
        "legacy_random_source":False,
        "noise":{"min_y":min_y,"height":height,"size_horizontal":1,"size_vertical":2},
        "noise_router":router,"ore_veins_enabled":False,"sea_level":sea,
        "spawn_target":[],"surface_rule":{"type":"minecraft:sequence","sequence":rules},
    })
    save("dimension_type", name, {
        "ambient_light":.19 if name == "dark_realm" else .13, "bed_works":False,
        "coordinate_scale":1.0, "effects":"minecraft:the_end" if name == "omothol" else "minecraft:overworld",
        "fixed_time":18000,"has_ceiling":False,"has_raids":False,"has_skylight":name != "dark_realm",
        "height":height,"logical_height":height,"min_y":min_y,"infiniburn":"#minecraft:infiniburn_overworld",
        "monster_spawn_block_light_limit":0,"monster_spawn_light_level":7,"natural":False,
        "piglin_safe":False,"respawn_anchor_works":False,"ultrawarm":False,
    })
    if len(biomes)==1:
        source = {"type":"minecraft:fixed","biome":f"abyssalcraft:{biomes[0][1]}"}
    else:
        source = {"type":"minecraft:multi_noise","biomes":[
            {"biome":f"abyssalcraft:{biome}", "parameters":{
                "temperature":p,"humidity":0.0,"continentalness":0.0,"erosion":0.0,
                "depth":0.0,"weirdness":0.0,"offset":0.0}}
            for p,biome in biomes
        ]}
    save("dimension",name,{"type":f"abyssalcraft:{name}","generator":{
        "type":"minecraft:noise","settings":f"abyssalcraft:{name}","biome_source":source}})
