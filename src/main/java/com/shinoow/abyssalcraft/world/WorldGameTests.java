// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

@GameTestHolder("abyssalcraft")
@PrefixGameTestTemplate(false)
public final class WorldGameTests {
    private static final String TEMPLATE = "port_smoke_empty";

    private WorldGameTests() {}

    @GameTest(template = TEMPLATE, skyAccess = true)
    public static void gatewayKeyOpensAnchorAndSavesItsTarget(GameTestHelper helper) {
        BlockPos floor = new BlockPos(1, 0, 1);
        helper.setBlock(floor, Blocks.STONE);
        BlockPos absolute = helper.absolutePos(floor);
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var level = helper.getLevel();
        helper.assertTrue(level.getBlockState(absolute.above()).isAir() &&
                level.getBlockState(absolute.above(2)).isAir() && level.getBlockState(absolute.above(3)).isAir(),
                "Gateway fixture must have vertical headroom");
        var key = new ItemStack(WorldContent.GATEWAY_KEY.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, key);
        var result = WorldContent.GATEWAY_KEY.get().useOn(new UseOnContext(player,
                net.minecraft.world.InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute).add(0, .5, 0), Direction.UP, absolute, false)));
        helper.assertTrue(result.consumesAction(), "Starter key did not open a gateway");
        helper.assertBlockPresent(WorldContent.PORTAL_ANCHOR.get(), floor.above());
        helper.assertBlockPresent(WorldContent.GATEWAY_FIELD.get(), floor.above(2));
        helper.assertTrue(key.getCount() == 1, "Opening a gateway should not consume the key");
        var from = (PortalAnchorEntity) level.getBlockEntity(absolute.above());
        var saved = from.saveWithoutMetadata(level.registryAccess());
        var loaded = new PortalAnchorEntity(absolute.above(), from.getBlockState());
        loaded.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(loaded.target() == RealmRoute.ABYSSAL_WASTELAND, "Missing saved realm target");
        helper.assertTrue(loaded.reciprocal() == null, "A new gateway has no reciprocal before crossing");
        helper.setBlock(floor.above(), Blocks.AIR);
        helper.assertBlockNotPresent(WorldContent.GATEWAY_FIELD.get(), floor.above(2));
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void codecsLoadFourDistinctRealmTerrainGenerators(GameTestHelper helper) throws IOException {
        var ops = RegistryOps.create(JsonOps.INSTANCE, helper.getLevel().registryAccess());
        for (RealmRoute realm : RealmRoute.values()) {
            if (realm == RealmRoute.OVERWORLD) continue;
            String name = ResourceLocation.parse(realm.location()).getPath();
            String path = "/data/abyssalcraft/dimension/" + name + ".json";
            try (var stream = WorldGameTests.class.getResourceAsStream(path)) {
                if (stream == null) throw new IOException("Missing " + path);
                var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                var stem = LevelStem.CODEC.parse(ops, json).getOrThrow();
                helper.assertTrue(stem.generator() instanceof NoiseBasedChunkGenerator, "Expected noise terrain for " + name);
                var generator = (NoiseBasedChunkGenerator) stem.generator();
                var minY = stem.type().value().minY();
                var height = stem.type().value().height();
                var random = RandomState.create(generator.generatorSettings().value(),
                        helper.getLevel().registryAccess().lookupOrThrow(Registries.NOISE), 438271L);
                var blockName = switch (realm) {
                    case ABYSSAL_WASTELAND -> "abystone";
                    case DREADLANDS -> "dreadstone";
                    case OMOTHOL -> "omotholstone";
                    case DARK_REALM -> "darkstone";
                    default -> throw new IllegalStateException(name);
                };
                var rock = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("abyssalcraft", blockName));
                int matchedBlocks = 0;
                for (int x : new int[]{0, 32, -40}) {
                    var column = generator.getBaseColumn(x, 0, LevelHeightAccessor.create(minY, height), random);
                    for (int y = minY; y < minY + height; y++)
                        if (column.getBlock(y).is(rock)) matchedBlocks++;
                    if (realm == RealmRoute.OMOTHOL)
                        helper.assertTrue(column.getBlock(minY).isAir(), "Omothol islands must suspend over a void");
                }
                helper.assertTrue(matchedBlocks >= 20, "No actual " + blockName + " terrain generated near origin");
                helper.assertTrue(stem.type().unwrapKey().orElseThrow().location().getPath().equals(name),
                        "Wrong dimension type for " + name);
            }
            var noise = helper.getLevel().registryAccess().registryOrThrow(Registries.NOISE_SETTINGS);
            helper.assertTrue(noise.containsKey(ResourceLocation.parse(realm.location())), "Missing noise preset for " + name);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void keyTiersRespectAdjacency(GameTestHelper helper) {
        helper.assertTrue(RealmRoute.OVERWORLD.destination(0) == RealmRoute.ABYSSAL_WASTELAND, "Starter route");
        helper.assertTrue(RealmRoute.ABYSSAL_WASTELAND.destination(1) == RealmRoute.DREADLANDS, "Dreadlands route");
        helper.assertTrue(RealmRoute.DREADLANDS.destination(2) == RealmRoute.OMOTHOL, "Omothol route");
        helper.assertTrue(RealmRoute.DREADLANDS.destination(0) == null, "Starter key must not skip realm tiers");
        helper.assertTrue(RealmRoute.DARK_REALM.destination(2) == RealmRoute.OMOTHOL, "Dark Realm escape route");
        for (RealmRoute here : RealmRoute.values())
            for (int tier = 0; tier <= 2; tier++) {
                RealmRoute to = here.destination(tier);
                helper.assertTrue(to == null || here.isAdjacentTo(to), "Found non-adjacent gate route");
            }
        helper.succeed();
    }
}
