// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.ritual;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = TransmutatorContent.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class TransmutatorScreen extends AbstractContainerScreen<TransmutatorMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");
    private static final ResourceLocation FLAME =
            ResourceLocation.withDefaultNamespace("container/furnace/lit_progress");
    private static final ResourceLocation ARROW =
            ResourceLocation.withDefaultNamespace("container/furnace/burn_progress");

    TransmutatorScreen(TransmutatorMenu menu, Inventory items, Component title) {
        super(menu, items, title);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(TransmutatorContent.MENU.get(), TransmutatorScreen::new);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.burn() > 0 && menu.duration() > 0) {
            int amount = Math.clamp((int)Math.ceil(menu.burn() * 14.0 / menu.duration()), 1, 14);
            graphics.blitSprite(FLAME, 14, 14, 0, 14 - amount,
                    leftPos + 56, topPos + 36 + 14 - amount, 14, amount);
        }
        if (menu.progress() > 0) {
            int amount = Math.clamp((int)Math.ceil(menu.progress() * 24.0 / Transmutations.CYCLE), 1, 24);
            graphics.blitSprite(ARROW, 24, 16, 0, 0, leftPos + 79, topPos + 34, amount, 16);
        }
    }
}
