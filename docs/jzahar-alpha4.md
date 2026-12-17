# J’zahar combat animation update

The existing volley, shout, earthquake, implosion and singularity stay in the fight. The same registration, essence drop, model, textures, health phases and legacy LGPL attribution are retained.

| Added attack | Wind-up and hit | Counterplay |
| --- | --- | --- |
| Rift Lanes | J’zahar winds the staff and grimoire across his body for 40 ticks. Two straight cyan strips mark the hit area, then turn ivory at release. The marked lanes deal 18 damage once. | Step into the gap between the strips or out past the outside edge. Cover blocks the hit. Taking a step behind J’zahar or past the shown endpoint also works. |
| Gatekeeper’s Halo | J’zahar raises his staff above his head for 45 ticks. An ivory inner ring and violet outer ring mark the sweep, then an ivory band moves between them for 17 ticks. A target takes at most one 15-damage hit per cast. | Stay inside the inner ring to keep attacking in melee or back beyond the outer marker at range; the center of the arena is not automatically unsafe. Solid cover and the vertical limit still apply. |

The entity sends a single atomic animation update on each stage change: attack, stage, duration and world tick. The client eases each body-part pose from neutral into a distinct tell, shows the attack pose on the first server impact tick, then follows through and returns to idle. The original 46-tick recovery window (32 in the red phase) and vulnerability bonus remain. Shard volley width and recovery are latched at cast start. Reload or disabling AI clears unfinished windups and stale hit state.

JzaharGameTests tests both new footprint boundaries and safe zones, covers every attack’s complete server-tick timeline and client-clock decoding, and retains the earlier reward and shard checks. The exact Minecraft 1.21.1 / NeoForge 21.1.213 dedicated GameTest server passed all 41 required tests with this source overlaid on Alpha 3.

Both new attacks were also observed live on the exact client in a disposable single-player test arena. The QA contact sheet shows the key poses and corresponding lane / expanding-pulse footprints. The cloud client did not initialize an audio output, so the audible effects were not checked.
