// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity.client;

import com.shinoow.abyssalcraft.entity.Jzahar;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Original 1.21.1 model. The robe, face tendrils, book and staff are independent animated parts. */
final class JzaharModel extends HierarchicalModel<Jzahar> {
    private final ModelPart core;
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart staffArm;
    private final ModelPart bookArm;
    private final ModelPart gem;
    private final ModelPart book;
    private final ModelPart[] tendrils = new ModelPart[6];
    private final ModelPart[] floorTips = new ModelPart[6];
    private final ModelPart[] faceTendrils = new ModelPart[3];

    JzaharModel(ModelPart root) {
        this.core = root;
        ModelPart anchor = root.getChild("anchor");
        torso = anchor.getChild("torso");
        head = torso.getChild("head");
        staffArm = torso.getChild("staff_arm");
        bookArm = torso.getChild("book_arm");
        gem = staffArm.getChild("staff").getChild("gem");
        book = bookArm.getChild("book");
        for (int i = 0; i < tendrils.length; i++) {
            tendrils[i] = anchor.getChild("hem_" + i);
            floorTips[i] = tendrils[i].getChild("tip");
        }
        for (int i = 0; i < faceTendrils.length; i++) faceTendrils[i] = head.getChild("face_tendril_" + i);
    }

    static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot().addOrReplaceChild("anchor", CubeListBuilder.create(), PartPose.offset(0, 24, 0));
        PartDefinition torso = root.addOrReplaceChild("torso",
                CubeListBuilder.create().texOffs(0, 0).addBox(-9, -17, -5, 18, 30, 10)
                        .texOffs(0, 47).addBox(-11, 6, -7, 22, 33, 14)
                        .texOffs(64, 0).addBox(-14, -17.5F, -6.5F, 28, 8, 13)
                        .texOffs(190, 100).addBox(-3, -8, -7, 6, 8, 1),
                PartPose.offset(0, -56, 1));

        PartDefinition head = torso.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 97).addBox(-6.5F, -14, -6, 13, 17, 12)
                        .texOffs(137, 32).addBox(-8.5F, -17, -7.5F, 17, 6, 15)
                        .texOffs(192, 0).addBox(-5, -12, -6.9F, 10, 13, 2),
                PartPose.offset(0, -17.0F, 0.1F));
        for (int i = -1; i <= 1; i += 2) {
            head.addOrReplaceChild("eye_" + i, CubeListBuilder.create().texOffs(224, 0)
                    .addBox(-1, -1, -.5F, 2, 2, 1), PartPose.offset(i * 2.9F, -7, -7.2F));
            head.addOrReplaceChild("crest_" + i, CubeListBuilder.create().texOffs(217, 36)
                    .addBox(-1.5F, -8, -2, 3, 9, 4), PartPose.offsetAndRotation(i * 7.5F, -12, -.3F, .08F, 0, i * .3F));
        }
        for (int i = 0; i < 3; i++) {
            int side = i - 1;
            PartDefinition tip = head.addOrReplaceChild("face_tendril_" + i, CubeListBuilder.create()
                            .texOffs(117, 86).addBox(-.9F, 0, -1, 1.8F, 7, 2),
                    PartPose.offsetAndRotation(side * 3.2F, -1, -7.4F, .12F, 0, side * .24F));
            tip.addOrReplaceChild("bend", CubeListBuilder.create().texOffs(119, 96)
                    .addBox(-.75F, -.6F, -.8F, 1.5F, 3.5F, 1.6F),
                    PartPose.offsetAndRotation(0, 6.2F, 0, -.38F, 0, side * .18F));
        }

        PartDefinition staffArm = arm(torso, "staff_arm", 1);
        PartDefinition bookArm = arm(torso, "book_arm", -1);
        PartDefinition staff = staffArm.addOrReplaceChild("staff",
                CubeListBuilder.create().texOffs(162, 63).addBox(-1.5F, -36, -1.5F, 3, 49, 3)
                        .texOffs(181, 70).addBox(-6.5F, -41, -1.5F, 3, 12, 3)
                        .texOffs(181, 70).addBox(3.5F, -41, -1.5F, 3, 12, 3)
                        .texOffs(199, 70).addBox(-4, -43, -1.5F, 8, 3, 3),
                PartPose.offsetAndRotation(0, 27, -4.5F, -.08F, 0, .13F));
        staff.addOrReplaceChild("gem", CubeListBuilder.create().texOffs(226, 50)
                .addBox(-2.5F, -2.5F, -2.5F, 5, 5, 5), PartPose.offsetAndRotation(0, -36.4F, 0, .35F, .2F, .74F));
        bookArm.addOrReplaceChild("book", CubeListBuilder.create().texOffs(226, 74)
                .addBox(-5.5F, -8, -1.5F, 11, 13, 3), PartPose.offsetAndRotation(0, 26, -5, -.18F, -.15F, .26F));

        // Six splayed strands preserve the silhouette without reusing the old topology or atlas.
        for (int i = 0; i < 6; i++) {
            float theta = (float) (i * Math.PI / 3);
            PartDefinition strand = root.addOrReplaceChild("hem_" + i,
                    CubeListBuilder.create().texOffs(75, 85).addBox(-2.5F, -1, -2.5F, 5, 16, 5),
                    PartPose.offsetAndRotation(8 * Mth.sin(theta), -20.6F, 6 * Mth.cos(theta), 0.46F, theta, 0));
            strand.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(98, 83)
                    .addBox(-1.75F, -.8F, -1.75F, 3.5F, 10, 3.5F),
                    PartPose.offsetAndRotation(0, 14.6F, 0, .58F, 0, 0));
        }
        return LayerDefinition.create(mesh, 256, 128);
    }

    private static PartDefinition arm(PartDefinition torso, String name, int side) {
        return torso.addOrReplaceChild(name, CubeListBuilder.create()
                        .texOffs(78, 43).addBox(-2.5F, -.5F, -3, 5, 29, 6)
                        .texOffs(102, 43).addBox(-3.5F, 20, -3.5F, 7, 8, 7),
                PartPose.offsetAndRotation(side * 13, -12, 0, -.11F, 0, side * -.13F));
    }

    @Override public ModelPart root() { return core; }

    @Override public void setupAnim(Jzahar mob, float stride, float movement, float age, float yaw, float pitch) {
        core.getAllParts().forEach(ModelPart::resetPose);
        float oscillation = Mth.sin(age * .13F);
        torso.y += oscillation * .37F;
        head.yRot += Mth.clamp(yaw * Mth.DEG_TO_RAD * .34F, -.45F, .45F);
        head.xRot += Mth.clamp(pitch * Mth.DEG_TO_RAD * .24F, -.28F, .28F);
        staffArm.xRot += Mth.cos(stride * .63F) * movement * .08F + oscillation * .027F;
        bookArm.xRot -= Mth.cos(stride * .63F) * movement * .16F;
        gem.yRot += age * .069F;
        float wave = .035F + movement * .09F;
        switch (mob.animationPose()) {
            case VOLLEY -> { staffArm.xRot -= .8F; head.xRot -= .08F; }
            case SHOUT -> { staffArm.zRot -= .25F; bookArm.zRot += .34F; head.xRot -= .26F; torso.xRot += .13F; }
            case QUAKE -> { staffArm.xRot -= 1.19F; torso.xRot -= .2F; }
            case IMPLOSION -> { bookArm.xRot -= .93F; book.yRot += .24F; head.xRot += .13F; }
            case SINGULARITY -> { staffArm.xRot -= .81F; bookArm.xRot -= 1.12F; wave += .11F; }
            case RECOVER -> { torso.xRot += .23F; staffArm.xRot += .19F; head.xRot += .08F; }
            default -> {}
        }
        for (int i = 0; i < tendrils.length; i++) {
            float flutter = Mth.sin(age * .19F + 1.6F * i) * wave;
            tendrils[i].xRot += flutter;
            floorTips[i].xRot -= flutter * 1.9F;
        }
        for (int i = 0; i < faceTendrils.length; i++) {
            faceTendrils[i].xRot += Mth.sin(age * .2F + i * 1.14F) * .074F;
        }
    }
}
