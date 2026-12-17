// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class GatewayKey extends Item {
    private final int tier;

    GatewayKey(int tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        RealmRoute origin = RealmRoute.byLocation(level.dimension().location().toString());
        RealmRoute target = origin == null ? null : origin.destination(tier);
        if (target == null) {
            if (!level.isClientSide)
                player.displayClientMessage(Component.translatable("message.abyssalcraft.gateway_wrong_realm"), true);
            return InteractionResult.FAIL;
        }

        boolean existingAnchor = level.getBlockState(clicked).is(WorldContent.PORTAL_ANCHOR.get());
        if (!existingAnchor && (context.getClickedFace() != Direction.UP
                || !level.getBlockState(clicked).isFaceSturdy(level, clicked, Direction.UP)))
            return InteractionResult.PASS;
        BlockPos anchor = existingAnchor ? clicked : clicked.above();
        if (level instanceof ServerLevel server) {
            if (!server.mayInteract(player, anchor) || !server.mayInteract(player, anchor.above())
                    || !player.mayUseItemAt(anchor, Direction.UP, context.getItemInHand())
                    || !PortalTravel.openSource(server, anchor, player.getDirection().getAxis(), target, existingAnchor)) {
                player.displayClientMessage(Component.translatable("message.abyssalcraft.gateway_needs_space"), true);
                return InteractionResult.FAIL;
            }
            player.displayClientMessage(Component.translatable("message.abyssalcraft.gateway_open",
                    Component.translatable("dimension." + target.location().replace(':', '.'))), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
