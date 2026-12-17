// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.qa;

import com.shinoow.abyssalcraft.ritual.NecronomiconItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.RegistryLayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests the mod's endgame registries, native structure generation, and real combat rewards. */
@GameTestHolder("abyssalcraft")
@PrefixGameTestTemplate(false)
public final class OmotholEndgameGameTests {
    private static final String TEMPLATE = "omothol_endgame_fixture";
    private static final BlockPos ENCOUNTER = new BlockPos(9, 1, 9);
    private static final ResourceLocation OMOTHOL = id("omothol");

    private OmotholEndgameGameTests() {
    }

    private static ResourceLocation id(String key) {
        return ResourceLocation.fromNamespaceAndPath("abyssalcraft", key);
    }

    private static Item item(String key) {
        return BuiltInRegistries.ITEM.getOptional(id(key))
                .orElseThrow(() -> new IllegalStateException("Missing item " + id(key)));
    }

    private static EntityType<?> mobType(String key) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(id(key))
                .orElseThrow(() -> new IllegalStateException("Missing encounter " + id(key)));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 150)
    public static void nativeOmotholPlacesCityAndGatekeeperTemple(GameTestHelper helper) {
        var world = helper.getLevel();
        var registry = world.registryAccess();
        var dimRegistry = RegistryDataLoader.load(world.getServer().getResourceManager(),
                world.getServer().registries().getAccessForLoading(RegistryLayer.DIMENSIONS),
                RegistryDataLoader.DIMENSION_REGISTRIES).registryOrThrow(Registries.LEVEL_STEM);
        var omothol = dimRegistry.getOptional(OMOTHOL).orElseThrow();
        if (!(omothol.generator() instanceof NoiseBasedChunkGenerator generator)) {
            helper.fail("Omothol native generation should use its noise-based chunk generator");
            return;
        }
        var structureSets = registry.lookupOrThrow(Registries.STRUCTURE_SET);
        var structures = registry.registryOrThrow(Registries.STRUCTURE);
        var height = LevelHeightAccessor.create(omothol.type().value().minY(), omothol.type().value().height());
        var nativeSeed = 42L;
        var randomState = RandomState.create(generator.generatorSettings().value(),
                registry.lookupOrThrow(Registries.NOISE), nativeSeed);
        var generatorState = generator.createState(structureSets, randomState, nativeSeed);
        var manager = world.getStructureManager();
        var temple = manager.get(id("jzahar_temple")).orElseThrow();
        var altar = BuiltInRegistries.BLOCK.getOptional(id("jzahar_sanctum_altar")).orElseThrow();
        helper.assertTrue(temple.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), altar).size() == 1,
                "The shipped J'zahar temple template must contain exactly one activation altar");
        for (String structureName : List.of("omothol_city", "jzahar_temple")) {
            ResourceKey<Structure> key = ResourceKey.create(Registries.STRUCTURE, id(structureName));
            Holder<Structure> structure = structures.getHolderOrThrow(key);
            var possibleBiomes = generator.getBiomeSource().possibleBiomes();
            var allowedBiomes = structure.value().biomes().stream().collect(Collectors.toSet());
            helper.assertTrue(!allowedBiomes.isEmpty() && possibleBiomes.containsAll(allowedBiomes),
                    structureName + " must be confined to a native Omothol biome");
            helper.assertTrue(allowedBiomes.stream().allMatch(h -> h.unwrapKey().map(k ->
                            k.location().getNamespace().equals("abyssalcraft")).orElse(false)),
                    structureName + " must not spill into vanilla biomes");
            boolean found = false;
            for (var placement : generatorState.getPlacementsForStructure(structure)) {
                var candidates = new ArrayList<ChunkPos>();
                if (placement instanceof RandomSpreadStructurePlacement spread) {
                    for (int regionX = -2; regionX <= 2; regionX++) {
                        for (int regionZ = -2; regionZ <= 2; regionZ++) {
                            candidates.add(spread.getPotentialStructureChunk(nativeSeed,
                                    regionX * spread.spacing(), regionZ * spread.spacing()));
                        }
                    }
                } else if (placement instanceof ConcentricRingsStructurePlacement rings) {
                    // Locate uses these native candidates; the terrain/biome gate must
                    // allow at least one of them to materialize as a real start.
                    var ringPositions = generatorState.getRingPositionsFor(rings);
                    if (ringPositions != null) candidates.addAll(ringPositions);
                }
                for (var chunk : candidates) {
                    if (!placement.isStructureChunk(generatorState, chunk.x, chunk.z)) continue;
                    var start = structure.value().generate(registry, generator, generator.getBiomeSource(),
                            randomState, manager, nativeSeed, chunk, 0,
                            height, structure.value().biomes()::contains);
                    if (!start.isValid()) continue;
                    helper.assertTrue(!start.getPieces().isEmpty(), structureName + " must create native pieces");
                    var bounds = start.getBoundingBox();
                    helper.assertTrue(bounds.minY() >= height.getMinBuildHeight()
                                    && bounds.maxY() < height.getMaxBuildHeight(),
                            structureName + " must fit inside Omothol's vertical extent");
                    found = true;
                    break;
                }
                if (found) break;
            }
            helper.assertTrue(found, "No native start for " + structureName + " at its seed-42 placement candidates");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void darkRealmBiomesActuallySpawnTheirShadowCreatures(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess();
        ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, id("dark_realm"));
        var darkRealm = registry.registryOrThrow(Registries.BIOME).getHolderOrThrow(key).value();
        Set<EntityType<?>> registeredSpawns = darkRealm.getMobSettings().getMobs(MobCategory.MONSTER)
                .unwrap().stream().map(entry -> entry.type).collect(Collectors.toSet());
        for (String keyName : List.of("shadowmonster", "shadowbeast", "shadowghoul")) {
            helper.assertTrue(registeredSpawns.contains(mobType(keyName)),
                    "Dark Realm biome must actually include " + keyName + "; registration alone is insufficient");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 90)
    public static void nativeOmotholRemnantsYieldScalesWithoutKilling(GameTestHelper helper) {
        var world = helper.getLevel();
        var type = mobType("remnant");
        var biome = world.registryAccess().registryOrThrow(Registries.BIOME).getOptional(OMOTHOL).orElseThrow();
        boolean included = biome.getMobSettings().getMobs(MobCategory.CREATURE).unwrap()
                .stream().anyMatch(spawn -> spawn.type == type);
        helper.assertTrue(included, "Omothol's actual biome must naturally supply Remnants");
        var remnant = helper.spawn(type, ENCOUNTER);
        if (!(remnant instanceof Mob mob)) {
            helper.fail("A Remnant must be an interactable living creature");
            return;
        }
        mob.setNoAi(true);
        var pos = helper.absolutePos(ENCOUNTER);
        var player = FakePlayerFactory.getMinecraft(world);
        player.moveTo(pos.getX() + 1.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        var bounds = new AABB(pos).inflate(4);
        var scales = item("eldritchscale");

        var first = player.interactOn(remnant, InteractionHand.MAIN_HAND);
        helper.assertTrue(first.consumesAction() && remnant.isAlive(), "Shearing succeeds without killing the Remnant");
        int gained = world.getEntitiesOfClass(ItemEntity.class, bounds, e -> e.getItem().is(scales))
                .stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(gained >= 1 && gained <= 3,
                "First shearing yields one to three Eldritch Scales; found " + gained);
        player.interactOn(remnant, InteractionHand.MAIN_HAND);
        int repeated = world.getEntitiesOfClass(ItemEntity.class, bounds, e -> e.getItem().is(scales))
                .stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(repeated == gained, "A second interaction must not farm more scales from the same Remnant");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 250)
    public static void actualGatekeeperEssenceFinishesTheAbyssalnomicon(GameTestHelper helper) {
        verifySingleBossReward(helper, "jzahar", "gatekeeperessence", reward -> {
            var bookInput = CraftingInput.of(2, 2, List.of(
                    new ItemStack(item("skin_omothol")), new ItemStack(item("skin_omothol")),
                    new ItemStack(item("skin_omothol")), new ItemStack(item("necronomicon_dre"))));
            ItemStack book = craftExactly(helper, "necronomicon_omt", bookInput, "necronomicon_omt");
            helper.assertTrue(book.getItem() instanceof NecronomiconItem,
                    "The Omothol upgrade must produce a functional Necronomicon");

            Item ingot = item("ethaxiumingot");
            Item scale = item("eldritchscale");
            var withoutVictory = CraftingInput.of(3, 3, List.of(
                    new ItemStack(ingot), ItemStack.EMPTY, new ItemStack(ingot),
                    new ItemStack(scale), book.copy(), new ItemStack(scale),
                    new ItemStack(ingot), new ItemStack(scale), new ItemStack(ingot)));
            var level = helper.getLevel();
            helper.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, withoutVictory, level)
                            .map(RecipeHolder::id).filter(id("abyssalnomicon")::equals).isEmpty(),
                    "The final book must remain gated on the actual boss reward");
            var finalInput = CraftingInput.of(3, 3, List.of(
                    new ItemStack(ingot), reward, new ItemStack(ingot),
                    new ItemStack(scale), book, new ItemStack(scale),
                    new ItemStack(ingot), new ItemStack(scale), new ItemStack(ingot)));
            ItemStack finalBook = craftExactly(helper, "abyssalnomicon", finalInput, "abyssalnomicon");
            helper.assertTrue(finalBook.getItem() instanceof NecronomiconItem,
                    "Endgame crafting must produce the working Abyssalnomicon item, not an inert placeholder");
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 250)
    public static void actualSacthothDefeatAwardsOneSoulHarvestingBlade(GameTestHelper helper) {
        verifySingleBossReward(helper, "shadowboss", "soulreaper", reward ->
                helper.assertTrue(reward.getMaxDamage() > 0, "Sacthoth's reward should be usable durable equipment"));
    }

    private static ItemStack craftExactly(GameTestHelper helper, String recipeId, CraftingInput input, String outcome) {
        var level = helper.getLevel();
        var found = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(found.isPresent() && found.get().id().equals(id(recipeId)),
                "Native crafting did not find the expected " + recipeId + " pattern");
        ItemStack result = found.orElseThrow().value().assemble(input, level.registryAccess());
        helper.assertTrue(result.is(item(outcome)) && result.getCount() == 1,
                "Expected one " + outcome + " from " + recipeId + ", got " + result);
        return result;
    }

    private static void verifySingleBossReward(GameTestHelper helper, String bossKey, String rewardKey,
                                                java.util.function.Consumer<ItemStack> onReward) {
        var level = helper.getLevel();
        var mob = helper.spawn(mobType(bossKey), ENCOUNTER);
        if (!(mob instanceof Mob boss)) {
            helper.fail(bossKey + " must be a living boss");
            return;
        }
        boss.setNoAi(true);
        var player = FakePlayerFactory.getMinecraft(level);
        var arena = new AABB(helper.absolutePos(ENCOUNTER)).inflate(6, 8, 6);
        Item expected = item(rewardKey);
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, arena, it -> it.getItem().is(expected)).isEmpty(),
                "The living encounter must not already have awarded " + rewardKey);
        boss.setHealth(1.0F);
        boolean accepted = boss.hurt(level.damageSources().playerAttack(player), 20.0F);
        helper.assertTrue(accepted && boss.isDeadOrDying(),
                "A legitimate lethal player hit must trigger " + bossKey + "'s defeat path");
        helper.runAfterDelay(80, () -> {
            var drops = level.getEntitiesOfClass(ItemEntity.class, arena, it -> it.getItem().is(expected));
            int count = drops.stream().mapToInt(drop -> drop.getItem().getCount()).sum();
            helper.assertTrue(count == 1, bossKey + " must award exactly one " + rewardKey + "; got " + count);
            if (count != 1) return;
            ItemStack reward = drops.getFirst().getItem().copy();
            drops.getFirst().discard();
            onReward.accept(reward);
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, arena, it -> it.getItem().is(expected)).isEmpty(),
                        "Defeat or repeated ticking must not duplicate " + rewardKey);
                helper.succeed();
            });
        });
    }
}
