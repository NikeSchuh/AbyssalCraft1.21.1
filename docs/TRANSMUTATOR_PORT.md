# Transmutator

The 1.21.1 block keeps the legacy `abyssalcraft:transmutator` ID. The old
`transmutator_on` was the separate lit block, not a second machine; this
version uses one block with a lit state. No 1.12.2 world migration is implied.

## Make and use it

Craft `CCC / CGC / RBR`, with 5 Coralium Bricks (C), a Transmutation Gem (G),
2 Blocks of Refined Coralium (R), and a Liquid Coralium Bucket (B). Right-click
the block to open the three-slot screen. The **top-left** slot is input,
**bottom-left** is fuel, and **right** is the result. Arrow and flame progress
are separate.

To make the **Omothol Forged Gateway Key**, defeat **Cha'garoth** to obtain the
**Dread Plagued Gateway Key**, put that key into the top-left slot and one
**Coralium Gem** into the fuel slot. After 200 consecutive work ticks (about
10 seconds) take the forged key from the right slot and use it in the Dreadlands
to make an Omothol portal. This carries forward the original machine route
rather than the alpha's temporary Dreadlands altar recipe.

## What powers the process?

It consumes items, not a book's Potential Energy. Legacy fuels with available
items include Coralium Gem/Brick (200 ticks), Coralium Gem Clusters (200 ticks
per contained gem), Coralium Pearl (2,000), Blaze Powder (1,200), Blaze Rod
(2,400), and a Liquid Coralium Bucket (20,000; returns an empty bucket). In
legacy behavior one 100-tick flesh fuel is not enough on its own: a second
must already be queued when the first burns out. Burn drains while lit,
including when blocked, but no fresh fuel is opened until the output can
accept the result. Breaking the machine drops its current inventory;
progress and burn are preserved when saving and reloading the same block.

Hoppers insert input from above, fuel from the sides, and extract results or
an empty bucket from below. Shift-click prioritizes processing for an item
that can be both input and fuel; drag it into the bottom-left slot to use it
as fuel. Comparator strength follows how full the three slots are.

Preserved transmutations include exact gateway and ore-material conversions,
stone/cobblestone/stone bricks to and from their Darklands variants, and
available vanilla conversions such as Gravel → 2 Flint or White Wool →
4 String. Rules stay at the original 200 work ticks. Third-party Ore Dictionary
recipes and conversions depending on content not yet ported aren't included.
XP uses the declared legacy recipe amount per completed operation on player
collection, rather than the old output-stack lookup that relied on smelting
XP; hoppers do not grant player XP. The menu uses the built-in Minecraft GUI,
and the block textures are original stand-ins.

## Integration and checks

The mod entry point calls `TransmutatorContent.register(modBus)`. The common
creative list may add `TransmutatorContent.ITEM`. Merge the language and
mineable/pickaxe tag fragments alongside this file. `runGameTestServer`
covers the 199/200-tick boundary, exact one-key contract, actual scheduled
ticks across a block entity NBT reload, and side/blocked-output checks.

Behavior and IDs are based on Shinoow’s LGPL-3.0 upstream revision
[3301772d](https://github.com/Shinoow/AbyssalCraft/commit/3301772d65f114341e743e5afc51ac1befa27cfe):
`TileEntityTransmutator`, `BlockTransmutator`, `TransmutatorRecipes`,
`AbyssalCrafting`, and the block recipe in `MiscHandler`. No original protected
texture, sound, model, or GUI file was copied.
