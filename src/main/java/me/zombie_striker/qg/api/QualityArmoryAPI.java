package me.zombie_striker.qg.api;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.QAMain;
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
import java.util.Collections;

public final class QualityArmoryAPI implements IQualityArmoryAPI {

    @Override
    public @NotNull Collection<Gun> getGuns() {
        return Collections.unmodifiableCollection(QAMain.getItemRegistry().getGuns().values());
    }

    @Override
    public @NotNull Collection<Ammo> getAmmo() {
        return Collections.unmodifiableCollection(QAMain.getItemRegistry().getAmmo().values());
    }

    @Override
    public @NotNull Collection<ArmorObject> getArmor() {
        return Collections.unmodifiableCollection(QAMain.getItemRegistry().getArmor().values());
    }

    @Override
    public @NotNull Collection<CustomBaseObject> getMisc() {
        return Collections.unmodifiableCollection(QAMain.getItemRegistry().getMisc().values());
    }

    @Override
    public boolean isCustomItem(@Nullable ItemStack item) {
        return QualityArmory.isCustomItem(item);
    }

    @Override
    public @Nullable CustomBaseObject getCustomItem(@Nullable ItemStack item) {
        return QualityArmory.getCustomItem(item);
    }

    @Override
    public @Nullable CustomBaseObject getCustomItem(@NotNull String name) {
        return QualityArmory.getCustomItemByName(name);
    }

    @Override
    public @Nullable Gun getGun(@Nullable ItemStack item) {
        return QualityArmory.getGun(item);
    }

    @Override
    public @Nullable Gun getGun(@NotNull String name) {
        return QualityArmory.getGunByName(name);
    }

    @Override
    public @Nullable Gun getGunInHand(@NotNull Player player) {
        return QualityArmory.getGunInHand(player);
    }

    @Override
    public @NotNull ItemStack createItemStack(@NotNull CustomBaseObject object) {
        return QualityArmory.getCustomItemAsItemStack(object);
    }

    @Override
    public int getAmmoInInventory(@NotNull Player player, @NotNull Ammo ammo) {
        return QualityArmory.getAmmoInInventory(player, ammo);
    }

    @Override
    public void addAmmo(@NotNull Player player, @NotNull Ammo ammo, int amount) {
        QualityArmory.addAmmoToInventory(player, ammo, amount);
    }

    @Override
    public boolean removeAmmo(@NotNull Player player, @NotNull Ammo ammo, int amount) {
        return QualityArmory.removeAmmoFromInventory(player, ammo, amount);
    }

    @Override
    public boolean areGunsAllowed(@NotNull Location location, @Nullable Entity source, @Nullable Entity target) {
        return QualityArmory.allowGunsInRegion(location, source, target);
    }

    @Override
    public void reserveItemSlot(@NotNull MaterialStorage storage) {
        QualityArmory.registerNewUsedExpansionItem(storage);
    }
}
