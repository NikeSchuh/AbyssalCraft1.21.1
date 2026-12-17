# Dread Plague

The fictional effect preserves the legacy registry ID `abyssalcraft:dplague`. Stage I slows and periodically damages characters down to one hit point. Stage II doubles the movement penalty and increases the damage rate. Vanilla effect rules handle duration, synchronization, milk and commands. Cha’garoth and the defined dread creature types are immune. The artwork is a new transparent 18 × 18 icon; no upstream asset is bundled here.

Stage II can stain the real surface biome of eligible wilderness in the Overworld or Abyssal Wasteland. It leaves buildings, blocks, block entities and terrain unchanged; alters only the existing biome palette at ground and foot level; and sends Minecraft’s vanilla chunk-biome update to players already tracking the chunk. A patch is anchored to the afflicted entity’s first eligible outdoor position, never follows the entity beyond that area, and never loads missing chunks. The patch can change at most eight 4 × 4 surface columns per infection, two per three-second pulse, with their centers within ten blocks. Normal Dreadlands variants, Omothol and the Dark Realm are intentionally untouched. The per-world `dreadPlagueBiomeSpread` rule defaults to `true`; `/gamerule dreadPlagueBiomeSpread false` stops additional biome painting but does not reverse existing edits or prevent the ailment.

## Try it

In a disposable survival world or backup, stand on open, dry grass in a flat `minecraft:plains` area away from buildings and villages. Run `/effect give @s abyssalcraft:dplague 30 1` (the final number is the zero-based amplifier) and stay close to the application point for 12 seconds. The F3 biome display in the patch should show `abyssalcraft:dreadlands`; blending can make a small patch’s visual boundary soft. Use `/effect clear @s abyssalcraft:dplague` or milk to end the status effect. In-game client rendering was not rechecked merely by testing the vanilla packet codec.

## Scope and safeguards

- Every 4 × 4 candidate is checked for an exposed natural surface. Constructed roofs or flooring, structures recorded by worldgen, fluid, non-supported biomes, unsupported dimensions and unavailable chunks are excluded. The scan does not identify a player-built lawn made entirely of unmarked natural grass/dirt: it can tint that lawn, but it never replaces its blocks.
- Settings stop new mutations, not past ones. Back up the save before testing if tint rollback matters. Reapplying stage II while it is active does not move or refill its patch; repeatedly clearing and acquiring a fresh effect can make new bounded patches. Nothing spreads onward from painted ground alone.
- Legacy cloud/creature-conversion behavior is not included in this implementation. The 1.12 code had broad pillar-like biome changes and could copy the ailment between victims; the modern port limits the terrain change to actual localized surface biome cells.

Legacy reference: Shinoow/AbyssalCraft pinned at `3301772d65f114341e743e5afc51ac1befa27cfe`, `MiscHandler` (ID and amplifiers), `PotionEffectUtil.applyDreadEffect` (strong-stage spreading and damage), and `EntityChagaroth.onLivingUpdate` (boss vicinity propagation). 
