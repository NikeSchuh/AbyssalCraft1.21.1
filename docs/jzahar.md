# J’zahar, Gatekeeper of the Abyss

**Source:** Shinoow’s [legacy EntityJzahar.java at `3301772d`](https://github.com/Shinoow/AbyssalCraft/blob/3301772d65f114341e743e5afc51ac1befa27cfe/src/main/java/com/shinoow/abyssalcraft/common/entity/EntityJzahar.java), LGPL-3.0. This modern implementation re-expresses the encounter from that design. The geometry, skin and emissive map were newly authored; sounds and bolt mesh use vanilla resources. No legacy model, sound or texture files are included in this stage. The skin generator in `tools/generate_jzahar_textures.py` reproduces the atlases.

## Integration

- Call `com.shinoow.abyssalcraft.entity.JzaharContent.register(modBus)` once from the mod constructor. Its public `JZAHAR` holder resolves to `abyssalcraft:jzahar`.
- Merge the keys in `en_us.jzahar.json` into the project’s existing English language file. The renderer and its layer subscribe on the client distribution only.
- Spawn in the Omothol arena with six or more clear blocks above the floor and room to step out of warnings. No biome/ambient spawning is registered. `/summon abyssalcraft:jzahar` and an egg are available for testing.
- Defeat awards one existing `abyssalcraft:gatekeeperessence` via the loot table and a player kill grants `abyssalcraft:defeat_jzahar`. This boss does not create, delete or move a portal; Dark Realm progression belongs to the existing portal path.

## Encounter

J’zahar’s 500 HP, 10 armor and maximum close quake damage of 30 match legacy values. The boss bar progresses through blue, green, yellow and red as health reaches each quarter. Its attacks are separate from recoveries and are deterministic within each phase; reloading discards a pending target snapshot, not the arena or the attack cursor.

| Attack | Warning | Safe response |
| --- | --- | --- |
| Shard volley | Soul flame at the caster’s face | Strafe or use solid cover; shards stop on impact. |
| Shout | Cyan wedge on the floor | Step to the side or behind cover. |
| Earthquake | Double amber ring centered on the boss | Jump at impact, move outside the ring or use cover. |
| Implosion | Violet ring fixed at target’s starting location | Keep moving out of the ring. |
| Final-phase singularity | Large cyan field and smaller violet core | Leave the field or use cover; damage occurs once in the core. |

The old forced dimensional travel/creative punishment, mass entity deletion and arena block destruction are not ported. Shards do not explode and singularity pull is bounded in time, range and strength.

## Local verification

`check/run-213.sh` builds an overlay against the Alpha 2 baseline, starts the real Minecraft 1.21.1 / NeoForge 21.1.213 GameTest server, and never modifies that checkout. It runs registry/attribute and real loot tests, warning/phase boundary tests, projectile damage and physical wall impact tests along with the pre-existing Alpha 2 suite. `check/JzaharModelBake.java` exercises the client model bake without launching a live client.
