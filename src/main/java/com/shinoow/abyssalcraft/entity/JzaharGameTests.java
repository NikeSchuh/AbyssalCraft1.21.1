// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(JzaharContent.MOD_ID)
@PrefixGameTestTemplate(false)
public final class JzaharGameTests {
    private static final String ROOM = "port_smoke_empty";

    @GameTest(template = ROOM)
    public static void gatekeeperDeathDropsExactlyOneEssence(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 1, 1);
        Jzahar boss = helper.spawnWithNoFreeWill(JzaharContent.JZAHAR.get(), at);
        helper.assertTrue(boss.getMaxHealth() == 500 && boss.getAttributeValue(Attributes.ARMOR) == 10.0,
                "The Gatekeeper's legacy health and armor changed");
        helper.assertTrue(boss.getAttributeValue(Attributes.ATTACK_DAMAGE) == 30.0, "Expected 30 base attack damage");
        ResourceLocation essenceId = ResourceLocation.fromNamespaceAndPath(JzaharContent.MOD_ID, "gatekeeperessence");
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(essenceId), "Gatekeeper's Essence is not registered");
        Item essence = BuiltInRegistries.ITEM.get(essenceId);
        boss.hurt(helper.getLevel().damageSources().fellOutOfWorld(), 1000F);
        helper.assertTrue(boss.isDeadOrDying(), "The Gatekeeper did not die from the finishing hit");
        helper.assertItemEntityCountIs(essence, at, 2, 1);
        boss.die(helper.getLevel().damageSources().generic());
        helper.assertItemEntityCountIs(essence, at, 2, 1);
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void gatekeeperWarningsAndPhaseBoundaries(GameTestHelper helper) {
        helper.assertTrue(Jzahar.phase(376, 500) == 0 && Jzahar.phase(375, 500) == 1
                        && Jzahar.phase(250, 500) == 2 && Jzahar.phase(125, 500) == 3,
                "Expected a distinct phase at each quarter-health boundary");
        Vec3 center = new Vec3(0, 1, 0);
        Vec3 forward = new Vec3(0, 0, 1);
        helper.assertTrue(Jzahar.inCone(new Vec3(0, 1, 12), center, forward, 12, .62, 3.5),
                "Front inside shout warning was spared");
        helper.assertFalse(Jzahar.inCone(new Vec3(0, 1, -2), center, forward, 12, .62, 3.5),
                "Shout hit behind the boss");
        helper.assertFalse(Jzahar.inCone(new Vec3(5, 1, 1), center, forward, 12, .62, 3.5),
                "Shout hit far to the side");
        helper.assertTrue(Jzahar.inDisc(new Vec3(4, 1, 0), center, 4, 2.6), "Implosion rim must count");
        helper.assertFalse(Jzahar.inDisc(new Vec3(4.01, 1, 0), center, 4, 2.6), "Implosion overreached its warning");
        helper.assertFalse(Jzahar.inDisc(new Vec3(0, 4, 0), center, 4, 2.6), "Implosion hit another floor");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void gatekeeperShardHurtsAndWithers(GameTestHelper helper) {
        Cow victim = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 1));
        GatekeeperBolt bolt = helper.spawn(JzaharContent.GATEKEEPER_BOLT.get(), new BlockPos(0, 1, 1));
        bolt.onHit(new EntityHitResult(victim));
        helper.assertTrue(victim.getHealth() < victim.getMaxHealth() && victim.hasEffect(MobEffects.WITHER),
                "Shard did not wound and wither its target");
        helper.assertTrue(bolt.isRemoved() && !victim.isOnFire(), "Shard must fizzle without burning");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void gatekeeperShardStopsOnWallWithoutGriefing(GameTestHelper helper) {
        BlockPos wall = new BlockPos(1, 1, 1);
        helper.setBlock(wall, Blocks.STONE);
        GatekeeperBolt bolt = helper.spawn(JzaharContent.GATEKEEPER_BOLT.get(), new Vec3(.25, 1.5, 1.5));
        bolt.shoot(1, 0, 0, 1F, 0);
        helper.succeedWhen(() -> {
            helper.assertTrue(bolt.isRemoved(), "Shard must despawn when it collides with stone");
            helper.assertBlockPresent(Blocks.STONE, wall);
        });
    }

    @GameTest(template = ROOM)
    public static void gatekeeperRiftLaneFootprintsLeaveSafeCorridors(GameTestHelper helper) {
        Vec3 origin = Vec3.ZERO;
        Vec3 facing = new Vec3(0, 0, 1);
        helper.assertTrue(Jzahar.inRiftLanes(new Vec3(2.7, 0, 17.99), origin, facing)
                && Jzahar.inRiftLanes(new Vec3(-2.7, 0, .1), origin, facing), "Both warned lanes should hit");
        helper.assertFalse(Jzahar.inRiftLanes(new Vec3(0, 0, 9), origin, facing), "Center corridor must be safe");
        helper.assertFalse(Jzahar.inRiftLanes(new Vec3(3.82, 0, 9), origin, facing), "Outside flank must be safe");
        helper.assertFalse(Jzahar.inRiftLanes(new Vec3(2.7, 0, 18.01), origin, facing), "Rift went beyond its warning");
        helper.assertFalse(Jzahar.inRiftLanes(new Vec3(2.7, 0, -.01), origin, facing), "Rift hit behind the warning");
        helper.assertFalse(Jzahar.inRiftLanes(new Vec3(2.7, 2.41, 9), origin, facing), "Rift hit another floor");
        helper.assertTrue(Jzahar.inRiftLanes(new Vec3(4, 0, -2.7), origin, new Vec3(1, 0, 0)),
                "Rift hitboxes must turn with the warned facing");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void gatekeeperHaloMovesOutwardAndLeavesMeleeSafe(GameTestHelper helper) {
        Vec3 center = new Vec3(3, 5, 6);
        Vec3 early = center.add(Jzahar.HALO_START, 0, 0);
        Vec3 late = center.add(0, 0, Jzahar.HALO_END);
        int last = Jzahar.strikeTicks(Jzahar.Pose.HALO) - 1;
        helper.assertTrue(Jzahar.inHalo(early, center, 0), "First strike must match the inner warning");
        helper.assertFalse(Jzahar.inHalo(late, center, 0), "Outer area should have time to react");
        helper.assertTrue(Jzahar.inHalo(late, center, last), "Last strike must reach the outer warning");
        helper.assertFalse(Jzahar.inHalo(early, center, last), "Band must move off the inner area");
        helper.assertFalse(Jzahar.inHalo(late, center, last + 1), "Recovery must not hit");
        for (int tick = 0; tick <= last; tick++) {
            helper.assertFalse(Jzahar.inHalo(center.add(3.75, 0, 0), center, tick), "Melee safe zone disappeared");
            helper.assertFalse(Jzahar.inHalo(center.add(0, 0, 16), center, tick), "Far safe area disappeared");
            helper.assertFalse(Jzahar.inHalo(center.add(Jzahar.haloRadius(tick), 2.5, 0), center, tick),
                    "Halo hit another floor");
            if (tick > 0) {
                helper.assertTrue(Jzahar.haloRadius(tick) - Jzahar.haloRadius(tick - 1) < 2 * Jzahar.HALO_HALF_WIDTH,
                        "Halo animation left gaps in the active band");
            }
        }
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void gatekeeperAllSevenCastsSynchronizeTelegraphStrikeAndRecovery(GameTestHelper helper) {
        int count = 0;
        for (Jzahar.Pose pose : Jzahar.Pose.values()) {
            if (pose == Jzahar.Pose.IDLE) continue;
            count++;
            Jzahar.AttackTimeline timeline = new Jzahar.AttackTimeline();
            timeline.begin(pose, 3);
            int chargeTicks = timeline.duration;
            helper.assertTrue(chargeTicks >= 26, pose + " did not have a visible warning window");
            long epoch = 5_000_123L;
            long packet = Jzahar.animationPacket(pose, timeline.stage, chargeTicks, epoch);
            Jzahar.AnimationFrame frame = Jzahar.animationFrame(packet, epoch + 10, .5F);
            helper.assertTrue(frame.pose() == pose && frame.stage() == Jzahar.Stage.WINDUP
                    && Math.abs(frame.progress() - 10.5F / chargeTicks) < .001F, pose + " client windup out of sync");
            for (int tick = 1; tick < chargeTicks; tick++) {
                helper.assertFalse(timeline.advance(), pose + " left the telegraph early");
            }
            helper.assertTrue(timeline.advance() && timeline.stage == Jzahar.Stage.STRIKE && timeline.elapsed == 0,
                    pose + " did not strike at its scheduled boundary");
            int activeTicks = timeline.duration;
            helper.assertTrue(activeTicks == Jzahar.strikeTicks(pose), pose + " strike duration mismatch");
            for (int tick = 1; tick < activeTicks; tick++) {
                helper.assertFalse(timeline.advance(), pose + " entered recovery early");
            }
            helper.assertTrue(timeline.advance() && timeline.stage == Jzahar.Stage.RECOVER && timeline.elapsed == 0,
                    pose + " did not enter recovery");
            packet = Jzahar.animationPacket(pose, timeline.stage, timeline.duration, epoch + chargeTicks + activeTicks);
            frame = Jzahar.animationFrame(packet, epoch + chargeTicks + activeTicks, 0F);
            helper.assertTrue(frame.pose() == pose && frame.stage() == Jzahar.Stage.RECOVER && frame.progress() == 0F,
                    pose + " client lost attack identity as recovery began");
            for (int tick = 1; tick < 32; tick++) {
                helper.assertFalse(timeline.advance(), pose + " recovery did not leave its promised opening");
            }
            helper.assertTrue(timeline.advance() && timeline.pose == Jzahar.Pose.IDLE,
                    pose + " did not return to neutral after recovery");
        }
        helper.assertTrue(count == 7, "Expected five preserved and two new attacks");
        helper.succeed();
    }

    private JzaharGameTests() {}
}
