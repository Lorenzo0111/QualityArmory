package me.zombie_striker.qg.guns.ballistics;

import me.zombie_striker.qg.guns.utils.WeaponType;

/**
 * How the bullets of a gun fly. Can't be changed: the {@code with} methods return another one.
 */
public final class Ballistics {
    /** Bullets that hit everything in a straight line at once, with the same damage at any distance. */
    public static final Ballistics INSTANT = new Ballistics(0, 0, 0, 0, 0, 1, 0, 0, true);

    private final double speed;
    private final double gravity;
    private final double drag;
    private final double falloffStart;
    private final double falloffEnd;
    private final double falloffDamage;
    private final double penetration;
    private final double ricochetChance;
    private final boolean tracer;

    /**
     * @param speed          blocks per second, or 0 to hit instantly.
     * @param gravity        blocks per second squared. Only for bullets with a speed.
     * @param drag           part of the speed lost every second, from 0 to 1. Only for bullets with a speed.
     * @param falloffStart   blocks a bullet goes before it starts losing damage.
     * @param falloffEnd     blocks after which it no longer loses damage, or 0 to never lose any.
     * @param falloffDamage  part of the damage left after {@code falloffEnd}, from 0 to 1.
     * @param penetration    how much a bullet can go through, as the blast resistance of a full block: 3 for planks, 6 for stone.
     * @param ricochetChance chance to bounce when hitting a hard block at a shallow angle, from 0 to 1.
     * @param tracer         whether the bullet leaves a trail. Only for bullets with a speed, and if trails are enabled.
     */
    public Ballistics(double speed, double gravity, double drag, double falloffStart, double falloffEnd,
                      double falloffDamage, double penetration, double ricochetChance, boolean tracer) {
        this.speed = speed;
        this.gravity = gravity;
        this.drag = drag;
        this.falloffStart = falloffStart;
        this.falloffEnd = falloffEnd;
        this.falloffDamage = falloffDamage;
        this.penetration = penetration;
        this.ricochetChance = ricochetChance;
        this.tracer = tracer;
    }

    /**
     * @return Realistic ballistics for a kind of weapon.
     */
    public static Ballistics preset(WeaponType type) {
        if (type == null) return INSTANT;
        switch (type) {
            case PISTOL:
                return new Ballistics(220, 12, 0.3, 15, 60, 0.5, 1.5, 0.25, true);
            case SMG:
                return new Ballistics(240, 12, 0.3, 20, 70, 0.5, 1.5, 0.25, true);
            case SHOTGUN:
                return new Ballistics(200, 14, 0.5, 8, 35, 0.25, 1, 0.15, true);
            case RIFLE:
                return new Ballistics(400, 11, 0.2, 45, 150, 0.6, 4, 0.3, true);
            case BIG_GUN:
                return new Ballistics(420, 11, 0.2, 60, 180, 0.6, 6, 0.3, true);
            case SNIPER:
                return new Ballistics(500, 10, 0.1, 120, 300, 0.75, 9, 0.2, true);
            default:
                return INSTANT;
        }
    }

    /**
     * @return Whether bullets can simply hit what is in front of them, without following their path.
     */
    public boolean isPlain() {
        return speed <= 0 && falloffEnd <= 0 && penetration <= 0 && ricochetChance <= 0;
    }

    /**
     * @return Whether bullets take time to reach their target.
     */
    public boolean hasTravelTime() {
        return speed > 0;
    }

    /**
     * @return The part of the damage left after a distance, from 0 to 1.
     */
    public double getDamageAt(double distance) {
        if (falloffEnd <= 0 || distance <= falloffStart) return 1;
        if (distance >= falloffEnd) return falloffDamage;
        return 1 - (1 - falloffDamage) * (distance - falloffStart) / (falloffEnd - falloffStart);
    }

    public double getSpeed() {
        return speed;
    }

    public double getGravity() {
        return gravity;
    }

    public double getDrag() {
        return drag;
    }

    public double getFalloffStart() {
        return falloffStart;
    }

    public double getFalloffEnd() {
        return falloffEnd;
    }

    public double getFalloffDamage() {
        return falloffDamage;
    }

    public double getPenetration() {
        return penetration;
    }

    public double getRicochetChance() {
        return ricochetChance;
    }

    public boolean isTracer() {
        return tracer;
    }

    public Ballistics withSpeed(double speed) {
        return new Ballistics(speed, gravity, drag, falloffStart, falloffEnd, falloffDamage, penetration, ricochetChance, tracer);
    }

    public Ballistics withPenetration(double penetration) {
        return new Ballistics(speed, gravity, drag, falloffStart, falloffEnd, falloffDamage, penetration, ricochetChance, tracer);
    }
}
