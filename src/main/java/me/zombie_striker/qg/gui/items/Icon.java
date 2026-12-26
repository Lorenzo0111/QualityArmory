package me.zombie_striker.qg.gui.items;

import com.cryptomorin.xseries.XEnchantment;
import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.qg.utils.LocalUtils;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Builds the item of a menu button.
 */
public final class Icon {
    private final ItemStack item;
    private final List<String> lore = new ArrayList<>();
    private String name;
    private boolean glow;

    private Icon(ItemStack item) {
        this.item = item;
    }

    public static Icon of(XMaterial material) {
        ItemStack item = material.parseItem();
        return new Icon(item != null ? item : XMaterial.STONE.parseItem());
    }

    /**
     * Starts from a copy of an item, keeping its name and lore.
     */
    public static Icon of(ItemStack item) {
        Icon icon = new Icon(item.clone());
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasLore()) icon.lore.addAll(meta.getLore());
        return icon;
    }

    public Icon name(String name) {
        this.name = name;
        return this;
    }

    public Icon lore(String... lines) {
        lore.addAll(Arrays.asList(lines));
        return this;
    }

    public Icon lore(List<String> lines) {
        lore.addAll(lines);
        return this;
    }

    public Icon clearLore() {
        lore.clear();
        return this;
    }

    /**
     * Makes the item shine like an enchanted one.
     */
    public Icon glow(boolean glow) {
        this.glow = glow;
        return this;
    }

    public ItemStack build() {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;
        if (name != null) meta.setDisplayName(LocalUtils.colorize(name));
        meta.setLore(LocalUtils.colorize(lore));
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        if (glow) {
            meta.addEnchant(XEnchantment.UNBREAKING.get(), 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
        item.setItemMeta(meta);
        return item;
    }
}
