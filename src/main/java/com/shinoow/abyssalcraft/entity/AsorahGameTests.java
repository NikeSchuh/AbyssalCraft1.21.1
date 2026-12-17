// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("abyssalcraft")
@PrefixGameTestTemplate(false)
public final class AsorahGameTests {
    private static final String ROOM = "omothol_endgame_fixture";

    @GameTest(template = ROOM)
    public static void lockedSoulLanceHitsOnlyOnStrikeAndStopsAtWall(GameTestHelper test) {
        var boss = boss(test, 3.5F, 2.0F, 6.5F);
        var aim = dummy(test, 13.5F, 2.0F, 6.5F);
        var inLane = dummy(test, 7.5F, 2.0F, 6.5F);
        var wide = dummy(test, 9.5F, 2.0F, 9.5F);
        for (int y = 1; y <= 4; y++) test.setBlock(new BlockPos(10, y, 6), Blocks.STONE);
        test.assertTrue(boss.beginSpecial(test.getLevel(), Asorah.Attack.SOUL_LANCE, aim), "Soul Lance didn't start");
        assertPose(test, boss, Asorah.Attack.SOUL_LANCE, Asorah.Phase.WINDUP);
        int warmup = Asorah.Attack.SOUL_LANCE.windup;
        ticks(test, boss, aim, warmup - 1);
        test.assertTrue(inLane.getHealth() == 20F && wide.getHealth() == 20F, "Warning dealt damage");
        test.assertTrue(boss.attackPose(0).progress() > .90F, "Synced wind-up progress didn't advance");
        aim.teleportTo(aim.getX(), aim.getY(), aim.getZ() + 2.5);
        var behindWall = dummy(test, 12.5F, 2.0F, 6.5F);
        ticks(test, boss, aim, 1);
        assertPose(test, boss, Asorah.Attack.SOUL_LANCE, Asorah.Phase.STRIKE);
        test.assertTrue(inLane.getHealth() == 10F, "Locked lane missed its visible target");
        test.assertTrue(wide.getHealth() == 20F && aim.getHealth() == 20F, "Lance tracked movement or hit off-lane");
        test.assertTrue(behindWall.getHealth() == 20F, "Lance crossed the wall");
        inLane.invulnerableTime = 0;
        ticks(test, boss, aim, Asorah.Attack.SOUL_LANCE.strike);
        assertPose(test, boss, Asorah.Attack.SOUL_LANCE, Asorah.Phase.RECOVER);
        test.assertTrue(inLane.getHealth() == 10F, "Strike applied more than once");
        ticks(test, boss, aim, Asorah.Attack.SOUL_LANCE.recover);
        assertPose(test, boss, Asorah.Attack.NONE, Asorah.Phase.IDLE);
        test.succeed();
    }

    @GameTest(template = ROOM)
    public static void wingRuptureStaysOnWarnedGroundAndRespectsWalls(GameTestHelper test) {
        var boss = boss(test, 5.5F, 5.0F, 5.5F);
        var aim = dummy(test, 9.5F, 2.0F, 9.5F);
        var within = dummy(test, 12.5F, 2.0F, 9.5F);
        var outside = dummy(test, 14.5F, 2.0F, 9.5F);
        var above = dummy(test, 9.5F, 5.0F, 9.5F);
        var behind = dummy(test, 9.5F, 2.0F, 12.5F);
        var escort = test.spawn(MobContent.DRAGON_MINION.get(), 8.5F, 2.0F, 8.5F);
        escort.setNoAi(true);
        float escortHealth = escort.getHealth();
        for (int y = 1; y <= 4; y++) test.setBlock(new BlockPos(9, y, 11), Blocks.STONE);
        test.assertTrue(boss.beginSpecial(test.getLevel(), Asorah.Attack.WING_RUPTURE, aim), "Wing Rupture didn't start");
        ticks(test, boss, aim, Asorah.Attack.WING_RUPTURE.windup - 1);
        test.assertTrue(within.getHealth() == 20F, "Rupture hurt before showing its full tell");
        aim.teleportTo(aim.getX() - 7, aim.getY(), aim.getZ());
        ticks(test, boss, aim, 1);
        test.assertTrue(Math.abs(within.getHealth() - 11F) < .001F, "Rupture wasn't centered on the warned ground: "
                + within.getHealth() + " at " + within.position()
                + " for floor " + AsorahAttackGeometry.floor(test.getLevel(), boss, above.position()));
        test.assertTrue(aim.getHealth() == 20F && outside.getHealth() == 20F && above.getHealth() == 20F,
                "Moving out, moving up or standing past the radius failed to avoid the impact");
        test.assertTrue(behind.getHealth() == 20F, "Rupture penetrated solid cover");
        test.assertTrue(escort.getHealth() == escortHealth, "Asorah hurt its own Dragon Minion");
        test.assertTrue(within.getDeltaMovement().x > 0, "Rupture didn't shove its target away from the center");
        within.invulnerableTime = 0;
        ticks(test, boss, aim, Asorah.Attack.WING_RUPTURE.strike);
        test.assertTrue(Math.abs(within.getHealth() - 11F) < .001F, "Rupture struck the same target repeatedly");
        assertPose(test, boss, Asorah.Attack.WING_RUPTURE, Asorah.Phase.RECOVER);
        ticks(test, boss, aim, Asorah.Attack.WING_RUPTURE.recover);
        assertPose(test, boss, Asorah.Attack.NONE, Asorah.Phase.IDLE);
        test.succeed();
    }

    @GameTest(template = ROOM)
    public static void retainsOneWarnedDragonBreathAndCoverCancel(GameTestHelper test) {
        var boss = boss(test, 3.5F, 3.0F, 6.5F);
        var aim = dummy(test, 13.5F, 3.0F, 6.5F);
        var volume = AABB.ofSize(boss.position(), 34, 16, 16);
        test.assertTrue(boss.beginSpecial(test.getLevel(), Asorah.Attack.BREATH, aim), "Breath didn't start");
        ticks(test, boss, aim, Asorah.Attack.BREATH.windup - 1);
        test.assertTrue(fireballs(test, boss, volume) == 0, "Fireball existed before the tell ended");
        for (int y = 2; y <= 6; y++) test.setBlock(new BlockPos(8, y, 6), Blocks.STONE);
        boss.getSensing().tick();
        ticks(test, boss, aim, 1);
        assertPose(test, boss, Asorah.Attack.BREATH, Asorah.Phase.RECOVER);
        test.assertTrue(fireballs(test, boss, volume) == 0, "The original breath must cancel behind cover");
        ticks(test, boss, aim, Asorah.Attack.BREATH.recover);
        for (int y = 2; y <= 6; y++) test.setBlock(new BlockPos(8, y, 6), Blocks.AIR);
        boss.getSensing().tick();
        test.assertTrue(boss.beginSpecial(test.getLevel(), Asorah.Attack.BREATH, aim), "Breath didn't restart");
        ticks(test, boss, aim, Asorah.Attack.BREATH.windup);
        assertPose(test, boss, Asorah.Attack.BREATH, Asorah.Phase.STRIKE);
        test.assertTrue(fireballs(test, boss, volume) == 1, "Original breath should spawn one Dragon Fireball");
        ticks(test, boss, aim, Asorah.Attack.BREATH.strike + Asorah.Attack.BREATH.recover);
        test.assertTrue(fireballs(test, boss, volume) == 1, "Breath spawned more than one projectile");
        test.succeed();
    }

    private static int fireballs(GameTestHelper test, Asorah boss, AABB volume) {
        return test.getLevel().getEntitiesOfClass(DragonFireball.class, volume, bolt -> bolt.getOwner() == boss).size();
    }

    private static Asorah boss(GameTestHelper test, float x, float y, float z) {
        var boss = test.spawn(MobContent.ASORAH.get(), x, y, z);
        boss.setNoAi(true);
        return boss;
    }

    private static Zombie dummy(GameTestHelper test, float x, float y, float z) {
        var dummy = test.spawn(EntityType.ZOMBIE, x, y, z);
        dummy.setNoAi(true);
        dummy.setBaby(false);
        dummy.setHealth(20F);
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            dummy.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
        }
        // Health arithmetic in the tests is intended to assert raw, not mitigated, damage.
        dummy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        return dummy;
    }

    private static void ticks(GameTestHelper test, Asorah boss, LivingEntity aim, int ticks) {
        for (int i = 0; i < ticks; i++) boss.tickSpecial(test.getLevel(), aim);
    }

    private static void assertPose(GameTestHelper test, Asorah boss, Asorah.Attack attack, Asorah.Phase phase) {
        var read = boss.attackPose(0);
        test.assertTrue(read.attack() == attack && read.phase() == phase,
                "Expected " + attack + "/" + phase + ", got " + read.attack() + "/" + read.phase());
    }
}
