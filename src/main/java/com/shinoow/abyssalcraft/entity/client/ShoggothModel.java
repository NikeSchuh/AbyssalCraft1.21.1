package com.shinoow.abyssalcraft.entity.client;

import com.shinoow.abyssalcraft.entity.LesserShoggoth;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Original replacement geometry: low mantle, displaced lobe and four animated pseudopods. */
final class ShoggothModel extends HierarchicalModel<LesserShoggoth> {
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart mantle;
    private final ModelPart[] lenses = new ModelPart[5];
    private final ModelPart[] tendrils = new ModelPart[4];

    ShoggothModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        mantle = body.getChild("mantle");
        for (int i = 0; i < lenses.length; i++) {
            lenses[i] = mantle.getChild("lens_" + i);
        }
        for (int i = 0; i < tendrils.length; i++) {
            tendrils[i] = body.getChild("tendril_" + i);
        }
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-9, -9, -8, 18, 9, 16),
                PartPose.offset(0, 24, 0));
        PartDefinition mantle = body.addOrReplaceChild("mantle",
                CubeListBuilder.create().texOffs(0, 26).addBox(-7, -9, -7, 14, 9, 13),
                PartPose.offset(0, -8, -1));
        mantle.addOrReplaceChild("rear_lobe",
                CubeListBuilder.create().texOffs(64, 0).addBox(-5, -4, -4, 10, 4, 8),
                PartPose.offsetAndRotation(0, -2, 6, 0.26F, 0, 0));
        float[][] eyes = {{-4.9F, -4.7F, 0.08F}, {-2.7F,-6.5F,-0.12F}, {0,-4.3F,0},
                {2.3F,-6.3F,0.17F}, {5,-3.6F,-0.17F}};
        for (int i = 0; i < eyes.length; i++) {
            mantle.addOrReplaceChild("lens_" + i,
                    CubeListBuilder.create().texOffs(82, 20).addBox(-1, -1, -1, 2, 2, 2),
                    PartPose.offsetAndRotation(eyes[i][0], eyes[i][1], -7, 0, eyes[i][2], 0));
        }
        for (int i = 0; i < 4; i++) {
            float side = i < 2 ? -1 : 1;
            float depth = i % 2 == 0 ? -4 : 4;
            body.addOrReplaceChild("tendril_" + i,
                    CubeListBuilder.create().texOffs(80, 31)
                            .addBox(side < 0 ? -6 : 0, -2, -2, 6, 3, 4),
                    PartPose.offsetAndRotation(side * 7, -2.6F, depth, 0, -side * 0.26F, side * 0.1F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LesserShoggoth mob, float stride, float movement, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float pace = Mth.cos(stride * 0.8F) * movement;
        body.y += 0.45F * Mth.cos(age * 0.18F) + 0.65F * pace;
        mantle.xRot += Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.22F, 0.28F) + 0.10F * pace;
        mantle.yRot += Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.45F, 0.45F);
        for (int i = 0; i < tendrils.length; i++) {
            tendrils[i].yRot += Mth.cos(age * 0.23F + i * 1.8F) * (0.13F + 0.28F * movement);
            tendrils[i].zRot += Mth.sin(stride * 0.8F + i * Mth.PI) * 0.33F * movement;
        }
        for (int i = 0; i < lenses.length; i++) {
            lenses[i].y += Mth.sin(age * 0.13F + i * 0.72F) * 0.18F;
        }
    }
}
