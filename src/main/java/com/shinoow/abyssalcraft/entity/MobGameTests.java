package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(MobContent.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MobGameTests {
    private static final String ROOM = "port_smoke_empty";

    @GameTest(template = ROOM)
    public static void asorahLootContainsOneEye(GameTestHelper helper) {
        var level = helper.getLevel();
        var boss = MobContent.ASORAH.get().create(level);
        helper.assertTrue(boss != null, "Asorah failed to construct");
        try {
            var params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, boss)
                    .withParameter(LootContextParams.ORIGIN, boss.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                    .create(LootContextParamSets.ENTITY);
            var loot = level.getServer().reloadableRegistries().getLootTable(boss.getLootTable());
            int count = loot.getRandomItems(params).stream()
                    .filter(item -> item.is(MobContent.EYE_OF_THE_ABYSS.get()))
                    .mapToInt(item -> item.getCount()).sum();
            helper.assertTrue(count == 1, "Asorah's loot must contain one progression eye, got " + count);
        } finally {
            boss.discard();
        }
        helper.succeed();
    }

    @GameTest(template = ROOM)
    public static void shoggothAppliesPoisonWhenAttackHits(GameTestHelper helper) {
        LesserShoggoth shoggoth = helper.spawn(MobContent.LESSER_SHOGGOTH.get(), new BlockPos(0, 1, 1));
        Cow victim = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        helper.assertTrue(shoggoth.doHurtTarget(victim), "Shoggoth's live attack was rejected");
        helper.assertTrue(victim.getHealth() < victim.getMaxHealth() && victim.hasEffect(MobEffects.POISON),
                "A successful Shoggoth melee hit must inflict direct damage and poison");
        helper.succeed();
    }

    private MobGameTests() {}
}
