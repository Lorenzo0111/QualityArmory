package me.zombie_striker.qg.guns.utils;

import com.cryptomorin.xseries.XAttribute;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QAHeadShotEvent;
import me.zombie_striker.qg.api.QAWeaponDamageEntityEvent;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.armor.ArmorProtection;
import me.zombie_striker.qg.armor.BulletProtectionUtil;
import me.zombie_striker.qg.armor.HitZone;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.parts.GunPart;
import me.zombie_striker.qg.handlers.BulletWoundHandler;
import me.zombie_striker.qg.handlers.GunDamageHandler;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.ErrorReporter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;

import java.util.Collection;
import java.util.Set;

/**
 * Damages what a player's bullet hit: headshots, armor, bleeding and the events of addons.
 */
final class BulletDamage {

	private BulletDamage() {
	}

	/**
	 * @param damagedEntities the entities this bullet already damaged. Passengers damaged through their vehicle are added.
	 */
	static void apply(Gun g, Player p, double damage, Vector normalizedDirection, BulletHit hit, Set<Entity> damagedEntities) {
		Entity hitTarget = hit.entity;
		Location bulletHitLoc = hit.location;
		boolean headshot = hit.isHeadshot();
		if (headshot) {
			QAMain.DEBUG("Headshot!");
			if (QAMain.getConfiguration().weapons.headshot.playNotificationSound) {
				playNotificationSound(p, QAMain.getConfiguration().weapons.headshot.notificationSound);
			}
		} else if (QAMain.getConfiguration().weapons.hitSound.enabled
				&& (!QAMain.getConfiguration().weapons.hitSound.requirePermission || p.hasPermission("qualityarmory.hitsound"))) {
			playNotificationSound(p, QAMain.getConfiguration().weapons.hitSound.sound);
		}

		boolean negateHeadshot = false;
		HitZone zone = null;
		ArmorProtection armor = null;

		if (hitTarget instanceof Player) {
			zone = HitZone.of((Player) hitTarget, bulletHitLoc, headshot);
			armor = ArmorProtection.find((Player) hitTarget, zone, bulletHitLoc, normalizedDirection, g.getAmmoType());
			if (headshot) {
				negateHeadshot = BulletProtectionUtil.negatesHeadshot((Player) hitTarget);
			}
		}

		boolean bulletProtection = armor != null && armor.isProtected();
		double damageMAX = damage * (zone == null ? 1 : zone.getDamageMultiplier())
				* ((headshot && !negateHeadshot) ? (
				QAMain.getConfiguration().weapons.headshot.instantKill && !QAMain.getConfiguration().weapons.headshot.blacklist.contains(hitTarget.getType())
						? 50 * g.getHeadshotMultiplier() : g.getHeadshotMultiplier())
				: 1);

		QAWeaponDamageEntityEvent shootevent = new QAWeaponDamageEntityEvent(p, g, hitTarget, headshot,
				damage, bulletProtection, zone);
		Bukkit.getPluginManager().callEvent(shootevent);
		if (!shootevent.isCancelled()) {
			// Listeners can change the damage
			if (damage > 0)
				damageMAX *= shootevent.getDamage() / damage;
			if (headshot) {
				QAHeadShotEvent headshotevent = new QAHeadShotEvent(hitTarget, p, g);
				Bukkit.getPluginManager().callEvent(headshotevent);
				headshot = !headshotevent.isCancelled();
			}
			Runnable wearArmor = null;
			if (hitTarget instanceof Player) {
				Player player = (Player) hitTarget;
				ArmorProtection worn = armor;
				double unprotected = damageMAX;
				wearArmor = () -> worn.wear(unprotected);
				damageMAX = applyArmor(player, armor.reduce(damageMAX));

				if (!bulletProtection) {
					BulletWoundHandler.bulletHit((Player) hitTarget,
							g.getAmmoType() == null ? 1 : g.getAmmoType().getPiercingDamage());
				} else if (QAMain.getConfiguration().combat.bleeding.enabled) {
					hitTarget.sendMessage(QAMain.getMessages().bleeding.protectedByKevlar);
				}
			}

			if (hitTarget instanceof LivingEntity) {
				((LivingEntity) hitTarget).setNoDamageTicks(0);
				QAMain.DEBUG("Damaging entity " + hitTarget.getName() + " ( "
						+ ((LivingEntity) hitTarget).getHealth() + "/"
						+ ((LivingEntity) hitTarget).getMaxHealth() + " :" + damageMAX + " DAM)");
			}
			if (hitTarget instanceof Damageable) {
				GunDamageHandler.damage((Damageable) hitTarget, damageMAX,
						(QAMain.getConfiguration().features.anticheatFix || p.hasMetadata("NPC")) ? null : p, true, wearArmor);
				notifyKill(g, p, hitTarget);
			}


			if (hitTarget.getPassenger() instanceof Damageable
					&& !GunUtil.shouldBulletPassThrough(hitTarget.getPassenger())
					&& QualityArmory.allowGunsInRegion(hitTarget.getPassenger().getLocation(), p, hitTarget.getPassenger())
					&& damagedEntities.add(hitTarget.getPassenger())) {
				QAMain.DEBUG(() -> "Found a passenger (" + hitTarget.getPassenger().getName() + "). Damaging it.");

				QAWeaponDamageEntityEvent passengerShoot = new QAWeaponDamageEntityEvent(p, g, hitTarget.getPassenger(), false,
						damage, bulletProtection);
				Bukkit.getPluginManager().callEvent(passengerShoot);

				if (!passengerShoot.isCancelled()) {
					Entity passenger = hitTarget.getPassenger();
					GunDamageHandler.damage((Damageable) passenger, damageMAX, p, true);
					notifyKill(g, p, passenger);
				}
			}
		} else {
			if (hitTarget instanceof LivingEntity) {
				QAMain.DEBUG("Damaging entity CANCELED " + hitTarget.getName() + " ( "
						+ ((LivingEntity) hitTarget).getHealth() + "/"
						+ ((LivingEntity) hitTarget).getMaxHealth() + " :" + damageMAX + " DAM)");
			} else {
				QAMain.DEBUG(() -> "Damaging entity CANCELED " + hitTarget.getType() + ".");
			}
		}
	}

	private static void notifyKill(Gun gun, Player shooter, Entity target) {
		if (!(target instanceof LivingEntity) || !target.isDead()) return;
		for (GunPart part : gun.getParts())
			part.onKill(shooter, gun, target);
	}

	/**
	 * Lowers the damage by the armor attributes of what the player is wearing.
	 */
	private static double applyArmor(Player player, double damage) {
		if (QAMain.getConfiguration().features.enableIgnoreArmorProtection || !Compat.ITEM_ATTRIBUTES)
			return damage;
		try {
			// damage = damage * ( 1 - min( 20, max( defensePoints / 5, defensePoints -
			// damage / ( toughness / 4 + 2 ) ) ) / 25 )
			double defensePoints = 0;
			double toughness = 0;
			for (ItemStack is : player.getInventory().getArmorContents()) {
				if (is != null && is.hasItemMeta()) {
					ItemMeta meta = is.getItemMeta();
					defensePoints += sum(meta.getAttributeModifiers(XAttribute.ARMOR.get()));
					toughness += sum(meta.getAttributeModifiers(XAttribute.ARMOR_TOUGHNESS.get()));
				}
			}

			QAMain.DEBUG("Applied armor protection: " + defensePoints);

			return damage * Math.max(0, 1 - QAMain.getConfiguration().combat.armorEffectiveness * Math.min(20, Math.max(defensePoints / 5,
					defensePoints - damage / (toughness / 4 + 2))) / 25);
		} catch (RuntimeException e) {
			ErrorReporter.report("applying armor protection", e);
			return damage;
		}
	}

	private static double sum(Collection<AttributeModifier> modifiers) {
		double sum = 0;
		if (modifiers != null)
			for (AttributeModifier modifier : modifiers)
				sum += modifier.getAmount();
		return sum;
	}

	/**
	 * Plays the headshot or hit notification sound. 1.8 can't play sounds by name, so it also plays the
	 * vanilla lava pop sound, as before.
	 */
	private static void playNotificationSound(Player player, String sound) {
		if (Compat.PLAYER_SOUND_BY_NAME) {
			player.playSound(player.getLocation(), sound, 2, 1);
			if (!Compat.MODERN_SOUNDS)
				player.playSound(player.getLocation(), Sound.valueOf("LAVA_POP"), 6, 1);
		} else {
			player.playSound(player.getLocation(), Sound.valueOf("LAVA_POP"), 1, 1);
		}
	}
}
