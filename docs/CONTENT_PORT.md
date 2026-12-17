# Blocks, items, and crafting

The first content slice targets source commit `3301772d65f114341e743e5afc51ac1befa27cfe` (AbyssalCraft 2.0.0-BETA-7). Registry identifiers are kept where a block or item has been ported; examples are `abystone`, `coraliumore`, and `abyingot`. That is not a promise that a Minecraft 1.12.2 save can be opened in 1.21.1. Do not test this port in an old campaign without a backup.

## Early progression

1. Overworld Coralium Ore drops one to three Coralium Gems when mined with iron or better. Silk Touch retrieves the ore.
2. Combine three gems in a crafting grid for one size-three cluster. Use three clusters as the center row with solid stone above and below: one Coralium Infused Stone. Alternatively, combine all nine gems into one size-nine cluster and surround it with eight stone.
3. Mine the infused stone with diamond or better for one Coralium Pearl. Repeat to obtain the two pearls for the first Gateway Key. The key also needs the Oblivion Catalyst (from the altar system) and two blaze rods.
4. Four Shadow Fragments make one shard; four shards make a gem. Four gems around a Transmutation Gem make one Oblivion Shard.

## Compatibility choices and gaps

- The legacy Stronghold drop for the Dreadlands Infused Powerstone is temporarily replaced by a recipe using four Abyssal Cobblestone around a Coralium Pearl.
- While the original hides encounter/drop system is being ported, leather plus the corresponding Abyssal Cobblestone, Dreadstone Cobblestone or Omothol Stone makes the respective regional skin.
- Higher legacy harvest levels map to vanilla 1.21.1 iron and diamond tags for this tranche. The four equipment tiers preserve their original basic durability, speed, damage bonus and enchantability with modern vanilla tool classes.
- This slice does not include armor, the original tool-specific special effects, liquids or plague mechanics, most metal processing machines, all decorative variants, or the complete transmutation and progression recipes. Not all registered rewards have a live survival source.
- New fallback pixel art is generated from code. No upstream texture, model or sound file is shipped here. The optional private texture map contains file names and layering information only; it is not itself a resource pack.

The static checker is `python3 tools/verify_content.py`; consult the dedicated GameTest `ContentGameTests.coraliumMiningAndPearlCrafting` for actual loot and crafting evidence.
