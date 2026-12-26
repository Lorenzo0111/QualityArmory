package me.zombie_striker.qg.armor;


import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import me.zombie_striker.qg.api.QualityArmory;

public class BulletProtectionUtil {

	public static boolean stoppedBullet(Player p, Location bullet, Vector velocity) {
		if (p.getInventory().getHelmet() != null) {
			if (QualityArmory.isArmor(p.getInventory().getHelmet())) {
				ArmorObject armor = QualityArmory.getArmor(p.getInventory().getHelmet());
				double offset = (p.isSneaking() ? armor.getShifitngHeightOffset() : 0);
				if (bullet.getY() - p.getLocation().getY() > armor.getMinH() + offset) {
					if (bullet.getY() - p.getLocation().getY() < armor.getMaxH() + offset) {
						// Within kevlar range
						return true;
					} else {
						if (velocity.getY() < 0) {
							Vector fourth = velocity.normalize().multiply(0.25);
							if (bullet.clone().add(fourth).getY() < armor.getMaxH() + offset) {
								return true;
							}
						} else {
							return false;
						}
					}
				} else {
					if (velocity.getY() > 0) {

						Vector fourth = velocity.normalize().multiply(0.25);
						if (bullet.clone().add(fourth).getY() > armor.getMinH() + offset) {
							return true;
						}
					} else {
						return false;
					}
				}
			}
		}
		return false;
	}
	
	public static boolean negatesHeadshot(Player p) {
		ItemStack helmet = p.getInventory().getHelmet();
		ArmorObject armor = helmet == null ? null : QualityArmory.getArmor(helmet);
		// Broken plates no longer stop anything
		return armor != null && armor.getNegateHeadshots()
				&& (armor.getPlates() <= 0 || ArmorPlates.get(helmet, armor) > 0);
	}
}
