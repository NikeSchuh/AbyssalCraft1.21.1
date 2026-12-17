package com.shinoow.abyssalcraft.ritual;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class NecronomiconItem extends Item {
    private final int tier;

    NecronomiconItem(Properties props, int tier) {
        super(props);
        this.tier = tier;
    }

    int tier() { return tier; }
    int capacity() { return RitualRules.capacity(tier); }

    int energy(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(RitualContent.POTENTIAL_ENERGY.get(), 0), 0, capacity());
    }

    int addEnergy(ItemStack stack, int requested) {
        int now = energy(stack);
        int added = RitualRules.energyToAdd(tier, now, requested);
        if (added > 0) stack.set(RitualContent.POTENTIAL_ENERGY.get(), now + added);
        return added;
    }

    void spend(ItemStack stack, int cost) {
        if (cost < 0 || energy(stack) < cost) throw new IllegalArgumentException("Invalid ritual energy cost");
        stack.set(RitualContent.POTENTIAL_ENERGY.get(), energy(stack) - cost);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("abyssalcraft.ritual.guide.title", tier + 1,
                    energy(stack), capacity()).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), false);
            if (tier >= 1) {
                player.displayClientMessage(Component.translatable("abyssalcraft.ritual.guide.sacthoth"), false);
            }
            player.displayClientMessage(Component.translatable("abyssalcraft.ritual.guide.circle"), false);
            player.displayClientMessage(Component.translatable("abyssalcraft.ritual.guide.pedestal"), false);
            player.displayClientMessage(Component.translatable("abyssalcraft.ritual.guide." + tier), false);
            if (tier >= 3) {
                player.displayClientMessage(Component.translatable("abyssalcraft.ritual.guide.endgame"), false);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        var stone = RitualStone.from(level.getBlockState(pos));
        if (stone.isEmpty()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) RitualCircle.form(server, pos, stone.get(), player, this);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("abyssalcraft.ritual.tooltip.pe", energy(stack), capacity())
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("abyssalcraft.ritual.tooltip.guide")
                .withStyle(ChatFormatting.GRAY));
    }
}
