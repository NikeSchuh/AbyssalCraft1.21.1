// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world.omothol;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

public final class SanctumAltarBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<SanctumAltarBlock> CODEC = simpleCodec(SanctumAltarBlock::new);
    public static final int SANCTUM_OFFSET = 12;

    SanctumAltarBlock(Properties settings) {
        super(settings);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected MapCodec<SanctumAltarBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (player.isSpectator() || !server.mayInteract(player, pos)) return InteractionResult.PASS;
        if (!server.dimension().location().equals(OmotholContent.OMOTHOL)) return message(player, "outside");

        SpawnResult result = awaken(server, pos, state.getValue(FACING));
        if (result == SpawnResult.AWAKENED) {
            server.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 0.62F);
        }
        return message(player, result.translation);
    }

    enum SpawnResult {
        AWAKENED("awakened"), ACTIVE("active"), CONQUERED("conquered"), PEACEFUL("peaceful"),
        MISSING("missing"), BLOCKED("blocked");
        final String translation;
        SpawnResult(String translation) { this.translation = translation; }
    }

    static SpawnResult awaken(ServerLevel level, BlockPos altar, Direction facing) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) return SpawnResult.PEACEFUL;
        SanctumTrials trials = SanctumTrials.forLevel(level);
        if (trials.active(altar)) return SpawnResult.ACTIVE;
        if (trials.conquered(altar)) return SpawnResult.CONQUERED;
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(OmotholContent.JZAHAR);
        if (type.isEmpty()) return SpawnResult.MISSING;
        BlockPos target = altar.relative(facing, SANCTUM_OFFSET);
        if (!level.hasChunkAt(target) || !level.getWorldBorder().isWithinBounds(target)
                || !level.getBlockState(target.below()).isFaceSturdy(level, target.below(), Direction.UP)) {
            return SpawnResult.BLOCKED;
        }

        if (!(type.orElseThrow().create(level) instanceof Mob boss)) return SpawnResult.MISSING;
        boss.moveTo(target.getX() + .5, target.getY(), target.getZ() + .5, facing.getOpposite().toYRot(), 0);
        if (!level.noCollision(boss) || level.containsAnyLiquid(boss.getBoundingBox())
                || !level.getEntities(boss, boss.getBoundingBox(), Entity::isAlive).isEmpty()) {
            boss.discard();
            return SpawnResult.BLOCKED;
        }

        // Claim only after publication succeeds. This code runs synchronously
        // on the server thread, so another click cannot interleave.
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(target), MobSpawnType.STRUCTURE, null);
        boss.setPersistenceRequired();
        boss.getPersistentData().putLong(SanctumTrials.BOSS_ALTAR_TAG, altar.asLong());
        if (!level.addFreshEntity(boss)) {
            boss.discard();
            return SpawnResult.BLOCKED;
        }
        trials.markActive(altar, boss.getUUID());
        return SpawnResult.AWAKENED;
    }

    private static InteractionResult message(Player player, String suffix) {
        player.displayClientMessage(Component.translatable("message.abyssalcraft.sanctum_altar." + suffix), true);
        return InteractionResult.CONSUME;
    }
}
