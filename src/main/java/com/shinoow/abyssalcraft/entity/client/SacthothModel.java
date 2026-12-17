// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity.client;

import com.shinoow.abyssalcraft.entity.Sacthoth;
import com.shinoow.abyssalcraft.entity.SacthothAttack.Frame;
import com.shinoow.abyssalcraft.entity.SacthothAttack.Move;
import com.shinoow.abyssalcraft.entity.SacthothAttack.Phase;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/** Original keyframe poses on the existing humanoid UVs; legacy textures still fit. */
final class SacthothModel extends HumanoidModel<Sacthoth> {
    SacthothModel(ModelPart root) {
        super(root);
    }

    @Override
    public void setupAnim(Sacthoth entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch) {
        head.resetPose();
        hat.resetPose();
        rightArm.resetPose();
        leftArm.resetPose();
        body.resetPose();
        rightLeg.resetPose();
        leftLeg.resetPose();
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        Frame frame = entity.attackFrame();
        if (frame.phase() == Phase.READY || !entity.isAlive()) return;

        float partial = Math.clamp(ageInTicks - entity.tickCount, 0.0F, 1.0F);
        float progress = frame.progress(partial);
        float amount = switch (frame.phase()) {
            case WINDUP -> smooth(progress);
            case STRIKE -> 1.0F;
            case RECOVER -> 1.0F - smooth(progress);
            default -> 0.0F;
        };
        boolean wind = frame.phase() == Phase.WINDUP;
        boolean strike = frame.phase() == Phase.STRIKE;
        float pulse = strike ? (float) Math.sin((frame.tick() + partial) * .68F) : 0.0F;
        switch (frame.move()) {
            case BREATH -> {
                tilt(body, amount, wind ? -.17F : .36F, 0, 0);
                tilt(rightArm, amount, wind ? -.88F : -.48F + pulse * .07F, -.2F, .74F);
                tilt(leftArm, amount, wind ? -.88F : -.48F + pulse * .07F, .2F, -.74F);
                head.xRot = Mth.lerp(amount, head.xRot, head.xRot + (wind ? -.32F : .20F + pulse * .05F));
            }
            case SWEEP -> {
                tilt(body, amount, wind ? -.05F : .24F, wind ? -.48F : .52F, wind ? .14F : -.17F);
                tilt(rightArm, amount, wind ? -1.54F : -.93F, wind ? -.68F : .83F, wind ? .63F : -.27F);
                tilt(leftArm, amount, wind ? -.34F : -.5F, .09F, wind ? -.54F : -.36F);
                tilt(rightLeg, amount, wind ? .19F : -.20F, 0, .14F);
                tilt(leftLeg, amount, wind ? -.13F : .14F, 0, -.14F);
            }
            case RIFT -> {
                tilt(body, amount, wind ? -.22F : .49F, 0, 0);
                tilt(rightArm, amount, wind ? -2.63F : -.68F + pulse * .08F, -.24F, .38F);
                tilt(leftArm, amount, wind ? -2.63F : -.68F + pulse * .08F, .24F, -.38F);
                head.xRot = Mth.lerp(amount, head.xRot, wind ? -.22F : .57F);
                tilt(rightLeg, amount, wind ? -.07F : -.24F, 0, .11F);
                tilt(leftLeg, amount, wind ? -.07F : -.24F, 0, -.11F);
            }
            default -> throw new IllegalStateException("Non-idle pose requires a move");
        }
        // Prevent the generic walk from continuing during stationary attacks.
        if (frame.move() == Move.BREATH) {
            tilt(rightLeg, amount, .08F, 0, .10F);
            tilt(leftLeg, amount, .08F, 0, -.10F);
        }
        hat.copyFrom(head);
    }

    private static void tilt(ModelPart part, float amount, float x, float y, float z) {
        part.xRot = Mth.lerp(amount, part.xRot, x);
        part.yRot = Mth.lerp(amount, part.yRot, y);
        part.zRot = Mth.lerp(amount, part.zRot, z);
    }

    private static float smooth(float t) {
        return t * t * (3.0F - 2.0F * t);
    }
}
