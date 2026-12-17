// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.progression;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = OmotholProgression.MOD_ID, value = Dist.CLIENT)
public final class RemnantClient {
    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(OmotholProgression.REMNANT.get(), Model::new);
    }

    private static final class Model extends MobRenderer<Remnant, HumanoidModel<Remnant>> {
        private static final ResourceLocation SCALED = skin("remnant");
        private static final ResourceLocation SHEARED = skin("remnant_sheared");

        Model(EntityRendererProvider.Context context) {
            super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.48F);
        }

        private static ResourceLocation skin(String name) {
            return ResourceLocation.fromNamespaceAndPath(OmotholProgression.MOD_ID, "textures/entity/" + name + ".png");
        }

        @Override
        public ResourceLocation getTextureLocation(Remnant remnant) {
            return remnant.isSheared() ? SHEARED : SCALED;
        }
    }

    private RemnantClient() {}
}
