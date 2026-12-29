package me.zombie_striker.qg.armor;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.CustomItemManager;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.guns.utils.WeaponSounds;
import me.zombie_striker.qg.utils.Compat;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Replaces the damaged plates of the armor a player wears when right clicking.
 */
public class ArmorPlateItem extends CustomBaseObject {
    private final int strength;

    /**
     * @param strength how much damage the plates can absorb.
     */
    public ArmorPlateItem(String name, MaterialStorage storage, String displayName, List<String> lore, int price, int strength) {
        super(name, storage, displayName, lore, false);
        this.strength = strength;
        this.setPrice(price);
    }

    @Override
    public boolean onRMB(Player player, ItemStack usedItem) {
        ArmorSlot slot = findMostDamaged(player);
        MessagesConfig.Armor messages = QAMain.getMessages().armor;
        if (slot == null) {
            player.sendMessage(QAMain.getMessages().general.prefix + " " + messages.nothingToRepair);
            return true;
        }

        ItemStack worn = slot.get(player).clone();
        ArmorObject armor = QualityArmory.getArmor(worn);
        ArmorPlates.set(worn, armor, Math.min(armor.getPlates(), ArmorPlates.get(worn, armor) + strength));
        slot.set(player, worn);
        takeOne(player, usedItem);

        if (Compat.WORLD_SOUND_BY_NAME)
            player.getWorld().playSound(player.getLocation(), WeaponSounds.ARMOR_REPAIR.getSoundName(), 1, 1);
        player.sendMessage(QAMain.getMessages().general.prefix + " "
                + MessagesConfig.format(messages.platesReplaced, "armor", armor.getDisplayName()));
        return true;
    }

    private static ArmorSlot findMostDamaged(Player player) {
        ArmorSlot found = null;
        double lowest = 1;
        for (ArmorSlot slot : ArmorSlot.values()) {
            ItemStack item = slot.get(player);
            ArmorObject armor = item == null ? null : QualityArmory.getArmor(item);
            if (armor == null || armor.getPlates() <= 0) continue;
            double left = (double) ArmorPlates.get(item, armor) / armor.getPlates();
            if (left < lowest) {
                lowest = left;
                found = slot;
            }
        }
        return found;
    }

    private static void takeOne(Player player, ItemStack item) {
        ItemStack left = null;
        if (item.getAmount() > 1) {
            left = item.clone();
            left.setAmount(item.getAmount() - 1);
        }
        if (Compat.OFFHAND && item.equals(player.getInventory().getItemInOffHand()) && !item.equals(player.getItemInHand()))
            player.getInventory().setItemInOffHand(left);
        else
            player.setItemInHand(left);
    }

    @Override
    public ItemStack getItemStack() {
        return CustomItemManager.getItemType("gun").getItem(getItemData());
    }

    @Override
    public boolean is18Support() {
        return false;
    }

    @Override
    public void set18Supported(boolean supported) {
    }

    @Override
    public boolean onLMB(Player player, ItemStack usedItem) {
        return false;
    }

    @Override
    public boolean onShift(Player player, ItemStack usedItem, boolean toggle) {
        return false;
    }

    @Override
    public boolean onSwapTo(Player player, ItemStack usedItem) {
        return false;
    }

    @Override
    public boolean onSwapAway(Player player, ItemStack usedItem) {
        return false;
    }
}
