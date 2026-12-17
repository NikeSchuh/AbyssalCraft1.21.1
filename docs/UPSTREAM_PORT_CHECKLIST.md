# AbyssalCraft port acceptance checklist

**Scope:** behavior and registry comparison against original AbyssalCraft, not a feature-complete claim. Mark a category verified only after the indicated runtime test. Names/ports of registry IDs alone do not claim legacy save support.

## Pinned baseline

- Requested [Shinoow/AbyssalCraft master](https://github.com/Shinoow/AbyssalCraft/tree/3301772d65f114341e743e5afc51ac1befa27cfe), commit `3301772d65f114341e743e5afc51ac1befa27cfe` (2026-09-26). Its build properties declare Minecraft 1.12.2, Forge 14.23.5.2846, and AbyssalCraft 2.0.0-BETA-7.
- [Publisher's released legacy version](https://www.curseforge.com/minecraft/mc-mods/abyssalcraft/files/all?page=1&pageSize=20&version=1.12.2): 2.0.0-BETA-7 for Minecraft 1.12.2, June 15, 2026. Its [release source commit](https://github.com/Shinoow/AbyssalCraft/commit/8a4b1d22beeba5a3517132b6f3799f00f1914de3) predates the master baseline by seven commits; do not describe the later work as part of the published JAR.
- As a scale check, master has 280 original blockstate files, 402 recipe files, 78 loot-table files and 36 structure templates, in addition to Java-coded recipes and generation. These counts describe the upstream tree, not the number of systems or what this port shipped.

## Progression and stable IDs

| Area | Upstream anchors | Required behavioral check |
| --- | --- | --- |
| Discover the mod | Darklands biomes; Darkstone `darkstone`; Coralium Pearl `cpearl`; Oblivion Catalyst `oc`; lesser shoggoth `lessershoggoth` | On a fresh survival seed, find Darklands and worldgen resources, mine them with correct tools, fight mobs, receive drops and discover the starting route without using commands or creative. |
| Read and charge | `necronomicon`, `necronomicon_cor`, `necronomicon_dre`, `necronomicon_omt`, `abyssalnomicon`; Potential Energy, statues, collectors, relays, containers, and events caused by gathering PE | The first book crafts and explains the next step. PE remains on the correct stack through relog, loss/death is intentional, energy is neither duplicated nor lost at invalid altar uses, and effects sync to two clients. |
| Rituals / entry | Gateway Key `gatewaykey`; altar/pedestal families by material; Transmutation Gem `transmutationgem`; portal ritual | Create a proper ritual site, supply offerings, and complete one positive ritual. Wrong book tier, missing offerings or insufficient PE must not consume input or create a portal. Verify the initial key by crafting it rather than gifting it through creative. |
| Abyssal Wasteland | First dimension after the starting world. Original dimension is numeric but biome ID is `abyssal_wastelands`; modern dimension ID is `abyssal_wasteland`. Asorah `dragonboss`, Eye of the Abyss `eoa`, Dreadlands-infused Powerstone `psdl`, and `gatewaykeydl`. | Enter naturally, find structures and regional resources, summon/defeat Asorah and receive the Eye, infuse the next key, and return without being stranded. Verify the legacy powerstone-and-Eye gate or explicitly label differences. |
| Dreadlands | `dreadlands`, `dreadlands_forest`, `dreadlands_mountains`, `dreadlands_ocean`; Cha'garoth `chagaroth`, lair, Dread Plague, dropped `dreadkey`, transmutation to `gatewaykeyjzh`. | Find the lair in survival, defeat Cha'garoth, obtain and process the key using the intended machine. Verify Dread contagion protection and persistence without griefing a saved world. |
| Omothol | `omothol`; Remnants, trade, city architecture, J'zahar `jzahar`, Ethaxium and endgame book. | Traverse islands/city, verify J'zahar phase and kill persistence, test related rewards, unlock the endgame recipe and route, and verify return portal behavior on a fresh and reloaded world. |
| Dark Realm | `dark_realm`; shadow mob line and Dark Realm return connection to Omothol. Sacthoth `shadowboss` is an additional summonable shadow boss, not a replacement for the main key chain. | Reach naturally from Omothol; check characteristic terrain, mobs, exploration and ability to return. For Sacthoth, also check summon conditions and behavior matching the source. |
| Supporting systems | Crystallizer, Transmutator, Materializer, rending, sacrificial altars, multiple enchanted/upgradeable gear sets, research unlocks, progression pages, effects, structures, optional mod integrations | Run each machine with recipe, no-match, full-output and unload/reload cases. Check dedicated-server class loading, client rendering, multiplayer recipe sync, and integrated-mod dependencies individually. |

References at the pinned baseline: [item IDs](https://github.com/Shinoow/AbyssalCraft/blob/3301772d65f114341e743e5afc51ac1befa27cfe/src/main/java/com/shinoow/abyssalcraft/init/ItemHandler.java), [block IDs](https://github.com/Shinoow/AbyssalCraft/blob/3301772d65f114341e743e5afc51ac1befa27cfe/src/main/java/com/shinoow/abyssalcraft/init/BlockHandler.java), [entity registration and spawning](https://github.com/Shinoow/AbyssalCraft/blob/3301772d65f114341e743e5afc51ac1befa27cfe/src/main/java/com/shinoow/abyssalcraft/init/EntityHandler.java), [dimensions and adjacency](https://github.com/Shinoow/AbyssalCraft/blob/3301772d65f114341e743e5afc51ac1befa27cfe/src/main/java/com/shinoow/abyssalcraft/init/WorldHandler.java), [rituals and machines](https://github.com/Shinoow/AbyssalCraft/blob/3301772d65f114341e743e5afc51ac1befa27cfe/src/main/java/com/shinoow/abyssalcraft/common/AbyssalCrafting.java).

## Verification commands

From a clean checkout: use JDK 21, Python 3.11+, and `bash qa/run_checks.sh` (Unix) or the commands individually in PowerShell:

1. `python qa/verify_port.py --require-license` and `python -m unittest discover -s qa`.
2. `./gradlew build` (`./gradlew.bat build` on Windows). Run `python qa/verify_port.py --require-license --jar build/libs/<actual-binary-name>.jar`; not the sources JAR.
3. `./gradlew runGameTestServer` (Windows: `./gradlew.bat runGameTestServer`). Require the four named AbyssalCraft tests to pass, not merely a successful compile. This uses a separate GameTest run, not the public server or a real player save.
4. `./gradlew runClient` on a graphics-enabled machine. Create a fresh world and play the survival/progression route above; check the creative tab, inventory item models, mob renderers, book/altar feedback, portal effects and visuals.
5. For multiplayer, boot a local dedicated test server in a separate empty run directory under already-approved server terms. Connect matching clients. Traverse forward/reverse, observe structure and reward persistence across an actual restart, then test delayed join. Do not copy or accept another user's Minecraft server EULA and do not infer client/multiplayer success from GameTest.
6. Only claim migrating 1.12.2 worlds separately after a tested full conversion of copied worlds, including old numeric dimensions, metadata blocks, entity remaps, PE and custom NBT. Preserved IDs are a starting point, not proof.

The automated asset gate rejects exact copies (even renamed) of reserved upstream resources and conservatively includes blockstate/structure assets in its deny set. It cannot prove the provenance of modified art; review every newly added art, sound or prefab before distribution. The test NBT is an original generated air-only template and is unrelated to the upstream structures.
