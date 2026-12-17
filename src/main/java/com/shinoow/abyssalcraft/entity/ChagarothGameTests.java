package com.shinoow.abyssalcraft.entity;

import com.shinoow.abyssalcraft.plague.DreadPlagueContent;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(ChagarothContent.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChagarothGameTests {
    private static final String ROOM = "port_smoke_empty";

    @GameTest(template = ROOM)
    public static void rootedBossHasAttributesAndExactlyOneDreadKey(GameTestHelper helper) {
        var level = helper.getLevel();
        var boss = ChagarothContent.CHAGAROTH.get().create(level);
        helper.assertTrue(boss != null, "Cha'garoth failed to construct on the server");
        try {
            helper.assertTrue(boss.getMaxHealth() == 1000.0F, "Expected legacy non-hardcore max health");
            helper.assertTrue(boss.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0.0, "Arena boss is rooted");
            helper.assertTrue(boss.getAttributeValue(Attributes.ARMOR) == 10.0, "Expected ten armor");
            helper.assertTrue(boss.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) == 1.0, "Expected impact resistance");
            var params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, boss)
                    .withParameter(LootContextParams.ORIGIN, boss.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                    .create(LootContextParamSets.ENTITY);
            var loot = level.getServer().reloadableRegistries().getLootTable(boss.getLootTable());
            ResourceLocation keyId = ResourceLocation.fromNamespaceAndPath(ChagarothContent.MOD_ID, "dreadkey");
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(keyId), "Missing registered Dread Key");
            Item key = BuiltInRegistries.ITEM.get(keyId);
            for (int attempt = 0; attempt < 8; ++attempt) {
                int count = loot.getRandomItems(params).stream()
                        .filter(stack -> stack.is(key)).mapToInt(stack -> stack.getCount()).sum();
                helper.assertTrue(count == 1, "Cha'garoth loot must contain one Dread Key, got " + count);
            }
        } finally {
            boss.discard();
        }
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void dreadChargeHurtsAndExpiresOnImpact(GameTestHelper helper) {
        var level = helper.getLevel();
        Cow victim = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        DreadCharge charge = helper.spawn(ChagarothContent.DREAD_CHARGE.get(), new BlockPos(0, 1, 1));
        charge.onHit(new EntityHitResult(victim));
        helper.assertTrue(victim.getHealth() < victim.getMaxHealth() && victim.hasEffect(MobEffects.WITHER)
                        && victim.hasEffect(DreadPlagueContent.effect()),
                "A charge must hurt and apply Wither");
        helper.assertTrue(charge.isRemoved() && !victim.isOnFire(), "Charge should dissipate, not burn the arena");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void warningAndImpactShareTheSameFootprint(GameTestHelper helper) {
        Vec3 center = new Vec3(0, 1, 0);
        helper.assertTrue(Chagaroth.insideGroundRing(new Vec3(2.79, 1.0, 0), center, 2.8, 2.0),
                "Creature just inside the ring should be hit");
        helper.assertFalse(Chagaroth.insideGroundRing(new Vec3(2.81, 1.0, 0), center, 2.8, 2.0),
                "Stepping out of the ring should avoid the hit");
        helper.assertFalse(Chagaroth.insideGroundRing(new Vec3(0, 4, 0), center, 2.8, 2.0),
                "Floor rings should not hit a creature on another floor");
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void rendLocksAimAndHitsExactlyOnStrike(GameTestHelper helper) {
        var level = helper.getLevel();
        var boss = ChagarothContent.CHAGAROTH.get().create(level);
        var aim = EntityType.COW.create(level);
        var lane = EntityType.COW.create(level);
        var gap = EntityType.COW.create(level);
        var above = EntityType.COW.create(level);
        helper.assertTrue(boss != null && aim != null && lane != null && gap != null && above != null,
                "Failed to make the Root Rend fixtures");
        Vec3 center = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))).add(0, 12, 0);
        boss.moveTo(center);
        aim.moveTo(center.add(6, 0, 0));
        lane.moveTo(center.add(10, 0, 2.50));
        raiseHealth(lane);
        gap.moveTo(center.add(10, 0, 2.90));
        above.moveTo(center.add(10, 1.80, 0));
        var candidates = List.of(lane, gap, above);
        boss.beginAttack(level, Chagaroth.Attack.REND, aim);
        aim.moveTo(center.add(0, 0, 8));

        var strike = boss.activeGroundStrike();
        helper.assertTrue(strike != null && strike.contains(center.add(7, 0, 0))
                        && !strike.contains(aim.position()),
                "The telegraphed lane should not pivot after the target steps aside");
        helper.assertTrue(strike.contains(strike.lanePoint(15.99, 2.74))
                        && !strike.contains(strike.lanePoint(16.01, 2.74))
                        && !strike.contains(strike.lanePoint(1, 2.76))
                        && !strike.contains(strike.lanePoint(-0.02, 0)),
                "The hit footprint must match the rectangle's four warning edges");

        for (int i = 0; i < Chagaroth.Attack.REND.windupTicks - 1; ++i) boss.tickAttack(level, candidates);
        assertPhase(helper, boss, Chagaroth.Phase.WINDUP);
        helper.assertTrue(lane.getHealth() == lane.getMaxHealth(), "Root Rend hit during its warning");
        boss.tickAttack(level, candidates);
        assertPhase(helper, boss, Chagaroth.Phase.STRIKE);
        helper.assertTrue(lane.getHealth() < lane.getMaxHealth(), "Rend missed a target inside the lane");
        helper.assertTrue(gap.getHealth() == gap.getMaxHealth(), "Rend hit beyond the lane edge");
        helper.assertTrue(above.getHealth() == above.getMaxHealth(), "Rend hit on a different floor");

        lane.setHealth(lane.getMaxHealth());
        lane.invulnerableTime = 0;
        lane.setDeltaMovement(Vec3.ZERO);
        for (int i = 0; i < Chagaroth.Attack.REND.strikeTicks; ++i) boss.tickAttack(level, candidates);
        assertPhase(helper, boss, Chagaroth.Phase.RECOVER);
        helper.assertTrue(lane.getHealth() == lane.getMaxHealth(), "Lingering strike pose hit the same target again");
        helper.assertTrue(boss.activeGroundStrike() == null, "Recovery should release the locked footprint");
        for (int i = 0; i < 40; ++i) boss.tickAttack(level, candidates);
        assertPhase(helper, boss, Chagaroth.Phase.IDLE);
        boss.discard();
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void haloDiscriminatesInnerBandOuterAndHeight(GameTestHelper helper) {
        var level = helper.getLevel();
        var boss = ChagarothContent.CHAGAROTH.get().create(level);
        var band = EntityType.COW.create(level);
        var inner = EntityType.COW.create(level);
        var outer = EntityType.COW.create(level);
        helper.assertTrue(boss != null && band != null && inner != null && outer != null,
                "Failed to make the Dread Halo fixtures");
        Vec3 center = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))).add(0, 12, 0);
        boss.moveTo(center);
        band.moveTo(center.add(8, 0, 0));
        raiseHealth(band);
        inner.moveTo(center.add(5.24, 0, 0));
        outer.moveTo(center.add(11.51, 0, 0));
        var candidates = List.of(band, inner, outer);
        boss.beginAttack(level, Chagaroth.Attack.HALO, band);
        var strike = boss.activeGroundStrike();
        helper.assertTrue(strike != null && !strike.contains(inner.position()) && strike.contains(band.position())
                        && !strike.contains(outer.position()) && !strike.contains(center.add(8, 1.8, 0))
                        && strike.contains(center.add(5.26, 0, 0)) && strike.contains(center.add(11.49, 0, 0)),
                "Halo must share its vertical and annular warning bounds");
        for (int i = 0; i < Chagaroth.Attack.HALO.windupTicks - 1; ++i) boss.tickAttack(level, candidates);
        helper.assertTrue(band.getHealth() == band.getMaxHealth(), "Halo hit before the synced strike");
        boss.tickAttack(level, candidates);
        assertPhase(helper, boss, Chagaroth.Phase.STRIKE);
        var plague = band.getEffect(DreadPlagueContent.effect());
        helper.assertTrue(band.getHealth() < band.getMaxHealth() && plague != null && plague.getAmplifier() == 0,
                "A successful Halo hit must damage and afflict the target");
        helper.assertTrue(inner.getHealth() == inner.getMaxHealth() && outer.getHealth() == outer.getMaxHealth(),
                "The inner and outer safe zones should not take damage");
        boss.discard();
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void enragedHaloSpreadsOnlyOnSuccessfulHit(GameTestHelper helper) {
        var level = helper.getLevel();
        var boss = ChagarothContent.CHAGAROTH.get().create(level);
        var band = EntityType.COW.create(level);
        var safe = EntityType.COW.create(level);
        helper.assertTrue(boss != null && band != null && safe != null, "Missing Dread Plague fixtures");
        Vec3 center = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))).add(0, 12, 0);
        boss.moveTo(center);
        boss.setHealth(boss.getMaxHealth() * 0.30F);
        band.moveTo(center.add(8, 0, 0));
        raiseHealth(band);
        safe.moveTo(center.add(3, 0, 0));
        boss.beginAttack(level, Chagaroth.Attack.HALO, band);
        var targets = List.of(band, safe);
        for (int i = 0; i < Chagaroth.Attack.HALO.windupTicks - 1; ++i) boss.tickAttack(level, targets);
        helper.assertTrue(!band.hasEffect(DreadPlagueContent.effect()), "The warning must not apply plague");
        boss.tickAttack(level, targets);
        var plague = band.getEffect(DreadPlagueContent.effect());
        helper.assertTrue(plague != null && plague.getAmplifier() == 1, "An enraged Halo must apply stage II");
        helper.assertTrue(!safe.hasEffect(DreadPlagueContent.effect()), "A target in the safe center was infected");
        boss.discard();
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void rendWallCoverAndLegacyAttackSelection(GameTestHelper helper) {
        var level = helper.getLevel();
        var boss = ChagarothContent.CHAGAROTH.get().create(level);
        var victim = EntityType.COW.create(level);
        helper.assertTrue(boss != null && victim != null, "Failed to make wall cover fixtures");
        Vec3 center = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 1, 1)));
        boss.moveTo(center);
        victim.moveTo(center.add(2, 0, 0));
        // Only change blocks inside the 3×5×3 smoke structure.
        helper.setBlock(1, 1, 1, Blocks.OBSIDIAN);
        helper.setBlock(1, 2, 1, Blocks.OBSIDIAN);
        helper.setBlock(1, 3, 1, Blocks.OBSIDIAN);
        helper.setBlock(1, 4, 1, Blocks.OBSIDIAN);
        boss.beginAttack(level, Chagaroth.Attack.REND, victim);
        helper.assertTrue(boss.activeGroundStrike().contains(victim.position()), "Blocked target isn't in the warning lane");
        for (int i = 0; i < Chagaroth.Attack.REND.windupTicks; ++i) boss.tickAttack(level, List.of(victim));
        helper.assertTrue(victim.getHealth() == victim.getMaxHealth(), "A solid wall must block Root Rend damage");
        helper.assertTrue(Chagaroth.chooseAttack(1, false, false, false, false) == Chagaroth.Attack.VOLLEY
                        && Chagaroth.chooseAttack(2, false, true, true, true) == Chagaroth.Attack.SLAM
                        && Chagaroth.chooseAttack(3, true, true, true, true) == Chagaroth.Attack.RUPTURE
                        && Chagaroth.chooseAttack(3, false, true, true, true) == Chagaroth.Attack.HALO
                        && Chagaroth.chooseAttack(4, false, true, true, true) == Chagaroth.Attack.REND,
                "The boss must select all five attacks and retain the second-phase rupture");
        boss.discard();
        helper.succeed();
    }

    private static void raiseHealth(Cow victim) {
        victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0);
        victim.setHealth(victim.getMaxHealth());
    }

    private static void assertPhase(GameTestHelper helper, Chagaroth boss, Chagaroth.Phase expected) {
        Chagaroth.Phase pose = boss.animation(boss.tickCount).phase();
        helper.assertTrue(pose == expected, "Expected synced pose " + expected + ", got " + pose);
    }

    private ChagarothGameTests() {}
}
