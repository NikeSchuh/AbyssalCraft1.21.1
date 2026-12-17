# Asorah encounter changes

Asorah keeps `abyssalcraft:dragonboss`, the Phantom flight/sweep, sight-interrupted Dragon Fireball, half-health escort call, escort drain/heal, loot table, and original UV-compatible skin. The new actions alternate with the dragon breath instead of overlapping it.

| Move | Tell | Impact | Recovery |
| --- | --- | --- | --- |
| Dragon Breath | 24 ticks, purple breath gathers at the mouth, jaw opens | Original Dragon Fireball (cover during wind-up still cancels it) | 14 ticks |
| Soul Lance | 30 ticks, cyan lane from the fixed mouth through the original target line; wings tuck and neck coils | One 10-damage beam; sidestep or use solid cover | 18 ticks |
| Wing Rupture | 32 ticks, amber ground circle at the locked target position; both wings rise | One 9-damage ground burst inside 4.5 blocks, with outward knockback; solid cover and elevation still work | 20 ticks |

Strike pose holds for 6/7/8 ticks respectively, with damage applied only at its start. Small recovery returns to ordinary flight; below half health the pause between specials is shorter. When there is no ground beneath the target, Rupture is skipped rather than creating an invisible impact. Airborne the boss holds its casting position during each wind-up and strike, and no contact-sweep damage overlaps that tell.

The client reads a tracked tick/phase snapshot to pose the existing spine, neck, jaw, wings, tips and tail. Dragon Minions keep their existing animation. No legacy model, sprite, sound, texture or binary was imported. Visuals use stock Minecraft particles and audio hooks.

Run `verification/run.sh` from the worker overlay for the pinned NeoForge 21.1.213 dedicated GameTests. `verification/client.sh` stages a disposable exact-version Minecraft client and captures the animation stages via the in-game screenshot API; visual fixture code is never shipped.
