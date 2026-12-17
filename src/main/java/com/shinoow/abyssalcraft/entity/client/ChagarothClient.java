package com.shinoow.abyssalcraft.entity.client;

import com.shinoow.abyssalcraft.entity.Chagaroth;
import com.shinoow.abyssalcraft.entity.ChagarothContent;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = ChagarothContent.MOD_ID, value = Dist.CLIENT)
public final class ChagarothClient {
    private static final ResourceLocation SKIN =
            ResourceLocation.fromNamespaceAndPath(ChagarothContent.MOD_ID, "textures/entity/chagaroth.png");
    private static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ChagarothContent.MOD_ID, "chagaroth"), "main");

    @SubscribeEvent
    public static void registerLayer(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYER, ChagarothModel::createLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ChagarothContent.CHAGAROTH.get(), ChagarothRenderer::new);
        event.registerEntityRenderer(ChagarothContent.DREAD_CHARGE.get(), c -> new ThrownItemRenderer<>(c, 1.45F, true));
    }

    private static final class ChagarothRenderer extends MobRenderer<Chagaroth, ChagarothModel> {
        ChagarothRenderer(EntityRendererProvider.Context context) {
            super(context, new ChagarothModel(context.bakeLayer(LAYER)), 1.34F);
        }

        @Override
        public ResourceLocation getTextureLocation(Chagaroth chagaroth) {
            return SKIN;
        }
    }

    private ChagarothClient() {}
}
