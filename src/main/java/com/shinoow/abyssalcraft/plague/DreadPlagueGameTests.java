// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.plague;

import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundChunksBiomesPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("abyssalcraft")
@PrefixGameTestTemplate(false)
public final class DreadPlagueGameTests {
    private static final String ROOM = "dread_plague_test_ground";
    private static final BlockPos START = new BlockPos(12, 2, 12);

    private DreadPlagueGameTests() {}

    @GameTest(template = ROOM, timeoutTicks = 580, skyAccess = true)
    public static void stageTwoPaintsPlainsWhileStageOneAndDisabledRuleNeverDo(GameTestHelper h) {
        var world = h.getLevel();
        var victim = h.spawn(EntityType.PIG, START);
        victim.setNoAi(true);
        var anchor = victim.blockPosition();
        int qx = QuartPos.fromBlock(anchor.getX());
        int qy = QuartPos.fromBlock(anchor.getY() - 1);
        int qz = QuartPos.fromBlock(anchor.getZ());
        var naturalFloor = anchor.below();

        // Build a player-made floor in one candidate quart column, allowing
        // the adjacent natural quart to demonstrate converted grass.
        var build = new BlockPos(QuartPos.toBlock(qx + 1), naturalFloor.getY(), QuartPos.toBlock(qz));
        world.setBlockAndUpdate(build, Blocks.OAK_PLANKS.defaultBlockState());
        var roof = new BlockPos(QuartPos.toBlock(qx - 1), naturalFloor.getY() + 6, QuartPos.toBlock(qz));
        world.setBlockAndUpdate(roof, Blocks.OAK_PLANKS.defaultBlockState());
        world.setBlockAndUpdate(anchor, Blocks.SHORT_GRASS.defaultBlockState());
        var chunk = world.getChunkAt(naturalFloor);
        var initial = chunk.getNoiseBiome(qx, qy, qz);
        h.assertTrue(initial.is(Biomes.PLAINS), "Initial prairie must really be minecraft:plains");
        h.assertTrue(initial.is(DreadBiomeSpread.SUSCEPTIBLE), "Native plains must resolve in the shipped susceptibility tag");
        h.assertTrue(!chunk.hasAnyStructureReferences(), "Fixture prairie must be clear of recorded generated structures");
        int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, anchor.getX(), anchor.getZ());
        h.assertTrue(top >= naturalFloor.getY() && top <= anchor.getY()
                        && world.getBlockState(naturalFloor).is(Blocks.GRASS_BLOCK),
                "Fixture must have open sky, floor below the pig, and at most one blade of short grass; heightmap " + top + ", feet " + anchor.getY() + ", block " + world.getBlockState(naturalFloor));
        h.assertTrue(DreadPlagueContent.apply(victim, 450, 0), "Stage I should afflict an unprotected mob");
        h.assertTrue(!DreadPlagueContent.apply(victim, 0, 0), "A zero duration must not apply");

        h.runAfterDelay(75, () -> {
            h.assertTrue(victim.getHealth() < victim.getMaxHealth(), "Stage I should deal visible nonlethal magic damage");
            h.assertTrue(chunk.getNoiseBiome(qx, qy, qz).is(Biomes.PLAINS), "Stage I must never alter terrain");
            world.getGameRules().getRule(DreadPlagueContent.BIOME_SPREAD).set(false, world.getServer());
            // Use the canonical holder, as /effect does in normal play.
            victim.addEffect(new MobEffectInstance(DreadPlagueContent.effect(), 470, 1));
            h.assertTrue(victim.getEffect(DreadPlagueContent.effect()).getAmplifier() == 1, "Stage II took effect");
            h.runAfterDelay(75, () -> {
                h.assertTrue(chunk.getNoiseBiome(qx, qy, qz).is(Biomes.PLAINS), "The save's disabled rule blocks stage II");
                world.getGameRules().getRule(DreadPlagueContent.BIOME_SPREAD).set(true, world.getServer());
                h.runAfterDelay(265, () -> {
                    h.assertTrue(chunk.getNoiseBiome(qx, qy, qz).is(DreadBiomeSpread.DREADLANDS),
                            "Stage II must mutate an actual minecraft:plains quart biome to abyssalcraft:dreadlands");
                    h.assertTrue(chunk.isUnsaved(), "Palette mutation must dirty its actual world chunk");
                    h.assertTrue(world.getBlockState(naturalFloor).is(Blocks.GRASS_BLOCK)
                                    && world.getBlockState(anchor).is(Blocks.SHORT_GRASS),
                            "No natural blocks may be replaced by the plague");
                    h.assertTrue(world.getBlockState(build).is(Blocks.OAK_PLANKS)
                                    && world.getChunkAt(build).getNoiseBiome(qx + 1, qy, qz).is(Biomes.PLAINS),
                            "Plague must not paint or change a player-made floor");
                    h.assertTrue(world.getBlockState(roof).is(Blocks.OAK_PLANKS)
                                    && world.getChunkAt(roof).getNoiseBiome(qx - 1, qy, qz).is(Biomes.PLAINS),
                            "Plague must not paint the grass beneath a player-built roof");
                    int changed = 0;
                    for (int dx = -4; dx <= 4; dx++) {
                        for (int dz = -4; dz <= 4; dz++) {
                            int bx = QuartPos.toBlock(qx + dx) + 2;
                            int bz = QuartPos.toBlock(qz + dz) + 2;
                            var nearby = world.getChunkSource().getChunkNow(bx >> 4, bz >> 4);
                            if (nearby != null && nearby.getNoiseBiome(qx + dx, qy, qz + dz).is(DreadBiomeSpread.DREADLANDS)) {
                                int rx = bx - anchor.getX();
                                int rz = bz - anchor.getZ();
                                h.assertTrue(rx * rx + rz * rz <= DreadBiomeSpread.RADIUS * DreadBiomeSpread.RADIUS,
                                        "Converted quart center must stay inside the anchor's deterministic radius");
                                changed++;
                            }
                        }
                    }
                    h.assertTrue(changed >= 2 && changed <= DreadBiomeSpread.COLUMNS_PER_EPISODE,
                            "One active infection may change only its small column allotment; got " + changed);
                    h.assertTrue(chunk.getNoiseBiome(qx, qy + 3, qz).is(Biomes.PLAINS),
                            "A surface mutation must preserve the cave/sky section entries");

                    var saved = ChunkSerializer.write(world, chunk);
                    var location = new RegionStorageInfo("plague-fixture", world.dimension(), "chunk");
                    var decoded = ChunkSerializer.read(world, world.getPoiManager(), location, chunk.getPos(), saved);
                    h.assertTrue(decoded.getNoiseBiome(qx, qy, qz).is(DreadBiomeSpread.DREADLANDS),
                            "Chunk serializer/deserializer must persist the actual edited biome palette");
                    var packet = ClientboundChunksBiomesPacket.forChunks(List.of(chunk));
                    try (var buffer = new OwnedBuffer()) {
                        ClientboundChunksBiomesPacket.STREAM_CODEC.encode(buffer.data, packet);
                        var wire = ClientboundChunksBiomesPacket.STREAM_CODEC.decode(buffer.data);
                        var clientShape = new LevelChunk(world, chunk.getPos());
                        var incoming = wire.chunkBiomeData().getFirst().getReadBuffer();
                        try {
                            clientShape.replaceBiomes(incoming);
                        } finally {
                            incoming.release();
                        }
                        h.assertTrue(clientShape.getNoiseBiome(qx, qy, qz).is(DreadBiomeSpread.DREADLANDS),
                                "Client palette replacement must see the real changed biome over the vanilla packet codec");
                    }
                    victim.removeEffect(DreadPlagueContent.effect());
                    h.assertTrue(!victim.hasEffect(DreadPlagueContent.effect()), "Removing the effect stops its active episode");
                    h.succeed();
                });
            });
        });
    }

    @GameTest(template = "port_smoke_empty")
    public static void dreadCreaturesAreImmuneToBothApplicationPaths(GameTestHelper h) {
        var world = h.getLevel();
        var bossType = BuiltInRegistries.ENTITY_TYPE.getOptional(DreadPlagueContent.id("chagaroth")).orElseThrow();
        var boss = bossType.create(world);
        if (!(boss instanceof net.minecraft.world.entity.LivingEntity living)) {
            h.fail("Cha'garoth should be a living entity");
            return;
        }
        h.assertTrue(!DreadPlagueContent.apply(living, 500, 1), "Combat hook must respect our dread immunity tag");
        h.assertTrue(!living.addEffect(new MobEffectInstance(DreadPlagueContent.effect(), 500, 1)),
                "Generic canonical-holder effect application must also respect dread immunity");
        living.discard();
        h.succeed();
    }

    private static final class OwnedBuffer implements AutoCloseable {
        final FriendlyByteBuf data = new FriendlyByteBuf(Unpooled.buffer());
        @Override public void close() { data.release(); }
    }
}
