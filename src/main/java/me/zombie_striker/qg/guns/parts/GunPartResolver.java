package me.zombie_striker.qg.guns.parts;

import me.zombie_striker.qg.guns.Gun;

/**
 * Finds the part that a {@link GunLoadout} entry stands for.
 */
@FunctionalInterface
public interface GunPartResolver {

    /**
     * @param gun   the gun type.
     * @param value the value stored in the item.
     * @return The part, or null if it no longer exists or doesn't fit. The item keeps the entry, so it works again
     * if the part comes back.
     */
    GunPart resolve(Gun gun, String value);
}
