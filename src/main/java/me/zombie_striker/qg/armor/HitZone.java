package me.zombie_striker.qg.armor;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.config.MainConfig;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

/**
 * The part of a player that a bullet hit.
 */
public enum HitZone {
    /** Uses the headshot multiplier of the gun instead of one from the config. */
    HEAD(config -> 1),
    CHEST(config -> config.chest),
    ARMS(config -> config.arms),
    LEGS(config -> config.legs),
    FEET(config -> config.feet);

    /** Heights of a standing player without the head. */
    private static final double BODY_HEIGHT = 1.45;
    private static final double SNEAKING_BODY_HEIGHT = 1;
    private static final double LEGS_TOP = 0.52;
    private static final double FEET_TOP = 0.14;
    /** Distance from the middle of the body to the arms. */
    private static final double ARMS_OFFSET = 0.27;

    private final ToDoubleFunction<MainConfig.Combat.HitZones> multiplier;

    HitZone(ToDoubleFunction<MainConfig.Combat.HitZones> multiplier) {
        this.multiplier = multiplier;
    }

    /**
     * @param head whether the bullet hit the head, which depends on the bounding box of the player.
     */
    public static HitZone of(Player player, Location hit, boolean head) {
        if (head) return HEAD;
        Location feet = player.getLocation();
        double height = (hit.getY() - feet.getY()) / (player.isSneaking() ? SNEAKING_BODY_HEIGHT : BODY_HEIGHT);
        if (height < FEET_TOP) return FEET;
        if (height < LEGS_TOP) return LEGS;
        double yaw = Math.toRadians(feet.getYaw());
        double side = (hit.getX() - feet.getX()) * Math.cos(yaw) + (hit.getZ() - feet.getZ()) * Math.sin(yaw);
        return Math.abs(side) > ARMS_OFFSET ? ARMS : CHEST;
    }

    /**
     * @return How much of the damage a hit here deals.
     */
    public double getDamageMultiplier() {
        MainConfig.Combat.HitZones config = QAMain.getConfiguration().combat.hitZones;
        return config.enabled ? multiplier.applyAsDouble(config) : 1;
    }

    public static Set<HitZone> parse(Collection<String> names, Consumer<String> onUnknown) {
        Set<HitZone> zones = EnumSet.noneOf(HitZone.class);
        for (String name : names) {
            try {
                zones.add(valueOf(name.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                onUnknown.accept(name);
            }
        }
        return zones;
    }
}
