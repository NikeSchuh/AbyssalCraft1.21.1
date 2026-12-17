package com.shinoow.abyssalcraft.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.shinoow.abyssalcraft.entity.LesserShoggoth;
import com.shinoow.abyssalcraft.entity.MobContent;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Kept separate from registration to avoid resolving client classes on a dedicated server. */
@EventBusSubscriber(modid = MobContent.MOD_ID, value = Dist.CLIENT)
public final class MobClient {
    static final ModelLayerLocation SHOGGOTH_LAYER = new ModelLayerLocation(id("lessershoggoth"), "main");
    static final ModelLayerLocation WYRM_LAYER = new ModelLayerLocation(id("spectral_wyrm"), "main");

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SHOGGOTH_LAYER, ShoggothModel::createLayer);
        event.registerLayerDefinition(WYRM_LAYER, WyrmModel::createLayer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MobContent.ABYSSAL_ZOMBIE.get(),
                context -> new CoraliumUndeadRenderer(context, "abyssalzombie"));
        event.registerEntityRenderer(MobContent.DEPTHS_GHOUL.get(),
                context -> new CoraliumUndeadRenderer(context, "depthsghoul"));
        event.registerEntityRenderer(MobContent.SHADOW_CREATURE.get(),
                context -> new CoraliumUndeadRenderer(context, "shadowcreature"));
        event.registerEntityRenderer(MobContent.LESSER_SHOGGOTH.get(), ShoggothRenderer::new);
        event.registerEntityRenderer(MobContent.DRAGON_MINION.get(), context -> new WyrmRenderer(context, false));
        event.registerEntityRenderer(MobContent.ASORAH.get(), context -> new WyrmRenderer(context, true));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MobContent.MOD_ID, path);
    }

    private static ResourceLocation skin(String path) {
        return id("textures/entity/" + path + ".png");
    }

    private static final class CoraliumUndeadRenderer extends ZombieRenderer {
        private final ResourceLocation texture;

        CoraliumUndeadRenderer(EntityRendererProvider.Context context, String skinName) {
            super(context);
            texture = skin(skinName);
        }

        @Override
        public ResourceLocation getTextureLocation(Zombie entity) {
            return texture;
        }
    }

    private static final class ShoggothRenderer extends MobRenderer<LesserShoggoth, ShoggothModel> {
        ShoggothRenderer(EntityRendererProvider.Context context) {
            super(context, new ShoggothModel(context.bakeLayer(SHOGGOTH_LAYER)), 0.6F);
        }

        @Override
        public ResourceLocation getTextureLocation(LesserShoggoth entity) {
            return skin("lessershoggoth");
        }
    }

    private static final class WyrmRenderer extends MobRenderer<Phantom, WyrmModel> {
        private final boolean boss;

        WyrmRenderer(EntityRendererProvider.Context context, boolean boss) {
            super(context, new WyrmModel(context.bakeLayer(WYRM_LAYER)), boss ? 1.65F : 0.45F);
            this.boss = boss;
        }

        @Override
        protected void scale(Phantom entity, PoseStack stack, float partialTick) {
            float factor = boss ? 2.45F : 0.85F;
            stack.scale(factor, factor, factor);
        }

        @Override
        public ResourceLocation getTextureLocation(Phantom entity) {
            return skin(boss ? "asorah" : "dragonminion");
        }
    }

    private MobClient() {}
}
