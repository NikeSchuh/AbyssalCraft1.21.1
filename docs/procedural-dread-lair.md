# The Dread Undercroft

The Dreadlands boss lair keeps its original `abyssalcraft:chagaroth_lair` structure ID and random-spread placement. Newly generated starts use a deterministic room graph; pre-existing starts keep their old jigsaw pieces, sealed chamber and spent-state behavior. The old native pool and template remain on disk for saved-piece deserialization.

## Generation and room design

- Usually 14–17 rooms, always a surface entrance and single boss arena, with two to four independent loops. A bounded fallback can use up to 21 rooms.
- Original vanilla-NBT tiles: entry hall, ribbed gallery, tomb, supply store, cinder forge, Ghoul Watch, and boss arena. Decorative variants rotate without shifting their valid wall sockets.
- Only generated links cut open sockets. Three-block-wide stairs reconcile adjacent elevations. The lit surface ladder is bidirectional; the stone entrance is approximately 51 blocks west and 8 south of the structure’s vanilla locate marker.
- Supply caches, a visible furnace-coal hazard off the main walking lanes, and one capped guard spawner add exploration decisions without requiring loot gates or obstructing a mandatory route.
- The 41 × 41 × 15 arena has 39 × 39 interior floor space with 13 blocks of vertical clearance. The seal is ten blocks west of the true boss origin, with a readable activation sign and corner refuge areas. The original interaction still consumes the seal only on successful spawn and prevents duplicates.
- No upstream art, template or reserved resource is copied. The arrangement is original, with the LGPL [AbyssalCraft source](https://github.com/Shinoow/AbyssalCraft/tree/3301772d65f114341e743e5afc51ac1befa27cfe) credited for the Dreadlands setting and Cha’garoth encounter inspiration.

## Two topology examples

`E` entrance, `G` gallery, `T` tomb, `S` store, `F` forge, `W` Ghoul Watch, `B` boss. Relative floor heights are `-`, `=`, or `+`. The sample seeds feed the layout generator; a world derives that generator seed from the structure's chunk and world seed.

```text
Seed 42: 14 rooms, 15 halls, 2 independent loops


      F- ---G+ ---G= ---B=
        |     |
E=    G+ ---G=
  |     |     |
G= ---T- ---G=
  |     |     |
S+    G-    G- ---W-

Seed 2026: 17 rooms, 20 halls, 4 independent loops
W+ ---G-
  |     |
G+ ---F- ---G=
  |           |
E= ---G= ---G=
  |     |     |
G+ ---T+    S+ ---G=
        |     |
G= ---G+ ---G- ---T= ---B=

```

The room author script is `tools/author_procedural_dread_lair.py`, requiring only the Python standard library. The standalone planner check covers 4,096 seeds for deterministic distinct layouts, graph connectivity, nonoverlapping room footprints, stair pitch and a single reachable boss. The native Java fixture has its own disposable world loader so ordinary GameTest mode cannot silently substitute a flat world.

## Engine verification

An isolated packaged overlay was launched through Minecraft 1.21.1 / NeoForge 21.1.213. All 39 required GameTests passed. The native Dreadlands test generated 14 rooms and 32 pieces from vanilla locate, round-tripped each piece’s save data, found a traversable surface-shaft-to-seal route, checked an open and dry 33 × 33 × 13 combat envelope, and verified one real boss spawned from two clicks after an obstructed attempt. Reading the saved region independently confirmed seven correctly tagged loot chests, a capped ghoul spawner and one persisted spent seal. All 12 generated data/language files also reproduced their original hashes. The native test is not a graphical client playthrough or a test of manually upgrading a long-played save.
