package me.zombie_striker.qg.guns.parts;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.guns.Gun;

import java.util.Locale;
import java.util.function.Function;
import java.util.function.ObjDoubleConsumer;
import java.util.function.ToDoubleFunction;

/**
 * A number of a gun that {@link GunPart}s can change, by the name used in the item files.
 */
public enum Stat {
    DAMAGE(true, 0, Gun::getDamage, (gun, value) -> gun.setDurabilityDamage((float) value), stats -> stats.damage),
    HEADSHOT(true, 0, Gun::getHeadshotMultiplier, Gun::setHeadshotMultiplier, stats -> stats.headshot),
    RANGE(true, 1, Gun::getMaxDistance, (gun, value) -> gun.setMaxDistance(round(value)), stats -> stats.range),
    RECOIL(false, 0, Gun::getRecoil, Gun::setRecoil, stats -> stats.recoil),
    SWAY(false, 0, Gun::getSway, Gun::setSway, stats -> stats.sway),
    /** The sway while not aiming down the sights. */
    HIP_SWAY(false, 0, Gun::getSwayUnscopedMultiplier, Gun::setSwayUnscopedMultiplier, stats -> stats.hipSway),
    MAGAZINE(true, 1, Gun::getMaxBullets, (gun, value) -> gun.setMaxBullets(round(value)), stats -> stats.magazine),
    RELOAD_TIME(false, 0.05, Gun::getReloadTime, Gun::setReloadingTimeInSeconds, stats -> stats.reloadTime),
    FIRE_RATE(true, 1, Gun::getFireRate, (gun, value) -> gun.setFireRate(Math.min(round(value), 10)), stats -> stats.fireRate),
    SHOT_DELAY(false, 0, Gun::getDelayBetweenShotsInSeconds, Gun::setDelayBetweenShots, stats -> stats.shotDelay),
    PELLETS(true, 1, Gun::getBulletsPerShot, (gun, value) -> gun.setBulletsPerShot(round(value)), stats -> stats.pellets),
    ZOOM(true, 0, Gun::getZoomWhenIronSights, (gun, value) -> gun.setZoomLevel(round(value)), stats -> stats.zoom),
    VOLUME(false, 0, Gun::getVolume, Gun::setVolume, stats -> stats.volume),
    DURABILITY(true, 1, Gun::getDurability, (gun, value) -> gun.setDuribility(round(value)), stats -> stats.durability),
    WEIGHT(false, 0, Gun::getSlownessPower, (gun, value) -> gun.setSlownessPower(round(value)), stats -> stats.weight),
    KNOCKBACK(false, 0, Gun::getKnockbackPower, Gun::setKnockbackPower, stats -> stats.knockback),
    EXPLOSION_RADIUS(true, 0, Gun::getExplosionRadius, Gun::setExplosionRadius, stats -> stats.explosionRadius),
    /** In blocks per second. Guns that hit instantly have none, so percentages don't change them. */
    BULLET_SPEED(true, 0, gun -> gun.getBallistics().getSpeed(),
            (gun, value) -> gun.setBallistics(gun.getBallistics().withSpeed(value)), stats -> stats.bulletSpeed),
    PENETRATION(true, 0, gun -> gun.getBallistics().getPenetration(),
            (gun, value) -> gun.setBallistics(gun.getBallistics().withPenetration(value)), stats -> stats.penetration);

    private final boolean higherIsBetter;
    private final double min;
    private final ToDoubleFunction<Gun> getter;
    private final ObjDoubleConsumer<Gun> setter;
    private final Function<MessagesConfig.Stats, String> displayName;

    Stat(boolean higherIsBetter, double min, ToDoubleFunction<Gun> getter, ObjDoubleConsumer<Gun> setter,
         Function<MessagesConfig.Stats, String> displayName) {
        this.higherIsBetter = higherIsBetter;
        this.min = min;
        this.getter = getter;
        this.setter = setter;
        this.displayName = displayName;
    }

    public double get(Gun gun) {
        return getter.applyAsDouble(gun);
    }

    /**
     * Sets the stat, never below the lowest value a gun can work with.
     */
    public void set(Gun gun, double value) {
        setter.accept(gun, Math.max(min, value));
    }

    public boolean isHigherBetter() {
        return higherIsBetter;
    }

    /**
     * @return The name used in the item files, such as {@code reload-time}.
     */
    public String getKey() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public String getDisplayName() {
        return displayName.apply(QAMain.getMessages().stats);
    }

    /**
     * @return The stat with that name, or null if there is none.
     */
    public static Stat byKey(String key) {
        for (Stat stat : values())
            if (stat.getKey().equalsIgnoreCase(key))
                return stat;
        return null;
    }

    private static int round(double value) {
        return (int) Math.round(value);
    }
}
