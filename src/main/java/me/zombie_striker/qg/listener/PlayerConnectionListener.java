package me.zombie_striker.qg.listener;

import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.guns.chargers.ChargingManager;
import me.zombie_striker.qg.guns.reloaders.ReloadingManager;
import me.zombie_striker.qg.guns.utils.GunRefillerRunnable;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

/**
 * Player state on join and quit, and the location used for recoil.
 */
public class PlayerConnectionListener implements Listener {
	private final QAMain plugin;

	public PlayerConnectionListener(QAMain plugin) {
		this.plugin = plugin;
	}

	@EventHandler
	public void onJoin(final PlayerJoinEvent e) {
		if (XReflection.MINOR_NUMBER == 7) {
			Bukkit.broadcastMessage(
					QAMain.getMessages().general.prefix + " QualityArmory does not support versions older than 1.9, and may crash clients");
			Bukkit.broadcastMessage(
					"Since there is no reason to stay on outdated updates, (1.7 and 1.8 has quite a number of exploits) update your server.");
			if (QAMain.getConfiguration().resourcepack.enabled) {
				QAMain.getConfiguration().resourcepack.enabled = false;
				Bukkit.broadcastMessage(QAMain.getMessages().general.prefix + ChatColor.RED + " Disabling resourcepack.");
			}
		}
		if (QAMain.getConfiguration().features.enableGlowEffects) {
			new FoliaRunnable() {

				@Override
				public void run() {
					if (e.getPlayer().getScoreboard() != null
							&& !plugin.getGlowScoreboards().contains(e.getPlayer().getScoreboard())) {
						plugin.getGlowScoreboards().add(QAMain.registerGlowTeams(e.getPlayer().getScoreboard()));
					}
				}
			}.runTaskLater(plugin, e.getPlayer(), 20 * 15);
		}

		if (QAMain.getConfiguration().resourcepack.enabled && QAMain.getConfiguration().resourcepack.sendOnJoin.enabled) {
			QualityArmory.sendResourcepack(e.getPlayer(), QAMain.getConfiguration().resourcepack.sendOnJoin.title);
		} else {
			for (ItemStack i : e.getPlayer().getInventory().getContents()) {
				if (i != null && (QualityArmory.isGun(i) || QualityArmory.isAmmo(i) || QualityArmory.isMisc(i))) {
					if (QAMain.getConfiguration().resourcepack.enabled && !QAMain.getResourcepacks().hasAccepted(e.getPlayer().getUniqueId())) {
						new FoliaRunnable() {

							@Override
							public void run() {
								QualityArmory.sendResourcepack(e.getPlayer(), false);
							}

						}.runTaskLater(plugin, e.getPlayer(), 0);
					}
					break;
				}
			}
		}
	}

	@EventHandler
	public void onQuit(final PlayerQuitEvent e) {
		QAMain.getResourcepacks().onQuit(e.getPlayer().getUniqueId());
		// Also cancels the player's timers: Folia retires them on quit without running them
		QAMain.getPlayerState().onQuit(e.getPlayer().getUniqueId());
		GunRefillerRunnable.removeAllFor(e.getPlayer().getUniqueId());
		// Elsewhere their tasks still run and clear the state. Clearing it now would let a task of before the quit
		// end a charge or reload started after joining again
		if (FoliaRunnable.isFolia()) {
			ChargingManager.handlers.values().forEach(handler -> handler.onQuit(e.getPlayer().getUniqueId()));
			ReloadingManager.handlers.values().forEach(handler -> handler.onQuit(e.getPlayer().getUniqueId()));
		}

		if (Compat.OFFHAND && QualityArmory.isIronSights(e.getPlayer().getInventory().getItemInHand())) {
			e.getPlayer().getInventory().setItemInMainHand(e.getPlayer().getInventory().getItemInOffHand());
			e.getPlayer().getInventory().setItemInOffHand(new ItemStack(Material.AIR));
		}
	}

	@EventHandler
	public void onMove(PlayerMoveEvent e) {
		QAMain.getPlayerState().getLastMoveLocation().put(e.getPlayer().getUniqueId(), e.getTo());
	}
}
