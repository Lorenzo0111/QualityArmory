package me.zombie_striker.qg.guns.projectiles;

import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.ErrorReporter;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.handlers.GunDamageHandler;
import me.zombie_striker.qg.boundingbox.AbstractBoundingBox;
import me.zombie_striker.qg.boundingbox.BoundingBoxManager;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.utils.GunUtil;
import me.zombie_striker.qg.hooks.protection.ProtectionHandler;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Damageable;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;

public class FireProjectile implements RealtimeCalculationProjectile {
	public FireProjectile() {
		ProjectileManager.add(this);
	}

	@SuppressWarnings("deprecation")
	@Override
	public void spawn(final Gun g, final Location s, final Player player, final Vector dir) {
		Location test = player.getEyeLocation();
		double bulletStep = QAMain.getConfiguration().weapons.detection.bulletStep;
		if (bulletStep <= 0) {
			QAMain.getInstance().getLogger().warning("weapons.detection.bullet-step must be positive; using 0.1 for fire projectile.");
			bulletStep = 0.1;
		}

		double maxDist = GunUtil.getTargetedSolidMaxDistance(dir, test, g.getMaxDistance());

		Vector dir2 = dir.clone().multiply(bulletStep);

		Collection<Entity> nearby = test.getWorld().getNearbyEntities(
				test.clone().add(dir.clone().multiply(maxDist / 2)), maxDist / 2, maxDist / 2, maxDist / 2);

		// test.add(dir);
		for (double distance = 0; distance < maxDist; distance += bulletStep) {
			test.add(dir2);
			if (test.getBlock().getType().name().equals("WATER")
					|| test.getBlock().getType().name().equals("STATIONARY_WATER"))
				break;
			for (Entity e : new ArrayList<>(nearby)) {
				if (e != player && e != player.getVehicle() && e != player.getPassenger()
						&& !GunUtil.shouldBulletPassThrough(e)) {
					AbstractBoundingBox box = BoundingBoxManager.getBoundingBox(e);
					if (box.intersects(player,test, e)) {
						if (e instanceof Damageable) {
							GunDamageHandler.damage((Damageable) e, g.getDamage(), player, false);
							if (e instanceof LivingEntity) {
								((LivingEntity) e).setNoDamageTicks(0);
								try {
									if (ProtectionHandler.canPvp(e.getLocation(), player, e)) {
										e.setFireTicks(20*3);
									}
								} catch (LinkageError error) {
									ErrorReporter.report("checking PvP protection", error);
									e.setFireTicks(20*3);
								}
							}
						}
						nearby.remove(e);
					} // else if (distance * distance > e.getLocation().distance(start)) {
						// nearby.remove(e);
						// }
				}
			}

			if (Compat.PARTICLES)
				test.getWorld().spawnParticle(Particle.FLAME, test, 0);
		}
	}

	@Override
	public String getName() {
		return ProjectileManager.FIRE;
	}
}
