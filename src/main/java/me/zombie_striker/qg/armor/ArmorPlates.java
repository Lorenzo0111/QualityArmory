package me.zombie_striker.qg.armor;

import me.zombie_striker.customitemmanager.OLD_ItemFact;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.items.ItemState;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * The plates inside of armor items, which absorb damage until they break.
 */
public final class ArmorPlates {
    private static final int BAR_LENGTH = 10;

    private ArmorPlates() {
    }

    /**
     * @return How much damage the plates of an item can still absorb.
     */
    public static int get(ItemStack item, ArmorObject armor) {
        Integer left = ItemState.getPlates(item);
        return left == null ? armor.getPlates() : Math.max(0, Math.min(left, armor.getPlates()));
    }

    /**
     * Changes the plates and shows it in the lore.
     */
    public static void set(ItemStack item, ArmorObject armor, int left) {
        ItemMeta meta = item.getItemMeta();
        List<String> lore = armor.getCustomLore();
        lore.addAll(OLD_ItemFact.getArmorLore(armor, left));
        meta.setLore(lore);
        item.setItemMeta(meta);
        ItemState.setPlates(item, left);
    }

    /**
     * @return A bar with the state of the plates.
     */
    public static String describe(ArmorObject armor, int left) {
        double part = (double) left / armor.getPlates();
        int filled = (int) Math.ceil(part * BAR_LENGTH);
        StringBuilder bar = new StringBuilder(part > 0.5 ? "&a" : part > 0.2 ? "&6" : "&c");
        for (int i = 0; i < BAR_LENGTH; i++) {
            if (i == filled) bar.append("&8");
            bar.append('\u25ae');
        }
        return QAMain.getMessages().armor.plates + bar + " &7" + left + "/" + armor.getPlates();
    }
}
