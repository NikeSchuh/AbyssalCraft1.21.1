# Classic metal armor

The port includes the four base-metal families from AbyssalCraft 2.0.0-beta.7
(upstream commit `3301772d65f114341e743e5afc51ac1befa27cfe`). Every piece
uses the legacy item ID and recipe pattern. Each is crafted and repaired with
its own metal ingot. The pieces are also listed in the AbyssalCraft Materials
creative tab and use the vanilla equipment slots, enchantments and armor-trim
mechanisms.

| Set | Legacy IDs (head, chest, legs, feet) | Ingot | Durability multiplier | Enchantability | Toughness per piece |
| --- | --- | --- | ---: | ---: | ---: |
| Abyssalnite | `ahelmet`, `aplate`, `alegs`, `aboots` | `abyingot` | 35 | 13 | 1 |
| Refined Coralium | `corhelmet`, `corplate`, `corlegs`, `corboots` | `cingot` | 37 | 14 | 1 |
| Dreadium | `dreadiumhelmet`, `dreadiumplate`, `dreadiumlegs`, `dreadiumboots` | `dreadiumingot` | 40 | 15 | 1 |
| Ethaxium | `ethaxiumhelmet`, `ethaxiumplate`, `ethaxiumlegs`, `ethaxiumboots` | `ethaxiumingot` | 50 | 25 | 2 |

The protection values are 3/8/6/3 for head/chest/legs/feet. Bonuses are tied to
individual equipped pieces, as in the original; mixed armor still works.
Abyssalnite and Refined Coralium helmets provide breathing, the Refined
Coralium and Dreadium chests provide resistance, and the first three sets'
boots give Speed I. Ethaxium clears poison and hunger at the helmet, adds
night vision at night in natural dimensions, grants fire resistance while
burning or in ultrawarm dimensions, and occasionally gives strength or
regeneration through chest or leggings. The boots give Speed II on land
and Speed III plus water breathing in water. Buffs only refresh on the server
and do not replace a stronger active potion. Gear no longer refreshes its
short effects after removal.

The Ethaxium helmet and chest are ready to clear the original Coralium Plague,
Dread Plague and Antimatter IDs if those effects are present. This does not
clear ordinary Wither, including attacks temporarily using it as a substitute.
Legacy armor-specific configuration toggles, plated Coralium, Depths armor,
and Samurai armor are not yet in this slice.

The item and wearable textures are original fallbacks. Run
`python3 tools/generate_armor_assets.py` from the staged armor tree to reproduce
them. For a private overlay, `tools/armor-legacy-texture-map.json` contains file
names only, including the eight humanoid armor-layer destinations. It does
not include reserved artwork. A local overlay substitutes the available
textures; the upstream custom renderer's variants/tint hooks are not copied.

`ArmorGameTests` checks the loaded recipe and assembled result, slot, defense,
toughness, enchantability, durability, repair material and layer path for all
16 pieces. It also checks equipped-only effects via the actual NeoForge event
bus, stronger effect preservation, and Ethaxium’s targeted vanilla cleansing.
