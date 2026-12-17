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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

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
        helper.assertTrue(victim.getHealth() < victim.getMaxHealth() && victim.hasEffect(MobEffects.WITHER),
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

    private ChagarothGameTests() {}
}
