// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world.lair;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class LairSealBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<LairSealBlock> CODEC = simpleCodec(LairSealBlock::new);
    private static final ResourceLocation DREADLANDS = ResourceLocation.parse("abyssalcraft:dreadlands");
    private static final ResourceLocation CHAGAROTH = ResourceLocation.parse("abyssalcraft:chagaroth");
    private static final int CHAMBER_OFFSET = 10;
    public static final BooleanProperty SPENT = BooleanProperty.create("spent");

    LairSealBlock(Properties settings) {
        super(settings);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(SPENT, false));
    }

    @Override
    public MapCodec<LairSealBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SPENT);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (level.isClientSide)
            return InteractionResult.SUCCESS;
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer)
                || player.isSpectator())
            return InteractionResult.PASS;
        if (!server.dimension().location().equals(DREADLANDS) || !server.mayInteract(player, pos))
            return message(player, "outside");
        if (state.getValue(SPENT))
            return message(player, "spent");
        if (level.getDifficulty() == Difficulty.PEACEFUL)
            return message(player, "peaceful");
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(CHAGAROTH);
        if (type.isEmpty()) return message(player, "missing");
        BlockPos target = pos.relative(state.getValue(FACING), CHAMBER_OFFSET);
        // Keep the fight below the original roof and bounded to the clear central floor.
        if (!server.getWorldBorder().isWithinBounds(target)
                || !server.getBlockState(target.below()).isFaceSturdy(server, target.below(), Direction.UP)
                || !(type.orElseThrow().create(server) instanceof Mob boss))
            return message(player, "blocked");
        boss.moveTo(target.getX() + .5, target.getY(), target.getZ() + .5,
                state.getValue(FACING).getOpposite().toYRot(), 0);
        if (!server.noCollision(boss) || boss.isInWaterOrBubble() || server.containsAnyLiquid(boss.getBoundingBox())) {
            boss.discard();
            return message(player, "blocked");
        }

        // World mutation and entity addition here run on the server thread. Claim the seal
        // before adding the mob so a second interaction cannot produce a duplicate.
        if (!server.setBlock(pos, state.setValue(SPENT, true), Block.UPDATE_ALL)) {
            boss.discard();
            return message(player, "blocked");
        }
        try {
            boss.finalizeSpawn(server, server.getCurrentDifficultyAt(target), MobSpawnType.STRUCTURE, null);
            boss.setPersistenceRequired();
            if (!server.addFreshEntity(boss)) {
                server.setBlock(pos, state, Block.UPDATE_ALL);
                boss.discard();
                return message(player, "blocked");
            }
        } catch (RuntimeException exception) {
            server.setBlock(pos, state, Block.UPDATE_ALL);
            boss.discard();
            throw exception;
        }
        server.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.9F, 0.6F);
        player.displayClientMessage(Component.translatable("message.abyssalcraft.lair_seal.awakened"), true);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult message(Player player, String key) {
        player.displayClientMessage(Component.translatable("message.abyssalcraft.lair_seal." + key), true);
        return InteractionResult.CONSUME;
    }
}
