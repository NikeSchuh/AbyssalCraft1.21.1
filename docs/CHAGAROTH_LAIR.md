# Cha'garoth's Lair

An original 33 × 35 × 41 template, newly authored for the 1.21.1 port.
In Dreadlands, Dreadlands Forest, and Dreadlands Mountains, look for a short
dread-brick beacon tower. Enter through the red-lit arch, go down the covered
stair, and interact with the red seal in the foyer. The boss appears on the
central stone dais. The broad side lanes around the dais are left open for
retreat and dodging; pillars near the room's edge provide cover.

The structure and structure set have the stable ID
`abyssalcraft:chagaroth_lair`. In Dreadlands, `/locate structure
abyssalcraft:chagaroth_lair` can find a naturally generated instance. The
authored biome tag limits natural generation to three existing Dreadlands
biomes. No vanilla or existing AbyssalCraft biome JSON is overridden.
The template places the seal dormant without spawning an entity. Activating
it creates one persistent Cha'garoth; the block's spent state is saved like
any other block state. A blocked arena or Peaceful difficulty leaves the
seal reusable. Open the lair in a newly generated chunk: existing terrain
is not retrofitted.

The upstream 1.12.2 version used a separate entrance with a consumable
sealing key, then placed a multi-part lair and a one-use boss spawner.
This port preserves the descent and one-use encounter but uses one
height-projected Jigsaw template and a directly usable seal. It does not
reuse the legacy template, layout, textures, models, sounds or loot table.
The side cache intentionally does not contain a gateway key.

## Rebuilding the template

From this repository root, `python3 tools/author_chagaroth_lair.py` writes
the template, registry JSON, and replacement model definitions under
`src/main/resources`. It only uses Python's standard library. The script
writes `assets/abyssalcraft/lang/en_us.lair.json` as a merge fragment:
merge those string keys into the actual `en_us.json` before packaging.

Integration: call `LairContent.register(modBus)` from the common mod
entrypoint. The seal resolves `abyssalcraft:chagaroth` at activation. The
boss and Dread Plagued Gateway Key processing are owned by separate modules.
