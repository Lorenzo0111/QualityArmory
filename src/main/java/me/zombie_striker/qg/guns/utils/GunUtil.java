package me.zombie_striker.qg.guns.utils;

import org.bukkit.scheduler.BukkitTask;
import me.zombie_striker.qg.items.ItemState;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.ErrorReporter;

import com.alessiodp.parties.api.Parties;
import com.alessiodp.parties.api.interfaces.PartiesAPI;
import com.alessiodp.parties.api.interfaces.Party;
import com.alessiodp.parties.api.interfaces.PartyPlayer;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.ammo.Ammo;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.handlers.*;
import me.zombie_striker.qg.hooks.CitizensHook;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.util.Vector;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class GunUtil {

	/**
	 * Stops the automatic fire of a player. The task must always be removed from the rapid fire tasks when it is
	 * cancelled, or the player will not be able to shoot anymore.
	 */
	public static void stopRapidFire(Player player) {
		BukkitTask task = QAMain.getPlayerState().getRapidFireTasks().remove(player.getUniqueId());
		if (task != null)
			task.cancel();
	}
	static final double MIN_POSITIVE_STEP = 0.001;


	public static void shootHandler(Gun g, Player p) {
		shootHandler(g, p, g.getBulletsPerShot());
	}

	public static void shootHandler(Gun g, Player p, int numberOfBullets) {
		double sway = g.getSway() * AimManager.getSway(g, p.getUniqueId());
		if (g.usesCustomProjctiles()) {
			for (int i = 0; i < numberOfBullets; i++) {
				Vector go = p.getLocation().getDirection().normalize();
				go.add(new Vector((Math.random() * 2 * sway) - sway, (Math.random() * 2 * sway) - sway,
						(Math.random() * 2 * sway) - sway)).normalize();
				Vector two = go.clone();// .multiply();
				g.getCustomProjectile().spawn(g, p.getEyeLocation(), p, two);
			}
		} else {
			shootInstantVector(g, p, sway, g.getDamage(), g.getBulletsPerShot(), g.getMaxDistance());
		}
	}

	/**
	 * Metadata key non-Citizens NPC plugins can set to false so QualityArmory bullets damage the NPC.
	 */
	public static final String PROTECTED_METADATA = "QA_Protected";

	/**
	 * Whether bullets should ignore this entity because it is an NPC (e.g. Citizens),
	 * and the "weapons.bullets-pass-through-npcs" option is enabled.
	 */
	public static boolean shouldBulletPassThrough(Entity e) {
		if (!QAMain.getConfiguration().weapons.bulletsPassThroughNpcs || !e.hasMetadata("NPC")) return false;
		Boolean citizensProtected = CitizensHook.isProtected(e);
		if (citizensProtected != null) return citizensProtected;

		// Non-Citizens NPCs stay protected unless a plugin sets the metadata to false
		List<MetadataValue> values = e.getMetadata(PROTECTED_METADATA);
		for (MetadataValue value : values) {
			if (!value.asBoolean()) return false;
		}
		return true;
	}

	/**
	 * Checks if a bullet that hit this entity should keep going, so a damageable NPC
	 * does not shield the entities behind it.
	 */
	public static boolean bulletContinuesThrough(Entity e) {
		return QAMain.getConfiguration().weapons.bulletsPassThroughNpcs && e.hasMetadata("NPC");
	}

	public static double getTargetedSolidMaxDistance(Vector v, Location start, double maxDistance) {
		Location test = start.clone();
		World world = test.getWorld();
		Block block = null;
		boolean air = true;
		for (double i = 0; i < maxDistance; i += v.length()) {
			if (block == null || block.getX() != test.getBlockX() || block.getY() != test.getBlockY()
					|| block.getZ() != test.getBlockZ()) {
				if (!world.isChunkLoaded(test.getBlockX() >> 4, test.getBlockZ() >> 4))
					return start.distance(test);
				block = test.getBlock();
				air = block.getType() == Material.AIR;
			}
			if (!air && isSolid(block, test))
				return start.distance(test);
			test.add(v);
		}
		return maxDistance;
	}

	/**
	 * @return How far the first block or entity the player is pointing at is, or the maximum distance if there is none.
	 * Unlike bullets, this also stops at entities that can't be shot, but never at the ones the player can't see.
	 */
	@SuppressWarnings("deprecation")
	public static double getVisibleTargetDistance(Player player, Location start, Vector direction, double maxDistance, double step) {
		double distance = getTargetedSolidMaxDistance(direction.clone().multiply(step), start, maxDistance);
		BulletTracer tracer = new BulletTracer(player, start, e -> e != player.getVehicle() && e != player.getPassenger()
				&& !e.isDead() && canSee(player, e)
				&& !(e instanceof Player && ((Player) e).getGameMode() == GameMode.SPECTATOR));
		tracer.findNearby(Collections.singletonList(direction), distance);
		List<BulletHit> hits = tracer.trace(direction, distance, step);
		return hits.isEmpty() ? distance : Math.min(hits.get(0).distance, distance);
	}

	public static void shootInstantVector(Gun g, Player p, double sway, double damage, int shots, int range) {
		double bulletStep = Math.max(QAMain.getConfiguration().weapons.detection.bulletStep, MIN_POSITIVE_STEP);
		Location start = p.getEyeLocation().add(p.getVelocity());
		List<Vector> directions = new ArrayList<>();
		for (int i = 0; i < shots; i++) {
			directions.add(p.getLocation().getDirection().normalize().add(new Vector((Math.random() * 2 * sway) - sway,
					(Math.random() * 2 * sway) - sway, (Math.random() * 2 * sway) - sway)).normalize());
		}

		if (!g.getBallistics().isPlain()) {
			for (Vector direction : directions)
				new Bullet(g, p, start, direction, damage, range, bulletStep).fire();
			return;
		}

		BulletTracer tracer = new BulletTracer(p, start, e -> canHit(p, e));
		// With several bullets the first ones can open the way for the others, so don't stop at the current blocks
		if (shots > 1)
			tracer.findNearby(directions, range);

		for (Vector direction : directions) {
			double maxDistance = getTargetedSolidMaxDistance(direction.clone().multiply(bulletStep), start, range);
			if (shots == 1)
				tracer.findNearby(directions, maxDistance);

			double bulletDistance = maxDistance;
			List<BulletHit> hits = tracer.trace(direction, maxDistance, bulletStep);
			if (hits.isEmpty())
				QAMain.DEBUG("No entities hit.");
			// A passenger can be damaged through its vehicle and also be in the hit list
			Set<Entity> damagedEntities = new HashSet<>();
			for (BulletHit hit : hits) {
				// The hit point can be slightly past the block that stops the bullet
				bulletDistance = Math.min(hit.distance, maxDistance);
				if (damagedEntities.add(hit.entity) && QualityArmory.allowGunsInRegion(hit.entity.getLocation(), p, hit.entity))
					BulletDamage.apply(g, p, damage, direction, hit, damagedEntities);

				if (!bulletContinuesThrough(hit.entity)) break;
				bulletDistance = maxDistance;
			}

			BulletEffects.play(g, p, start, direction, bulletStep, bulletDistance, true, true);
		}
	}

	/**
	 * Whether the bullets of a player can hit the entity, or go through it as if it was not there.
	 */
	@SuppressWarnings("deprecation")
	static boolean canHit(Player shooter, Entity e) {
		if (e == shooter.getVehicle() || e == shooter.getPassenger())
			return false;
		// Dead mobs stay for a second while they fall
		if (e instanceof LivingEntity && e.isDead())
			return false;
		if (QAMain.getConfiguration().weapons.impenetrableEntities.contains(e.getType()) || shouldBulletPassThrough(e))
			return false;
		if (QAMain.getConfiguration().interactions.preventHiddenPlayersHit && !canSee(shooter, e)) {
			QAMain.DEBUG(() -> "Prevented shooting a hidden player: " + e.getName());
			return false;
		}
		if (e instanceof Player) {
			return ((Player) e).getGameMode() != GameMode.SPECTATOR && !isProtectedByParty(shooter, e);
		}
		return true;
	}

	/**
	 * Whether both players are in the same party and it doesn't allow friendly fire.
	 */
	private static boolean isProtectedByParty(Player shooter, Entity target) {
		if (!QAMain.getIntegrations().hasParties() || QAMain.getConfiguration().compat.friendlyFire)
			return false;
		try {
			PartiesAPI api = Parties.getApi();
			PartyPlayer pp1 = api.getPartyPlayer(shooter.getUniqueId());
			PartyPlayer pp2 = api.getPartyPlayer(target.getUniqueId());
			if (pp1.getPartyId() != null && pp1.getPartyId().equals(pp2.getPartyId())) {
				Party party = api.getParty(pp1.getPartyId());
				return party != null && party.isFriendlyFireProtected();
			}
		} catch (RuntimeException | LinkageError e) {
			ErrorReporter.report("checking Parties friendly fire", e);
		}
		return false;
	}

	/**
	 * Whether the shooter can see the entity. Before 1.18 only players can be hidden.
	 */
	private static boolean canSee(Player shooter, Entity entity) {
		if (Compat.CAN_SEE_ENTITY)
			return shooter.canSee(entity);
		return !(entity instanceof Player) || shooter.canSee((Player) entity);
	}

	public static void basicShoot(boolean offhand, Gun g, Player player, double acc) {
		basicShoot(offhand, g, player, acc, 1, false);
	}
	public static void basicShoot(boolean offhand, Gun g, Player player, double acc, boolean holdingRMB) {
		basicShoot(offhand, g, player, acc, 1, holdingRMB);
	}

	public static void basicShoot(boolean offhand, final Gun g, final Player player, final double acc, int times) {
		basicShoot(offhand,g,player,acc,times,false);
	}
	@SuppressWarnings("deprecation")
	public static void basicShoot(boolean offhand, final Gun g, final Player player, final double acc, int times, boolean holdingRMB) {
		QAMain.DEBUG("About to shoot!");

		if (g.getChargingHandler() != null && (g.getChargingHandler().isCharging(player)
				|| (g.getReloadingingHandler() != null && g.getReloadingingHandler().isReloading(player))))
			return;

		if (isDelay(g,player)) {
			QAMain.DEBUG("Shooting canceled due to last shot being too soon.");
			return;
		}
		g.getLastShotForGun().put(player.getUniqueId(), System.currentTimeMillis());


		if (QAMain.getPlayerState().getRapidFireTasks().containsKey(player.getUniqueId())) {
			QAMain.DEBUG("Shooting canceled due to rapid fire being enabled.");
			return;
		}

		ItemStack firstGunInstance = IronsightsHandler.getItemAiming(player);

		boolean regularshoot = true;

		if (g.getChargingHandler() != null) {
			QAMain.DEBUG(() -> "Charging shoot debug: " + g.getName() + " = " + (g.getChargingHandler() == null ? "null"
					: g.getChargingHandler().getName()));
			regularshoot = g.getChargingHandler().shoot(g, player, firstGunInstance);
		}

		if (regularshoot) {
			QAMain.DEBUG("Handling shoot and gun damage.");
			GunUtil.shootHandler(g, player);
			playShoot(g, player);
			if (QAMain.getConfiguration().weapons.enableRecoil)
				addRecoil(player, g);
		}

		if (g.isAutomatic()) {
			QAMain.getPlayerState().getRapidFireTasks().put(player.getUniqueId(), new FoliaRunnable() {
				int slotUsed = player.getInventory().getHeldItemSlot();

				@Override
				public void run() {
					if (!player.isOnline()) {
						QAMain.DEBUG("Stopping Automatic Firing because player left");
						QAMain.getPlayerState().getRapidFireTasks().remove(player.getUniqueId());
						cancel();
						return;
					}

					if ((g.getChargingHandler() != null && g.getChargingHandler().isCharging(player)) || GunRefillerRunnable.isReloading(player)) {
						QAMain.DEBUG("Cancelling rapid fire shoot due to charging or reloading.");
						QAMain.getPlayerState().getRapidFireTasks().remove(player.getUniqueId());
						cancel();
						return;
					}

					if(!holdingRMB){
						if ((!g.hasIronSights() || !IronsightsHandler.isAiming(player)) && ((player.isSneaking() == QAMain.getConfiguration().weapons.ironsights.swapSneakToSingleFire))) {
							cancel();
							QAMain.DEBUG("Stopping Automatic Firing");
							QAMain.getPlayerState().getRapidFireTasks().remove(player.getUniqueId());
							return;
						}
					}

					ItemStack temp = IronsightsHandler.getItemAiming(player);

					if (QAMain.getConfiguration().weapons.durability && g.getDamage(temp) <= 0) {
						player.playSound(player.getLocation(), WeaponSounds.METALHIT.getSoundName(), 1, 1);
						QAMain.getPlayerState().getRapidFireTasks().remove(player.getUniqueId());
						QAMain.DEBUG(() -> "Canceld due to weapon durability = " + g.getDamage(temp));
						cancel();
						return;
					}

					int amount = Gun.getAmount(player);
					if(holdingRMB && QAMain.getConfiguration().features.swapReloadAndShootingControls){
						if(System.currentTimeMillis()-g.getLastTimeRMB(player) > 310){
							QAMain.getPlayerState().getRapidFireTasks().remove(player.getUniqueId());
							cancel();
							return;
						}
					}

					if (((!QAMain.getConfiguration().features.swapReloadAndShootingControls && player.isSneaking() == QAMain.getConfiguration().weapons.ironsights.swapSneakToSingleFire)) || slotUsed != player.getInventory().getHeldItemSlot() || amount <= 0) {
						QAMain.getPlayerState().getRapidFireTasks().remove(player.getUniqueId());
						cancel();
						return;
					}

					boolean regularshoot = true;
					if (g.getChargingHandler() != null && (!g.getChargingHandler().isCharging(player)
							&& (g.getReloadingingHandler() == null || !g.getReloadingingHandler().isReloading(player)))) {
						regularshoot = g.getChargingHandler().shoot(g, player, temp);
						QAMain.DEBUG(() ->
								"Charging (rapidfire) shoot debug: " + g.getName() + " = " + (g.getChargingHandler() == null
										? "null"
										: g.getChargingHandler().getName()));
					}
					if (regularshoot) {
						GunUtil.shootHandler(g, player);
						playShoot(g, player);
						if (QAMain.getConfiguration().weapons.enableRecoil)
							addRecoil(player, g);
					}


					amount--;

					if (amount < 0)
						amount = 0;

					int slot;
					if (offhand) {
						slot = -1;
					} else {
						slot = player.getInventory().getHeldItemSlot();
					}
                    if (QualityArmory.isIronSights(player.getItemInHand()))
                        Gun.updateAmmo(g, player.getItemInHand(), amount);
                    else Gun.updateAmmo(g, temp, amount);
					if(QAMain.getConfiguration().ui.showAmmoInXpBar){
						updateXPBar(player,g,amount);
					}

					if (slot == -1) {
						if (Compat.OFFHAND && QualityArmory.isIronSights(player.getItemInHand())) {
							player.getInventory().setItemInOffHand(temp);
							QAMain.DEBUG("Sett Offhand because ironsights in main hand");
							refreshIronsightsLore(player, g, amount);
						} else if (Compat.OFFHAND) {
							player.getInventory().setItemInHand(temp);
							QAMain.DEBUG("Set mainhand because ironsights not in main hand");
						}
					} else {
						ItemStack tempCheck = player.getInventory().getItem(slot);
						if (QualityArmory.isIronSights(tempCheck)) {
							CustomBaseObject tempBase = QualityArmory.getCustomItem(Update19OffhandChecker.getItemStackOFfhand(player));
							if (tempBase != null && tempBase == g) {
								Update19OffhandChecker.setOffhand(player, temp);
							}
						} else {
							player.getInventory().setItem(slot, temp);
						}
					}
					QualityArmory.sendHotbarGunAmmoCount(player, g, temp, false);
				}
			}.runTaskTimer(QAMain.getInstance(), player, 10 / g.getFireRate(), 10 / g.getFireRate()));
		}

		int amount = Gun.getAmount(player) - 1;

		if (amount < 0)
			amount = 0;

		int slot;
		if (offhand) {
			slot = -1;
		} else {
			slot = player.getInventory().getHeldItemSlot();
		}

		QAMain.DEBUG("Ammo amount: " + amount);
		QAMain.DEBUG(() -> "Slot: " + slot);
		if (slot == -1) {
			if (Compat.OFFHAND && QualityArmory.isIronSights(player.getItemInHand())) {
				player.getInventory().setItemInOffHand(firstGunInstance);
				QAMain.DEBUG("Sett Offhand because ironsights in main hand");
			} else if (Compat.OFFHAND) {
				player.getInventory().setItemInHand(firstGunInstance);
				QAMain.DEBUG("Set mainhand because ironsights not in main hand");
			}
		} else {
			player.getInventory().setItem(slot, firstGunInstance);
		}
		Gun.updateAmmo(g, player, amount);
		QAMain.DEBUG(() -> "New ammo: " + Gun.getAmount(player));

		refreshIronsightsLore(player, g, amount);
	}

	/**
	 * Re-applies the ammo lore to the gun in the offhand while aiming, which replays the item's
	 * "up and down" animation.
	 */
	private static void refreshIronsightsLore(Player player, Gun g, int amount) {
		if (!Compat.OFFHAND || !QAMain.getConfiguration().features.enableLoreGunBullets
				|| !QualityArmory.isIronSights(player.getItemInHand()))
			return;
		try {
			Gun.updateAmmoLore(g, player.getInventory().getItemInOffHand(), amount);
		} catch (RuntimeException e) {
			ErrorReporter.report("updating the lore of the aimed gun", e);
		}
	}

	public static void updateXPBar(Player player, Gun g, int amount) {
		if (g == null || player == null) return;
		player.setLevel(amount);

		if (amount > 0) {
			player.setExp(Math.min((float) amount / (float) g.getMaxBullets(), 1));
		} else {
			player.setExp(0);
		}
	}

	public static void playShoot(final Gun g, final Player player) {
		g.damageDurability(player);
		new FoliaRunnable() {
			@SuppressWarnings("deprecation")
			@Override
			public void run() {
				if (Compat.WORLD_SOUND_BY_NAME) {
					String soundname;
					if (g.getWeaponSounds().size() > 1) {
						soundname = g.getWeaponSounds()
								.get(ThreadLocalRandom.current().nextInt(g.getWeaponSounds().size()));
					} else {
						soundname = g.getWeaponSound();
					}
					player.getWorld().playSound(player.getLocation(), soundname, (float) g.getVolume(), 1);
				} else {
					// 1.8 can't play the custom gun sounds
					player.getWorld().playSound(player.getLocation(), Sound.valueOf("CLICK"), 5, 1);
					player.getWorld().playSound(player.getLocation(), Sound.valueOf("WITHER_SHOOT"), 8, 2);
					player.getWorld().playSound(player.getLocation(), Sound.valueOf("EXPLODE"), 8, 2f);
				}

			}
		}.runTaskLater(QAMain.getInstance(), player, 1);
		// Simply delaying the sound by 1/20th of a second makes shooting so much more
		// immersive
	}

	public static boolean hasAmmo(Player player, Gun g) {
		return QualityArmory.getAmmoInInventory(player, g.getAmmoType()) > 0;
	}

	public static void basicReload(final Gun g, final Player player, boolean doNotRemoveAmmo) {
		basicReload(g, player, doNotRemoveAmmo, 1.5);
	}

	public static void basicReload(final Gun g, final Player player, boolean doNotRemoveAmmo, double seconds) {

		final ItemStack temp = player.getInventory().getItemInHand();
		ItemMeta im = temp.getItemMeta();

		if (Gun.getAmount(player) == g.getMaxBullets()) {
			return;
		}
		if (im == null || !im.hasDisplayName())
			return;
		if (im.getLore() != null && Gun.isReloading(temp)) {

		} else {
			if (Compat.WORLD_SOUND_BY_NAME)
				player.getWorld().playSound(player.getLocation(), WeaponSounds.RELOAD_MAG_OUT.getSoundName(), 1, 1f);
			else
				player.getWorld().playSound(player.getLocation(), Sound.valueOf("CLICK"), 5, 1);
			final int slot = player.getInventory().getHeldItemSlot();

			Ammo ammo = g.getAmmoType();

			final int initialAmount = Gun.getAmount(player);
			final int reloadAmount = doNotRemoveAmmo ? g.getMaxBullets()
					: Math.min(g.getMaxBullets(), initialAmount + QualityArmory.getAmmoInInventory(player, ammo));
			final int subtractAmount = reloadAmount - initialAmount;

			if (g.getReloadingingHandler() != null) {
				seconds = g.getReloadingingHandler().reload(player, g, subtractAmount);
			}
			QAMain.toggleNightvision(player, g, false);
			//Gun.updateAmmo(g, im, initialAmount);
			im.setDisplayName(g.getDisplayName() + QAMain.getMessages().weapon.reloading);
			temp.setItemMeta(im);
			ItemState.setReloading(temp, true);
			player.getInventory().setItem(slot, temp);

			if(QAMain.getConfiguration().ui.showAmmoInXpBar){
				updateXPBar(player,g,0);
			}
			new GunRefillerRunnable(player, temp, g, slot, initialAmount, reloadAmount, seconds, ammo, subtractAmount, !doNotRemoveAmmo);

		}

	}

	public static void addRecoil(final Player player, final Gun g) {
		if (g.getRecoil() == 0)
			return;
		if (g.getFireRate() >= 4) {
			if (QAMain.getPlayerState().getRecoilCounter().containsKey(player.getUniqueId())) {
				QAMain.getPlayerState().getRecoilCounter().put(player.getUniqueId(),
						QAMain.getPlayerState().getRecoilCounter().get(player.getUniqueId()) + g.getRecoil());
			} else {
				QAMain.getPlayerState().getRecoilCounter().put(player.getUniqueId(), g.getRecoil());
				new FoliaRunnable() {
					@Override
					public void run() {
						if (QAMain.getIntegrations().hasProtocolLib() && QAMain.isVersionHigherThan(1, 13) && !QAMain.getIntegrations().hasViaVersion()) {
							addRecoilWithProtocolLib(player, g, true);
						} else
							addRecoilWithTeleport(player, g, true);
					}
				}.runTaskLater(QAMain.getInstance(), player, 3);
			}
		} else {
			if (QAMain.getIntegrations().hasProtocolLib() && QAMain.isVersionHigherThan(1, 13)) {
				addRecoilWithProtocolLib(player, g, false);
			} else
				addRecoilWithTeleport(player, g, false);
		}
	}

	private static void addRecoilWithProtocolLib(Player player, Gun g, boolean useHighRecoil) {
		Vector newDir = player.getLocation().getDirection();
		newDir.normalize()
				.setY(newDir.getY()
						+ ((useHighRecoil ? QAMain.getPlayerState().getRecoilCounter().get(player.getUniqueId()) : g.getRecoil()) / 30))
				.multiply(20);
		if (useHighRecoil)
			QAMain.getPlayerState().getRecoilCounter().remove(player.getUniqueId());
		ProtocolLibHandler.sendYawChange(player, newDir);
	}

	private static void addRecoilWithTeleport(Player player, Gun g, boolean useHighRecoil) {
		Location tempCur = QAMain.getConfiguration().weapons.recoil.usePlayerMove ? (QAMain.getPlayerState().getLastMoveLocation().get(player.getUniqueId())) : null;
		final Location current;
		if (tempCur == null) {
			current = player.getLocation();
		} else {
			current = tempCur;
		}
		Vector movementOffset = player.getVelocity().multiply(0.2);
		if (movementOffset.getY() > -0.1 && movementOffset.getY() < 0)
			movementOffset.setY(0);
		current.add(movementOffset);
		current.setPitch((float) (current.getPitch()
				- (useHighRecoil ? QAMain.getPlayerState().getRecoilCounter().get(player.getUniqueId()) : g.getRecoil())));
		if (useHighRecoil)
			QAMain.getPlayerState().getRecoilCounter().remove(player.getUniqueId());
		final Vector temp = player.getVelocity();
		// On Folia the teleport completes later, so the recoil state is only updated once it succeeded.
		FoliaRunnable.teleport(player, current).thenAccept(success -> {
			if (!success)
				return;
			if (!FoliaRunnable.isFolia()) {
				player.setVelocity(temp);
				QAMain.getPlayerState().getLastMoveLocation().put(player.getUniqueId(), current);
				return;
			}
			FoliaRunnable.runEntityTask(QAMain.getInstance(), player, () -> {
				player.setVelocity(temp);
				QAMain.getPlayerState().getLastMoveLocation().put(player.getUniqueId(), current);
			});
		});
	}

	public static boolean isBreakable(Block b, Location l) {
		if (b.getType().name().contains("GLASS"))
			return true;
		return false;

	}

	@SuppressWarnings("deprecation")
	public static boolean isSolid(Block b, Location l) {
		return BlockCollisionUtil.isSolid(b, l);
	}

	@NotNull
	public static String locationToString(@NotNull Location l) {
		return "X: " + l.getX() + " Y: " + l.getY() + " Z: " + l.getZ();
	}

	public static boolean isDelay(Gun g, Player player) {
        double switchDelay = g.getSwitchDelay() >= 0 ? g.getSwitchDelay() : QAMain.getConfiguration().weapons.switchDelaySeconds;
        Long lastSwitch = QAMain.getPlayerState().getLastWeaponSwitch().get(player.getUniqueId());
        if (lastSwitch != null && System.currentTimeMillis() - lastSwitch < switchDelay * 1000)
            return true;

		int showdelay = ((int) (g.getDelayBetweenShotsInSeconds() * 1000));

		 return (g.getLastShotForGun().containsKey(player.getUniqueId())
				&& (System.currentTimeMillis() - g.getLastShotForGun().get(player.getUniqueId()) < showdelay));
	}
}
