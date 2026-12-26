package me.zombie_striker.qg.guns.reloaders;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;
import me.zombie_striker.qg.utils.FoliaRunnable;
import me.zombie_striker.qg.utils.Compat;
import java.util.UUID;

import me.zombie_striker.qg.api.QualityArmory;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.utils.WeaponSounds;

public class SingleBulletReloader implements ReloadingHandler {

	Set<UUID> timeR = ConcurrentHashMap.newKeySet();

	@Override
	public boolean isReloading(Player player) {
		return timeR.contains(player.getUniqueId());
	}

	@Override
	public double reload(final Player player, Gun g, int amountReloading) {
		timeR.add(player.getUniqueId());
		double time = (g.getReloadTime()) / g.getMaxBullets();
		double time2 = time * amountReloading;
		for (int i = 0; i < amountReloading; i++) {
			final int finalI = i;
			new FoliaRunnable() {
				int temp = player.getInventory().getHeldItemSlot();
				@Override
				public void run() {
					if(player.getInventory().getHeldItemSlot()!=temp)
						return;
					QualityArmory.sendHotbarGunAmmoCount(player, g, player.getInventory().getItemInMainHand(), true, g.getMaxBullets()-amountReloading+finalI, g.getMaxBullets());
					if (Compat.WORLD_SOUND_BY_NAME) {
						player.getWorld().playSound(player.getLocation(),g.getReloadingSound(), 1, 1f);
					} else {
						player.getWorld().playSound(player.getLocation(), Sound.valueOf("PISTON_EXTEND"), 5, 4f);
						player.getWorld().playSound(player.getLocation(), Sound.valueOf("DIG_SAND"), 8, 1.4f);
					}
				}
			}.runTaskLater(QAMain.getInstance(), player, (int) (time * i * 20));
		}
		new FoliaRunnable() {
			@Override
			public void run() {
				timeR.remove(player.getUniqueId());

			}
		}.runTaskLater(QAMain.getInstance(), player, (int) (time2 * 20) + 5);
		return time2;
	}

	@Override
	public String getName() {

		return ReloadingManager.SINGLE_RELOAD;
	}

	@Override
	public String getDefaultReloadingSound() {
		return WeaponSounds.RELOAD_BULLET.getSoundName();
	}

	@Override
	public void onQuit(UUID player) {
		timeR.remove(player);
	}
}
