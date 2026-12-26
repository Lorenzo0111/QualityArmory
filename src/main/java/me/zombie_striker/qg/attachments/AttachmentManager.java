package me.zombie_striker.qg.attachments;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.AttachmentChangeEvent;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.parts.GunItems;
import me.zombie_striker.qg.guns.parts.GunLoadout;
import me.zombie_striker.qg.guns.utils.WeaponSounds;
import me.zombie_striker.qg.utils.Compat;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Mounts attachments on gun items and removes them.
 */
public final class AttachmentManager {
    public static final String PERMISSION = "qualityarmory.attachments";

    private AttachmentManager() {
    }

    /**
     * @return The attachment of an item, or null if it isn't one.
     */
    public static Attachment getAttachment(ItemStack item) {
        if (item == null || QAMain.getItemRegistry().getAttachments().isEmpty()) return null;
        Object misc = QualityArmory.getMisc(item);
        return misc instanceof Attachment ? (Attachment) misc : null;
    }

    /**
     * @return The attachment mounted on a slot of the gun, or null if it is empty.
     */
    public static Attachment getMounted(Gun gun, AttachmentSlot slot) {
        String name = gun.getLoadout().get(slot.getName());
        return name == null ? null : QAMain.getItemRegistry().getAttachments().get(name);
    }

    /**
     * Checks whether a player can change the attachments of a gun item, and tells them why when they can't.
     */
    public static boolean canCustomize(Player player, ItemStack item) {
        MessagesConfig messages = QAMain.getMessages();
        if (!QAMain.getConfiguration().attachments.enabled) return false;
        if (QAMain.getConfiguration().attachments.requirePermission && !player.hasPermission(PERMISSION)) {
            player.sendMessage(messages.general.prefix + messages.general.noPermission);
            return false;
        }
        Gun gun = QualityArmory.getGun(item);
        // A stack would share one attachment
        if (gun == null || item.getAmount() != 1) return false;
        if (gun.getAttachmentSlots().isEmpty()) {
            player.sendMessage(messages.general.prefix + " " + messages.attachments.noSlots);
            return false;
        }
        // The item is replaced when the reload ends, which would undo the change
        if (Gun.isReloading(item)) {
            player.sendMessage(messages.general.prefix + " " + messages.attachments.reloading);
            return false;
        }
        return true;
    }

    /**
     * Mounts an attachment on a gun item, or empties the slot. The caller takes the new attachment from the player,
     * gives them the previous one and puts the item back in their inventory.
     *
     * @param attachment the new attachment, or null to empty the slot.
     * @return Whether the item was changed.
     */
    public static boolean change(Player player, ItemStack item, AttachmentSlot slot, Attachment attachment) {
        Gun gun = QualityArmory.getGun(item);
        if (gun == null) return false;

        MessagesConfig.Attachments messages = QAMain.getMessages().attachments;
        Attachment previous = getMounted(gun, slot);
        if (previous == attachment) return false;
        if (attachment != null && (attachment.getSlot() != slot || !attachment.fits(gun))) {
            send(player, messages.doesNotFit, attachment, gun);
            return false;
        }

        AttachmentChangeEvent event = new AttachmentChangeEvent(player, gun, slot, previous, attachment);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return false;

        GunLoadout loadout = gun.getLoadout().with(slot.getName(), attachment == null ? null : attachment.getName());
        Gun changed = GunItems.setLoadout(item, loadout);
        returnExtraAmmo(player, changed, item);

        send(player, attachment != null ? messages.attached : messages.detached, attachment != null ? attachment : previous, changed);
        playSound(player, attachment != null ? 1.2f : 0.8f);
        return true;
    }

    /**
     * Gives back the bullets that don't fit in a smaller magazine.
     */
    private static void returnExtraAmmo(Player player, Gun gun, ItemStack item) {
        int extra = Gun.getAmount(item) - gun.getMaxBullets();
        if (extra <= 0) return;
        Gun.updateAmmo(gun, item, gun.getMaxBullets());
        if (gun.getAmmoType() != null)
            QualityArmory.addAmmoToInventory(player, gun.getAmmoType(), extra);
    }

    private static void send(Player player, String message, Attachment attachment, Gun gun) {
        player.sendMessage(QAMain.getMessages().general.prefix + " " + MessagesConfig.format(message,
                "attachment", attachment.getDisplayName(), "gun", gun.getDisplayName()));
    }

    private static void playSound(Player player, float pitch) {
        if (Compat.PLAYER_SOUND_BY_NAME)
            player.playSound(player.getLocation(), WeaponSounds.RELOAD_MAG_CLICK.getSoundName(), 1, pitch);
    }
}
