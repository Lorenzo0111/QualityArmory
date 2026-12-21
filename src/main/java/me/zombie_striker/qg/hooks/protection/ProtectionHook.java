package me.zombie_striker.qg.hooks.protection;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.Nullable;

public interface ProtectionHook {
    boolean canPvp(Location location);
    boolean canExplode(Location location);
    boolean canBreak(Location location);

    /**
     * @param location the location to check
     * @param source   the entity that fired or threw the weapon, if known
     * @param target   the entity that would be hit, if known
     */
    /**
     * Called after the config is reloaded, for hooks that keep settings.
     */
    default void reload() {
    }

    default boolean canPvp(Location location, @Nullable Entity source, @Nullable Entity target) {
        return canPvp(location);
    }

    default boolean canExplode(Location location, @Nullable Entity source) {
        return canExplode(location);
    }

    default boolean canBreak(Location location, @Nullable Entity source) {
        return canBreak(location);
    }
}
