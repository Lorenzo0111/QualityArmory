package me.zombie_striker.qg.armor;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.ammo.Ammo;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.guns.utils.WeaponSounds;
import me.zombie_striker.qg.utils.Compat;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * What the armor of a player does against one bullet. Nothing is changed until {@link #wear} is called, so the
 * hit can still be cancelled.
 */
public final class ArmorProtection {
    /** Armor that isn't in the way. */
    private static final ArmorProtection NONE = new ArmorProtection(null, null, 0);
    /** The damage that goes through helmets without an armor class. */
    private static final double HELMET_DAMAGE = 0.1;
    /** Part of the protection left when the plates are broken: only the fabric. */
    private static final double BROKEN_PLATES = 0.25;
    private static final double MAX_PROTECTION = 0.95;

    private final Player player;
    private final ArmorObject armor;
    private final double reduction;

    private ArmorProtection(Player player, ArmorObject armor, double reduction) {
        this.player = player;
        this.armor = armor;
        this.reduction = reduction;
    }

    /**
     * Finds the armor between a bullet and a player.
     *
     * @param ammo what was shot, or null if the gun has no ammo.
     */
    public static ArmorProtection find(Player player, HitZone zone, Location hit, Vector direction, Ammo ammo) {
        for (ArmorSlot slot : ArmorSlot.values()) {
            ItemStack item = slot.get(player);
            ArmorObject armor = item == null ? null : QualityArmory.getArmor(item);
            if (armor == null || armor.getSlot() != slot) continue;
            if (armor.getArmorClass() <= 0) {
                if (BulletProtectionUtil.stoppedBullet(player, hit, direction.clone()))
                    return new ArmorProtection(player, armor, 1 - HELMET_DAMAGE);
            } else if (armor.covers(zone)) {
                double reduction = getReduction(armor, item, ammo);
                if (reduction > 0) return new ArmorProtection(player, armor, reduction);
            }
        }
        return NONE;
    }

    private static double getReduction(ArmorObject armor, ItemStack item, Ammo ammo) {
        int armorClass = armor.getArmorClass() - (ammo == null ? 0 : ammo.getArmorPiercing());
        double reduction = Math.min(MAX_PROTECTION, armorClass * QAMain.getConfiguration().combat.protectionPerArmorClass);
        if (armor.getPlates() > 0 && ArmorPlates.get(item, armor) <= 0)
            reduction *= BROKEN_PLATES;
        return reduction;
    }

    /**
     * @return Whether armor stops part of the damage.
     */
    public boolean isProtected() {
        return armor != null;
    }

    /**
     * @return The damage that goes through the armor.
     */
    public double reduce(double damage) {
        return damage - getAbsorbed(damage);
    }

    /**
     * Wears the plates. Only call it when the player is really hurt: other plugins can still cancel the damage.
     *
     * @param damage the damage before {@link #reduce}.
     */
    public void wear(double damage) {
        if (armor == null || armor.getPlates() <= 0) return;
        // Read again, as the armor can have changed since the bullet hit
        ItemStack current = armor.getSlot().get(player);
        if (current == null || QualityArmory.getArmor(current) != armor) return;
        int plates = ArmorPlates.get(current, armor);
        if (plates <= 0) return;

        int left = Math.max(0, plates - (int) Math.max(1, Math.round(getAbsorbed(damage))));
        // The item can be a copy, depending on the version
        ItemStack worn = current.clone();
        ArmorPlates.set(worn, armor, left);
        armor.getSlot().set(player, worn);
        playSound(left > 0 ? WeaponSounds.ARMOR_HIT : WeaponSounds.ARMOR_BREAK);
        if (left == 0)
            player.sendMessage(QAMain.getMessages().general.prefix + " " + QAMain.getMessages().armor.platesBroken);
    }

    private double getAbsorbed(double damage) {
        return armor == null ? 0 : damage * reduction;
    }

    private void playSound(WeaponSounds sound) {
        if (Compat.WORLD_SOUND_BY_NAME)
            player.getWorld().playSound(player.getLocation(), sound.getSoundName(), 1, 1);
    }
}
