package me.zombie_striker.qg.guns.ballistics;

import me.zombie_striker.qg.utils.Compat;
import org.bukkit.Material;

/**
 * How blocks stop bullets.
 */
public final class BlockHardness {
    /** {@code Material#getBlastResistance} (1.13+). */
    private static final boolean SUPPORTED = Compat.hasMethod("org.bukkit.Material", "getBlastResistance");
    /** About as much as planks, for older versions. */
    private static final double DEFAULT = 3;
    /** Bullets bounce off stone, metal and anything harder. */
    private static final double RICOCHET = 5.5;

    private BlockHardness() {
    }

    /**
     * @return The penetration needed to go through a full block.
     */
    public static double getResistance(Material material) {
        return SUPPORTED ? material.getBlastResistance() : DEFAULT;
    }

    public static boolean canRicochet(Material material) {
        return !SUPPORTED || getResistance(material) >= RICOCHET;
    }
}
