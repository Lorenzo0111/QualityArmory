package me.zombie_striker.qg.config.items;

import me.zombie_striker.qg.config.system.Config;
import me.zombie_striker.qg.config.system.Section;
import me.zombie_striker.qg.guns.ballistics.Ballistics;

/**
 * The {@code ballistics} section of guns and ammo. Null values are taken from the ammo of the gun, and then from
 * the defaults.
 */
@Section
public class BallisticsDefinition {
    /** Blocks per second, or 0 to hit instantly. */
    @Config
    public Double speed;
    /** Blocks per second squared. */
    @Config
    public Double gravity;
    /** Part of the speed lost every second, from 0 to 1. */
    @Config
    public Double drag;
    /** How much a bullet goes through: 3 for a block of planks, 6 for stone. */
    @Config
    public Double penetration;
    /** From 0 to 1. */
    @Config
    public Double ricochetChance;
    /** Whether a bullet with a speed leaves a trail. Trails also have to be enabled in the config. */
    @Config
    public Boolean tracer;

    public Falloff falloff = new Falloff();

    @Section
    public static class Falloff {
        /** Blocks before the damage starts to drop. */
        @Config
        public Double start;
        /** Blocks after which it no longer drops, or 0 for the same damage at any distance. */
        @Config
        public Double end;
        /** Part of the damage left at the end, from 0 to 1. */
        @Config
        public Double damage;
    }

    /**
     * @return These ballistics, with what is missing taken from others.
     */
    public Ballistics over(Ballistics other) {
        return new Ballistics(
                Math.max(0, or(speed, other.getSpeed())),
                or(gravity, other.getGravity()),
                clamp(or(drag, other.getDrag())),
                Math.max(0, or(falloff.start, other.getFalloffStart())),
                Math.max(0, or(falloff.end, other.getFalloffEnd())),
                clamp(or(falloff.damage, other.getFalloffDamage())),
                Math.max(0, or(penetration, other.getPenetration())),
                clamp(or(ricochetChance, other.getRicochetChance())),
                or(tracer, other.isTracer()));
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    private static <T> T or(T value, T other) {
        return value != null ? value : other;
    }
}
