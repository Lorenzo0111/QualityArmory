package me.zombie_striker.qg.guns.handling;

/**
 * How fast a gun gets hot and cools down.
 */
public final class Overheating {
    /** An overheated gun can fire again below this heat. */
    static final double READY_HEAT = 0.25;

    /** Guns only start cooling after a pause, so slow guns can overheat too. */
    static final long COOLING_DELAY_MILLIS = 750;

    private final int shots;
    private final double cooldownSeconds;

    /**
     * @param shots           how many shots in a row overheat the gun.
     * @param cooldownSeconds how long it takes to cool completely.
     */
    public Overheating(int shots, double cooldownSeconds) {
        this.shots = Math.max(1, shots);
        this.cooldownSeconds = Math.max(0.1, cooldownSeconds);
    }

    public double getHeatPerShot() {
        return 1.0 / shots;
    }

    public double getCooldownSeconds() {
        return cooldownSeconds;
    }
}
