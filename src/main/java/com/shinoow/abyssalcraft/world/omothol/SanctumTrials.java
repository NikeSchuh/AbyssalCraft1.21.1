// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world.omothol;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/** Dimension-owned state, retained across chunk unloads and server restarts. */
final class SanctumTrials extends SavedData {
    static final String BOSS_ALTAR_TAG = "abyssalcraft.jzahar_altar";
    private static final String FILE = "abyssalcraft_omothol_trials";
    private static final Factory<SanctumTrials> FACTORY =
            new Factory<>(SanctumTrials::new, SanctumTrials::load, null);

    private enum Phase { ACTIVE, CONQUERED }
    private record Trial(UUID boss, Phase phase) {}
    private final Map<Long, Trial> records = new HashMap<>();

    static SanctumTrials forLevel(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    boolean active(BlockPos pos) {
        Trial trial = records.get(pos.asLong());
        return trial != null && trial.phase == Phase.ACTIVE;
    }

    boolean conquered(BlockPos pos) {
        Trial trial = records.get(pos.asLong());
        return trial != null && trial.phase == Phase.CONQUERED;
    }

    void markActive(BlockPos pos, UUID boss) {
        records.put(pos.asLong(), new Trial(boss, Phase.ACTIVE));
        setDirty();
    }

    void finish(long pos, UUID expectedBoss, Entity.RemovalReason reason) {
        Trial current = records.get(pos);
        if (current == null || current.phase != Phase.ACTIVE || !expectedBoss.equals(current.boss)) return;
        if (reason == Entity.RemovalReason.KILLED) {
            records.put(pos, new Trial(expectedBoss, Phase.CONQUERED));
            setDirty();
        } else if (reason == Entity.RemovalReason.DISCARDED) {
            // Peaceful mode and explicit discard are safe terminal failures;
            // ordinary unload is not: the saved entity could return later.
            records.remove(pos);
            setDirty();
        }
    }

    static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().location().equals(OmotholContent.OMOTHOL))
            return;
        Entity entity = event.getEntity();
        Entity.RemovalReason reason = entity.getRemovalReason();
        if (reason != Entity.RemovalReason.KILLED && reason != Entity.RemovalReason.DISCARDED) return;
        if (!BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(OmotholContent.JZAHAR)) return;
        CompoundTag summon = entity.getPersistentData();
        if (summon.contains(BOSS_ALTAR_TAG, Tag.TAG_LONG)) {
            forLevel(level).finish(summon.getLong(BOSS_ALTAR_TAG), entity.getUUID(), reason);
        }
    }

    private static SanctumTrials load(CompoundTag tag, HolderLookup.Provider lookups) {
        SanctumTrials data = new SanctumTrials();
        for (Tag entry : tag.getList("Trials", Tag.TAG_COMPOUND)) {
            if (entry instanceof CompoundTag row && row.hasUUID("Boss") && row.contains("Altar", Tag.TAG_LONG)) {
                data.records.put(row.getLong("Altar"), new Trial(row.getUUID("Boss"),
                        row.getBoolean("Conquered") ? Phase.CONQUERED : Phase.ACTIVE));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookups) {
        ListTag states = new ListTag();
        records.forEach((altar, trial) -> {
            CompoundTag row = new CompoundTag();
            row.putLong("Altar", altar);
            row.putUUID("Boss", trial.boss);
            row.putBoolean("Conquered", trial.phase == Phase.CONQUERED);
            states.add(row);
        });
        tag.put("Trials", states);
        return tag;
    }
}
