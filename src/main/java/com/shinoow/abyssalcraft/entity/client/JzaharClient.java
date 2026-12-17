// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity.client;

import com.shinoow.abyssalcraft.entity.Jzahar;
import com.shinoow.abyssalcraft.entity.JzaharContent;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = JzaharContent.MOD_ID, value = Dist.CLIENT)
public final class JzaharClient {
    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(JzaharContent.MOD_ID, path);
    }
    private static final ResourceLocation SKIN = id("textures/entity/jzahar.png");
    private static final ResourceLocation GLOW = id("textures/entity/jzahar_glow.png");
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(id("jzahar"), "main");

    @SubscribeEvent public static void registerLayer(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, JzaharModel::createLayer);
    }

    @SubscribeEvent public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(JzaharContent.JZAHAR.get(), Renderer::new);
        event.registerEntityRenderer(JzaharContent.GATEKEEPER_BOLT.get(), context -> new ThrownItemRenderer<>(context, 1.25F, true));
    }

    private static final class Renderer extends MobRenderer<Jzahar, JzaharModel> {
        Renderer(EntityRendererProvider.Context context) {
            super(context, new JzaharModel(context.bakeLayer(LAYER)), .86F);
            addLayer(new EyesLayer<>(this) {
                @Override public RenderType renderType() { return RenderType.eyes(GLOW); }
            });
        }

        @Override public ResourceLocation getTextureLocation(Jzahar entity) { return SKIN; }
    }

    private JzaharClient() {}
}
