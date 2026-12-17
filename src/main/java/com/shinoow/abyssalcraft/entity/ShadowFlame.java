// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

final class ShadowFlame {
    private static final DustParticleOptions WARNING = new DustParticleOptions(new Vector3f(.73F, .15F, .92F), .75F);

    private ShadowFlame() {}

    static Vec3 aim(LivingEntity attacker, LivingEntity target) {
        Vec3 direction = target.position().add(0, target.getBbHeight() * .56, 0).subtract(attacker.getEyePosition());
        return direction.lengthSqr() < 1E-5 ? attacker.getLookAngle() : direction.normalize();
    }

    static void tell(ServerLevel level, Vec3 origin, Vec3 direction, double range) {
        for (int step = 1; step <= (int) range; step++) {
            Vec3 place = origin.add(direction.scale(step));
            level.sendParticles(WARNING, place.x, place.y, place.z, 1, .07, .07, .07, 0);
        }
    }

    static void burst(ServerLevel level, LivingEntity owner, Vec3 start, Vec3 direction,
                      double range, float damage, int effectTicks) {
        Vec3 end = start.add(direction.scale(range));
        var trace = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        double visibleRange = trace.getType() == HitResult.Type.MISS ? range : start.distanceTo(trace.getLocation());
        for (double step = .65; step < visibleRange; step += .65) {
            Vec3 place = start.add(direction.scale(step));
            double width = .12 + step * .055;
            level.sendParticles(ParticleTypes.SMOKE, place.x, place.y, place.z, 4, width, width, width, .015);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, place.x, place.y, place.z, 2, width, width, width, .008);
        }
        owner.playSound(SoundEvents.GHAST_SHOOT, .55F, .66F);
        for (Player p : level.getEntitiesOfClass(Player.class, owner.getBoundingBox().inflate(range + 2.0),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator())) {
            Vec3 point = p.position().add(0, p.getBbHeight() * .56, 0);
            if (!inside(point, start, direction, visibleRange)) continue;
            var occlusion = level.clip(new ClipContext(start, point, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
            if (occlusion.getType() == HitResult.Type.MISS && p.hurt(level.damageSources().mobAttack(owner), damage)) {
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, effectTicks), owner);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, effectTicks, 1), owner);
            }
        }
    }

    static boolean inside(Vec3 point, Vec3 start, Vec3 direction, double length) {
        Vec3 delta = point.subtract(start);
        double along = delta.dot(direction);
        if (along < .2 || along > length) return false;
        double width = .48 + along * .135;
        return delta.subtract(direction.scale(along)).lengthSqr() <= width * width;
    }
}
