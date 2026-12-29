package me.zombie_striker.qg.guns.parts;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.utils.CustomModelData;
import org.bukkit.ChatColor;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * Keeps gun items in line with their {@link GunLoadout}: the name, lore and model show what the item is made of.
 */
public final class GunItems {

    private GunItems() {
    }

    /**
     * Customizes a gun item.
     *
     * @return The gun of the item with its new parts.
     */
    public static Gun setLoadout(ItemStack item, GunLoadout loadout) {
        loadout.write(item);
        return refresh(item);
    }

    /**
     * Writes the name, lore and model of a gun item again.
     */
    public static Gun refresh(ItemStack item) {
        Gun gun = QualityArmory.getGun(item);
        if (gun == null) return null;

        int durability = Gun.getDamage(item);
        ItemMeta meta = item.getItemMeta();
        List<String> lore = gun.getCustomLore();
        lore.addAll(Gun.getGunLore(gun, null, Gun.getAmount(item)));
        for (GunPart part : gun.getParts())
            part.describeItem(item, lore);
        if (QAMain.getConfiguration().weapons.durability && durability >= 0)
            Gun.setDurabilityDamage(gun, lore, durability);
        keepForeignLines(meta, lore);

        meta.setLore(lore);
        meta.setDisplayName(gun.getDisplayName());
        CustomModelData.setStrings(meta, gun.getModelParts());
        item.setItemMeta(meta);
        return gun;
    }

    /**
     * Other plugins mark items with an UUID line, which must survive.
     */
    private static void keepForeignLines(ItemMeta meta, List<String> lore) {
        if (!meta.hasLore()) return;
        for (String line : meta.getLore())
            if (ChatColor.stripColor(line).contains("UUID"))
                lore.add(line);
    }
}
