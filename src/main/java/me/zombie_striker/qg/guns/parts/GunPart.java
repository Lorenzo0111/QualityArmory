package me.zombie_striker.qg.guns.parts;

import me.zombie_striker.qg.guns.Gun;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * Something that makes one gun item different from the others of its type, such as an attachment.
 * <p>
 * A gun with parts is a copy of the gun type that every part has changed once, so shooting costs the same
 * with or without parts. Parts are shared between items and must not keep any state about them.
 *
 * @see GunLoadout
 */
public interface GunPart {

    /**
     * @return The changes to the stats, applied together with those of the other parts.
     */
    default Collection<StatModifier> getModifiers() {
        return Collections.emptyList();
    }

    /**
     * Changes anything of the gun that is not a stat. Runs after the modifiers of every part.
     *
     * @param gun the copy of the gun type for the items with this part.
     */
    default void apply(Gun gun) {
    }

    /**
     * Adds the lines shown in the lore of the gun.
     */
    default void describe(Gun gun, List<String> lore) {
    }

    /**
     * @return Whether {@link #onHeld} has to be called.
     */
    default boolean ticksWhileHeld() {
        return false;
    }

    /**
     * Called every few ticks while a player holds or aims the gun, if {@link #ticksWhileHeld()}.
     */
    default void onHeld(Player player, Gun gun) {
    }
}
