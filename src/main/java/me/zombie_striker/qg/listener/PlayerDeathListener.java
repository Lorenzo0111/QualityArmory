package me.zombie_striker.qg.listener;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.utils.GunUtil;
import me.zombie_striker.qg.handlers.IronsightsHandler;
import me.zombie_striker.qg.items.ItemState;
import me.zombie_striker.qg.miscitems.*;
import me.zombie_striker.qg.utils.Compat;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;

/**
 * Death messages, drops and the state that is reset when a player dies.
 */
public class PlayerDeathListener implements Listener {

	@EventHandler
	public void onDeathChat(PlayerDeathEvent e) {
		if (QAMain.getConfiguration().combat.deathMessages.enabled) {
			if (e.getEntity().getKiller() != null && e.getEntity().getKiller() instanceof Player) {
				Player killer = e.getEntity().getKiller();
				if (e.getDeathMessage() != null && e.getDeathMessage().contains(" using ")) {
					Gun base = IronsightsHandler.getGunUsed(killer);
					if (base != null) {
						e.setDeathMessage(base.getDeathMessage()
								.replace("%player%", e.getEntity().getDisplayName())
								.replace("%killer%", killer.getDisplayName())
								.replace("%name%", base.getDisplayName())
						);
					}
				}
			}
		}
	}

	@SuppressWarnings("deprecation")
	@EventHandler(priority = EventPriority.HIGH)
	public void onDeath(PlayerDeathEvent e) {
		if (ThrowableItemRegistry.containsKey(e.getEntity())) {
			ThrowableItems.ThrowableHolder holder = ThrowableItemRegistry.get(e.getEntity());

			ItemStack grenadeStack = null;
			Grenade grenade = null;

			for (ItemStack drop : new ArrayList<>(e.getDrops())) {
				if (QualityArmory.isMisc(drop)) {
					CustomBaseObject misc = QualityArmory.getMisc(drop);
					if (misc instanceof Grenade && misc.equals(holder.getGrenade())) {
						grenadeStack = drop;
						grenade = (Grenade) misc;
						e.getDrops().remove(drop);
						break;
					}
				}
			}

			if (grenadeStack != null) {
				if (!grenade.throwGrenade(e.getEntity(), null)) {
					// Explosions are not allowed here: drop the disarmed grenade like any other item
					e.getDrops().add(grenadeStack);
				} else {
					if (grenadeStack.getAmount() > 1) {
						ItemStack remaining = grenadeStack.clone();
						remaining.setAmount(grenadeStack.getAmount() - 1);
						e.getDrops().add(remaining);
					}

					QAMain.DEBUG("Forced throw of armed grenade on player death");
				}
			}
		}

		for (ItemStack is : new ArrayList<>(e.getDrops())) {
			if (is == null)
				continue;
			if (QualityArmory.isIronSights(is)) {
				e.getDrops().remove(is);
				QAMain.DEBUG("Removing IronSights");
			} else if (Gun.isReloading(is) && QualityArmory.getGun(is) != null) {
				Gun g = QualityArmory.getGun(is);
				ItemMeta im = is.getItemMeta();
				im.setDisplayName(g.getDisplayName());
				is.setItemMeta(im);
				ItemState.setReloading(is, false);
				QAMain.DEBUG("Removed Reloading suffix");
			}
		}

		if (QAMain.getConfiguration().ui.showAmmoInXpBar) {
			e.setDroppedExp(0);
			e.setNewTotalExp(0);
		}

		if (Compat.OFFHAND && e.getDeathMessage() != null && e.getEntity().getKiller() != null
				&& e.getDeathMessage().contains(QualityArmory.getIronSightsItemStack().getItemMeta().getDisplayName())) {
			ItemStack killerGun = e.getEntity().getKiller().getInventory().getItemInOffHand();
			if (killerGun != null && killerGun.hasItemMeta()) {
				e.setDeathMessage(e.getDeathMessage().replace(QualityArmory.getIronSightsItemStack().getItemMeta().getDisplayName(),
						killerGun.getItemMeta().getDisplayName()));
				QAMain.DEBUG("Removing ironsights from death message and replaced with gun's name");
			}
		}
		QAMain.getPlayerState().getBleedoutMultiplier().remove(e.getEntity().getUniqueId());
		GunUtil.stopRapidFire(e.getEntity());
		QAMain.getPlayerState().getRecoilCounter().remove(e.getEntity().getUniqueId());
		QAMain.getPlayerState().getBloodLevel().put(e.getEntity().getUniqueId(), QAMain.getConfiguration().combat.bleeding.initialBloodLevel);

		if (e.getEntity().getKiller() instanceof Player) {
			Player killer = e.getEntity().getKiller();
			if (QualityArmory.isGun(killer.getItemInHand()) || QualityArmory.isIronSights(killer.getItemInHand())) {
				QAMain.DEBUG(() -> "This player \"" + e.getEntity().getName() + "\" was killed by a player with a gun");
			} else if (QualityArmory.isCustomItem(e.getEntity().getItemInHand())) {
				QAMain.DEBUG(() -> "This player \"" + e.getEntity().getName() + "\" was killed by a player, but not with a gun");
			}
		}
	}

	@EventHandler
	public void onDeath(PlayerRespawnEvent e) {
		QAMain.getPlayerState().getBleedoutMultiplier().remove(e.getPlayer().getUniqueId());
		QAMain.getPlayerState().getBloodLevel().put(e.getPlayer().getUniqueId(), QAMain.getConfiguration().combat.bleeding.initialBloodLevel);
	}
}
