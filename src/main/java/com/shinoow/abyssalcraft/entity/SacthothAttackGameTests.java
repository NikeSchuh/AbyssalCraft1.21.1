// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.shinoow.abyssalcraft.entity.SacthothAttack.*;

@GameTestHolder(DarkRealmContent.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SacthothAttackGameTests {
    private SacthothAttackGameTests() {}

    @GameTest(template = "port_smoke_empty")
    public static void everySpecialHasAnExactSyncedWindStrikeAndRecovery(GameTestHelper h) {
        for (Move move : new Move[]{Move.BREATH, Move.SWEEP, Move.RIFT}) {
            Frame frame = Frame.start(move);
            Frame first = frame;
            int[] phaseCounts = new int[Phase.values().length];
            int hits = 0;
            while (frame.phase() != Phase.READY) {
                h.assertValueEqual(Frame.decode(frame.encode()), frame, "exact serialized pose");
                ++phaseCounts[frame.phase().ordinal()];
                if (frame.impacts()) {
                    h.assertTrue(frame.phase() == Phase.STRIKE, "contact only in strike");
                    ++hits;
                }
                frame = frame.next();
                h.assertFalse(frame.equals(first), "clip cannot loop to its warning");
            }
            h.assertTrue(frame.equals(Frame.READY), "return to idle and clear the clip");
            for (Phase phase : new Phase[] {Phase.WINDUP, Phase.STRIKE, Phase.RECOVER}) {
                h.assertValueEqual(phaseCounts[phase.ordinal()], move.duration(phase), move + " " + phase + " duration");
            }
            h.assertValueEqual(hits, move == Move.BREATH ? 4 : 1, move + " strike count");
        }
        h.assertValueEqual(chooseNext(Move.NONE, 9.0), Move.BREATH, "first move");
        h.assertValueEqual(chooseNext(Move.BREATH, 9.0), Move.SWEEP, "close follow-up");
        h.assertValueEqual(chooseNext(Move.SWEEP, 9.0), Move.RIFT, "third distinct move");
        h.assertValueEqual(chooseNext(Move.BREATH, 12.0 * 12.0), Move.RIFT, "only rift reaches 12 blocks");
        h.assertValueEqual(chooseNext(Move.RIFT, 17.0 * 17.0), Move.NONE, "nothing hits outside reach");
        h.succeed();
    }

    @GameTest(template = "port_smoke_empty")
    public static void footprintsMatchWarningShapes(GameTestHelper h) {
        Vec3 east = new Vec3(1, 0, 0);
        h.assertTrue(insideSweep(sweepEdge(Vec3.ZERO, east, SWEEP_HALF_ANGLE - .001, SWEEP_RADIUS - .001),
                Vec3.ZERO, east), "inside telegraphed outer edge");
        h.assertFalse(insideSweep(sweepEdge(Vec3.ZERO, east, SWEEP_HALF_ANGLE + .01, SWEEP_RADIUS - .001),
                Vec3.ZERO, east), "sweep side escape");
        h.assertFalse(insideSweep(new Vec3(5.26, 0, 0), Vec3.ZERO, east), "sweep backstep escape");
        h.assertFalse(insideSweep(new Vec3(2, 1.6, 0), Vec3.ZERO, east), "no sweep through another floor");
        h.assertTrue(insideRift(new Vec3(1.64, 0, 0), Vec3.ZERO), "inside rift ring");
        h.assertFalse(insideRift(new Vec3(1.66, 0, 0), Vec3.ZERO), "outside rift ring");
        h.assertFalse(insideRift(new Vec3(0, 1.36, 0), Vec3.ZERO), "rift has an upper limit");
        h.assertFalse(insideRift(new Vec3(0, -.36, 0), Vec3.ZERO), "rift does not drop through floors");
        Vec3 mark = new Vec3(0, 0, RIFT_SPACING);
        Vec3 gap = new Vec3(0, 0, RIFT_SPACING * .5);
        h.assertFalse(insideRift(gap, Vec3.ZERO) || insideRift(gap, mark), "visible gap between marks");
        h.succeed();
    }

    @GameTest(template = "ritual_smoke_room", batch = "abyssalcraftSacthothHits", timeoutTicks = 120)
    public static void realHitsWaitForStrikeAndRespectTankAndDodgeCounters(GameTestHelper h) {
        var world = h.getLevel();
        var boss = h.spawn(DarkRealmContent.SACTHOTH.get(), new BlockPos(4, 2, 4));
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.getAbilities().instabuild = false;
        player.getAbilities().invulnerable = false;
        var start = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        var east = h.absoluteVec(new Vec3(7.5, 2, 4.5));
        player.setPos(east);
        boss.setPos(start);
        h.assertTrue(world.addFreshEntity(player), "register a targetable survival player");
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        try {
            float health = player.getHealth();
            boss.beginSpecial(world, Move.SWEEP, player);
            h.assertValueEqual(boss.attackFrame().phase(), Phase.WINDUP, "sweep windup synced");
            step(boss, h, Move.SWEEP.duration(Phase.WINDUP) - 1);
            h.assertValueEqual(player.getHealth(), health, "windup cannot hurt");
            step(boss, h, 1);
            h.assertValueEqual(boss.attackFrame().phase(), Phase.STRIKE, "sweep impact synced");
            h.assertTrue(player.getHealth() < health, "sweep hits a player on its marked first contact");
            noDamageThroughRemainder(h, player, boss, Move.SWEEP);

            resetPlayer(player, east);
            health = player.getHealth();
            boss.beginSpecial(world, Move.SWEEP, player);
            h.setBlock(new BlockPos(6, 2, 4), Blocks.STONE);
            h.setBlock(new BlockPos(6, 3, 4), Blocks.STONE);
            step(boss, h, Move.SWEEP.duration(Phase.WINDUP));
            h.assertValueEqual(player.getHealth(), health, "sweep cannot hit through a wall");
            noDamageThroughRemainder(h, player, boss, Move.SWEEP);
            h.setBlock(new BlockPos(6, 2, 4), Blocks.AIR);
            h.setBlock(new BlockPos(6, 3, 4), Blocks.AIR);

            resetPlayer(player, east);
            health = player.getHealth();
            boss.beginSpecial(world, Move.RIFT, player);
            h.assertValueEqual(boss.attackFrame().move(), Move.RIFT, "rift placed on actual solid ground");
            step(boss, h, Move.RIFT.duration(Phase.WINDUP));
            h.assertTrue(player.getHealth() < health && player.hasEffect(MobEffects.WEAKNESS),
                    "rift hits the marked floor on first contact");
            noDamageThroughRemainder(h, player, boss, Move.RIFT);

            resetPlayer(player, east);
            health = player.getHealth();
            boss.beginSpecial(world, Move.RIFT, player);
            player.setPos(h.absoluteVec(new Vec3(7.5, 2, 6.4)));
            step(boss, h, Move.RIFT.duration(Phase.WINDUP));
            h.assertValueEqual(player.getHealth(), health, "locked rift leaves a dodge gap and does not retarget");
        } finally {
            boss.discard();
            player.discard();
        }
        h.succeed();
    }

    private static void resetPlayer(Player player, Vec3 at) {
        player.setPos(at);
        player.setDeltaMovement(Vec3.ZERO);
        player.invulnerableTime = 0;
        player.removeAllEffects();
        player.setHealth(player.getMaxHealth());
    }

    private static void noDamageThroughRemainder(GameTestHelper h, Player player, Sacthoth boss, Move move) {
        float after = player.getHealth();
        player.invulnerableTime = 0;
        step(boss, h, move.duration(Phase.STRIKE) + move.duration(Phase.RECOVER));
        h.assertValueEqual(player.getHealth(), after, "no repeat contact in the remaining strike/recovery ticks");
        h.assertValueEqual(boss.attackFrame(), Frame.READY, "returns to ready after recovery");
    }

    private static void step(Sacthoth boss, GameTestHelper h, int ticks) {
        for (int i = 0; i < ticks; i++) boss.tickSpecial(h.getLevel());
    }
}
