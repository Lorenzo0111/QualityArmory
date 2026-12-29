package me.zombie_striker.qg.guns.utils;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.armor.ArmorProtection;
import me.zombie_striker.qg.armor.BulletProtectionUtil;
import me.zombie_striker.qg.armor.HitZone;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.handlers.GunDamageHandler;
import me.zombie_striker.qg.handlers.ParticleHandlers;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.Collections;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Lets entities that are not players (for example mobs) shoot guns.
 */
public class EntityGunUtil {

	/**
	 * Shoots a gun from the eyes of an entity. The entity does not need to hold the
	 * gun and no ammo is used.
	 *
	 * @param direction      the direction of the shot.
	 * @param swayMultiplier multiplier for the sway of the gun: 0 is a perfect aim and 1 is as
	 *                       accurate as a player standing still.
	 */
	public static void shoot(Gun g, LivingEntity shooter, Vector direction, double swayMultiplier) {
		if (direction.lengthSquared() == 0)
			return;
		if (!QualityArmory.allowGunsInRegion(shooter.getLocation(), shooter, null))
			return;

		// Players get the sway of the gun applied twice (see AimManager#getSway), so this is the
		// sway of a player standing still. A multiplier of 1 is as accurate as that player.
		double sway = g.getSway() * g.getSway() * swayMultiplier;
		for (int i = 0; i < g.getBulletsPerShot(); i++) {
			shootBullet(g, shooter, direction, sway);
		}

		String sound = g.getWeaponSound();
		if (g.getWeaponSounds() != null && g.getWeaponSounds().size() > 1)
			sound = g.getWeaponSounds().get(ThreadLocalRandom.current().nextInt(g.getWeaponSounds().size()));
		if (sound != null)
			shooter.getWorld().playSound(shooter.getLocation(), sound, (float) g.getVolume(), 1);
	}

	private static void shootBullet(Gun g, LivingEntity shooter, Vector direction, double sway) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		Location start = shooter.getEyeLocation();

		Vector normalizedDirection = direction.clone().normalize();
		if (sway > 0) {
			normalizedDirection.add(new Vector(random.nextDouble(-sway, sway), random.nextDouble(-sway, sway),
					random.nextDouble(-sway, sway))).normalize();
		}
		Vector step = normalizedDirection.clone().multiply(QAMain.getConfiguration().weapons.detection.bulletStep);

		double maxDistance = GunUtil.getTargetedSolidMaxDistance(step, start, g.getMaxDistance());

		double hitDistance = maxDistance;

		BulletTracer tracer = new BulletTracer(shooter, start, e -> canHit(shooter, e));
		tracer.findNearby(Collections.singletonList(normalizedDirection), maxDistance);
		for (BulletHit hit : tracer.trace(normalizedDirection, maxDistance, step.length())) {
			// The hit point can be slightly past the block that stops the bullet
			hitDistance = Math.min(hit.distance, maxDistance);
			if (QualityArmory.allowGunsInRegion(hit.entity.getLocation(), shooter, hit.entity))
				damageTarget(g, shooter, normalizedDirection, hit);

			if (!GunUtil.bulletContinuesThrough(hit.entity)) break;
			hitDistance = maxDistance;
		}

		if (QAMain.getConfiguration().features.enableBulletTrails) {
			Location trail = start.clone();
			Vector stepSmoke = normalizedDirection.clone().multiply(QAMain.getConfiguration().features.bulletTrailsSpacing);
			for (double distance = 0; distance < hitDistance; distance += QAMain.getConfiguration().features.bulletTrailsSpacing) {
				trail.add(stepSmoke);
				if (trail.getBlock().getType() != Material.AIR && GunUtil.isSolid(trail.getBlock(), trail))
					break;
				ParticleHandlers.spawnGunParticles(g, trail);
			}
		}
	}

	private static boolean canHit(LivingEntity shooter, Entity e) {
		if (e == shooter.getVehicle() || e.getVehicle() == shooter)
			return false;
		if (QAMain.getConfiguration().weapons.impenetrableEntities.contains(e.getType()) || GunUtil.shouldBulletPassThrough(e))
			return false;
		return !(e instanceof Player) || ((Player) e).getGameMode() != GameMode.SPECTATOR;
	}

	private static void damageTarget(Gun g, LivingEntity shooter, Vector normalizedDirection, BulletHit hit) {
		Entity hitTarget = hit.entity;
		Location bulletHitLoc = hit.location;
		boolean headshot = hit.isHeadshot();
		double damage = g.getDamage();
		ArmorProtection armor = null;
		if (hitTarget instanceof Player) {
			HitZone zone = HitZone.of((Player) hitTarget, bulletHitLoc, headshot);
			armor = ArmorProtection.find((Player) hitTarget, zone, bulletHitLoc, normalizedDirection, g.getAmmoType());
			damage *= zone.getDamageMultiplier();
			if (headshot && BulletProtectionUtil.negatesHeadshot((Player) hitTarget))
				headshot = false;
		}

		if (headshot)
			damage *= g.getHeadshotMultiplier();
		Runnable wearArmor = null;
		if (armor != null) {
			ArmorProtection worn = armor;
			double unprotected = damage;
			wearArmor = () -> worn.wear(unprotected);
			damage = armor.reduce(damage);
		}
		if (hitTarget instanceof LivingEntity)
			((LivingEntity) hitTarget).setNoDamageTicks(0);
		GunDamageHandler.damage((Damageable) hitTarget, damage, shooter, true, wearArmor);
	}
}
