// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class PortalAnchorEntity extends BlockEntity {
    private RealmRoute target;
    private BlockPos reciprocal;

    PortalAnchorEntity(BlockPos pos, BlockState state) {
        super(WorldContent.PORTAL_ANCHOR_TYPE.get(), pos, state);
    }

    RealmRoute target() {
        return target;
    }

    BlockPos reciprocal() {
        return reciprocal;
    }

    void bind(RealmRoute realm, BlockPos returnAnchor) {
        target = realm;
        reciprocal = returnAnchor == null ? null : returnAnchor.immutable();
        setChanged();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        target = RealmRoute.byLocation(tag.getString("Destination"));
        reciprocal = target != null && tag.contains("Reciprocal", Tag.TAG_LONG)
                ? BlockPos.of(tag.getLong("Reciprocal")) : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (target != null) tag.putString("Destination", target.location());
        if (reciprocal != null) tag.putLong("Reciprocal", reciprocal.asLong());
    }
}
