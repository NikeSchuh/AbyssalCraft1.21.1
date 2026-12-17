# Sacthoth: expanded fight

Sacthoth keeps his 300 health, loot, ritual, entity and item IDs, Shadow Flame, melee, teleport and defeat summons. His attack clips now run on the server and send move, phase and elapsed ticks to the client. A matching original humanoid animation drives the head, torso, arms and legs for the entire wind-up, strike and recovery. The existing texture and eye-mask paths/UVs are unchanged.

| Move | What you see | Counter | Timing |
|---|---|---|---|
| Shadow Flame | Leans back and spreads both arms, then lunges forward into the locked violet line and blue flame | Sidestep or use a solid block for cover | 26-tick tell, four pulses every nine ticks, 24-tick recovery |
| Harbinger Sweep | Twists and raises his right arm; a magenta arc marks the forward sector before the broad swing | Move behind him, step outside the arc or use solid cover | 31-tick tell, one 12-damage impact and knockback, 7-tick swing, 29-tick recovery |
| Shadow Rifts | Raises both hands; up to three cyan rings mark the player's old floor position and both flanks, then erupt as he drives both hands down | Exit the marked floor or step between the rings; markers cannot follow you | 38-tick tell, one 10-damage impact and brief Weakness, 10-tick strike pose, 34-tick recovery |

The close-range cycle exposes all three moves; out of sweep/flame reach, Rifts remain possible up to 15 blocks away. They’re sampled and telegraphed on actual walkable terrain and don’t damage other floors or break terrain. Marks do not move after the first cue. Ambient Blindness is now intermittent Darkness while hunting, so it doesn’t hide most of the wind-up. Direct Shadow Flame hits still blind.

Source remains LGPL-3.0-only. No new required resources or original mod artwork. No new registration is needed; integrate this overlay’s `src/main` files. `verification/` is disposable tooling and must not go into the release JAR.

## Verification

- Exact Minecraft 1.21.1 / NeoForge 21.1.213 dedicated run: **41/41 required GameTests passed**. Three tests cover encoded phases and contact ticks for all moves, visible footprint boundaries, and a real survival target taking damage only during the strike. The live test also checks a wall stopping the sweep and a sidestep through the rift gap without retargeting.
- The exact graphical client launched a private fixture arena and rendered all nine attack/phase combinations. The snapshot probe is test-only. It doesn't establish long survival balancing or shader-pack compatibility.
