package me.zombie_striker.qg.listener;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.handling.GunHandling;
import me.zombie_striker.qg.guns.utils.GunUtil;
import me.zombie_striker.qg.guns.utils.WeaponSounds;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.ErrorReporter;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

/**
 * Reloading and unloading guns by dropping them.
 */
public class WeaponReloadListener implements Listener {
	private final QAMain plugin;

	public WeaponReloadListener(QAMain plugin) {
		this.plugin = plugin;
	}

	@EventHandler(priority = EventPriority.LOW)
	public void onDropReload(PlayerDropItemEvent e) {
		if (QAMain.getPlayerState().getIgnoredDropReloads().contains(e.getPlayer().getUniqueId()))
			return;

		ItemStack droppedItem = e.getItemDrop().getItemStack();

		Gun g = QualityArmory.getGun(droppedItem);
		if (g == null && QualityArmory.isIronSights(droppedItem))
			g = QualityArmory.getGun(e.getPlayer().getInventory().getItemInOffHand());

		if (g == null) return;

		Gun finalG = g;
		if (QAMain.getConfiguration().weapons.controls.unloadOnDrop) {
			e.setCancelled(true);

			QAMain.getPlayerState().getIgnoredClicks().add(e.getPlayer().getUniqueId());

			FoliaRunnable.runEntityTaskLater(plugin, e.getPlayer(), () -> {
				QAMain.getPlayerState().getIgnoredClicks().remove(e.getPlayer().getUniqueId());

				if (e.getPlayer().isSneaking()) unloadAll(e.getPlayer(), finalG);
				else unloadOne(e.getPlayer(), finalG);
			}, 2L);
		} else if (QAMain.getConfiguration().weapons.controls.reloadOnDrop && !QAMain.getConfiguration().weapons.controls.reloadOnlyOnOffhandSwap) {
			e.setCancelled(true);

			QAMain.getPlayerState().getIgnoredClicks().add(e.getPlayer().getUniqueId());

			FoliaRunnable.runEntityTaskLater(plugin, e.getPlayer(), () -> {
				QAMain.getPlayerState().getIgnoredClicks().remove(e.getPlayer().getUniqueId());
				reload(e.getPlayer(), finalG);
			}, 2L);
		}
	}

	@SuppressWarnings("deprecation")
	@EventHandler
	public void onDrop(final PlayerDropItemEvent e) {
		if (e.isCancelled())
			return;

		if (QualityArmory.isIronSights(e.getItemDrop().getItemStack())) {
			e.setCancelled(true);
			if (!QAMain.getConfiguration().weapons.ironsights.rightClick)
				return;
		}

		if (QAMain.getConfiguration().weapons.ironsights.rightClick) {
			if (e.getPlayer().getItemInHand() != null && (QualityArmory.isGun(e.getItemDrop().getItemStack())
					|| QualityArmory.isIronSights(e.getItemDrop().getItemStack()))) {
				if (e.getItemDrop().getItemStack().getAmount() == 1) {
					try {
						boolean dealtWithDrop = false;
						if (QualityArmory.isIronSights(e.getItemDrop().getItemStack())) {
							e.getItemDrop().setItemStack(e.getPlayer().getInventory().getItemInOffHand());
							e.getPlayer().getInventory().setItemInOffHand(null);
							dealtWithDrop = true;
						}
						if (e.getPlayer().getItemInHand().getType() != e.getItemDrop().getItemStack().getType()
								|| e.getPlayer().getItemInHand().getDurability() != e.getItemDrop().getItemStack()
								.getDurability()) {
							return;
						}
						Gun g = QualityArmory.getGun(e.getItemDrop().getItemStack());
						if (g != null) {
							QAMain.DEBUG("Dropped gun is a gun. Checking for has ammo");
							if (!dealtWithDrop) {
								if (e.getPlayer().getItemInHand().getType() != Material.AIR) {
									if ((g.getMaxBullets() - 1) == Gun.getAmount(e.getPlayer())) {
										QAMain.DEBUG("Player is full on ammo. Don't reload");
										return;
									}
								}
							}
							if (GunUtil.hasAmmo(e.getPlayer(), g)) {
								QAMain.DEBUG("Has ammo. doing checks");
								e.setCancelled(true);

								final Gun gk = g;
								new FoliaRunnable() {
									@Override
									public void run() {
										QAMain.DEBUG("Reloaded after one tick");
										GunUtil.basicReload(gk, e.getPlayer(), gk.hasUnlimitedAmmo());
									}
								}.runTaskLater(plugin, e.getPlayer(), 1);
							}
						}

					} catch (LinkageError e2) {
						ErrorReporter.report("reloading a dropped gun", e2);
					}
				}
			}
		}

	}

	public static void reload(Player player, Gun g) {
		if (GunHandling.clearJam(player, g)) return;
		if (g.playerHasAmmo(player)) {
			g.reload(player);
		}
	}

	public static void unloadOne(Player player, Gun g) {
		int currentAmmo = Gun.getAmount(player);
		if (currentAmmo <= 0) {
			QAMain.DEBUG("No ammo to unload");
			return;
		}

		QAMain.DEBUG(() -> "Unloading one bullet from " + g.getDisplayName());
		Gun.updateAmmo(g, player, currentAmmo - 1);

		if (g.getAmmoType() != null) {
			QAMain.DEBUG("Returning one bullet to player inventory");
			QualityArmory.addAmmoToInventory(player, g.getAmmoType(), 1);
		}

		playUnloadSound(player);
	}

	public static void unloadAll(Player player, Gun g) {
		int currentAmmo = Gun.getAmount(player);
		if (currentAmmo <= 0) {
			QAMain.DEBUG("No ammo to unload");
			return;
		}

		QAMain.DEBUG(() -> "Unloading all ammo from " + g.getDisplayName());
		Gun.updateAmmo(g, player, 0);

		if (g.getAmmoType() != null) {
			QAMain.DEBUG("Returning all ammo to player inventory");
			QualityArmory.addAmmoToInventory(player, g.getAmmoType(), currentAmmo);
		}

		playUnloadSound(player);
	}

	private static void playUnloadSound(Player player) {
		if (Compat.WORLD_SOUND_BY_NAME)
			player.getWorld().playSound(player.getLocation(), WeaponSounds.RELOAD_MAG_OUT.getSoundName(), 1, 0.8f);
		else
			player.getWorld().playSound(player.getLocation(), Sound.valueOf("CLICK"), 1, 0.8f);
	}
}
