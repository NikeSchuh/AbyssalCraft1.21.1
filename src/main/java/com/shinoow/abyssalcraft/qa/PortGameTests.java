package com.shinoow.abyssalcraft.qa;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.RegistryLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Dedicated-server smoke tests. These check runtime registration, not survival parity. */
@GameTestHolder("abyssalcraft")
@PrefixGameTestTemplate(false)
public final class PortGameTests {
    private static final String NS = "abyssalcraft";
    private static final String TEMPLATE = "port_smoke_empty";

    private PortGameTests() {
    }

    private static ResourceLocation id(String key) {
        return ResourceLocation.fromNamespaceAndPath(NS, key);
    }

    @GameTest(template = TEMPLATE)
    public static void progressionRegistrations(GameTestHelper helper) {
        for (String item : List.of("necronomicon", "necronomicon_cor", "necronomicon_dre",
                "necronomicon_omt", "gatewaykey", "gatewaykeydl", "gatewaykeyjzh")) {
            helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id(item)), "Missing item " + id(item));
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void craftInitialBookAndGatewayKey(GameTestHelper helper) {
        var level = helper.getLevel();
        var recipeManager = level.getRecipeManager();
        var input = CraftingInput.of(3, 3, List.of(
                new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.IRON_INGOT),
                new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.BOOK), new ItemStack(Items.ROTTEN_FLESH),
                new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.IRON_INGOT)));
        assertCrafts(helper, input, "necronomicon");

        var pearl = BuiltInRegistries.ITEM.getOptional(id("cpearl")).orElseThrow();
        var catalyst = BuiltInRegistries.ITEM.getOptional(id("oc")).orElseThrow();
        var keyGrid = CraftingInput.of(3, 3, List.of(
                ItemStack.EMPTY, new ItemStack(pearl), new ItemStack(catalyst),
                ItemStack.EMPTY, new ItemStack(Items.BLAZE_ROD), new ItemStack(pearl),
                new ItemStack(Items.BLAZE_ROD), ItemStack.EMPTY, ItemStack.EMPTY));
        assertCrafts(helper, keyGrid, "gatewaykey");
        for (String name : List.of("necronomicon_cor", "necronomicon_dre", "necronomicon_omt")) {
            helper.assertTrue(recipeManager.byKey(id(name)).isPresent(), "Missing tier upgrade recipe " + name);
        }
        helper.succeed();
    }

    private static void assertCrafts(GameTestHelper helper, CraftingInput input, String recipeId) {
        var level = helper.getLevel();
        var found = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(found.isPresent() && found.get().id().equals(id(recipeId)),
                "Expected recipe " + id(recipeId) + " to match a survival crafting grid");
        var result = found.orElseThrow().value().assemble(input, level.registryAccess());
        helper.assertTrue(result.is(BuiltInRegistries.ITEM.get(id(recipeId))) && result.getCount() == 1,
                "Expected exactly one " + id(recipeId));
    }

    @GameTest(template = TEMPLATE)
    public static void dimensionDatapackDecodes(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        // Vanilla's automated GameTest server replaces the dimension layer with a built-in flat
        // preset. Load the real packaged LevelStems with the same codec and worldgen registries
        // as a normal world; do not shadow minecraft:flat just to make this test pass.
        var context = server.registries().getAccessForLoading(RegistryLayer.DIMENSIONS);
        var dimensions = RegistryDataLoader.load(server.getResourceManager(), context,
                RegistryDataLoader.DIMENSION_REGISTRIES).registryOrThrow(Registries.LEVEL_STEM);
        for (String name : List.of("abyssal_wasteland", "dreadlands", "omothol", "dark_realm")) {
            var key = id(name);
            helper.assertTrue(dimensions.containsKey(key), "Missing packaged dimension " + key);
            var stem = dimensions.get(key);
            helper.assertTrue(stem.type().unwrapKey().map(k -> NS.equals(k.location().getNamespace())).orElse(false),
                    "Expected bound AbyssalCraft dimension type for " + key);
            helper.assertTrue(stem.generator().getBiomeSource().possibleBiomes().stream()
                            .anyMatch(b -> b.unwrapKey().map(k -> NS.equals(k.location().getNamespace())).orElse(false)),
                    "Expected at least one bound AbyssalCraft biome for " + key);
            if (!(stem.generator() instanceof NoiseBasedChunkGenerator noise)) {
                helper.fail("Expected a noise-based chunk generator for " + key);
                return;
            }
            helper.assertTrue(noise.generatorSettings().unwrapKey()
                    .map(k -> NS.equals(k.location().getNamespace())).orElse(false),
                    "Expected bound AbyssalCraft noise settings for " + key);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void creaturesLoadOnDedicatedServer(GameTestHelper helper) {
        for (String name : List.of("abyssalzombie", "depthsghoul", "lessershoggoth", "dragonboss")) {
            ResourceLocation key = id(name);
            helper.assertTrue(BuiltInRegistries.ENTITY_TYPE.containsKey(key), "Missing entity type " + key);
            if (!(BuiltInRegistries.ENTITY_TYPE.get(key).create(helper.getLevel()) instanceof LivingEntity mob)) {
                helper.fail("Could not construct a living entity for " + key);
                return;
            }
            helper.assertTrue(mob.getAttribute(Attributes.MAX_HEALTH) != null && mob.getMaxHealth() > 0.0F,
                    "Missing health attributes for " + key);
            mob.discard();
        }
        helper.succeed();
    }
}
