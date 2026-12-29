package me.zombie_striker.qg.gui.menus;

import com.cryptomorin.xseries.XMaterial;
import de.themoep.inventorygui.InventoryGui;
import de.themoep.inventorygui.StaticGuiElement;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.attachments.Attachment;
import me.zombie_striker.qg.attachments.AttachmentManager;
import me.zombie_striker.qg.attachments.AttachmentSlot;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.cosmetics.NameTag;
import me.zombie_striker.qg.gui.items.Icon;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.handling.FireMode;
import me.zombie_striker.qg.guns.handling.GunHandling;
import me.zombie_striker.qg.guns.parts.Stat;
import me.zombie_striker.qg.guns.parts.StatModifier;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Shows a gun with its slots around it and the attachments of the player that fit below. The gun stays in the
 * inventory of the player, where it can't be moved while the menu is open. Every click still checks that it is there
 * before changing it.
 */
public final class GunsmithMenu {
    private static final String[] LAYOUT = {
            "#########",
            "#a#b#c#i#",
            "#d#G#e#m#",
            "#s#k#n###",
            "#########",
            "ooooooooo"
    };
    private static final String SLOT_KEYS = "abcde";
    private static final String COSMETIC_KEYS = "sk";
    private static final char OWNED_KEY = 'o';
    private static final int OWNED_ROW = 45;
    private static final int OWNED_SHOWN = 9;
    private static final int OFFHAND_SLOT = 40;
    private static final Map<UUID, GunsmithMenu> OPEN = new ConcurrentHashMap<>();
    private static final Stat[] SHOWN_STATS = {Stat.DAMAGE, Stat.RANGE, Stat.MAGAZINE, Stat.FIRE_RATE, Stat.RELOAD_TIME,
            Stat.RECOIL, Stat.SWAY, Stat.VOLUME};

    private final Player player;
    private final int inventorySlot;
    private final Gun type;
    private final InventoryGui gui;

    private GunsmithMenu(Player player, int inventorySlot, Gun type) {
        this.player = player;
        this.inventorySlot = inventorySlot;
        this.type = type;
        this.gui = new InventoryGui(QAMain.getInstance(), player, messages().menuTitle + " " + ChatColor.DARK_GRAY
                + "\u00bb " + type.getDisplayName(), LAYOUT);
        this.gui.setCloseAction(close -> {
            OPEN.remove(player.getUniqueId(), this);
            return false;
        });
    }

    /**
     * Opens the menu for a gun in the inventory of the player, if they can change it.
     */
    public static void open(Player player, int inventorySlot) {
        ItemStack item = player.getInventory().getItem(inventorySlot);
        if (!AttachmentManager.canCustomize(player, item)) return;
        GunsmithMenu menu = new GunsmithMenu(player, inventorySlot, QualityArmory.getGun(item).getBaseType());
        menu.fill();
        menu.gui.show(player);
        if (menu.isOpen()) OPEN.put(player.getUniqueId(), menu);
    }

    /**
     * @return The menu the player has open, or null.
     */
    public static GunsmithMenu getOpen(Player player) {
        GunsmithMenu menu = OPEN.get(player.getUniqueId());
        return menu != null && menu.isOpen() ? menu : null;
    }

    private boolean isOpen() {
        return gui.equals(InventoryGui.getOpen(player));
    }

    /**
     * Whether the click would take the gun shown in this menu out of its slot.
     */
    public boolean movesGun(InventoryClickEvent e) {
        if (e.getClickedInventory() instanceof PlayerInventory && e.getSlot() == inventorySlot) return true;
        if (e.getClick() == ClickType.NUMBER_KEY) return e.getHotbarButton() == inventorySlot;
        // By name, since ClickType.SWAP_OFFHAND does not exist before 1.16
        if (e.getClick().name().equals("SWAP_OFFHAND")) return inventorySlot == OFFHAND_SLOT;
        return e.getAction() == InventoryAction.COLLECT_TO_CURSOR && QualityArmory.isGun(e.getCursor());
    }

    /**
     * @return The gun item, or null if the player moved it or started reloading.
     */
    private ItemStack getItem() {
        ItemStack item = player.getInventory().getItem(inventorySlot);
        Gun gun = item == null ? null : QualityArmory.getGun(item);
        return gun != null && gun.getBaseType() == type && !Gun.isReloading(item) ? item : null;
    }

    private void fill() {
        ItemStack item = getItem();
        if (item == null) {
            gui.close();
            return;
        }
        Gun gun = QualityArmory.getGun(item);

        gui.addElement(background('#'));
        gui.addElement(button('G', item.clone(), null));
        gui.addElement(button('i', statsIcon(gun), null));

        gui.addElement(fireModeButton(gun));

        Map<Integer, Attachment> owned = findOwned();
        addSlots(SLOT_KEYS, gun, owned, false);
        addSlots(COSMETIC_KEYS, gun, owned, true);
        gui.addElement(nameButton(gun));

        fillOwned(owned);
    }

    private void addSlots(String keys, Gun gun, Map<Integer, Attachment> owned, boolean cosmetic) {
        int index = 0;
        for (AttachmentSlot slot : AttachmentSlot.values()) {
            if (index >= keys.length()) break;
            if (slot.isCosmetic() == cosmetic && gun.getAttachmentSlots().contains(slot))
                gui.addElement(slotButton(keys.charAt(index++), gun, slot, owned));
        }
        while (index < keys.length())
            gui.addElement(background(keys.charAt(index++)));
    }

    private StaticGuiElement nameButton(Gun gun) {
        if (!QAMain.getConfiguration().attachments.nameTags) return background('n');
        String name = NameTag.get(gun);
        if (name != null)
            return button('n', Icon.of(XMaterial.NAME_TAG).name("&f" + name).lore("", messages().clickToDetach).build(), () -> rename(-1));

        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            int from = i;
            if (NameTag.read(contents[i]) != null)
                return button('n', Icon.of(XMaterial.NAME_TAG).name("&f" + NameTag.read(contents[i])).lore("", messages().clickToName).build(),
                        () -> rename(from));
        }
        return button('n', Icon.of(XMaterial.NAME_TAG).name(messages().nameTag).lore(messages().nameTagLore).build(), null);
    }

    /**
     * @param from the inventory slot of the name tag, or -1 to remove the name.
     */
    private void rename(int from) {
        ItemStack item = getItem();
        ItemStack tag = from < 0 ? null : player.getInventory().getItem(from);
        String name = NameTag.read(tag);
        if (item != null && (from < 0 || name != null)) {
            ItemStack changed = item.clone();
            NameTag.set(player, changed, name);
            player.getInventory().setItem(inventorySlot, changed);
            if (tag != null) takeOne(tag, from);
        }
        refresh();
    }

    private static StaticGuiElement background(char key) {
        return button(key, Icon.of(XMaterial.GRAY_STAINED_GLASS_PANE).name("&r").build(), null);
    }

    private StaticGuiElement fireModeButton(Gun gun) {
        List<FireMode> modes = gun.getFireModes();
        if (!QAMain.getConfiguration().weapons.fireModes.enabled || modes.size() < 2)
            return background('m');
        Icon icon = Icon.of(XMaterial.LEVER).name("&7" + QAMain.getMessages().fireModes.lore + ": " + gun.getFireMode().getDisplayName());
        for (FireMode mode : modes)
            icon.lore((mode == gun.getFireMode() ? "&f\u25b8 " : "&8  ") + mode.getDisplayName());
        return button('m', icon.lore("", QAMain.getMessages().fireModes.switchMode).build(), () -> {
            ItemStack item = getItem();
            if (item != null) {
                ItemStack changed = item.clone();
                if (GunHandling.setFireMode(player, changed, modes.get((modes.indexOf(gun.getFireMode()) + 1) % modes.size())))
                    player.getInventory().setItem(inventorySlot, changed);
            }
            refresh();
        });
    }

    private StaticGuiElement slotButton(char key, Gun gun, AttachmentSlot slot, Map<Integer, Attachment> owned) {
        Attachment mounted = AttachmentManager.getMounted(gun, slot);
        if (mounted != null)
            return button(key, Icon.of(mounted.getItemStack()).clearLore().lore(describe(mounted))
                    .lore("", messages().clickToDetach).build(), () -> change(slot, null, -1));

        long fitting = owned.values().stream().filter(attachment -> attachment.getSlot() == slot).count();
        return button(key, Icon.of(fitting > 0 ? XMaterial.LIME_STAINED_GLASS_PANE : XMaterial.LIGHT_GRAY_STAINED_GLASS_PANE)
                .name(MessagesConfig.format(messages().emptySlot, "slot", slot.getDisplayName()))
                .lore(MessagesConfig.format(messages().emptySlotLore, "count", fitting)).build(), null);
    }

    /**
     * Shows the attachments of the player that fit, by the inventory slot they are in.
     */
    private void fillOwned(Map<Integer, Attachment> owned) {
        gui.removeElement(OWNED_KEY);
        List<Map.Entry<Integer, Attachment>> entries = new ArrayList<>(owned.entrySet());
        for (int i = 0; i < OWNED_SHOWN; i++) {
            StaticGuiElement element;
            if (i < entries.size()) {
                Attachment attachment = entries.get(i).getValue();
                int from = entries.get(i).getKey();
                element = button(OWNED_KEY, Icon.of(attachment.getItemStack()).clearLore()
                        .lore(messages().slot + attachment.getSlot().getDisplayName()).lore(describe(attachment))
                        .lore("", messages().clickToAttach).build(), () -> change(attachment.getSlot(), attachment, from));
            } else {
                element = button(OWNED_KEY, Icon.of(XMaterial.BLACK_STAINED_GLASS_PANE)
                        .name(entries.isEmpty() ? messages().nothingToAttach : "&r").build(), null);
            }
            gui.setElement(OWNED_ROW + i, element);
        }
    }

    private Map<Integer, Attachment> findOwned() {
        Map<Integer, Attachment> owned = new LinkedHashMap<>();
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            Attachment attachment = AttachmentManager.getAttachment(contents[i]);
            if (attachment != null && attachment.fits(type) && !owned.containsValue(attachment))
                owned.put(i, attachment);
        }
        return owned;
    }

    /**
     * @param from the inventory slot the new attachment is taken from.
     */
    private void change(AttachmentSlot slot, Attachment attachment, int from) {
        ItemStack item = getItem();
        ItemStack source = attachment == null ? null : player.getInventory().getItem(from);
        if (item == null || attachment != null && AttachmentManager.getAttachment(source) != attachment) {
            refresh();
            return;
        }

        Attachment previous = AttachmentManager.getMounted(QualityArmory.getGun(item), slot);
        ItemStack changed = item.clone();
        if (AttachmentManager.change(player, changed, slot, attachment)) {
            player.getInventory().setItem(inventorySlot, changed);
            if (attachment != null) takeOne(source, from);
            if (previous != null) QualityArmory.giveOrDrop(player, previous.getItemStack());
        }
        refresh();
    }

    private void takeOne(ItemStack source, int slot) {
        if (source.getAmount() > 1) {
            source.setAmount(source.getAmount() - 1);
            player.getInventory().setItem(slot, source);
        } else {
            player.getInventory().setItem(slot, null);
        }
    }

    /**
     * Shows what changed in the inventory of the player. Closes the menu if the gun is not there anymore.
     */
    public void refresh() {
        fill();
        if (getItem() != null) gui.draw(player, false);
    }

    private ItemStack statsIcon(Gun gun) {
        Icon icon = Icon.of(XMaterial.BOOK).name(messages().statsTitle);
        for (Stat stat : SHOWN_STATS) {
            double value = stat.get(gun);
            double change = value - stat.get(type);
            String line = "&7" + stat.getDisplayName() + ": &f" + StatModifier.format(value);
            if (Math.abs(change) > 0.0001)
                line += (change > 0 == stat.isHigherBetter() ? " &a" : " &c") + (change > 0 ? "\u25b2" : "\u25bc") + StatModifier.format(Math.abs(change));
            icon.lore(line);
        }
        return icon.build();
    }

    private static List<String> describe(Attachment attachment) {
        List<String> lore = new ArrayList<>();
        for (StatModifier modifier : attachment.getModifiers())
            lore.add(modifier.describe());
        return lore;
    }

    private static StaticGuiElement button(char key, ItemStack icon, Runnable action) {
        return new StaticGuiElement(key, icon, click -> {
            if (action != null) action.run();
            return true;
        });
    }

    private static MessagesConfig.Attachments messages() {
        return QAMain.getMessages().attachments;
    }
}
