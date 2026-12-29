package me.zombie_striker.qg.guns.handling;

import me.zombie_striker.qg.guns.Gun;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How the guns of a player are holding up: recoil, heat and jams. Kept by gun type, so switching between two guns
 * of the same type doesn't cool them. Only used from the thread of the player.
 */
public final class ShooterState {
    /** A pause longer than this starts the recoil pattern again. */
    private static final long PATTERN_RESET_MILLIS = 400;

    private final Map<String, Condition> conditions = new ConcurrentHashMap<>();
    private int shotsInRow = 0;
    private long lastShot = 0;
    double pendingYaw = 0;
    double pendingPitch = 0;
    boolean recoilScheduled = false;

    /**
     * @return How many shots were fired before this one without a pause.
     */
    int countShot() {
        long now = System.currentTimeMillis();
        shotsInRow = now - lastShot > PATTERN_RESET_MILLIS ? 0 : shotsInRow + 1;
        lastShot = now;
        return shotsInRow;
    }

    /**
     * @return The condition of a gun, or null if it never got hot or jammed.
     */
    Condition find(Gun gun) {
        return conditions.isEmpty() ? null : conditions.get(gun.getName());
    }

    Condition get(Gun gun) {
        return conditions.computeIfAbsent(gun.getName(), name -> new Condition());
    }

    /**
     * The heat and jams of a gun.
     */
    static final class Condition {
        private double heat = 0;
        private long heatedAt = 0;
        private boolean overheated = false;
        boolean jammed = false;
        boolean clearing = false;

        /**
         * @return The heat from 0 to 1. It goes down with time, so nothing has to run while the gun cools.
         */
        double getHeat(Overheating overheating) {
            long idle = Math.max(0, System.currentTimeMillis() - heatedAt - Overheating.COOLING_DELAY_MILLIS);
            return Math.max(0, heat - idle / (overheating.getCooldownSeconds() * 1000));
        }

        /**
         * @return Whether this shot overheated the gun.
         */
        boolean heat(Overheating overheating) {
            heat = Math.min(1, getHeat(overheating) + overheating.getHeatPerShot());
            heatedAt = System.currentTimeMillis();
            // The shots may not add up to exactly 1
            if (heat < 0.999 || overheated) return false;
            overheated = true;
            return true;
        }

        /**
         * @return Whether the gun has to cool before firing again.
         */
        boolean isOverheated(Overheating overheating) {
            if (overheated && getHeat(overheating) <= Overheating.READY_HEAT)
                overheated = false;
            return overheated;
        }
    }
}
