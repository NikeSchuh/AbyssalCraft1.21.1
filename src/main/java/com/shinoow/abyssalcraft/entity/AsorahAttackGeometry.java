// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class AsorahAttackGeometry {
    static final double LANCE_PADDING = 0.30;
    static final double RUPTURE_RADIUS = 4.5;
    static final double RUPTURE_HEIGHT = 1.4;

    private AsorahAttackGeometry() {}

    static Vec3 clip(ServerLevel world, Entity caster, Vec3 start, Vec3 end) {
        return world.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster))
                .getLocation();
    }

    static boolean clear(ServerLevel world, Entity caster, Vec3 start, Vec3 end) {
        return clip(world, caster, start, end).distanceToSqr(end) <= 1.0E-6;
    }

    static boolean inLance(Vec3 start, Vec3 end, AABB body) {
        AABB widened = body.inflate(LANCE_PADDING);
        return widened.contains(start) || widened.clip(start, end).isPresent();
    }

    static boolean inRupture(Vec3 center, Vec3 feet) {
        double x = feet.x - center.x;
        double z = feet.z - center.z;
        return x * x + z * z <= RUPTURE_RADIUS * RUPTURE_RADIUS && Math.abs(feet.y - center.y) <= RUPTURE_HEIGHT;
    }

    static Optional<Vec3> floor(ServerLevel world, Entity caster, Vec3 feet) {
        Vec3 start = feet.add(0, 0.65, 0);
        Vec3 end = feet.add(0, -8, 0);
        var hit = world.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (hit.getType() != HitResult.Type.BLOCK || hit.isInside()
                || hit.getDirection() != Direction.UP
                || !world.hasChunkAt(BlockPos.containing(hit.getLocation()))) return Optional.empty();
        return Optional.of(hit.getLocation().add(0, 0.05, 0));
    }
}
