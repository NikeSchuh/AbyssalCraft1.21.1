# Mobs and first Asorah encounter

This is a NeoForge 1.21.1 alpha encounter set, not a feature-complete recreation of Shinoow's original mobs. Legacy identifiers and the design inspiration for this tranche are from [Shinoow/AbyssalCraft](https://github.com/Shinoow/AbyssalCraft/tree/3301772d65f114341e743e5afc51ac1befa27cfe). The entity implementations, mob textures, and replacement Shoggoth and Wyrm geometry in this tranche are newly authored.

| Entity ID | Where to encounter it | Main behavior / reward |
|---|---|---|
| `abyssalzombie` | Dark Forest, Swamp, Mangrove Swamp, and Abyssal Wasteland | Poison on a successful bite; Coralium Flesh |
| `depthsghoul` | Abyssal Wasteland | Faster undead with slowing claw strikes; Abyssal Ghoul Flesh |
| `shadowcreature` | Dark Forest, Swamp, Mangrove Swamp, registered Darklands biome | Fast, fragile hunter using a short Darkness effect; drops 1–3 Shadow Fragments to start the gateway route |
| `lessershoggoth` | Dark Forest, Swamp, Mangrove Swamp, registered Darklands biome | Poisoning melee and a delayed acid burst with a particle ring; Shoggoth Flesh |
| `dragonminion` | Asorah's escort phase | Flying melee minion; Asorah may consume nearby escorts to regain health |
| `dragonboss` | Asorah ritual, or summon in a test world | Flying boss, telegraphed dragon breath, two escorts at half health; guaranteed Eye of the Abyss |

The Darklands biome is registered; the provisional vanilla biome spawns keep the first loop accessible even though Darklands is not injected into normal Overworld generation yet. Asorah has a 220-HP first-pass encounter with vanilla Phantom flight navigation, newly authored spectral wyrm visual assets, and no death cutscene. Only these six entities are implemented in this tranche. Plague infection/spread, ghoul armor and variants, other Shoggoth forms/monoliths, original multipart boss flight/collision, and later bosses are not part of this encounter set. Old saves have not been tested.

## In-game smoke checklist (Creative test world with commands enabled)

1. Set difficulty to Normal. In an open level area, use each `abyssalcraft:<entity_id>_spawn_egg` to check spawn, visible model/animation, and name. For flying mobs, use a broad open space without a ceiling.
2. Run `/summon abyssalcraft:dragonboss ~ ~3 ~ {Tags:["abyssal_smoke"]}`. Check the boss bar; switch to Survival standing near it. Watch the growl and purple breath telegraph. Break line of sight to interrupt the wind-up.
3. Bring the boss below half health without killing it. Confirm the momentary blue particles and two escorts, assuming both nearby spawn spaces are clear. A surviving nearby escort can heal the boss if it remains in sight. Finish the boss; confirm the Eye of the Abyss and boss bar cleanup.
4. Spawn lesser Shoggoth in open space, stand 3–9 blocks away with clear sight and watch for the warning ring. Step out before it bursts. Repeat while standing in range and check short poison duration.
5. On a dedicated server, assert that the mod reaches “Done”, the six entity IDs resolve via `/summon`, and `/loot spawn ~ ~ ~ loot abyssalcraft:entities/dragonboss` gives the Eye. Run those with the integrated project, since the loot and biome references require the other registration and world slices.

## Asset notes

`scripts/generate_mob_textures.py` reproduces the authored 64×64 modern undead skins, 128×64 replacement creature atlases, and four item icons. It uses no files from the original mod. The replacement Abyssal Zombie uses the modern vanilla humanoid layout; the legacy 64×32 skin requires optional local conversion. The Depths Ghoul, Shoggoth, and Wyrm UV layouts do not accept direct copies of the old resources.
