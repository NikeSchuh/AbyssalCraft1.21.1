// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.plague;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

/** Bounded palette-only edits to already loaded, natural, exposed surface cells. */
final class DreadBiomeSpread {
    static final ResourceKey<Biome> DREADLANDS = ResourceKey.create(Registries.BIOME, DreadPlagueContent.id("dreadlands"));
    static final TagKey<Biome> SUSCEPTIBLE = TagKey.create(Registries.BIOME, DreadPlagueContent.id("dread_plague_susceptible"));
    private static final TagKey<Block> NATURAL = TagKey.create(Registries.BLOCK, DreadPlagueContent.id("dread_plague_natural"));
    private static final TagKey<Block> NATURAL_COVER = TagKey.create(Registries.BLOCK,
            DreadPlagueContent.id("dread_plague_natural_cover"));
    private static final ResourceKey<Level> WASTELAND = ResourceKey.create(Registries.DIMENSION,
            DreadPlagueContent.id("abyssal_wasteland"));

    static final int PULSE_TICKS = 60;
    static final int RADIUS = 10;
    static final int COLUMNS_PER_EPISODE = 8;
    private static final int COLUMNS_PER_PULSE = 2;
    private static final int LEVEL_COLUMNS_PER_TICK = 8;
    private static final int LEVEL_SURVEYS_PER_TICK = 40;
    private static final int HEIGHT_TOLERANCE = 3;
    private static final String EPISODE = "abyssalcraft.dread_plague_spread";
    private static final List<Offset> OFFSETS = offsets();
    // Only the owning server thread mutates this map and its counters.
    private static final WeakHashMap<ServerLevel, TickBudget> BUDGETS = new WeakHashMap<>();

    private record Offset(int x, int z) {
        int distanceSquared() { return x * x + z * z; }
    }

    private static final class TickBudget {
        long tick = Long.MIN_VALUE;
        int columns;
        int surveys;
    }

    private DreadBiomeSpread() {}

    static void clearEpisode(LivingEntity victim) {
        victim.getPersistentData().remove(EPISODE);
    }

    static int pulse(ServerLevel world, LivingEntity victim) {
        if (world != victim.level() || !world.getServer().isSameThread()
                || !world.getGameRules().getBoolean(DreadPlagueContent.BIOME_SPREAD)
                || !(world.dimension().equals(Level.OVERWORLD) || world.dimension().equals(WASTELAND))) return 0;
        var active = victim.getEffect(DreadPlagueContent.effect());
        if (active == null || active.getAmplifier() < 1) return 0;
        var budget = BUDGETS.computeIfAbsent(world, ignored -> new TickBudget());
        if (budget.tick != world.getGameTime()) {
            budget.tick = world.getGameTime();
            budget.columns = 0;
            budget.surveys = 0;
        }
        if (budget.columns >= LEVEL_COLUMNS_PER_TICK || budget.surveys >= LEVEL_SURVEYS_PER_TICK) return 0;

        var victimPos = victim.blockPosition();
        var persisted = victim.getPersistentData();
        CompoundTag episode;
        BlockPos anchor;
        if (persisted.contains(EPISODE, Tag.TAG_COMPOUND)) {
            episode = persisted.getCompound(EPISODE);
            if (!episode.getString("Dimension").equals(world.dimension().location().toString())) return 0;
            anchor = BlockPos.of(episode.getLong("Anchor"));
        } else {
            var current = cachedChunk(world, victimPos.getX(), victimPos.getZ());
            if (current == null || current.hasAnyStructureReferences()) return 0;
            int floor = naturalGroundY(current, new BlockPos.MutableBlockPos(), victimPos.getX(), victimPos.getZ(), victimPos.getY());
            if (floor == Integer.MIN_VALUE) return 0;
            anchor = victimPos;
            episode = new CompoundTag();
            episode.putString("Dimension", world.dimension().location().toString());
            episode.putLong("Anchor", anchor.asLong());
            persisted.put(EPISODE, episode);
        }
        if (!near(anchor, victimPos.getX(), victimPos.getZ())
                || Math.abs(victimPos.getY() - anchor.getY()) > HEIGHT_TOLERANCE) return 0;

        var biomes = world.registryAccess().registryOrThrow(Registries.BIOME);
        var replacement = biomes.getHolder(DREADLANDS).orElse(null);
        if (replacement == null) return 0;
        int count = Math.max(0, episode.getInt("Columns"));
        int cap = Math.min(COLUMNS_PER_PULSE, Math.min(COLUMNS_PER_EPISODE - count, LEVEL_COLUMNS_PER_TICK - budget.columns));
        int changed = 0;
        Set<ChunkAccess> updates = new LinkedHashSet<>();
        for (var offset : OFFSETS) {
            if (changed >= cap || budget.surveys >= LEVEL_SURVEYS_PER_TICK) break;
            int qx = QuartPos.fromBlock(anchor.getX()) + offset.x;
            int qz = QuartPos.fromBlock(anchor.getZ()) + offset.z;
            int x = QuartPos.toBlock(qx);
            int z = QuartPos.toBlock(qz);
            if (!near(anchor, x + 2, z + 2) || !world.getWorldBorder().isWithinBounds(new BlockPos(x + 2, anchor.getY(), z + 2))) continue;
            budget.surveys++;
            var chunk = cachedChunk(world, x, z);
            if (chunk == null || chunk.hasAnyStructureReferences()) continue;
            int surface = exposedSurface(chunk, x, z, anchor.getY());
            if (surface == Integer.MIN_VALUE) continue;

            int floorQuart = QuartPos.fromBlock(surface);
            int feetQuart = QuartPos.fromBlock(surface + 1);
            boolean lower = replaceCell(world, chunk, qx, floorQuart, qz, replacement);
            boolean upper = feetQuart != floorQuart && replaceCell(world, chunk, qx, feetQuart, qz, replacement);
            if (lower || upper) {
                chunk.setUnsaved(true);
                changed++;
                updates.add(chunk);
            }
        }
        if (changed > 0) {
            budget.columns += changed;
            episode.putInt("Columns", count + changed);
            world.getChunkSource().chunkMap.resendBiomesForChunks(new ArrayList<>(updates));
        }
        return changed;
    }

    private static int exposedSurface(LevelChunk chunk, int x, int z, int anchorY) {
        var position = new BlockPos.MutableBlockPos();
        int max = Integer.MIN_VALUE;
        int min = Integer.MAX_VALUE;
        for (int dx = 0; dx < 4; dx++) {
            for (int dz = 0; dz < 4; dz++) {
                int px = x + dx;
                int pz = z + dz;
                int floorY = naturalGroundY(chunk, position, px, pz, anchorY);
                if (floorY == Integer.MIN_VALUE) return Integer.MIN_VALUE;
                min = Math.min(min, floorY);
                max = Math.max(max, floorY);
            }
        }
        return max - min <= HEIGHT_TOLERANCE ? max : Integer.MIN_VALUE;
    }

    private static int naturalGroundY(LevelChunk chunk, BlockPos.MutableBlockPos position, int x, int z, int anchorY) {
        int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        position.set(x, y, z);
        // Ignore small surface plants, not roofs, trees, water or other obstacles.
        for (int smallPlants = 0; smallPlants < 2 && chunk.getBlockState(position).is(NATURAL_COVER); smallPlants++) {
            position.setY(--y);
        }
        var state = chunk.getBlockState(position);
        return Math.abs(y + 1 - anchorY) <= HEIGHT_TOLERANCE && state.is(NATURAL)
                && !state.hasBlockEntity() && state.getFluidState().isEmpty() ? y : Integer.MIN_VALUE;
    }

    private static boolean replaceCell(ServerLevel world, LevelChunk chunk, int x, int y, int z, Holder<Biome> replacement) {
        int blockY = QuartPos.toBlock(y);
        if (world.isOutsideBuildHeight(blockY)) return false;
        var previous = chunk.getNoiseBiome(x, y, z);
        if (previous.is(DREADLANDS) || !previous.is(SUSCEPTIBLE)) return false;
        var section = chunk.getSection(chunk.getSectionIndex(blockY));
        var old = section.getBiomes();
        // Vanilla re-packs only this section; every other cell comes from the previous palette.
        section.fillBiomesFromNoise((bx, by, bz, sampler) -> bx == x && by == y && bz == z
                        ? replacement : old.get(bx & 3, by & 3, bz & 3),
                world.getChunkSource().randomState().sampler(),
                QuartPos.fromBlock(chunk.getPos().getMinBlockX()), QuartPos.fromSection(SectionPos.blockToSectionCoord(blockY)),
                QuartPos.fromBlock(chunk.getPos().getMinBlockZ()));
        return true;
    }

    private static boolean near(BlockPos anchor, int x, int z) {
        long dx = (long) x - anchor.getX();
        long dz = (long) z - anchor.getZ();
        return dx * dx + dz * dz <= RADIUS * RADIUS;
    }

    private static LevelChunk cachedChunk(ServerLevel level, int x, int z) {
        return level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
    }

    private static List<Offset> offsets() {
        List<Offset> result = new ArrayList<>();
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) result.add(new Offset(x, z));
        }
        result.sort(Comparator.comparingInt(Offset::distanceSquared).thenComparingInt(Offset::x).thenComparingInt(Offset::z));
        return List.copyOf(result);
    }
}
