package me.zombie_striker.qg.cosmetics;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.attachments.Attachment;
import me.zombie_striker.qg.attachments.AttachmentSettings;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.parts.GunItems;
import me.zombie_striker.qg.items.ItemState;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.List;

/**
 * Counts the kills of the gun it is on. The count belongs to the gun, which keeps it without the counter. Option
 * {@code players-only}: ignore mobs.
 */
public class KillCounter extends Attachment {
    /** Reloading replaces the item, so kills that happen meanwhile are added later. */
    private static final int RETRY_TICKS = 10;
    private static final int MAX_RETRIES = 40;

    private final boolean playersOnly;

    public KillCounter(AttachmentSettings settings) {
        super(settings);
        this.playersOnly = settings.getOption("players-only", false);
    }

    /** Only the line with the count is shown. */
    @Override
    public void describe(Gun gun, List<String> lore) {
    }

    @Override
    public void describeItem(ItemStack item, List<String> lore) {
        lore.add(MessagesConfig.format(QAMain.getMessages().attachments.kills, "kills", ItemState.getKills(item)));
    }

    @Override
    public void onKill(Player player, Gun gun, Entity killed) {
        if (playersOnly && !(killed instanceof Player)) return;
        // Not during the shot, which still has to save the ammo of the item
        FoliaRunnable.runEntityTask(QAMain.getInstance(), player, () -> count(player, gun, MAX_RETRIES));
    }

    private static void count(Player player, Gun gun, int retries) {
        PlayerInventory inventory = player.getInventory();
        if (Compat.OFFHAND && isSame(inventory.getItemInOffHand(), gun)) {
            ItemStack item = inventory.getItemInOffHand().clone();
            if (add(player, gun, item, retries)) inventory.setItemInOffHand(item);
            return;
        }
        // The gun in the hand first, then the others in case the player switched while the bullet was flying
        int held = inventory.getHeldItemSlot();
        for (int i = -1; i < 9; i++) {
            int slot = i < 0 ? held : i;
            ItemStack item = inventory.getItem(slot);
            if (!isSame(item, gun)) continue;
            item = item.clone();
            if (add(player, gun, item, retries)) inventory.setItem(slot, item);
            return;
        }
    }

    private static boolean add(Player player, Gun gun, ItemStack item, int retries) {
        if (Gun.isReloading(item)) {
            if (retries > 0)
                FoliaRunnable.runEntityTaskLater(QAMain.getInstance(), player, () -> count(player, gun, retries - 1), RETRY_TICKS);
            return false;
        }
        ItemState.setKills(item, ItemState.getKills(item) + 1);
        GunItems.refresh(item);
        return true;
    }

    private static boolean isSame(ItemStack item, Gun gun) {
        if (item == null || !QualityArmory.isGun(item)) return false;
        Gun other = QualityArmory.getGun(item);
        return other.getBaseType() == gun.getBaseType() && other.getLoadout().equals(gun.getLoadout());
    }
}
