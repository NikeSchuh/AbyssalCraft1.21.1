// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.shinoow.abyssalcraft.entity.DarkRealmContent;
import com.shinoow.abyssalcraft.entity.Sacthoth;
import com.shinoow.abyssalcraft.entity.SacthothAttack;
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
        event.registerEntityRenderer(DarkRealmContent.SACTHOTH.get(), SacthothRenderer::new);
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

    private static final class SacthothRenderer extends HumanoidMobRenderer<Sacthoth, SacthothModel> {
        private SacthothRenderer(EntityRendererProvider.Context context) {
            super(context, new SacthothModel(context.bakeLayer(ModelLayers.ZOMBIE)), .64F);
            addLayer(new EyesLayer<>(this) {
                @Override
                public RenderType renderType() {
                    return RenderType.eyes(texture("shadowboss_eyes"));
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(Sacthoth mob) {
            return texture("shadowboss");
        }

        @Override
        protected void scale(Sacthoth mob, PoseStack stack, float tick) {
            var frame = mob.attackFrame();
            float inhale = 1.0F;
            if (frame.move() == SacthothAttack.Move.BREATH) {
                if (frame.phase() == SacthothAttack.Phase.WINDUP) inhale += frame.progress(tick) * .07F;
                if (frame.phase() == SacthothAttack.Phase.STRIKE) inhale += .04F + .025F * (float) Math.sin((frame.tick() + tick) * .68);
            }
            stack.scale(1.65F * inhale, 1.95F, 1.65F * inhale);
        }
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
            stack.scale(width, height, width);
        }
    }
}
