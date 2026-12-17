# Cha’garoth encounter (NeoForge 1.21.1)

- Spawn ID `abyssalcraft:chagaroth`, creative egg `abyssalcraft:chagaroth_spawn_egg`. `ChagarothContent.register(IEventBus)` registers both, plus the nonpersistent projectile `abyssalcraft:dreadedcharge`. The boss does not spawn as part of a normal biome mob population. Use the separate world slice for Dreadlands lair placement and activation.
- Cha’garoth is rooted, fireproof, and has 1,000 health, 10 armor, and full knockback resistance. The boss bar is local (42 blocks), with a color change at 35% health. It still falls normally if the floor is missing. The visual shell is a newly modeled three-headed rooted dreadbeast, not the original asset.
- **Volley:** glowing mouths and a growl signal three charges fired toward the original target line. Charges strike blocks without exploding, expire after five seconds, and inflict a brief Wither effect in place of the old spreading Dread Plague. Keep solid cover between you and the charges.
- **Slam:** a crimson radius-5 warning ring shows the close-range area. The roots brace for 30 ticks before damage and knockback. Get out of the ring or behind cover.
- **Rupture:** below 65% health the boss can mark up to three players' current ground positions. Marker rings last 38 ticks before eruption; moving out avoids it. Overlapping markers never multiply one person's damage.
- **Recovery:** the boss leans forward and takes 22% extra damage until recovery ends. Firing pace increases at low health. Attacks do not mutate biomes, blocks or environmental terrain.
- **Progression:** standard loot is exactly one `abyssalcraft:dreadkey`, using the item registered by core Content. The default `doMobLoot` gamerule must remain on. No boss regen, old finale dialogue/animation, first-generation lair placement, summoned passengers, or persistent plague are implemented in this encounter slice. The existing alpha release's documented save incompatibility still applies.

## In-game check

On a disposable Normal-difficulty survival world with commands enabled, summon `/summon abyssalcraft:chagaroth ~ ~ ~` in a clear, large arena, or trigger the new lair seal if world integration is present. Verify target acquisition, full boss bar, each mouth/ring windup and counterplay, angry bar and stronger pace, and a single Dread Key after defeat. Keep the two rooms far apart if testing independent bosses. Try a charge behind a solid block and verify it neither crosses nor ignites the barrier.

## Attribution and assets

The encounter is a NeoForge adaptation of the gameplay design from Shinoow’s [LGPL-3.0 EntityChagaroth](https://github.com/Shinoow/AbyssalCraft/blob/3301772d65f114341e743e5afc51ac1befa27cfe/src/main/java/com/shinoow/abyssalcraft/common/entity/EntityChagaroth.java), retaining the legacy entity ID, health, armor, rooted movement, and three-headed ranged theme. New code implements telegraphs, wall-safe charges, phase attack scheduling, and target filtering rather than copying the old 1.12 code. It does not redistribute the older model, texture, or sounds. The renderer uses independently authored 224×128 UVs (old skins do not fit them). `tools/generate_chagaroth_texture.py` reproduces the original replacement atlas using only Pillow; the charge sprite and sounds refer to vanilla assets.
