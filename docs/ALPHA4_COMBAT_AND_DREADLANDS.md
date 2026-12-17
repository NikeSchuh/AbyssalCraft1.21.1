# Alpha 4: bosses and the Dread Undercroft

All four current campaign bosses retain their IDs, prior moves and progression drops. Each new move uses synchronized wind-up, strike and recovery, rather than relying on sound or model movement alone.

| Boss | New attacks | What to watch for |
| --- | --- | --- |
| Asorah | Soul Lance, Wing Rupture | Step out of the locked cyan line or behind solid cover. Leave the amber ground blast before impact. |
| Cha’garoth | Root Rend, Dread Halo | Dodge sideways out of the locked lane. On the halo, step into the safe center or retreat beyond the outer edge. An enraged Halo hit applies Dread Plague II. |
| J’zahar | Rift Lanes, Gatekeeper’s Halo | Dodge the two parallel lanes through their safe gap. Watch the traveling annulus rather than standing on its path. |
| Sacthoth | Harbinger Sweep, Shadow Rifts | Leave the forward sweep or use cover. Move between the three marked eruption spots. |

## Dreadlands

The Lair of the Dreadbeast (Cha’garoth’s lair) has a bidirectional surface entrance, procedurally connected rooms with alternate routes and stairs, supply caches and a wide arena. Newly generated chunks use the new layout. Existing lairs are not rewritten; the legacy Alpha 2/3 structure assets remain for older saves. For the clearest test, start a new world. See [the layout notes](procedural-dread-lair.md).

## Dread Plague

A Dread Charge applies stage I alongside its previous effect. A Dread Halo applies stage I before enrage and stage II after enrage. Stage II can turn limited exposed wilderness cells into actual Dreadlands biome in the Overworld or Abyssal Wasteland. It changes biome color and metadata, not blocks. Removing the effect stops additional spread but does not restore biomes already changed.

To opt out of new biome spread in one world, run `/gamerule dreadPlagueBiomeSpread false`. Back up a real save before experimenting. For an isolated test in a disposable survival world, stand in open Plains and run `/effect give @s abyssalcraft:dplague 30 1`. See [the Dread Plague notes](dread-plague.md) for precise limits and safeguards.
