package me.zombie_striker.qg.listener;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.attachments.Attachment;
import me.zombie_striker.qg.attachments.AttachmentManager;
import me.zombie_striker.qg.cosmetics.NameTag;
import me.zombie_striker.qg.gui.menus.GunsmithMenu;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryInteractEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

/**
 * Customizing guns by clicking them in the inventory.
 */
public class AttachmentListener implements Listener {

    // Late, so other plugins (e.g. GUI menus) can cancel the click first
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (!QAMain.getConfiguration().attachments.enabled || !(e.getWhoClicked() instanceof Player)) return;
        if (!(e.getClickedInventory() instanceof PlayerInventory)) return;
        // The client controls the creative inventory, so changes to it can be lost or duplicated
        if (e instanceof InventoryCreativeEvent || e.getWhoClicked().getGameMode() == GameMode.CREATIVE
                && e.getView().getType() == InventoryType.CREATIVE) return;

        ItemStack item = e.getCurrentItem();
        if (item == null || item.getType() == Material.AIR || !QualityArmory.isGun(item)) return;

        Player player = (Player) e.getWhoClicked();
        ItemStack cursor = e.getCursor();
        if (cursor == null || cursor.getType() == Material.AIR) {
            if (e.getClick() == ClickType.RIGHT && QAMain.getConfiguration().attachments.openWithRightClick
                    && e.getView().getType() == InventoryType.CRAFTING) {
                e.setCancelled(true);
                openMenu(player, e.getSlot());
            }
            return;
        }

        if (e.getClick() != ClickType.LEFT && e.getClick() != ClickType.RIGHT) return;
        String name = QAMain.getConfiguration().attachments.nameTags ? NameTag.read(cursor) : null;
        if (name != null) {
            e.setCancelled(true);
            if (!AttachmentManager.canCustomize(player, item)) return;
            ItemStack named = item.clone();
            NameTag.set(player, named, name);
            e.setCurrentItem(named);
            player.setItemOnCursor(withoutOne(cursor.clone()));
            return;
        }

        Attachment attachment = QAMain.getConfiguration().attachments.attachByClicking ? AttachmentManager.getAttachment(cursor) : null;
        if (attachment == null) return;
        e.setCancelled(true);
        if (AttachmentManager.canCustomize(player, item))
            attach(e, player, item.clone(), cursor.clone(), attachment);
    }

    /**
     * Keeps the gun of an open gunsmith menu in its slot. After the clicks that change it with the item on the cursor,
     * which are already cancelled here.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMoveCustomizedGun(InventoryClickEvent e) {
        GunsmithMenu menu = getOpenMenu(e);
        if (menu != null && menu.movesGun(e)) e.setCancelled(true);
    }

    // Also when cancelled: attaching by clicking cancels the click
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryChange(InventoryClickEvent e) {
        // The buttons of the menu refresh it themselves
        if (e.getClickedInventory() instanceof PlayerInventory) refreshMenu(e);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent e) {
        refreshMenu(e);
    }

    private static GunsmithMenu getOpenMenu(InventoryInteractEvent e) {
        return e.getWhoClicked() instanceof Player ? GunsmithMenu.getOpen((Player) e.getWhoClicked()) : null;
    }

    private static void refreshMenu(InventoryInteractEvent e) {
        GunsmithMenu menu = getOpenMenu(e);
        if (menu == null) return;
        Player player = (Player) e.getWhoClicked();
        // The items only move after the event
        FoliaRunnable.runEntityTask(QAMain.getInstance(), player, () -> {
            if (GunsmithMenu.getOpen(player) == menu) menu.refresh();
        });
    }

    private static void attach(InventoryClickEvent e, Player player, ItemStack gun, ItemStack cursor, Attachment attachment) {
        Attachment previous = AttachmentManager.getMounted(QualityArmory.getGun(gun), attachment.getSlot());
        if (!AttachmentManager.change(player, gun, attachment.getSlot(), attachment)) return;
        e.setCurrentItem(gun);

        ItemStack returned = previous == null ? null : previous.getItemStack();
        if (cursor.getAmount() > 1) {
            player.setItemOnCursor(withoutOne(cursor));
            if (returned != null) QualityArmory.giveOrDrop(player, returned);
        } else {
            player.setItemOnCursor(returned);
        }
    }

    private static ItemStack withoutOne(ItemStack item) {
        if (item.getAmount() <= 1) return null;
        item.setAmount(item.getAmount() - 1);
        return item;
    }

    private static void openMenu(Player player, int slot) {
        // Another inventory can't be opened during a click
        FoliaRunnable.runEntityTask(QAMain.getInstance(), player, () -> GunsmithMenu.open(player, slot));
    }
}
