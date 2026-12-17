# Port status

Target: Minecraft 1.21.1, NeoForge, Java 21. Upstream reference: Shinoow/AbyssalCraft revision `3301772d65f114341e743e5afc51ac1befa27cfe` (Minecraft 1.12.2, 2.0.0-BETA-7 development line; not the verbatim release commit).

This file is a coverage and verification ledger, not a feature-completeness claim. Legacy modded saves are not supported. The original art/audio is not bundled.

## First alpha coverage

| Area | Implemented and remaining |
| --- | --- |
| Starting content | Darkstone family, Coralium/Abyssalnite ore progression, pioneering blocks and tools, crafting/loot/tags, and a creative tab. Use the [content guide](CONTENT_PORT.md) to start. Equipment and recipes are a subset, not the complete legacy catalog. |
| Dimensions | Abyssal Wasteland, Dreadlands, Omothol, and Dark Realm data and modern noise generators; starter ore generation and keyed linked anchors with a safe landing search. Omothol’s void route leads to the Dark Realm. Original structures and faithful biome distribution remain incomplete. |
| Rituals | Necronomicon tiers, stored Potential Energy, a simple statue and Energy Pedestal, valid item offers and a first set of recipes including Asorah and gateway upgrades. This uses a simplified book UI, spell set, and PE network. [Survival instructions](RITUAL_PORT.md). |
| Creatures | Abyssal Zombie, Depths Ghoul, Lesser Shoggoth, Shadow Creature, Dragon Minion, and Asorah with first-pass AI, authored stand-in visuals, and loot. Cha’garoth, J’zahar, Sacthoth, and much of the original bestiary remain to be ported. |
| Private textures | The optional importer creates a local resource pack from the original JAR for compatible models. The port’s public build contains replacement assets, not the original texture pack. |
| Still missing | Full late-game boss and key progression, legacy structures, machines, most ritual/spell variants, PE disruptions, legacy save migration, parity testing, and optional integrations. |

The remaining roadmap is tracked against the [upstream checklist](UPSTREAM_PORT_CHECKLIST.md). See the Alpha 2 notes below for Dreadlands progress.

## Alpha verification

- Full Gradle build of the integrated client and common code passed on Java 21 with the pinned NeoForge 21.1.213.
- All 12 required GameTests passed on 21.1.213 and on 21.1.234. Tests include live crafting and loot, entity construction and attacks, ritual inventory/energy behavior, gateway block placement and persistence, and dimension codec and terrain-column checks.
- A separate 21.1.234 embedded test world with the custom LevelStems retained exercised one Overworld → Wasteland → Overworld trip, including cooldown and reciprocal anchors. This does not substitute for completing the campaign or multiplayer travel.
- Source resource and release JAR scans passed with no exact matches to the reserved upstream asset sets. The local-only texture importer was tested with legacy assets and the built 1.21.1 JAR.

## Alpha 2: Dreadlands progression

- Added the naturally generated Cha’garoth lair and its one-use awakening seal, a three-headed boss encounter and a guaranteed Dread Key.
- The fuelled Transmutator now upgrades Dread Key to Omothol Gateway Key. The old temporary altar shortcut was removed. Liquid Coralium can be collected in the Wasteland and replaces the water placeholder for Asorah.
- Added the 16 Abyssalnite, Refined Coralium, Dreadium and Ethaxium armor pieces.
- All 25 required GameTests passed on pinned NeoForge 21.1.213. A separate embedded world fixture verified natural lair generation, its entrance and clear boss area, and a single real boss spawn. A full normal survival playthrough, late Omothol and Dark Realm boss progression, and original asset parity are not claimed.

## Alpha 3: Omothol and the Dark Realm

- Added native Omothol city and temple world generation, mineable Ethaxium, Remnants, and J’zahar with guarded activation and his one-time Gatekeeper’s Essence.
- Added the Omothol and Abyssalnomicon acquisition checks, an Ethaxium infusion rite, and a temporary Life Crystal recipe. The original elemental crystal pipeline, full research interface and legacy catalog are not yet ported.
- Added ordinary Dark Realm shadows, Sacthoth’s ritual and defeat reward, and the persistent Soul Reaper. The Sacthoth’s ritual substitutes two ingredients not yet ported; see the Dark Realm notes.
- Updated the local texture importer for Asorah, Dragon Minion and Lesser Shoggoth. Custom modern UVs for J’zahar and certain other models still use newly authored textures rather than an incorrect atlas swap.
- All 38 required GameTests passed on pinned NeoForge 21.1.213. An additional live-dimension fixture passed 43/43 including J’zahar altar retry/one-time reward, Ethaxium infusion, and Dark Realm Sacthoth summon. This is not a full survival playthrough or legacy save migration.

## Alpha 4: expanded bosses, procedural lair and Dread Plague

- Asorah, Cha’garoth, J’zahar and Sacthoth each gain two new attacks with distinct warning, strike and recovery animations. The existing progression drops are unchanged.
- New Cha’garoth lairs have 14–17 rooms in the normal layout, branches, loops, stairs, supply caches and a 41×41 arena. The older layout assets stay available to previously generated lairs. The native structure fixture verified paths, saved loot and spawner data, and a single boss spawn. A standalone topology check was exercised across 4,096 seeds.
- Dread Plague II converts a bounded patch of exposed wilderness to Dreadlands biome and saves and syncs those changes. No blocks are replaced. Turning off biome spread does not revert past changes. See the [Alpha 4 guide](ALPHA4_COMBAT_AND_DREADLANDS.md) for the opt-out and attack list.
