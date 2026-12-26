package me.zombie_striker.qg.listener;

import me.zombie_striker.customitemmanager.CustomItemManager;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.hooks.ViaVersionHook;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.ErrorReporter;
import org.bukkit.Sound;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scoreboard.Scoreboard;

/**
 * Custom items lying on the ground.
 */
public class ItemDropListener implements Listener {
	private final QAMain plugin;

	public ItemDropListener(QAMain plugin) {
		this.plugin = plugin;
	}

	@SuppressWarnings({"deprecation", "unchecked"})
	@EventHandler
	public void onPickup(PlayerPickupItemEvent e) {
		if (e.isCancelled())
			return;
		if (QualityArmory.isCustomItem(e.getItem().getItemStack())) {
			if (QAMain.getConfiguration().resourcepack.enabled && !QAMain.getResourcepacks().isBypassing(e.getPlayer().getName())
					&& !QAMain.getResourcepacks().hasAccepted(e.getPlayer().getUniqueId())) {
				QualityArmory.sendResourcepack(e.getPlayer(), true);
			}

			if (QualityArmory.isGun(e.getItem().getItemStack())) {
				Gun g = QualityArmory.getGun(e.getItem().getItemStack());
				if (QAMain.getIntegrations().hasViaVersion()) try {
					if (QAMain.getConfiguration().resourcepack.autoDetectVersion && !QAMain.getConfiguration().general.versionOverride.equalsIgnoreCase("1.8")) {
						if (com.viaversion.viaversion.api.Via.getAPI()
								.getPlayerVersion(e.getPlayer()) < ViaVersionHook.VIAVERSION_1_8) {
							if (!g.is18Support()) {
								for (Gun g2 : QAMain.getItemRegistry().getGuns().values()) {
									if (g2.is18Support()) {
										if (g2.getDisplayName().equals(g.getDisplayName())) {
											e.getItem().setItemStack(CustomItemManager.getItemType("gun").getItem(g2.getItemData().getMat(), g2.getItemData().getData(), g2.getItemData().getVariant()));
											QAMain.DEBUG("Custom-validation check 1");
											return;
										}
									}
								}
								// If there is no exact match for 1.8, get the closest gun that uses the same
								// ammo type.
								for (Gun g2 : QAMain.getItemRegistry().getGuns().values()) {
									if (g2.is18Support()) {
										if (g2.getAmmoType().equals(g.getAmmoType())) {
											e.getItem().setItemStack(CustomItemManager.getItemType("gun").getItem(g2.getItemData().getMat(), g2.getItemData().getData(), g2.getItemData().getVariant()));
											QAMain.DEBUG("Custom-validation check 2");
											return;
										}
									}
								}
							}
						} else {
							if (com.viaversion.viaversion.api.Via.getAPI()
									.getPlayerVersion(e.getPlayer()) >= ViaVersionHook.VIAVERSION_1_8) {
								if (g.is18Support()) {
									for (Gun g2 : QAMain.getItemRegistry().getGuns().values()) {
										if (!g2.is18Support()) {
											if (g2.getDisplayName().equals(g.getDisplayName())) {
												e.getItem().setItemStack(CustomItemManager.getItemType("gun").getItem(g2.getItemData().getMat(), g2.getItemData().getData(), g2.getItemData().getVariant()));
												QAMain.DEBUG("Custom-validation check 3");
												return;
											}
										}
									}
									// If there is no exact match for 1.8, get the closest gun that uses the same
									// ammo type.
									for (Gun g2 : QAMain.getItemRegistry().getGuns().values()) {
										if (!g2.is18Support()) {
											if (g2.getAmmoType().equals(g.getAmmoType())) {
												e.getItem().setItemStack(CustomItemManager.getItemType("gun").getItem(g2.getItemData().getMat(), g2.getItemData().getData(), g2.getItemData().getVariant()));
												QAMain.DEBUG("Custom-validation check 4");
												return;
											}
										}
									}
								}
							}
						}
					}
				} catch (RuntimeException | LinkageError e4) {
					ErrorReporter.report("checking the client version with ViaVersion", e4);
				}
				if (QAMain.getConfiguration().limiter.primary.enabled)
					if (QualityArmory.isOverLimitForPrimaryWeapons(g, e.getPlayer()))
						e.setCancelled(true);
				return;
			}

			if (QualityArmory.isAmmo(e.getItem().getItemStack())) {
				QualityArmory.addAmmoToInventory(e.getPlayer(), QAMain.getItemRegistry().getAmmo().get(MaterialStorage.getMS(e.getItem().getItemStack())),
						e.getItem().getItemStack().getAmount());
				e.setCancelled(true);
				e.getItem().remove();
				e.getPlayer().playSound(e.getPlayer().getLocation(),
						Compat.MODERN_SOUNDS ? Sound.ENTITY_ITEM_PICKUP : Sound.valueOf("CLICK"), 0.2f, 1);
			}
		}
	}

	@EventHandler
	public void onDrop(ItemSpawnEvent event) {
		ItemStack item = event.getEntity().getItemStack();

		if (QualityArmory.isGun(item)) {
			Gun g = QualityArmory.getGun(item);
			if (g == null) return;

			if (g.getGlow() != null && plugin.getGlowScoreboards() != null) {
				for (Scoreboard s : plugin.getGlowScoreboards())
					if (s.getTeam("QA_" + g.getGlow().name()) != null)
						s.getTeam("QA_" + g.getGlow().name()).addEntry(event.getEntity().getUniqueId().toString());

				QAMain.DEBUG("Added Glow");
				event.getEntity().setGlowing(true);
			}
		}
	}
}
