package me.zombie_striker.qg.api;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.ammo.Ammo;
import me.zombie_striker.qg.armor.ArmorObject;
import me.zombie_striker.qg.guns.Gun;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;

/**
 * API of QualityArmory, registered in the {@link org.bukkit.plugin.ServicesManager}:
 * <pre>{@code
 * IQualityArmoryAPI api = Bukkit.getServicesManager().load(IQualityArmoryAPI.class);
 * }</pre>
 * The static methods of {@link QualityArmory} do the same and keep working.
 */
@SuppressWarnings("unused")
public interface IQualityArmoryAPI {

    /**
     * @return All loaded guns and attachments. The collection can't be modified.
     */
    @NotNull Collection<Gun> getGuns();

    /**
     * @return All loaded ammo types. The collection can't be modified.
     */
    @NotNull Collection<Ammo> getAmmo();

    /**
     * @return All loaded armor. The collection can't be modified.
     */
    @NotNull Collection<ArmorObject> getArmor();

    /**
     * @return All other loaded items, such as grenades and medkits. The collection can't be modified.
     */
    @NotNull Collection<CustomBaseObject> getMisc();

    /**
     * @param item Item to check
     * @return Whether the item belongs to QualityArmory or to one of its expansion packs
     */
    boolean isCustomItem(@Nullable ItemStack item);

    /**
     * @param item Item to look up
     * @return The custom item, or null if it is not one
     */
    @Nullable CustomBaseObject getCustomItem(@Nullable ItemStack item);

    /**
     * @param name Name of the item, as written in its file
     * @return The custom item, or null if there is none with that name
     */
    @Nullable CustomBaseObject getCustomItem(@NotNull String name);

    /**
     * @param item Item to look up
     * @return The gun, or null if the item is not a gun
     */
    @Nullable Gun getGun(@Nullable ItemStack item);

    /**
     * @param name Name of the gun, as written in its file
     * @return The gun, or null if there is none with that name
     */
    @Nullable Gun getGun(@NotNull String name);

    /**
     * @param player Player to check
     * @return The gun the player is holding or aiming with, or null
     */
    @Nullable Gun getGunInHand(@NotNull Player player);

    /**
     * @param object Custom item
     * @return A new item stack of the custom item
     */
    @NotNull ItemStack createItemStack(@NotNull CustomBaseObject object);

    /**
     * @param player Player to check
     * @param ammo   Type of ammo
     * @return How much ammo the player has, including their ammo bags
     */
    int getAmmoInInventory(@NotNull Player player, @NotNull Ammo ammo);

    /**
     * Gives ammo to a player. What doesn't fit in the inventory is dropped.
     *
     * @param player Player that gets the ammo
     * @param ammo   Type of ammo
     * @param amount Amount to give
     */
    void addAmmo(@NotNull Player player, @NotNull Ammo ammo, int amount);

    /**
     * @param player Player that loses the ammo
     * @param ammo   Type of ammo
     * @param amount Amount to remove
     * @return Whether the player had enough ammo
     */
    boolean removeAmmo(@NotNull Player player, @NotNull Ammo ammo, int amount);

    /**
     * @param location Location to check
     * @param source   Entity using the gun, if known
     * @param target   Entity that would be hit, if known
     * @return Whether protection plugins allow guns there
     */
    boolean areGunsAllowed(@NotNull Location location, @Nullable Entity source, @Nullable Entity target);

    /**
     * Reserves an item slot, so QualityArmory doesn't use it for its own items.
     *
     * @param storage Item slot to reserve
     */
    void reserveItemSlot(@NotNull MaterialStorage storage);
}
