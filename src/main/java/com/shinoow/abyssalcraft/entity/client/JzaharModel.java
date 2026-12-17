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
        Jzahar.AnimationFrame frame = mob.animationFrame(Mth.clamp(age - mob.tickCount, 0F, 1F));
        Motion motion = motion(frame);
        staffArm.xRot += motion.staffPitch;
        staffArm.zRot += motion.staffRoll;
        bookArm.xRot += motion.bookPitch;
        bookArm.zRot += motion.bookRoll;
        head.xRot += motion.headPitch;
        torso.xRot += motion.torsoPitch;
        torso.yRot += motion.torsoYaw;
        torso.y += motion.crouch;
        book.yRot += motion.bookTwist;
        gem.yRot += motion.gemTwist;

        float wave = .035F + movement * .09F + motion.flutter;
        for (int i = 0; i < tendrils.length; i++) {
            float flutter = Mth.sin(age * .19F + 1.6F * i) * wave;
            tendrils[i].xRot += flutter;
            floorTips[i].xRot -= flutter * 1.9F;
        }
        for (int i = 0; i < faceTendrils.length; i++) {
            faceTendrils[i].xRot += Mth.sin(age * .2F + i * 1.14F) * .074F;
        }
    }

    /** Local bone offsets sampled from the authoritative stage clock, including for late trackers. */
    private static Motion motion(Jzahar.AnimationFrame frame) {
        Clips clips = switch (frame.pose()) {
            case VOLLEY -> VOLLEY;
            case SHOUT -> SHOUT;
            case QUAKE -> QUAKE;
            case IMPLOSION -> IMPLOSION;
            case SINGULARITY -> SINGULARITY;
            case RIFT_LANES -> RIFT_LANES;
            case HALO -> HALO;
            case IDLE -> IDLE;
        };
        float t = frame.progress();
        return switch (frame.stage()) {
            case IDLE -> NEUTRAL;
            case WINDUP -> Motion.mix(NEUTRAL, clips.coiled, smooth(t));
            case STRIKE -> Motion.mix(clips.impact, clips.followThrough, smooth(t));
            case RECOVER -> Motion.mix(clips.followThrough, NEUTRAL, smooth(t));
        };
    }

    private static float smooth(float t) { return t * t * (3F - 2F * t); }

    private record Clips(Motion coiled, Motion impact, Motion followThrough) {}

    private record Motion(float staffPitch, float staffRoll, float bookPitch, float bookRoll,
                          float headPitch, float torsoPitch, float torsoYaw, float crouch,
                          float bookTwist, float gemTwist, float flutter) {
        private static Motion mix(Motion a, Motion b, float t) {
            return new Motion(
                    Mth.lerp(t, a.staffPitch, b.staffPitch), Mth.lerp(t, a.staffRoll, b.staffRoll),
                    Mth.lerp(t, a.bookPitch, b.bookPitch), Mth.lerp(t, a.bookRoll, b.bookRoll),
                    Mth.lerp(t, a.headPitch, b.headPitch), Mth.lerp(t, a.torsoPitch, b.torsoPitch),
                    Mth.lerp(t, a.torsoYaw, b.torsoYaw), Mth.lerp(t, a.crouch, b.crouch),
                    Mth.lerp(t, a.bookTwist, b.bookTwist), Mth.lerp(t, a.gemTwist, b.gemTwist),
                    Mth.lerp(t, a.flutter, b.flutter));
        }
    }

    private static final Motion NEUTRAL = new Motion(0,0,0,0,0,0,0,0,0,0,0);
    private static final Clips IDLE = new Clips(NEUTRAL, NEUTRAL, NEUTRAL);
    private static final Clips VOLLEY = new Clips(
            new Motion(-.82f,-.13f,-.2f,.15f,-.32f,-.12f,.25f,-.6f,.0f,1.1f,.02f),
            new Motion(-1.48f,-.06f,-.12f,.04f,.05f,.24f,-.07f,.6f,.0f,2.4f,.12f),
            new Motion(-.38f,-.12f,-.24f,.06f,.13f,.19f,.03f,.4f,.0f,3.0f,.035f));
    private static final Clips SHOUT = new Clips(
            new Motion(-.36f,-.39f,-.45f,.45f,-.49f,-.24f,.02f,-1.0f,.06f,.5f,.06f),
            new Motion(-.75f,-.79f,-.6f,.72f,.24f,.38f,0f,1.3f,-.05f,1.2f,.26f),
            new Motion(-.14f,-.36f,-.2f,.33f,.13f,.18f,0f,.65f,.0f,1.7f,.06f));
    private static final Clips QUAKE = new Clips(
            new Motion(-2.01f,-.33f,-.33f,.27f,-.26f,-.25f,.2f,-1.4f,.0f,.5f,.04f),
            new Motion(-.58f,-.25f,-.16f,.14f,.37f,.55f,-.14f,3.1f,.0f,1.5f,.24f),
            new Motion(-.3f,-.14f,-.28f,.12f,.22f,.28f,-.06f,1.9f,.0f,1.6f,.08f));
    private static final Clips IMPLOSION = new Clips(
            new Motion(-.38f,-.2f,-1.28f,.2f,.29f,-.11f,-.09f,-.2f,.61f,.65f,.03f),
            new Motion(-.16f,-.46f,-1.76f,.82f,-.19f,.15f,.23f,.65f,-.55f,1.8f,.17f),
            new Motion(-.13f,-.17f,-.72f,.16f,.2f,.19f,.09f,.95f,-.22f,2f,.055f));
    private static final Clips SINGULARITY = new Clips(
            new Motion(-1.62f,-.62f,-1.42f,.6f,-.24f,-.19f,0f,-1.7f,.42f,2.0f,.16f),
            new Motion(-1.53f,.3f,-1.67f,-.23f,.09f,.28f,0f,.3f,-.46f,4.0f,.25f),
            new Motion(-.4f,-.45f,-.45f,.38f,.17f,.36f,0f,2.3f,-.19f,5.4f,.14f));
    private static final Clips RIFT_LANES = new Clips(
            new Motion(-.96f,-.79f,-.91f,.27f,.10f,-.1f,-.43f,-.45f,.37f,1.7f,.07f),
            new Motion(-1.25f,.24f,-1.35f,.83f,.08f,.25f,.54f,.85f,-.60f,3.2f,.23f),
            new Motion(-.52f,.01f,-.76f,.41f,.12f,.18f,.21f,1.2f,-.21f,3.4f,.08f));
    private static final Clips HALO = new Clips(
            new Motion(-1.83f,-.61f,-.64f,.59f,-.18f,-.31f,-.18f,-1.6f,.25f,2.2f,.11f),
            new Motion(-.89f,-1.09f,-.56f,.98f,.15f,.28f,.29f,1.2f,-.44f,4.1f,.29f),
            new Motion(-.44f,-.76f,-.28f,.69f,.04f,.19f,.06f,1.45f,-.16f,5.7f,.16f));
}
