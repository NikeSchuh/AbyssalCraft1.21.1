// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.shinoow.abyssalcraft.entity.DarkRealmContent;
import com.shinoow.abyssalcraft.entity.Sacthoth;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Modern vanilla rig and original shadow-family skins; no original mod artwork. */
@EventBusSubscriber(modid = DarkRealmContent.MOD_ID, value = Dist.CLIENT)
public final class DarkRealmClient {
    private DarkRealmClient() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(DarkRealmContent.SACTHOTH.get(),
                context -> new ShadowRenderer<>(context, "shadowboss", 1.65F, 1.95F));
        event.registerEntityRenderer(DarkRealmContent.SHADOW_MONSTER.get(),
                context -> new ShadowRenderer<>(context, "shadowmonster", 1.02F, 1.02F));
        event.registerEntityRenderer(DarkRealmContent.SHADOW_BEAST.get(),
                context -> new ShadowRenderer<>(context, "shadowbeast", 1.47F, 1.44F));
        event.registerEntityRenderer(DarkRealmContent.SHADOW_GHOUL.get(),
                context -> new ShadowRenderer<>(context, "shadowghoul", .97F, 1.02F));
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(DarkRealmContent.MOD_ID, "textures/entity/" + name + ".png");
    }

    private static final class ShadowRenderer<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
        private final ResourceLocation texture;
        private final float width;
        private final float height;

        private ShadowRenderer(EntityRendererProvider.Context context, String name, float width, float height) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), .39F * width);
            texture = texture(name);
            this.width = width;
            this.height = height;
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return RenderType.eyes(texture(name + "_eyes"));
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(T mob) {
            return texture;
        }

        @Override
        protected void scale(T mob, PoseStack stack, float tick) {
            float inhale = mob instanceof Sacthoth boss && boss.isBreathing()
                    ? 1.04F + .025F * (float) Math.sin((mob.tickCount + tick) * .68) : 1.0F;
            stack.scale(width * inhale, height, width * inhale);
        }
    }
}
