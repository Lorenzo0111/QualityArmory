package me.zombie_striker.qg.guns.parts;

import me.zombie_striker.qg.guns.Gun;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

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
     * Replaces the gun type before anything else is changed.
     */
    default Gun replaceType(Gun type) {
        return type;
    }

    /**
     * Changes anything of the gun that is not a stat. Runs after the modifiers of every part.
     *
     * @param gun the copy of the gun type for the items with this part.
     */
    default void apply(Gun gun) {
    }

    /**
     * @return When {@link #apply} and {@link #describe} run compared to the other parts: lower ones go first.
     */
    default int getOrder() {
        return 0;
    }

    /**
     * Adds the lines shown in the lore of the gun.
     */
    default void describe(Gun gun, List<String> lore) {
    }

    /**
     * Adds lines that depend on more than the loadout of the item, such as counters.
     */
    default void describeItem(ItemStack item, List<String> lore) {
    }

    /**
     * Called when a bullet of the gun kills something.
     *
     * @param gun the gun when it was shot. The player may be holding another item now.
     */
    default void onKill(Player player, Gun gun, Entity killed) {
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
