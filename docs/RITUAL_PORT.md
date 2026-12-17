# Ritual and Necronomicon slice

This 1.21.1 implementation is based on LGPL release source for AbyssalCraft
by Shinoow, upstream commit [3301772d](https://github.com/Shinoow/AbyssalCraft/commit/3301772d65f114341e743e5afc51ac1befa27cfe).
The old book capacities and mechanics were adapted from `ItemNecronomicon`;
offering layout, names, and key progression were adapted from `RitualUtil`,
`AbyssalCrafting`, and the old recipe data. The Java implementation is modern
project code; the upstream textures, models, sounds, and localization were not
copied. Stand-in icons and block geometry are generated in this port.

## Starter walkthrough: first Gateway Key

Start a fresh world or travel to new chunks to find the new ores. You'll need
a diamond pickaxe for Coralium Infused Stone, and a way to get blaze rods.

1. **Make the book.** At a crafting table use the following shape: `RRI / RBR / RRI`, where R is rotten flesh, I is an iron ingot, and B is a book. Right-click
   in the air with the Necronomicon for its guide.
2. **Get Coralium Pearls.** Find Coralium Ore in new Overworld stone around Y 3
   to Y 43; mine it for Coralium Gems. Craft nine gems into one Cluster of 9.
   Put the cluster in the middle of a crafting table with eight ordinary
   Stone around it to make Coralium Infused Stone. Place and mine that block
   without Silk Touch to get a Coralium Pearl. Repeat as needed.
3. **Get Shadow Gems.** Find Shadow Creatures in Dark Forests, Swamps,
   Mangrove Swamps, or the Darklands. Four Shadow Fragments in a 2×2 make
   one Shadow Shard; four Shadow Shards in a 2×2 make one Shadow Gem.
4. **Build the charger.** For the Cthulhu Statue, craft `.S. / GSG / BBB` (S
   Shadow Gem, G gold ingot, B cobbled deepslate, . blank).
   Craft the Energy Pedestal as `MCM / MSM / MMM` (M polished deepslate or
   Monolith Stone, using one material for all M slots; C a Coralium Pearl;
   S a Shadow Gem). Put the Statue within three blocks of the Energy Pedestal
   on each horizontal axis and no more than one below or two above. It stores
   500 PE per second up to 4,000. Use an empty hand to check the buffer and
   right-click with the book to draw from it. A starter book needs two draws
   to reach 5,000 PE starting from an empty book.
5. **Make the circle.** Arrange nine Cobblestone at one height with clear space
   above: one center; four at (±3, 0) and (0, ±3); four at (±2, ±2). Sneak-right-
   click the center with the book in the Overworld. The stones become a central
   altar and eight pedestals.
6. **Make a Transmutation Gem (300 PE).** Right-click the altar with a Coralium
   Pearl. On the eight pedestals place 2 Diamonds, 2 Ender Pearls, and 4 Blaze
   Powder, one item per pedestal. Their order does not matter. Use the book on
   the altar and retrieve the gem with an empty hand. Repeat four times to get
   one gem for each Oblivion Shard. You will need more gems for later rites.
7. **Make the Oblivion Catalyst (5,000 PE).** Craft each Oblivion Shard from
   one Transmutation Gem with four Shadow Gems above, below, left and right.
   Put one Eye of Ender on the altar and 4 Redstone plus 4 Oblivion Shards on
   the eight pedestals. Charge the starter book to its full 5,000 PE, use it
   on the altar, and retrieve the Catalyst with an empty hand.
8. **Open the gateway.** Craft `.CP / .BC / B..` (2 Coralium Pearls C,
   1 Oblivion Catalyst P, 2 Blaze Rods B, . blank). Use the key on top of a solid block
   with clear space above, then enter the portal. The portal creates a return
   gateway on the other side. The key is reusable.

## Wasteland, Dreadlands, and Omothol

- For each upgrade, craft three of its region's Skin. This build lets you
  craft each Skin shapelessly from one leather plus one local stone: Abyssal
  Cobblestone, Dreadstone Cobblestone, or Omothol Stone. Then combine the
  previous book and three skins in a 2×2: `SS / SB`, where B is the book.
  Any charge on the old book is not carried through the crafting table.
  Capacities: 5,000, 10,000, 20,000, 40,000, and 100,000 PE.
- **Asorah:** In the Wasteland, sneak-use the second-tier book to form the
  circle from Abyssal Cobblestone. Leave the altar empty. Offer 4 Gold
  Ingots, a Transmutation Gem, a Water Bucket and an Enchanting Table,
  leaving one pedestal empty. Use the book with 1,000 PE; defeat Asorah
  for the Eye of the Abyss.
- **Dreadlands Key:** Put the starter Gateway Key on the Wasteland altar.
  Offer 1 Transmutation Gem, 1 Dreadlands Infused Powerstone and 1 Eye of
  the Abyss, leaving the other pedestals empty. A Powerstone takes 4
  Abyssal Cobblestone around 1 Coralium Pearl. The ritual costs 10,000 PE.
  Retrieve the new key, use it in the Wasteland, and enter the gateway.
- **Omothol Key:** In the Dreadlands, upgrade the book and form a circle from
  Dreadstone Cobblestone. Put the Dreadlands Key on the altar and offer 2
  Dreadium Ingots (smelt Dreaded Abyssalnite Ore), 1 Dreadstone Cobblestone,
  and 1 Transmutation Gem. Keep the four other pedestals empty.
  The ritual costs 20,000 PE. Retrieve the new key, use it in the Dreadlands,
  and enter the gateway.

On a valid ritual, offerings are consumed exactly once, except for the empty
slots. On an invalid or underpowered ritual, the altar and PE are unchanged.

## Scope limits

- The guide currently uses localizable system text rather than the original
  page GUI, knowledge/research unlocking or JEI integration.
- A stone circle has real inventory and server-side PE persistence, but the
  ritual recipes run instantly rather than the old timed animation system.
- The PE statue and deepslate Energy Pedestal are accessible stand-ins; they
  do not implement Places of Power, disruptions, relay networks, or all deities.
- The Dreadlands-to-Omothol path is explicitly a temporary ritual in place of
  the full Sealing Key, transmutation, and boss progression.
- There is no 1.12.2 save migration. The Abyssalnomicon recipe requires its
  original identified materials but the endgame loot path must still be ported.

## Integration

Register `RitualContent.register(modBus)` alongside other registries.
`RitualContent.creativeItems()` may be fed to the common creative tab.
Merge the two JSON fragments in this directory into en_us and mineable/pickaxe,
respectively. `tools/test_ritual_rules.sh` exercises the pure Java rule layer
with a Java 21 JDK (no Minecraft process required).
