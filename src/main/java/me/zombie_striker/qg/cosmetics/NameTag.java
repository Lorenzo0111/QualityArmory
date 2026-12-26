package me.zombie_striker.qg.cosmetics;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.parts.GunItems;
import me.zombie_striker.qg.guns.parts.GunLoadout;
import me.zombie_striker.qg.guns.parts.GunPart;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

/**
 * A name given to one gun with a renamed vanilla name tag.
 */
public final class NameTag implements GunPart {
    /** The key in the {@link GunLoadout}. */
    public static final String KEY = "name";
    public static final String COLOR_PERMISSION = "qualityarmory.nametag.color";

    private final String name;

    private NameTag(String name) {
        this.name = name;
    }

    public static void registerResolver() {
        GunLoadout.registerResolver(KEY, (gun, value) -> new NameTag(decode(value)));
    }

    /**
     * @return The name written on a name tag, or null if the item isn't one or has no name.
     */
    public static String read(ItemStack item) {
        if (item == null || item.getType() != Material.NAME_TAG || !item.hasItemMeta()) return null;
        ItemMeta meta = item.getItemMeta();
        String name = meta.hasDisplayName() ? meta.getDisplayName().trim() : "";
        return ChatColor.stripColor(name).isEmpty() ? null : name;
    }

    /**
     * @return The name of a gun item, or null if it has none.
     */
    public static String get(Gun gun) {
        String value = gun.getLoadout().get(KEY);
        return value == null ? null : decode(value);
    }

    /**
     * Names a gun item. The caller takes the name tag and puts the item back in the inventory.
     *
     * @param name the new name, or null to remove it.
     */
    public static void set(Player player, ItemStack item, String name) {
        Gun gun = QualityArmory.getGun(item);
        if (gun == null) return;
        MessagesConfig.Attachments messages = QAMain.getMessages().attachments;
        if (name == null) {
            GunItems.setLoadout(item, gun.getLoadout().with(KEY, null));
            player.sendMessage(QAMain.getMessages().general.prefix + " " + messages.nameRemoved);
            return;
        }
        String written = player.hasPermission(COLOR_PERMISSION) ? ChatColor.translateAlternateColorCodes('&', name) : ChatColor.stripColor(name);
        if (ChatColor.stripColor(written).trim().isEmpty()) return;
        GunItems.setLoadout(item, gun.getLoadout().with(KEY, encode(written)));
        player.sendMessage(QAMain.getMessages().general.prefix + " " + MessagesConfig.format(messages.named, "name", written));
    }

    /** After the skin, whose color the name uses. */
    @Override
    public int getOrder() {
        return 100;
    }

    @Override
    public void apply(Gun gun) {
        gun.setDisplayname(ChatColor.getLastColors(gun.getDisplayName()) + name);
    }

    @Override
    public void describe(Gun gun, List<String> lore) {
        lore.add(ChatColor.DARK_GRAY + "\u25b8 " + ChatColor.GRAY + ChatColor.stripColor(gun.getBaseType().getDisplayName()));
    }

    /** Loadouts can't contain their own separators. */
    private static String encode(String name) {
        return name.replace("%", "%25").replace(";", "%3B").replace("=", "%3D");
    }

    private static String decode(String value) {
        return value.replace("%3D", "=").replace("%3B", ";").replace("%25", "%");
    }
}
