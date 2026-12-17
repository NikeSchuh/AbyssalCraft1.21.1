package com.shinoow.abyssalcraft.entity.client;

import com.shinoow.abyssalcraft.entity.Chagaroth;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** New geometry and texture layout authored for the 1.21.1 port. */
final class ChagarothModel extends HierarchicalModel<Chagaroth> {
    private final ModelPart core;
    private final ModelPart trunk;
    private final ModelPart[] heads = new ModelPart[3];
    private final ModelPart[] jaws = new ModelPart[3];
    private final ModelPart[] feelers = new ModelPart[4];

    ChagarothModel(ModelPart root) {
        core = root;
        ModelPart anchor = root.getChild("anchor");
        trunk = anchor.getChild("trunk");
        for (int i = 0; i < heads.length; ++i) {
            heads[i] = trunk.getChild("head_" + i);
            jaws[i] = heads[i].getChild("jaw");
        }
        for (int i = 0; i < feelers.length; ++i) {
            feelers[i] = anchor.getChild("feel_" + i);
        }
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition base = mesh.getRoot().addOrReplaceChild("anchor",
                CubeListBuilder.create().texOffs(0, 0).addBox(-15, -7, -13, 30, 7, 26),
                PartPose.offset(0, 24, 0));
        PartDefinition heart = base.addOrReplaceChild("trunk",
                CubeListBuilder.create().texOffs(0, 37).addBox(-11, -42, -8, 22, 43, 16)
                        .texOffs(80, 38).addBox(-8, -31, -10, 16, 22, 3)
                        .texOffs(138, 0).addBox(-12, -43, -7, 24, 11, 13)
                        .texOffs(122, 34).addBox(-2, -34, -12, 4, 17, 3),
                PartPose.offset(0, -6, 0));
        float[][] placements = {{-13,-40,-1}, {0,-49,-4}, {13,-40,-1}};
        for (int i = 0; i < placements.length; ++i) {
            float[] p = placements[i];
            boolean center = i == 1;
            float w = center ? 14 : 10;
            float h = center ? 11 : 9;
            float depth = center ? 12 : 10;
            int u = center ? 0 : 55;
            PartDefinition head = heart.addOrReplaceChild("head_" + i,
                    CubeListBuilder.create().texOffs(u, 100).addBox(-w / 2, -h + 1, -depth + 3, w, h, depth),
                    PartPose.offsetAndRotation(p[0], p[1], p[2], 0, (i - 1) * 0.25F, (i - 1) * -0.07F));
            head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(105, 100)
                            .addBox(-w / 2 + 1, 0, -7, w - 2, 3, 8),
                    PartPose.offset(0, 1.0F, -2.0F));
            for (int j : new int[]{-1, 1}) {
                head.addOrReplaceChild(j < 0 ? "eye_left" : "eye_right",
                        CubeListBuilder.create().texOffs(155, 101).addBox(-1.0F, -1.0F, -1.0F, 2, 2, 1),
                        PartPose.offset(j * w * 0.24F, -h * 0.42F, -depth + 3));
                head.addOrReplaceChild(j < 0 ? "horn_left" : "horn_right",
                        CubeListBuilder.create().texOffs(165, 100).addBox(-1.3F, -4.7F, -1.3F, 2.6F, 6, 2.6F),
                        PartPose.offsetAndRotation(j * w * 0.39F, -h + 2.4F, 0.5F, -0.31F, 0, j * 0.42F));
            }
        }
        for (int i = 0; i < 4; ++i) {
            float a = i * (Mth.HALF_PI) + 0.47F;
            PartDefinition feeler = base.addOrReplaceChild("feel_" + i,
                    CubeListBuilder.create().texOffs(141, 63).addBox(-2, -3, -13, 4, 4, 14),
                    PartPose.offsetAndRotation(Mth.sin(a) * 9, -4.0F, Mth.cos(a) * 8, 0.08F, a, 0));
            feeler.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(185, 63)
                            .addBox(-1.35F, -2, -6, 2.7F, 2.7F, 7),
                    PartPose.offsetAndRotation(0, -1.9F, -12.0F, -0.18F, 0.14F * (i % 2 == 0 ? 1 : -1), 0));
        }
        return LayerDefinition.create(mesh, 224, 128);
    }

    @Override
    public ModelPart root() {
        return core;
    }

    @Override
    public void setupAnim(Chagaroth mob, float stride, float movement, float age, float yaw, float pitch) {
        core.getAllParts().forEach(ModelPart::resetPose);
        int pose = mob.animationPose();
        trunk.xRot += 0.029F * Mth.cos(age * 0.1F);
        if (pose == 1) trunk.xRot -= 0.08F;    // projectile wind-up: heads arch and open
        if (pose == 2) trunk.xRot -= 0.23F;    // close-range slam: lift the trunk
        if (pose == 3) trunk.y += 0.7F;       // ground eruption: gather into the roots
        if (pose == 4) trunk.xRot += 0.18F;    // recovery: expose the core
        for (int i = 0; i < heads.length; ++i) {
            float wave = Mth.sin(age * 0.15F + i * 1.38F);
            heads[i].xRot += Mth.clamp(pitch * Mth.DEG_TO_RAD * 0.36F, -0.24F, 0.24F) + wave * 0.06F;
            heads[i].yRot += Mth.clamp(yaw * Mth.DEG_TO_RAD * 0.46F, -0.31F, 0.31F);
            jaws[i].xRot += pose == 1 ? 0.53F + wave * 0.05F : 0.025F + wave * 0.04F;
        }
        for (int i = 0; i < feelers.length; ++i) {
            feelers[i].xRot += Mth.sin(age * 0.23F + i * 1.5F) * (pose == 3 ? 0.32F : 0.10F);
        }
    }
}
