package me.zombie_striker.qg.handlers;

import me.zombie_striker.customitemmanager.CustomItemManager;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.utils.GunUtil;

import me.zombie_striker.qg.listener.QAListener;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

public class Update19Events implements Listener {

	@EventHandler
	@SuppressWarnings("deprecation")
	public void onAnvil(PrepareAnvilEvent e) {
		if(CustomItemManager.isUsingCustomData())
			return;
		if (QualityArmory.isCustomItem(e.getResult())) {
			ItemStack newi = e.getResult();
			newi.setDurability((short) QualityArmory.findSafeSpot(e.getResult(), false,QAMain.overrideURL));
			e.setResult(newi);
		}
		for (ItemStack is : e.getInventory().getContents()) {
			if (is != null && QualityArmory.isCustomItem(is)) {
				e.setResult(new ItemStack(Material.AIR));
				return;
			}
		}
	}

	@EventHandler
	public void onItemHandSwap(PlayerSwapHandItemsEvent e) {
		if (QAMain.reloadOnF || QAMain.reloadOnFOnly) {
			if (QualityArmory.isIronSights(e.getOffHandItem())) {
				e.setCancelled(true);
				IronsightsHandler.unAim(e.getPlayer());
				GunUtil.stopRapidFire(e.getPlayer());
				return;
			} else if (QualityArmory.isGun(e.getMainHandItem())) {
				// A gun is in the offhand while not aiming, which shouldn't happen.
				// Let the player get it back instead of leaving it stuck there.
				GunUtil.stopRapidFire(e.getPlayer());
				if (QualityArmory.isGun(e.getOffHandItem())) {
					// Swapping would just put the main hand gun in the offhand:
					// move the offhand gun to a free inventory slot instead.
					e.setCancelled(true);
					int slot = e.getPlayer().getInventory().firstEmpty();
					if (slot != -1) {
						e.getPlayer().getInventory().setItem(slot, e.getMainHandItem());
						e.getPlayer().getInventory().setItemInOffHand(null);
					}
				}
				return;
			}
			Gun g = null;
			if (QualityArmory.isIronSights(e.getOffHandItem())) {
					if (QualityArmory.isGun(e.getMainHandItem()))
						g = QualityArmory.getGun(e.getMainHandItem());
			} else {
					if (QualityArmory.isGun(e.getOffHandItem()))
						g = QualityArmory.getGun(e.getOffHandItem());

			}
			if (g != null) {
				e.setCancelled(true);
				QAListener.reload(e.getPlayer(),g);
				GunUtil.stopRapidFire(e.getPlayer());
			}

		} else {
			Gun g = null;
			if(((g=QualityArmory.getGun(e.getOffHandItem()))!=null) || (g= QualityArmory.getGun(e.getMainHandItem()))!=null){
				if(g.hasIronSights() && e.getPlayer().isSneaking()){
					e.setCancelled(true);
					return;
				}
			}
			if (QualityArmory.isGun(e.getOffHandItem())) {
				e.setCancelled(true);
				return;
			}
			if (QualityArmory.isIronSights(e.getOffHandItem())) {
				e.setCancelled(true);
				return;
			}
			/*
			 * if (e.getOffHandItem() != null && QualityArmory.isGun(e.getOffHandItem())) {
			 * e.setCancelled(true); return; }
			 */
		}
	}

	@SuppressWarnings("deprecation")
	@EventHandler
	public void onSwig(PlayerAnimationEvent e) {
		if (e.getAnimationType() == PlayerAnimationType.ARM_SWING) {
			try {
				if (e.getPlayer().getItemInHand() != null
						&& QualityArmory.isGun(e.getPlayer().getInventory().getItemInMainHand()))
					e.setCancelled(true);
				if (e.getPlayer().getInventory().getItemInOffHand() != null
						&& QualityArmory.isGun(e.getPlayer().getInventory().getItemInOffHand()))
					e.setCancelled(true);
			} catch (Error | Exception re) {
			}
		}
	}
}
