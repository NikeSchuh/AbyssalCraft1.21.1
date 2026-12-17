// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.entity;

import net.minecraft.world.phys.Vec3;

/** Shared boss clip timing and the exact warning/hit geometry. */
public final class SacthothAttack {
    static final double SWEEP_RADIUS = 5.25;
    static final double SWEEP_HALF_ANGLE = Math.toRadians(66);
    static final double RIFT_RADIUS = 1.65;
    static final double RIFT_SPACING = 3.8;
    static final double FLAME_RANGE = 10.0;

    private SacthothAttack() {}

    public enum Move {
        NONE(0, 0, 0, 0),
        BREATH(FLAME_RANGE, 26, 36, 24),
        SWEEP(SWEEP_RADIUS, 31, 7, 29),
        RIFT(15.0, 38, 10, 34);

        private final double range;
        private final int windup;
        private final int strike;
        private final int recover;

        Move(double range, int windup, int strike, int recover) {
            this.range = range;
            this.windup = windup;
            this.strike = strike;
            this.recover = recover;
        }

        public int duration(Phase phase) {
            return switch (phase) {
                case READY -> 1;
                case WINDUP -> windup;
                case STRIKE -> strike;
                case RECOVER -> recover;
            };
        }
    }

    public enum Phase { READY, WINDUP, STRIKE, RECOVER }

    public record Frame(Move move, Phase phase, int tick) {
        public static final Frame READY = new Frame(Move.NONE, Phase.READY, 0);

        static Frame start(Move move) {
            if (move == Move.NONE) throw new IllegalArgumentException("Expected an attack");
            return new Frame(move, Phase.WINDUP, 0);
        }

        Frame next() {
            if (phase == Phase.READY) return READY;
            if (tick + 1 < move.duration(phase)) return new Frame(move, phase, tick + 1);
            return switch (phase) {
                case WINDUP -> new Frame(move, Phase.STRIKE, 0);
                case STRIKE -> new Frame(move, Phase.RECOVER, 0);
                default -> READY;
            };
        }

        boolean impacts() {
            return phase == Phase.STRIKE && (move == Move.BREATH ? tick % 9 == 0 : tick == 0);
        }

        int encode() { return move.ordinal() << 8 | phase.ordinal() << 6 | tick; }

        static Frame decode(int value) {
            return new Frame(Move.values()[value >>> 8], Phase.values()[(value >>> 6) & 3], value & 63);
        }

        public float progress(float partial) {
            return Math.clamp((tick + partial) / Math.max(1, move.duration(phase) - 1), 0.0F, 1.0F);
        }
    }

    static Move chooseNext(Move after, double distanceSquared) {
        Move[] cycle = {Move.BREATH, Move.SWEEP, Move.RIFT};
        int previous = after.ordinal() - 1;
        for (int step = 1; step <= cycle.length; step++) {
            Move move = cycle[(previous + step) % cycle.length];
            if (distanceSquared <= move.range * move.range) return move;
        }
        return Move.NONE;
    }

    static Vec3 flatDirection(Vec3 from, Vec3 toward, Vec3 fallback) {
        Vec3 delta = toward.subtract(from).multiply(1, 0, 1);
        return (delta.horizontalDistanceSqr() > 1E-5 ? delta : fallback.multiply(1, 0, 1)).normalize();
    }

    /** At the outer arc, sample theta from -SWEEP_HALF_ANGLE to +SWEEP_HALF_ANGLE. */
    static Vec3 sweepEdge(Vec3 from, Vec3 direction, double theta, double radius) {
        return from.add(direction.yRot((float) theta).scale(radius));
    }

    static boolean insideSweep(Vec3 feet, Vec3 origin, Vec3 direction) {
        if (Math.abs(feet.y - origin.y) > 1.55) return false;
        Vec3 delta = feet.subtract(origin).multiply(1, 0, 1);
        double range = delta.horizontalDistanceSqr();
        return range <= SWEEP_RADIUS * SWEEP_RADIUS
                && (range <= .15 * .15 || delta.dot(direction) >= Math.sqrt(range) * Math.cos(SWEEP_HALF_ANGLE));
    }

    static boolean insideRift(Vec3 feet, Vec3 origin) {
        return feet.y - origin.y >= -.35 && feet.y - origin.y <= 1.35
                && feet.subtract(origin).horizontalDistanceSqr() <= RIFT_RADIUS * RIFT_RADIUS;
    }
}
