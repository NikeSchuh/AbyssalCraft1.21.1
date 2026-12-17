// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.content.qa;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("abyssalcraft")
@PrefixGameTestTemplate(false)
public final class ArmorGameTests {
    private static final String TEMPLATE = "port_smoke_empty";
    private static final List<ArmorItem.Type> TYPES = List.of(
            ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS);
    private static final List<int[]> SHAPES = List.of(
            new int[]{3, 2}, new int[]{3, 3}, new int[]{3, 3}, new int[]{3, 2});
    private static final List<Expected> FAMILIES = List.of(
            new Expected("abyssalnite", "abyingot", 35, 13, 1, List.of("ahelmet", "aplate", "alegs", "aboots")),
            new Expected("coralium", "cingot", 37, 14, 1, List.of("corhelmet", "corplate", "corlegs", "corboots")),
            new Expected("dreadium", "dreadiumingot", 40, 15, 1, List.of("dreadiumhelmet", "dreadiumplate", "dreadiumlegs", "dreadiumboots")),
            new Expected("ethaxium", "ethaxiumingot", 50, 25, 2,
                    List.of("ethaxiumhelmet", "ethaxiumplate", "ethaxiumlegs", "ethaxiumboots")));

    private ArmorGameTests() {}

    @GameTest(template = TEMPLATE)
    public static void legacyArmorCraftsAndRepairs(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipeManager = level.getRecipeManager();
        var helmet = "III" + "I I";
        var chestplate = "I I" + "III" + "III";
        var leggings = "III" + "I I" + "I I";
        var boots = "I I" + "I I";
        var patterns = List.of(helmet, chestplate, leggings, boots);
        for (Expected set : FAMILIES) {
            ItemStack ingot = stack(set.ingot);
            for (int i = 0; i < set.itemIds.size(); i++) {
                String name = set.itemIds.get(i);
                ArmorItem.Type type = TYPES.get(i);
                ItemStack stack = stack(name);
                helper.assertTrue(stack.getItem() instanceof ArmorItem, name + " must be equippable armor");
                ArmorItem armor = (ArmorItem) stack.getItem();
                helper.assertTrue(armor.getType() == type && armor.getEquipmentSlot() == type.getSlot(), name + " wrong slot");
                helper.assertTrue(stack.getMaxDamage() == type.getDurability(set.durability), name + " wrong durability");
                helper.assertTrue(armor.getDefense() == List.of(3, 8, 6, 3).get(i), name + " wrong protection");
                helper.assertTrue(armor.getToughness() == set.toughness, name + " wrong toughness");
                helper.assertTrue(armor.getEnchantmentValue() == set.enchantment, name + " wrong enchantability");
                helper.assertTrue(armor.isValidRepairItem(stack, ingot)
                        && !armor.isValidRepairItem(stack, new ItemStack(Items.STICK)), name + " repair ingredient mismatch");

                ResourceLocation texture = armor.getMaterial().value().layers().getFirst().texture(type == ArmorItem.Type.LEGGINGS);
                helper.assertTrue(texture.equals(id("textures/models/armor/" + set.name + "_layer_"
                        + (type == ArmorItem.Type.LEGGINGS ? 2 : 1) + ".png")), name + " wrong wearable layer");

                var grid = new ArrayList<ItemStack>();
                patterns.get(i).chars().forEach(c -> grid.add(c == 'I' ? ingot.copy() : ItemStack.EMPTY));
                var shape = SHAPES.get(i);
                var input = CraftingInput.of(shape[0], shape[1], grid);
                var recipe = recipeManager.getRecipeFor(RecipeType.CRAFTING, input, level);
                helper.assertTrue(recipe.isPresent() && recipe.orElseThrow().id().equals(id("armor/" + name)),
                        name + " crafting recipe missing or invalid");
                ItemStack produced = recipe.orElseThrow().value().assemble(input, level.registryAccess());
                helper.assertTrue(produced.is(armor) && produced.getCount() == 1, name + " recipe output mismatch");
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "abyssalcraftArmorEffects")
    public static void armorEffectsRequireEquipping(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        player.removeAllEffects();
        player.getInventory().add(stack("ahelmet"));
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertTrue(!player.hasEffect(MobEffects.WATER_BREATHING), "Inventory-only helmet gave water breathing");
        player.setItemSlot(EquipmentSlot.HEAD, stack("ahelmet"));
        player.setItemSlot(EquipmentSlot.FEET, stack("aboots"));
        player.setItemSlot(EquipmentSlot.CHEST, stack("dreadiumplate"));
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertTrue(player.hasEffect(MobEffects.WATER_BREATHING), "Equipped Abyssalnite helmet gave no water breathing");
        helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SPEED), "Equipped Abyssalnite boots gave no speed");
        helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Equipped Dreadium chest gave no resistance");

        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 3));
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        var existing = player.getEffect(MobEffects.MOVEMENT_SPEED);
        helper.assertTrue(existing != null && existing.getAmplifier() == 3 && existing.getDuration() >= 195,
                "Armor overwrote a stronger existing effect");
        player.setItemSlot(EquipmentSlot.HEAD, stack("ethaxiumhelmet"));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 100));
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, 100));
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertTrue(!player.hasEffect(MobEffects.POISON) && !player.hasEffect(MobEffects.HUNGER)
                && player.hasEffect(MobEffects.WITHER), "Ethaxium helmet cleansed the wrong effects");
        // Clear slots to check that the active armor no longer replenishes the effects.
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        player.removeAllEffects();
        player.getInventory().clearContent();
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertTrue(!player.hasEffect(MobEffects.DAMAGE_RESISTANCE) && !player.hasEffect(MobEffects.MOVEMENT_SPEED),
                "Unequipped armor still granted effects");
        player.getServer().getPlayerList().remove(player);
        helper.succeed();
    }

    private static ResourceLocation id(String key) { return ResourceLocation.fromNamespaceAndPath("abyssalcraft", key); }
    private static ItemStack stack(String name) { return new ItemStack(BuiltInRegistries.ITEM.get(id(name))); }
    private record Expected(String name, String ingot, int durability, int enchantment, float toughness, List<String> itemIds) {}
}
