# Realm and gateway milestone

Upstream behavioral reference: Shinoow/AbyssalCraft master
[`3301772`](https://github.com/Shinoow/AbyssalCraft/tree/3301772d65f114341e743e5afc51ac1befa27cfe),
AbyssalCraft 2.0.0-BETA-7 for Minecraft 1.12.2. The worldgen JSON and the
gateway implementation are newly written for the 1.21.1 registry and server
APIs. No upstream world-generator assets, textures, models, or sounds are
redistributed.

| Realm | 1.21.1 key | First-pass terrain |
| --- | --- | --- |
| Abyssal Wasteland | `abyssalcraft:abyssal_wasteland` | Abyssal stone plains with swamp, desert and plateau bands |
| Dreadlands | `abyssalcraft:dreadlands` | Dreadstone hills, wood groves, and a distinct biome palette |
| Omothol | `abyssalcraft:omothol` | Suspended Omothol stone islands and actual open void |
| Dark Realm | `abyssalcraft:dark_realm` | Low-light darkstone terrain |

### Survival route

1. Naturally generated Coralium and Abyssalnite ore in the Overworld feed the
   initial content recipes. The Gateway Key retains its two Coralium Pearls,
   one Oblivion Catalyst, and two Blaze Rods recipe.
2. Use the key on top of a solid block with two clear blocks above it, or on
   an empty crafted Portal Anchor, then step into the visible gateway. The
   first crossing constructs a reciprocal portal in the other realm. The
   exact links are saved on the anchors; exiting cannot consume a key or
   place the player into a solid block. A small emergency floor can be created
   in wholly empty space if a realm's terrain has no safe landing nearby.
3. The progression layer handles Gateway Key upgrades. The Dreadlands key
   opens the Wasteland–Dreadlands link; the Omothol key opens the
   Dreadlands–Omothol link. To use a generated return gate, no key is needed.
4. Falling below Omothol brings a player to Dark Realm terrain. Use the
   Omothol-forged key from there to establish a return to Omothol.

### Known gaps

This is not a port of the legacy terrain algorithm, cities, lairs, dungeon
placement, fog/sky renderer, or J'zahar's black-hole cutscene. The Darklands
biome and trees have data entries but are not added to the vanilla Overworld
climate distribution in this tranche. Upper realm enemies and loot are
placeholder ecology until their actual mob and structure ports exist.
The ready-to-use portal anchor is a first-pass alternative to the legacy
four-pedestal, 1,000 PE gate-opening ritual; unchained or item-cycled
destinations are not implemented. Numeric legacy dimension saves are not
supported. Current gates use vanilla replacement materials.
