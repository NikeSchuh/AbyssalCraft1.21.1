// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity.client;

import com.shinoow.abyssalcraft.entity.Asorah.AttackPose;
import com.shinoow.abyssalcraft.entity.Asorah.Phase;

/** Original layered boss poses; offsets are applied only to the large Asorah wyrm. */
final class AsorahWyrmAnimation {
    record Frame(float bodyPitch, float neckPitch, float neckReach, float headPitch, float jaw,
                 float wing, float wingSweep, float tip, float tail, float flapDamp) {
        Frame scaled(float amount) {
            return new Frame(bodyPitch * amount, neckPitch * amount, neckReach * amount, headPitch * amount,
                    jaw * amount, wing * amount, wingSweep * amount, tip * amount, tail * amount, flapDamp * amount);
        }
    }

    private static final Frame IDLE = new Frame(0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    private static final Frame BREATH_TELL = new Frame(-.12F, -.24F, .75F, .12F, .38F, -.18F, .08F, -.23F, .13F, .64F);
    private static final Frame BREATH_HIT = new Frame(.12F, .21F, -1.5F, -.08F, .89F, .25F, -.12F, .35F, -.19F, .66F);
    private static final Frame LANCE_TELL = new Frame(-.21F, -.41F, 1.8F, .12F, .36F, .39F, .32F, .48F, -.25F, .93F);
    private static final Frame LANCE_HIT = new Frame(.34F, .23F, -2.85F, -.17F, .75F, -.46F, -.40F, -.38F, .30F, .95F);
    private static final Frame RUPTURE_TELL = new Frame(-.39F, .15F, .4F, .11F, .20F, .92F, -.25F, .44F, .46F, .94F);
    private static final Frame RUPTURE_HIT = new Frame(.36F, -.08F, -.25F, .23F, .36F, -1.12F, .49F, -.61F, -.44F, 1F);

    private AsorahWyrmAnimation() {}

    static Frame sample(AttackPose pose) {
        if (pose.phase() == Phase.IDLE) return IDLE;
        boolean tell = pose.phase() == Phase.WINDUP;
        Frame frame = switch (pose.attack()) {
            case BREATH -> tell ? BREATH_TELL : BREATH_HIT;
            case SOUL_LANCE -> tell ? LANCE_TELL : LANCE_HIT;
            case WING_RUPTURE -> tell ? RUPTURE_TELL : RUPTURE_HIT;
            case NONE -> IDLE;
        };
        float t = pose.progress();
        float smooth = t * t * (3 - 2 * t);
        return frame.scaled(switch (pose.phase()) {
            case WINDUP -> smooth;
            case STRIKE -> 1 - 0.18F * smooth; // impact pose is strongest on the damage frame
            case RECOVER -> 0.82F * (1 - smooth);
            case IDLE -> 0;
        });
    }
}
