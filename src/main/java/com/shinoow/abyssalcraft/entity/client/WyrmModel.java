// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity.client;

import com.shinoow.abyssalcraft.entity.Asorah;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Phantom;

/** Original replacement wyrm model, with jointed wings, neck, jaw and two-piece tail. */
final class WyrmModel extends HierarchicalModel<Phantom> {
    private final ModelPart root, spine, neck, head, jaw, left, right, leftTip, rightTip, tail, tailTip;

    WyrmModel(ModelPart root) {
        this.root = root;
        spine = root.getChild("spine");
        neck = spine.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        left = spine.getChild("left_wing");
        right = spine.getChild("right_wing");
        leftTip = left.getChild("wing_tip");
        rightTip = right.getChild("wing_tip");
        tail = spine.getChild("tail");
        tailTip = tail.getChild("tail_tip");
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition spine = mesh.getRoot().addOrReplaceChild("spine",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -3, -7, 8, 6, 14),
                PartPose.offset(0, 14, 0));
        PartDefinition neck = spine.addOrReplaceChild("neck",
                CubeListBuilder.create().texOffs(46, 0).addBox(-2, -2, -5, 4, 4, 7),
                PartPose.offsetAndRotation(0, -1, -6, -0.13F, 0, 0));
        PartDefinition head = neck.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 23).addBox(-3, -3, -5, 6, 5, 6)
                        .texOffs(26, 23).addBox(-2, -1.5F, -8, 4, 3, 4),
                PartPose.offset(0, -1, -4));
        head.addOrReplaceChild("jaw",
                CubeListBuilder.create().texOffs(24, 34).addBox(-2, 0, -4, 4, 1, 4),
                PartPose.offset(0, 1.5F, -4));
        for (int s : new int[]{-1, 1}) {
            head.addOrReplaceChild(s < 0 ? "left_horn" : "right_horn",
                    CubeListBuilder.create().texOffs(42, 23).addBox(-0.5F, -3, -0.5F, 1, 4, 1)
                            .texOffs(49, 23).addBox(s < 0 ? -0.85F : -0.15F, 0.6F, -2.6F, 1, 1, 2),
                    PartPose.offsetAndRotation(s * 2.4F, -2.65F, -2.4F, -0.5F, 0, s * 0.24F));
            boolean lhs = s < 0;
            PartDefinition wing = spine.addOrReplaceChild(lhs ? "left_wing" : "right_wing",
                    CubeListBuilder.create().texOffs(0, 42).mirror(lhs).addBox(lhs ? -11 : 0, -0.45F, -3, 11, 1, 9)
                            .texOffs(46, 34).mirror(lhs).addBox(lhs ? -12 : 0, -0.85F, -3.4F, 12, 1.4F, 1.3F),
                    PartPose.offsetAndRotation(s * 3.65F, -1.4F, 0, 0, -s * 0.28F, 0));
            wing.addOrReplaceChild("wing_tip",
                    CubeListBuilder.create().texOffs(42, 44).mirror(lhs).addBox(lhs ? -8 : 0, -0.28F, -2.2F, 8, 0.65F, 6.4F)
                            .texOffs(70, 42).mirror(lhs).addBox(lhs ? -8 : 0, -0.54F, -2.6F, 8, 0.8F, 1.1F),
                    PartPose.offsetAndRotation(s * 10, 0.05F, -0.75F, 0, -s * 0.28F, s * 0.22F));
        }
        PartDefinition tail = spine.addOrReplaceChild("tail",
                CubeListBuilder.create().texOffs(72, 0).addBox(-1.5F, -1.2F, 0, 3, 2.5F, 9),
                PartPose.offset(0, 0, 6.25F));
        tail.addOrReplaceChild("tail_tip",
                CubeListBuilder.create().texOffs(99, 0).addBox(-1, -1, 0, 2, 2, 8),
                PartPose.offsetAndRotation(0, 0, 8, 0.1F, 0, 0));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(Phantom entity, float stride, float movement, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float flap = Mth.cos(age * 0.31F);
        spine.y += Mth.cos(age * 0.31F + 0.6F) * 0.68F;
        spine.xRot += Mth.clamp(entity.getXRot() * Mth.DEG_TO_RAD * 0.58F, -0.55F, 0.55F);
        head.xRot += Mth.clamp(pitch * Mth.DEG_TO_RAD * 0.28F, -0.24F, 0.24F);
        head.yRot += Mth.clamp(yaw * Mth.DEG_TO_RAD * 0.32F, -0.22F, 0.22F);
        jaw.xRot += 0.08F + 0.06F * Mth.cos(age * 0.27F);
        left.zRot += -0.43F * flap;
        right.zRot += 0.43F * flap;
        leftTip.zRot += -0.30F * Mth.cos(age * 0.31F - 0.5F);
        rightTip.zRot += 0.30F * Mth.cos(age * 0.31F - 0.5F);
        tail.yRot += Mth.sin(age * 0.16F) * 0.22F;
        tailTip.yRot += Mth.sin(age * 0.16F - 0.55F) * 0.31F;
        if (entity instanceof Asorah asorah) {
            applyBossPose(asorah, age, flap);
        }
    }

    private void applyBossPose(Asorah boss, float age, float flap) {
        var pose = boss.attackPose(Mth.clamp(age - boss.tickCount, 0F, 1F));
        if (pose.phase() == Asorah.Phase.IDLE) return;
        var frame = AsorahWyrmAnimation.sample(pose);
        spine.y -= Mth.cos(age * 0.31F + 0.6F) * 0.68F * frame.flapDamp();
        spine.xRot += frame.bodyPitch();
        neck.xRot += frame.neckPitch();
        neck.z += frame.neckReach();
        head.xRot += frame.headPitch();
        jaw.xRot += frame.jaw();
        float wingFlap = .43F * flap * frame.flapDamp();
        float tipFlap = .30F * Mth.cos(age * .31F - .5F) * frame.flapDamp();
        left.zRot += frame.wing() + wingFlap;
        right.zRot -= frame.wing() + wingFlap;
        left.yRot += frame.wingSweep();
        right.yRot -= frame.wingSweep();
        leftTip.zRot += frame.tip() + tipFlap;
        rightTip.zRot -= frame.tip() + tipFlap;
        tail.xRot += frame.tail();
        tailTip.xRot += frame.tail() * .66F;
    }
}
