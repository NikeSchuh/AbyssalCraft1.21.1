package com.shinoow.abyssalcraft.ritual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = RitualContent.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class RitualOfferingRenderer implements BlockEntityRenderer<RitualVesselEntity> {
    private final ItemRenderer items;

    private RitualOfferingRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(RitualContent.VESSEL.get(), RitualOfferingRenderer::new);
    }

    @Override
    public void render(RitualVesselEntity vessel, float partialTick, PoseStack pose, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        ItemStack offering = vessel.offering();
        if (offering.isEmpty() || vessel.getLevel() == null) return;
        int offset = Math.floorMod(vessel.getBlockPos().hashCode(), 90);
        double time = Math.floorMod(vessel.getLevel().getGameTime(), 360);
        pose.pushPose();
        pose.translate(.5, 1.17 + .026 * Math.sin((time + partialTick) * Math.PI / 30), .5);
        pose.mulPose(Axis.YP.rotationDegrees((float)(time + partialTick) * 2 + offset));
        pose.scale(.42F, .42F, .42F);
        items.renderStatic(offering, ItemDisplayContext.GROUND, packedLight, packedOverlay,
                pose, buffer, vessel.getLevel(), offset);
        pose.popPose();
    }
}
