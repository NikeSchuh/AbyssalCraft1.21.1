// SPDX-License-Identifier: LGPL-3.0-only
// Armor statistics and equipment effect behavior adapted from AbyssalCraft.
// Copyright (c) 2012–2026 Shinoow and the AbyssalCraft contributors.
// Modern NeoForge binding and fallback assets are part of the unofficial port.
package com.shinoow.abyssalcraft.content;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Materials, equipment and server-side behavior for the four classic metal armor families. */
public final class ArmorContent {
    public static final String MOD_ID = "abyssalcraft";
    private static final DeferredRegister<ArmorMaterial> MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final Map<Family, DeferredHolder<ArmorMaterial, ArmorMaterial>> MATERIAL = new EnumMap<>(Family.class);
    private static final Map<Family, Map<ArmorItem.Type, DeferredItem<LegacyArmor>>> PIECES = new EnumMap<>(Family.class);
    private static final List<ArmorItem.Type> TYPES = List.of(
            ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS);
    private static final ResourceKey<MobEffect> CORALIUM_PLAGUE = ResourceKey.create(Registries.MOB_EFFECT, id("cplague"));
    private static final ResourceKey<MobEffect> DREAD_PLAGUE = ResourceKey.create(Registries.MOB_EFFECT, id("dplague"));
    private static final ResourceKey<MobEffect> ANTIMATTER = ResourceKey.create(Registries.MOB_EFFECT, id("antimatter"));

    static {
        for (Family family : Family.values()) {
            DeferredHolder<ArmorMaterial, ArmorMaterial> material = MATERIALS.register(family.key,
                    () -> armorMaterial(family));
            MATERIAL.put(family, material);
            Map<ArmorItem.Type, DeferredItem<LegacyArmor>> pieces = new EnumMap<>(ArmorItem.Type.class);
            for (int i = 0; i < TYPES.size(); i++) {
                ArmorItem.Type type = TYPES.get(i);
                String itemId = family.itemIds.get(i);
                pieces.put(type, ITEMS.register(itemId, () -> new LegacyArmor(
                        material, family, type, new Item.Properties().durability(type.getDurability(family.durability)))));
            }
            PIECES.put(family, pieces);
        }
    }

    private ArmorContent() {}

    public static void register(IEventBus modBus) {
        MATERIALS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(ArmorContent::buildTab);
        NeoForge.EVENT_BUS.addListener(ArmorContent::tickEquippedArmor);
    }

    private static ArmorMaterial armorMaterial(Family family) {
        var defense = new EnumMap<ArmorItem.Type, Integer>(ArmorItem.Type.class);
        // Original armor set amounts and enchantability; the legacy BODY slot did not exist.
        defense.put(ArmorItem.Type.HELMET, 3);
        defense.put(ArmorItem.Type.CHESTPLATE, 8);
        defense.put(ArmorItem.Type.LEGGINGS, 6);
        defense.put(ArmorItem.Type.BOOTS, 3);
        defense.put(ArmorItem.Type.BODY, 0);
        Supplier<Ingredient> repairs = () -> Ingredient.of(Content.item(family.ingot));
        return new ArmorMaterial(defense, family.enchantment, SoundEvents.ARMOR_EQUIP_IRON,
                repairs, List.of(new ArmorMaterial.Layer(id(family.key))), family.toughness, 0.0F);
    }

    private static void buildTab(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().location().equals(id("content"))) return;
        for (Family family : Family.values()) {
            for (ArmorItem.Type type : TYPES) event.accept(PIECES.get(family).get(type).get());
        }
    }

    private static void tickEquippedArmor(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        applyEquippedEffects(player);
    }

    /** Package-independent entry for a server test, also used by the PlayerTick callback. */
    public static void applyEquippedEffects(ServerPlayer player) {
        if (!player.isAlive()) return;
        // Only look in the actual equipment slots. Inventory items confer nothing.
        applySlot(player, EquipmentSlot.HEAD);
        applySlot(player, EquipmentSlot.CHEST);
        applySlot(player, EquipmentSlot.LEGS);
        applySlot(player, EquipmentSlot.FEET);
    }

    private static void applySlot(ServerPlayer player, EquipmentSlot slot) {
        ItemStack stack = player.getItemBySlot(slot);
        if (!(stack.getItem() instanceof LegacyArmor piece) || piece.getEquipmentSlot() != slot) return;
        switch (piece.family) {
            case ABYSSALNITE -> {
                if (slot == EquipmentSlot.HEAD) sustain(player, MobEffects.WATER_BREATHING, 20, 0);
                if (slot == EquipmentSlot.FEET) sustain(player, MobEffects.MOVEMENT_SPEED, 20, 0);
            }
            case CORALIUM -> {
                if (slot == EquipmentSlot.HEAD) sustain(player, MobEffects.WATER_BREATHING, 20, 0);
                if (slot == EquipmentSlot.CHEST) sustain(player, MobEffects.DAMAGE_RESISTANCE, 20, 0);
                if (slot == EquipmentSlot.FEET) sustain(player, MobEffects.MOVEMENT_SPEED, 20, 0);
            }
            case DREADIUM -> {
                if (slot == EquipmentSlot.CHEST) sustain(player, MobEffects.DAMAGE_RESISTANCE, 20, 0);
                if (slot == EquipmentSlot.FEET) sustain(player, MobEffects.MOVEMENT_SPEED, 20, 0);
            }
            case ETHAXIUM -> ethaxium(player, slot);
        }
    }

    private static void ethaxium(ServerPlayer player, EquipmentSlot slot) {
        switch (slot) {
            case HEAD -> {
                if (player.level().dimensionType().natural() && player.level().isNight())
                    sustain(player, MobEffects.NIGHT_VISION, 260, 0);
                clear(player, MobEffects.HUNGER);
                clear(player, MobEffects.POISON);
                clearIfPresent(player, CORALIUM_PLAGUE);
                clearIfPresent(player, DREAD_PLAGUE);
            }
            case CHEST -> {
                if (player.isOnFire() || player.level().dimensionType().ultraWarm())
                    sustain(player, MobEffects.FIRE_RESISTANCE, 20, 0);
                clearIfPresent(player, ANTIMATTER);
                if (player.getRandom().nextInt(200) == 0) sustain(player, MobEffects.DAMAGE_BOOST, 60, 0);
            }
            case LEGS -> {
                if (player.getRandom().nextInt(200) == 0) sustain(player, MobEffects.REGENERATION, 60, 0);
            }
            case FEET -> {
                boolean submerged = player.isInWater();
                sustain(player, MobEffects.MOVEMENT_SPEED, 20, submerged ? 2 : 1);
                if (submerged) sustain(player, MobEffects.WATER_BREATHING, 20, 1);
            }
            default -> { }
        }
    }

    private static void clearIfPresent(ServerPlayer player, ResourceKey<MobEffect> key) {
        player.registryAccess().registryOrThrow(Registries.MOB_EFFECT).getHolder(key)
                .ifPresent(effect -> clear(player, effect));
    }

    private static void clear(ServerPlayer player, Holder<MobEffect> effect) {
        if (player.hasEffect(effect)) player.removeEffect(effect);
    }

    private static void sustain(ServerPlayer player, Holder<MobEffect> effect, int ticks, int amplifier) {
        MobEffectInstance active = player.getEffect(effect);
        // Never replace a stronger potion or reduce the duration of a player's existing potion.
        if (active != null && (active.getAmplifier() > amplifier
                || active.getAmplifier() == amplifier && !active.endsWithin(ticks - 5))) return;
        player.addEffect(new MobEffectInstance(effect, ticks, amplifier, false, false, false));
    }

    private static ResourceLocation id(String key) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, key);
    }

    private enum Family {
        ABYSSALNITE("abyssalnite", "abyingot", 35, 13, 1.0F, "ahelmet", "aplate", "alegs", "aboots"),
        CORALIUM("coralium", "cingot", 37, 14, 1.0F, "corhelmet", "corplate", "corlegs", "corboots"),
        DREADIUM("dreadium", "dreadiumingot", 40, 15, 1.0F, "dreadiumhelmet", "dreadiumplate", "dreadiumlegs", "dreadiumboots"),
        ETHAXIUM("ethaxium", "ethaxiumingot", 50, 25, 2.0F, "ethaxiumhelmet", "ethaxiumplate", "ethaxiumlegs", "ethaxiumboots");

        private final String key;
        private final String ingot;
        private final int durability;
        private final int enchantment;
        private final float toughness;
        private final List<String> itemIds;

        Family(String key, String ingot, int durability, int enchantment, float toughness, String... itemIds) {
            this.key = key;
            this.ingot = ingot;
            this.durability = durability;
            this.enchantment = enchantment;
            this.toughness = toughness;
            this.itemIds = List.of(itemIds);
        }

        private boolean describesEffect(ArmorItem.Type type) {
            return switch (this) {
                case ABYSSALNITE -> type == ArmorItem.Type.HELMET || type == ArmorItem.Type.BOOTS;
                case CORALIUM -> type != ArmorItem.Type.LEGGINGS;
                case DREADIUM -> type == ArmorItem.Type.CHESTPLATE || type == ArmorItem.Type.BOOTS;
                case ETHAXIUM -> true;
            };
        }
    }

    private static final class LegacyArmor extends ArmorItem {
        private final Family family;

        private LegacyArmor(Holder<ArmorMaterial> material, Family family, ArmorItem.Type type, Properties props) {
            super(material, type, props);
            this.family = family;
        }

        @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines,
                                               TooltipFlag flags) {
            super.appendHoverText(stack, context, lines, flags);
            if (family.describesEffect(getType())) {
                lines.add(Component.translatable("abyssalcraft.armor." + family.key + "." + getType().getName())
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
