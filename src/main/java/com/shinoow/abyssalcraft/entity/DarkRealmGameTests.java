// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(DarkRealmContent.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DarkRealmGameTests {
    private static final String ROOM = "port_smoke_empty";

    private DarkRealmGameTests() {}

    @GameTest(template = ROOM)
    public static void sacthothUsesLegacyStatsAndDropsExactlyOneBlade(GameTestHelper h) {
        var level = h.getLevel();
        var boss = h.spawn(DarkRealmContent.SACTHOTH.get(), new BlockPos(1, 1, 1));
        boss.setNoAi(true);
        var arrow = EntityType.ARROW.create(level);
        try {
            h.assertTrue(boss.getMaxHealth() == 300 && boss.getAttributeValue(Attributes.ARMOR) == 20
                    && boss.getAttributeValue(Attributes.ATTACK_DAMAGE) == 15, "Legacy boss attributes");
            h.assertFalse(boss.hurt(level.damageSources().arrow(arrow, null), 50), "Arrows do not harm Sacthoth");
            h.assertFalse(boss.hurt(level.damageSources().explosion(null, null), 60), "Explosives do not harm Sacthoth");
            h.assertFalse(boss.addEffect(new MobEffectInstance(MobEffects.POISON, 80)), "Immune to status effects");
            h.assertTrue(boss.hurt(level.damageSources().generic(), 200), "Direct damage hits Sacthoth");
            h.assertTrue(boss.getHealth() >= 270.0F && boss.getHealth() < 300.0F, "Damage is capped before armor");

            var input = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, boss)
                    .withParameter(LootContextParams.ORIGIN, boss.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                    .create(LootContextParamSets.ENTITY);
            var loot = level.getServer().reloadableRegistries().getLootTable(boss.getLootTable());
            for (int i = 0; i < 16; ++i) {
                int count = loot.getRandomItems(input).stream().filter(stack -> stack.is(DarkRealmContent.SOUL_REAPER.get()))
                        .mapToInt(ItemStack::getCount).sum();
                h.assertValueEqual(count, 1, "Exactly one Soul Reaper per boss defeat");
            }
        } finally {
            boss.discard();
            if (arrow != null) arrow.discard();
        }
        h.succeed();
    }

    @GameTest(template = ROOM)
    public static void shadowBiomeUsesTheSpawnModifier(GameTestHelper h) {
        var level = h.getLevel();
        var name = ResourceLocation.fromNamespaceAndPath(DarkRealmContent.MOD_ID, "dark_realm");
        var biome = level.registryAccess().registryOrThrow(Registries.BIOME)
                .getHolderOrThrow(ResourceKey.create(Registries.BIOME, name)).value();
        var spawns = biome.getMobSettings().getMobs(MobCategory.MONSTER).unwrap();
        for (var entry : new EntityType<?>[] { MobContent.SHADOW_CREATURE.get(), DarkRealmContent.SHADOW_MONSTER.get(),
                DarkRealmContent.SHADOW_BEAST.get(), DarkRealmContent.SHADOW_GHOUL.get() }) {
            h.assertTrue(spawns.stream().anyMatch(spawn -> spawn.type == entry), "Dark Realm spawn missing: " + entry);
        }
        h.assertFalse(spawns.stream().anyMatch(spawn -> spawn.type == DarkRealmContent.SACTHOTH.get()),
                "Sacthoth should require the ritual");
        h.succeed();
    }

    @GameTest(template = ROOM)
    public static void soulReaperCountsDirectKillsAndSavesTheCounter(GameTestHelper h) {
        var level = h.getLevel();
        var blade = new ItemStack(DarkRealmContent.SOUL_REAPER.get());
        var attacker = h.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        var directVictim = h.spawn(EntityType.COW, new BlockPos(2, 1, 1));
        var rangedVictim = h.spawn(EntityType.COW, new BlockPos(3, 1, 1));
        var capVictim = h.spawn(EntityType.COW, new BlockPos(1, 1, 2));
        var arrow = EntityType.ARROW.create(level);
        try {
            attacker.setNoAi(true);
            attacker.setItemSlot(EquipmentSlot.MAINHAND, blade);
            rangedVictim.hurt(level.damageSources().arrow(arrow, attacker), 30.0F);
            h.assertValueEqual(SoulReaper.souls(blade), 0, "Ranged kills do not harvest souls");
            directVictim.hurt(level.damageSources().mobAttack(attacker), 30.0F);
            h.assertValueEqual(SoulReaper.souls(blade), 1, "Direct melee kill harvests exactly one soul");
            var loaded = ItemStack.parse(level.registryAccess(), blade.save(level.registryAccess())).orElseThrow();
            h.assertValueEqual(SoulReaper.souls(loaded), 1, "Soul count persists after item reload");
            blade.set(DarkRealmContent.HARVESTED_SOULS.get(), 1000);
            capVictim.hurt(level.damageSources().mobAttack(attacker), 30.0F);
            h.assertValueEqual(SoulReaper.souls(blade), 1000, "The harvest cap is 1,000");
        } finally {
            attacker.discard();
            directVictim.discard();
            rangedVictim.discard();
            capVictim.discard();
            if (arrow != null) arrow.discard();
        }
        h.succeed();
    }

    @GameTest(template = ROOM)
    public static void breathRowsLeaveAReadableSidestep(GameTestHelper h) {
        var forward = new Vec3(1, 0, 0);
        h.assertTrue(ShadowFlame.inside(new Vec3(5, 0, 1.0), Vec3.ZERO, forward, 10), "Inside flame cone");
        h.assertFalse(ShadowFlame.inside(new Vec3(5, 0, 1.25), Vec3.ZERO, forward, 10), "Sidestep avoids cone");
        h.assertFalse(ShadowFlame.inside(new Vec3(-1, 0, 0), Vec3.ZERO, forward, 10), "No damage behind caster");
        h.assertFalse(ShadowFlame.inside(new Vec3(7, 0, 0), Vec3.ZERO, forward, 6), "Intervening obstruction shortens range");
        h.succeed();
    }
}
