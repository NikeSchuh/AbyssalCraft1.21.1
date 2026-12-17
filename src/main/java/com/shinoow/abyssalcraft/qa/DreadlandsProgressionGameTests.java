// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.qa;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.RegistryLayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Cross-system GameTests; uses the genuine boss defeat path and block-entity ticker. */
@GameTestHolder("abyssalcraft")
@PrefixGameTestTemplate(false)
public final class DreadlandsProgressionGameTests {
    private static final String TEMPLATE = "dreadlands_progression_fixture";
    private static final int INPUT = 0;
    private static final int FUEL = 1;
    private static final int OUTPUT = 2;
    private static final BlockPos MACHINE_POS = new BlockPos(10, 1, 7);
    private static final BlockPos BOSS_POS = new BlockPos(5, 1, 7);

    private DreadlandsProgressionGameTests() {
    }

    private static ResourceLocation id(String key) {
        return ResourceLocation.fromNamespaceAndPath("abyssalcraft", key);
    }

    private static Item item(String key) {
        return BuiltInRegistries.ITEM.getOptional(id(key)).orElseThrow(() -> new IllegalStateException("Missing item " + id(key)));
    }

    private static Block block(String key) {
        return BuiltInRegistries.BLOCK.getOptional(id(key)).orElseThrow(() -> new IllegalStateException("Missing block " + id(key)));
    }

    private static Container placeMachine(GameTestHelper helper) {
        helper.setBlock(MACHINE_POS, block("transmutator"));
        var actual = helper.getLevel().getBlockEntity(helper.absolutePos(MACHINE_POS));
        if (!(actual instanceof Container container) || container.getContainerSize() != 3) {
            helper.fail("Transmutator must expose an input, fuel, and result inventory");
            throw new IllegalStateException("Unexpected Transmutator block entity: " + actual);
        }
        return container;
    }

    private static void assertSingle(GameTestHelper helper, ItemStack stack, Item item, String message) {
        helper.assertTrue(stack.is(item) && stack.getCount() == 1, message + "; found " + stack);
    }

    @GameTest(template = TEMPLATE)
    public static void craftTransmutatorReturnsCoraliumBucket(GameTestHelper helper) {
        var world = helper.getLevel();
        var brick = item("cbrick");
        var gem = item("transmutationgem");
        var coraliumBlock = item("corblock");
        var bucket = item("liquid_coralium_bucket");
        var in = CraftingInput.of(3, 3, List.of(
                new ItemStack(brick), new ItemStack(brick), new ItemStack(brick),
                new ItemStack(brick), new ItemStack(gem), new ItemStack(brick),
                new ItemStack(coraliumBlock), new ItemStack(bucket), new ItemStack(coraliumBlock)));
        var found = world.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, in, world);
        helper.assertTrue(found.isPresent() && found.get().id().equals(id("transmutator")),
                "Original-shaped Transmutator survival recipe did not match");
        var recipe = found.orElseThrow().value();
        assertSingle(helper, recipe.assemble(in, world.registryAccess()), item("transmutator"),
                "Survival crafting grid should produce one Transmutator");
        assertSingle(helper, recipe.getRemainingItems(in).get(7), Items.BUCKET,
                "The coralium crafting container must return one empty bucket");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150)
    public static void nativeDreadlandsTerrainPlacesReachableLairStart(GameTestHelper helper) {
        var world = helper.getLevel();
        var server = world.getServer();
        var context = server.registries().getAccessForLoading(RegistryLayer.DIMENSIONS);
        var dimensions = RegistryDataLoader.load(server.getResourceManager(), context,
                RegistryDataLoader.DIMENSION_REGISTRIES).registryOrThrow(Registries.LEVEL_STEM);
        var dreadlands = dimensions.getOptional(id("dreadlands")).orElseThrow();
        if (!(dreadlands.generator() instanceof NoiseBasedChunkGenerator generator)) {
            helper.fail("Dreadlands requires its actual noise terrain for this structure test");
            return;
        }
        var registry = world.registryAccess();
        var lair = registry.registryOrThrow(Registries.STRUCTURE).getOptional(id("chagaroth_lair")).orElseThrow();
        var placement = registry.registryOrThrow(Registries.STRUCTURE_SET).getOptional(id("chagaroth_lair")).orElseThrow();
        helper.assertTrue(placement.structures().stream().anyMatch(entry -> entry.structure().value() == lair),
                "Random structure set must actually place its registered lair");
        helper.assertTrue(!lair.biomes().stream().toList().isEmpty()
                        && lair.biomes().stream().allMatch(b -> b.unwrapKey().map(k ->
                        k.location().getNamespace().equals("abyssalcraft")
                                && k.location().getPath().startsWith("dreadlands")).orElse(false)),
                "Lair placement should be constrained to mod-owned land biomes in the Dreadlands");

        var structures = world.getStructureManager();
        var temple = structures.get(id("chagaroth_lair")).orElseThrow();
        var seals = temple.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), block("chagaroth_lair_seal"));
        helper.assertTrue(seals.size() == 1, "Original replacement lair must hold exactly one boss activation seal");

        if (!(placement.placement() instanceof RandomSpreadStructurePlacement spread)) {
            helper.fail("Dreadlands lair should use its seeded, bounded random spread");
            return;
        }
        long seed = 0xD4EA_D1A4L;
        var randomState = RandomState.create(generator.generatorSettings().value(),
                registry.lookupOrThrow(Registries.NOISE), seed);
        var type = dreadlands.type().value();
        var height = LevelHeightAccessor.create(type.minY(), type.height());
        boolean found = false;
        // Use the shipped dimension generator and the actual structure codec/placement API.
        // This exercises native structure generation without loading or mutating a real save.
        for (int regionX = -2; regionX <= 2 && !found; regionX++) {
            for (int regionZ = -2; regionZ <= 2 && !found; regionZ++) {
                var chunk = spread.getPotentialStructureChunk(seed, regionX * spread.spacing(), regionZ * spread.spacing());
                var start = lair.generate(registry, generator, generator.getBiomeSource(), randomState, structures,
                        seed, chunk, 0, height, lair.biomes()::contains);
                if (start.isValid()) {
                    helper.assertTrue(!start.getPieces().isEmpty(), "A valid seeded lair must produce real structure pieces");
                    helper.assertTrue(start.getBoundingBox().minY() >= type.minY()
                                    && start.getBoundingBox().maxY() < type.minY() + type.height(),
                            "Structure must fit within native Dreadlands terrain height bounds");
                    found = true;
                }
            }
        }
        helper.assertTrue(found, "No native Dreadlands lair start in 25 seeded placement regions");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 520)
    public static void genuineBossDropFuelsOmotholProgression(GameTestHelper helper) {
        var world = helper.getLevel();
        var bossType = BuiltInRegistries.ENTITY_TYPE.getOptional(id("chagaroth"))
                .orElseThrow(() -> new IllegalStateException("Missing Cha'garoth entity type"));
        if (!(helper.spawn(bossType, BOSS_POS) instanceof Mob boss)) {
            helper.fail("Cha'garoth could not be spawned as a combat mob");
            return;
        }
        boss.setNoAi(true);
        var player = FakePlayerFactory.getMinecraft(world);
        var lastPosition = helper.absolutePos(BOSS_POS);
        AABB arena = new AABB(lastPosition).inflate(3, 5, 3);
        Item dreadKey = item("dreadkey");
        Item omotholKey = item("gatewaykeyjzh");
        helper.assertTrue(world.getEntitiesOfClass(ItemEntity.class, arena, drop -> drop.getItem().is(dreadKey)).isEmpty(),
                "Living boss must not award a key");
        boss.setHealth(1.0F);
        boolean hit = boss.hurt(world.damageSources().playerAttack(player), 6.0F);
        helper.assertTrue(hit && boss.isDeadOrDying(), "A lethal player hit must trigger the boss defeat path");

        // Allow both immediate loot tables and the original's 200-tick death sequence.
        helper.runAfterDelay(225, () -> {
            List<ItemEntity> drops = world.getEntitiesOfClass(ItemEntity.class, arena, drop -> drop.getItem().is(dreadKey));
            int totalKeys = drops.stream().mapToInt(drop -> drop.getItem().getCount()).sum();
            helper.assertTrue(totalKeys == 1, "Cha'garoth must drop exactly one Dread-Plagued Gateway Key, found " + totalKeys);
            if (totalKeys != 1) return;
            ItemEntity reward = drops.getFirst();
            ItemStack gained = reward.getItem().copy();
            reward.discard();
            Container machine = placeMachine(helper);
            machine.setItem(INPUT, gained);

            helper.runAfterDelay(10, () -> {
                assertSingle(helper, machine.getItem(INPUT), dreadKey, "Without fuel the actual boss key stays untouched");
                helper.assertTrue(machine.getItem(OUTPUT).isEmpty(), "Output before fuel would bypass the gate");
                machine.setItem(FUEL, new ItemStack(Items.BLAZE_POWDER));
                helper.runAfterDelay(215, () -> {
                    helper.assertTrue(machine.getItem(INPUT).isEmpty(), "Successful transmutation consumes its actual boss key");
                    helper.assertTrue(machine.getItem(FUEL).isEmpty(), "One Blaze Powder starts the 200-tick transmutation");
                    assertSingle(helper, machine.getItem(OUTPUT), omotholKey, "Machine must produce exactly one Omothol-Forged Gateway Key");
                    helper.assertTrue(world.getEntitiesOfClass(ItemEntity.class, arena, drop -> drop.getItem().is(dreadKey)).isEmpty(),
                            "Boss death or duplicate loot must not provide a second key");
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 515)
    public static void blockedTransmutatorOutputCannotSpendInputOrIdleFuel(GameTestHelper helper) {
        Container machine = placeMachine(helper);
        Item dreadKey = item("dreadkey");
        Item omotholKey = item("gatewaykeyjzh");
        machine.setItem(INPUT, new ItemStack(dreadKey));
        machine.setItem(FUEL, new ItemStack(Items.BLAZE_POWDER));
        // Seed an existing incompatible output using the internal inventory, just
        // as a previous recipe would. Normal player input cannot write this slot.
        machine.setItem(OUTPUT, new ItemStack(Items.COBBLESTONE, 64));
        helper.runAfterDelay(15, () -> {
            assertSingle(helper, machine.getItem(INPUT), dreadKey, "Blocked result keeps the input intact");
            assertSingle(helper, machine.getItem(FUEL), Items.BLAZE_POWDER, "Blocked idle machine must not ignite its fuel");
            ItemStack blocked = machine.getItem(OUTPUT);
            helper.assertTrue(blocked.is(Items.COBBLESTONE) && blocked.getCount() == 64, "Existing output must not be overwritten");
            helper.assertTrue(!helper.getBlockState(MACHINE_POS).getValue(BlockStateProperties.LIT), "Blocked idle machine should not light");
            machine.removeItemNoUpdate(OUTPUT);
            machine.setChanged();
            helper.runAfterDelay(189, () -> {
                helper.assertTrue(helper.getBlockState(MACHINE_POS).getValue(BlockStateProperties.LIT),
                        "Machine must have started on the unblocked path before the second interruption");
                helper.assertTrue(machine.getItem(FUEL).isEmpty(), "Already burning fuel is spent when the recipe starts");
                assertSingle(helper, machine.getItem(INPUT), dreadKey, "Input remains just before the completion tick");
                machine.setItem(OUTPUT, new ItemStack(omotholKey)); // same item, output capacity is one
                helper.runAfterDelay(25, () -> {
                    assertSingle(helper, machine.getItem(OUTPUT), omotholKey, "Previously stored key cannot be overwritten or duplicated");
                    assertSingle(helper, machine.getItem(INPUT), dreadKey, "Blocking late prevents consumption on the would-be completion tick");
                    machine.removeItemNoUpdate(OUTPUT);
                    machine.setChanged();
                    helper.runAfterDelay(210, () -> {
                        helper.assertTrue(machine.getItem(INPUT).isEmpty(), "Only a successful resumed completion consumes the input");
                        assertSingle(helper, machine.getItem(OUTPUT), omotholKey, "Resumed machine emits one result after clearance");
                        helper.succeed();
                    });
                });
            });
        });
    }
}
