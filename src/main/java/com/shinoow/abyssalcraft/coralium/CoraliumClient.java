// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.coralium;

import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = CoraliumContent.MOD_ID, value = Dist.CLIENT)
public final class CoraliumClient {
    private static final ResourceLocation STILL = ResourceLocation.fromNamespaceAndPath(CoraliumContent.MOD_ID, "block/coralium_still");
    private static final ResourceLocation FLOW = ResourceLocation.fromNamespaceAndPath(CoraliumContent.MOD_ID, "block/coralium_flow");

    private CoraliumClient() {}

    @SubscribeEvent
    public static void fluidAppearance(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() { return STILL; }
            @Override
            public ResourceLocation getFlowingTexture() { return FLOW; }
        }, CoraliumContent.TYPE.get());
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(CoraliumContent.SOURCE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(CoraliumContent.FLOWING.get(), RenderType.translucent());
        });
    }
}
