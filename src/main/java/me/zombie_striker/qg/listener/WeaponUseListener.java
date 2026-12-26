package me.zombie_striker.qg.listener;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.CustomItemManager;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QACustomItemInteractEvent;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.attachments.AttachmentBase;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.utils.GunUtil;
import me.zombie_striker.qg.handlers.GunDamageHandler;
import me.zombie_striker.qg.handlers.IronsightsHandler;
import me.zombie_striker.qg.handlers.Update19OffhandChecker;
import me.zombie_striker.qg.miscitems.*;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.ErrorReporter;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

/**
 * Shooting, aiming and using custom items by clicking, sneaking or switching to them.
 */
public class WeaponUseListener implements Listener {
	private final QAMain plugin;

	public WeaponUseListener(QAMain plugin) {
		this.plugin = plugin;
	}

	@SuppressWarnings("deprecation")
	@EventHandler
	public void onHit(EntityDamageByEntityEvent e) {
		if (e.isCancelled())
			return;
		// Bullets and explosions are dealt in the name of the shooter, but they are not melee hits
		if (GunDamageHandler.isWeaponDamage())
			return;
		if (e.getDamager() instanceof Player) {
			Player d = (Player) e.getDamager();
			if ((e.getCause() == DamageCause.ENTITY_ATTACK || e.getCause() == DamageCause.ENTITY_SWEEP_ATTACK)) {
				if (QualityArmory.isMisc(d.getItemInHand())) {
					CustomBaseObject aa = QualityArmory.getMisc(d.getItemInHand());
					if (aa instanceof MeleeItems) {
						QAMain.DEBUG(() -> "Setting damage for " + aa.getName() + " to be equal to " + ((MeleeItems) aa).getDamage()
								+ ". was " + e.getDamage());
						e.setDamage(((MeleeItems) aa).getDamage());
					}
					if (aa.getSoundOnHit() != null) {
						e.getEntity().getWorld().playSound(e.getEntity().getLocation(), aa.getSoundOnHit(), aa.getSoundOnHitVolume(), 1);
					}
				}

				if (QAMain.getConfiguration().weapons.allowGunHitEntities && !QAMain.getPlayerState().getIgnoredClicks().contains(d.getUniqueId())) {
					Gun g = QualityArmory.getGun(d.getItemInHand());
					if (IronsightsHandler.isAiming(d)) g = IronsightsHandler.getGunUsed(d);

					if (g == null || !d.getLocation().getWorld().equals(e.getEntity().getLocation().getWorld())) return;

					double distance = d.getLocation().distance(e.getEntity().getLocation());
					if (distance >= QAMain.getConfiguration().weapons.hitDistance) return;

					QACustomItemInteractEvent event = new QACustomItemInteractEvent(d, g);
					Bukkit.getPluginManager().callEvent(event);
					if (event.isCancelled())
						return;

					QAMain.getPlayerState().getIgnoredClicks().add(d.getUniqueId());

					e.setCancelled(true);
					QAMain.DEBUG("Detected interact on entity, running LMB for " + g.getName());

					Gun finalG = g;
					FoliaRunnable.runEntityTaskLater(plugin, d, () -> {
						try {
							if (d.isOnline() && !d.isDead())
								finalG.onLMB(d, d.getItemInHand());
						} finally {
							// Must always be removed, or the player's guns stop responding to clicks
							QAMain.getPlayerState().getIgnoredClicks().remove(d.getUniqueId());
						}
					}, 1L);
				}
			}
		}
	}

	@SuppressWarnings({"deprecation"})
	@EventHandler(priority = EventPriority.LOWEST)
	public void onClick(final PlayerInteractEvent e) {
		// Prevent shooting/interaction immediately after unload/reload
		if (QAMain.getPlayerState().getIgnoredClicks().contains(e.getPlayer().getUniqueId())) {
			return;
		}

		QAMain.DEBUG(() -> "InteractEvent Called. Custom item used = " + QualityArmory.isCustomItem(e.getPlayer().getItemInHand()));
		if (!CustomItemManager.isUsingCustomData()) {
			QAMain.DEBUG("Custom Data Check");
			if (Compat.UNBREAKABLE_META) {
				if (QAMain.getConfiguration().items.enableUnbreaking && !QAMain.getConfiguration().features.enableIgnoreUnbreakingChecks)
					if (QualityArmory.isCustomItem(e.getPlayer().getItemInHand())) {
						if (!e.getPlayer().getItemInHand().getItemMeta().isUnbreakable()) {
							QAMain.DEBUG("A player is using a breakable item that reached being a gun!");
							// If the item is not a gun, but the item below it is
							int safeDurib = QualityArmory.findSafeSpot(e.getPlayer().getItemInHand(), true, QAMain.getConfiguration().resourcepack.overrideDefault)
									+ (QAMain.getConfiguration().resourcepack.overrideDefault ? 0 : 3);

							// if (e.getItem().getDurability() == 1) {
							QAMain.DEBUG(() -> "Safe Durib= " + (safeDurib) + "! ORG "
									+ e.getPlayer().getItemInHand().getDurability());
							ItemStack is = e.getPlayer().getItemInHand();
							is.setDurability((short) (safeDurib));
							e.getPlayer().setItemInHand(is);
						}
					}
			}

			if (Compat.UNBREAKABLE_META && Compat.OFFHAND) {
				if (QAMain.getConfiguration().items.enableUnbreaking && !QAMain.getConfiguration().features.enableIgnoreUnbreakingChecks)
					if (QualityArmory.isCustomItem(e.getPlayer().getInventory().getItemInOffHand())) {
						if (!e.getPlayer().getInventory().getItemInOffHand().getItemMeta().isUnbreakable()) {
							QAMain.DEBUG("A player is using a breakable item that reached being a gun!");
							// If the item is not a gun, but the item below it is
							int safeDurib = QualityArmory.findSafeSpot(e.getPlayer().getInventory().getItemInOffHand(),
									true, QAMain.getConfiguration().resourcepack.overrideDefault) + (QAMain.getConfiguration().resourcepack.overrideDefault ? 0 : 3);

							// if (e.getItem().getDurability() == 1) {
							QAMain.DEBUG(() -> "Safe Durib= " + (safeDurib) + "! ORG "
									+ e.getPlayer().getInventory().getItemInOffHand().getDurability());
							ItemStack is = e.getPlayer().getInventory().getItemInOffHand();
							is.setDurability((short) (safeDurib));
							e.getPlayer().getInventory().setItemInOffHand(is);
						}
					}
			}
		}

		CustomBaseObject object = null;
		if (!QualityArmory.isCustomItem(e.getPlayer().getItemInHand())) {
			ItemStack offhand = Update19OffhandChecker.getItemStackOFfhand(e.getPlayer());
			if (offhand == null || !QualityArmory.isCustomItem(offhand)) {
				return;
			} else {
				object = QualityArmory.getCustomItem(offhand);
			}
		} else {
			if (QualityArmory.isIronSights(e.getPlayer().getItemInHand())) {
				object = QualityArmory.getCustomItem(e.getPlayer().getInventory().getItemInOffHand());
			} else {
				object = QualityArmory.getCustomItem(e.getPlayer().getItemInHand());
			}
		}

		if (object == null)
			return;
		QAMain.DEBUG("It Is a custom item! = " + object.getName());

		QACustomItemInteractEvent event = new QACustomItemInteractEvent(e.getPlayer(), object);
		Bukkit.getPluginManager().callEvent(event);
		if (event.isCancelled())
			return;

		if (QAMain.getConfiguration().resourcepack.kickIfDenied && QAMain.getResourcepacks().getSentAt(e.getPlayer().getUniqueId()) != null
				&& System.currentTimeMillis() - QAMain.getResourcepacks().getSentAt(e.getPlayer().getUniqueId()) >= 3000) {
			// the player did not accept resourcepack, and got away with it
			e.setCancelled(true);
			e.getPlayer().kickPlayer(QAMain.getMessages().resourcepack.kickMessage);
			QAMain.DEBUG("Kick for custom resourcepack");
			return;
		}

		if (e.getItem() != null) {
			final ItemStack origin = e.getItem();
			final int slot = e.getPlayer().getInventory().getHeldItemSlot();
			if (!QAMain.isVersionHigherThan(1, 9)) {
				QAMain.DEBUG("1.8 item damage check");
				final ItemStack temp2 = Compat.OFFHAND ? e.getPlayer().getInventory().getItemInOffHand() : null;

				new FoliaRunnable() {
					@Override
					public void run() {
						if (origin.getDurability() != e.getPlayer().getItemInHand().getDurability()
								&& slot == e.getPlayer().getInventory().getHeldItemSlot()
								&& (e.getPlayer().getItemInHand() != null
								&& e.getPlayer().getItemInHand().getType() == origin.getType())) {
							if (Compat.OFFHAND && QualityArmory.isIronSights(e.getPlayer().getItemInHand())
									&& origin.getDurability() == e.getPlayer().getInventory().getItemInOffHand()
									.getDurability())
								return;
							if (temp2 != null
									&& temp2.getDurability() == e.getPlayer().getItemInHand().getDurability())
								return;
							e.getPlayer().setItemInHand(origin);
							QAMain.DEBUG(() -> "The item in the player's hand changed! Origin " + origin.getDurability() + " New "
									+ e.getPlayer().getItemInHand().getDurability());
						}

					}
				}.runTaskLater(plugin, e.getPlayer(), 0);
			}

			ItemStack usedItem = IronsightsHandler.getItemAiming(e.getPlayer());

			// Send the resourcepack if the player does not have it.
			if (QAMain.getConfiguration().resourcepack.enabled && !QAMain.getResourcepacks().hasAccepted(e.getPlayer().getUniqueId())) {
				QAMain.DEBUG("Player does not have resourcepack!");
				QualityArmory.sendResourcepack(e.getPlayer(), true);
			}

			if (IronsightsHandler.isAiming(e.getPlayer())) {
				QAMain.DEBUG("Player is aiming!");
				{
					if ((e.getAction() == Action.RIGHT_CLICK_AIR
							|| e.getAction() == Action.RIGHT_CLICK_BLOCK) == (!QAMain.getConfiguration().features.swapReloadAndShootingControls)) {
						if (!isHandInteractable(e))
							e.setCancelled(true);
						Gun g = IronsightsHandler.getGunUsed(e.getPlayer());
						QAMain.DEBUG(() -> "Swapping " + g.getName() + " from offhand to main hand to reload!");
						if (QAMain.getPlayerState().getRapidFireTasks().containsKey(e.getPlayer().getUniqueId()))
							QAMain.getPlayerState().getRapidFireTasks().remove(e.getPlayer().getUniqueId()).cancel();
						IronsightsHandler.unAim(e.getPlayer());
						if (QAMain.getConfiguration().weapons.ironsights.rightClick || !e.getPlayer().isSneaking()) {
							QAMain.toggleNightvision(e.getPlayer(), g, false);
						}
						if (QAMain.getConfiguration().weapons.ironsights.rightClick)
							return;
					}
				}
			}
			if (Compat.OFFHAND && !IronsightsHandler.isAiming(e.getPlayer()) && e.getItem().equals(event.getPlayer().getInventory().getItemInOffHand())) {
				e.setCancelled(true);
				return;
			}

			CustomBaseObject qaItem = QualityArmory.getCustomItem(usedItem);
			if (qaItem != null) {
				QAMain.DEBUG(() -> qaItem.getName() + " item is being used!");
				if (e.getAction() == Action.LEFT_CLICK_AIR || e.getAction() == Action.LEFT_CLICK_BLOCK) {
					if (qaItem.onLMB(e.getPlayer(), usedItem))
						e.setCancelled(true);
				} else {
					// Let the player use doors, trapdoors, buttons and levers instead of firing/reloading
					if (qaItem instanceof Gun && isHandInteractable(e)) {
						QAMain.DEBUG(() -> "Skipping RMB because block is interactable: " + e.getClickedBlock().getType().name());
						return;
					}
					if (qaItem.onRMB(e.getPlayer(), usedItem))
						e.setCancelled(true);
				}
			}
		}
	}

	/**
	 * Whether the event is a non-sneaking right-click on a block the player can operate by hand
	 * (doors, trapdoors, buttons, levers). Iron doors and trapdoors are excluded since they
	 * cannot be opened by hand.
	 */
	private static boolean isHandInteractable(PlayerInteractEvent e) {
		if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null || e.getPlayer().isSneaking())
			return false;
		Material type = e.getClickedBlock().getType();
		return QAMain.getBlockRules().isInteractable(type) && !type.name().startsWith("IRON_");
	}

	@SuppressWarnings("deprecation")
	@EventHandler(priority = EventPriority.MONITOR)
	public void onClickMONITOR(final PlayerInteractEvent e) {
		if (e.isCancelled())
			return;
		if (QAMain.getConfiguration().features.enableIgnoreSkipForBasegameItems)
			return;

		if (Compat.OFFHAND && e.getHand() == org.bukkit.inventory.EquipmentSlot.OFF_HAND)
			return;

		if (!CustomItemManager.isUsingCustomData()) {
			if (e.getPlayer().getItemInHand() != null && !QualityArmory.isCustomItem(e.getPlayer().getItemInHand())) {
				QAMain.DEBUG("Item is not any valid item - mainhand");
				if (QualityArmory.isCustomItemNextId(e.getPlayer().getItemInHand())) {
					QAMain.DEBUG("A player is using a non-gun item, but may reach the textures of one!");
					// If the item is not a gun, but the item below it is
					int safeDurib = QualityArmory.findSafeSpot(e.getPlayer().getItemInHand(), true, QAMain.getConfiguration().resourcepack.overrideDefault)
							+ (QAMain.getConfiguration().resourcepack.overrideDefault ? 0 : 3);

					// if (e.getItem().getDurability() == 1) {
					QAMain.DEBUG(() -> "Safe Durib= " + (safeDurib) + "! ORG " + e.getPlayer().getItemInHand().getDurability());
					ItemStack is = e.getPlayer().getItemInHand();
					is.setDurability((short) (safeDurib));
					is = Gun.addCalulatedExtraDurib(is, safeDurib - e.getPlayer().getItemInHand().getDurability());
					e.getPlayer().setItemInHand(is);
					// }
				}
			}
			if (Update19OffhandChecker.supportOffhand(e.getPlayer())) {
				if (e.getPlayer().getInventory().getItemInOffHand() != null
						&& !QualityArmory.isCustomItem(e.getPlayer().getInventory().getItemInOffHand())) {
					QAMain.DEBUG("Item is not any valid item - offhand");
					if (QualityArmory.isCustomItemNextId(e.getPlayer().getInventory().getItemInOffHand())) {
						QAMain.DEBUG("A player is using a non-gun item, but may reach the textures of one!");
						// If the item is not a gun, but the item below it is
						int safeDurib = QualityArmory.findSafeSpot(e.getPlayer().getInventory().getItemInOffHand(), true,
								QAMain.getConfiguration().resourcepack.overrideDefault) + (QAMain.getConfiguration().resourcepack.overrideDefault ? 0 : 3);

						// if (e.getItem().getDurability() == 1) {
						QAMain.DEBUG(() -> "Safe Durib= " + (safeDurib) + "! ORG "
								+ e.getPlayer().getInventory().getItemInOffHand().getDurability());
						ItemStack is = e.getPlayer().getInventory().getItemInOffHand();
						is.setDurability((short) (safeDurib));
						is = Gun.addCalulatedExtraDurib(is,
								safeDurib - e.getPlayer().getInventory().getItemInOffHand().getDurability());
						e.getPlayer().getInventory().setItemInOffHand(is);
						// }
					}
				}
			}
		}

	}

	@EventHandler
	public void onInteractEntity(PlayerInteractEntityEvent e) {
		if (e.isCancelled())
			return;

		if (!(e.getRightClicked() instanceof Player))
			return;

		Player healer = e.getPlayer();
		Player target = (Player) e.getRightClicked();

		ItemStack inHand = healer.getItemInHand();
		if (!QualityArmory.isMisc(inHand))
			return;

		CustomBaseObject misc = QualityArmory.getCustomItem(inHand);
		if (!(misc instanceof MedKit))
			return;

		MedKit medKit = (MedKit) misc;

		if (medKit.useOn(healer, target, inHand)) {
			e.setCancelled(true);
			QAMain.getPlayerState().getIgnoredClicks().add(healer.getUniqueId());

			FoliaRunnable.runTaskLater(plugin, () -> QAMain.getPlayerState().getIgnoredClicks().remove(healer.getUniqueId()), 2L);
		}
	}

	@SuppressWarnings("deprecation")
	@EventHandler
	public void onShift(final PlayerToggleSneakEvent e) {
		if (e.isCancelled())
			return;

		if (QualityArmory.isCustomItem(e.getPlayer().getItemInHand())) {
			CustomBaseObject base = QualityArmory.getCustomItem(e.getPlayer().getItemInHand());
			if (base != null)
				base.onShift(e.getPlayer(), e.getPlayer().getItemInHand(), e.isSneaking());
		}

		if (!QAMain.getConfiguration().weapons.ironsights.rightClick && Compat.OFFHAND) {
			QAMain.DEBUG("Sneak Toggle Called");
			try {
				if (e.isSneaking()) {
					if (QualityArmory.isGun(e.getPlayer().getItemInHand())) {
						QAMain.DEBUG("Is Sneaking with gun in main hand");
						if ((QualityArmory.isCustomItem(e.getPlayer().getInventory().getItemInOffHand())) && !QualityArmory.isIronSights(e.getPlayer().getInventory().getItemInOffHand())) {
							Gun g = QualityArmory.getGun(e.getPlayer().getItemInHand());
							CustomBaseObject offhandObj = QualityArmory.getCustomItem(e.getPlayer().getInventory().getItemInOffHand());
							if (g != offhandObj)
								e.getPlayer().getInventory().addItem(e.getPlayer().getInventory().getItemInOffHand());
							e.getPlayer().getInventory().setItemInOffHand(null);
							QAMain.DEBUG(() -> "Removing custom item from offhand when it shouldn't be there. Custom item = " + offhandObj.getName());
						}
					}
					Gun g = QualityArmory.getGun(e.getPlayer().getItemInHand());
					if (g != null) {
						QAMain.DEBUG(() -> "Gun used " + g.getName() + " attach?= " + (g instanceof AttachmentBase));
						if (g.hasIronSights()) {
							QAMain.DEBUG("Gun has ironsights");
							{
								if (!e.getPlayer().getItemInHand().hasItemMeta()
										|| !e.getPlayer().getItemInHand().getItemMeta().hasDisplayName()
										|| Gun.isReloading(e.getPlayer().getItemInHand()))
									return;

								IronsightsHandler.aim(e.getPlayer());
								new FoliaRunnable() {
									@Override
									public void run() {
										MaterialStorage ms1 = MaterialStorage.getMS(e.getPlayer().getItemInHand());
										MaterialStorage ms2 = MaterialStorage.getMS(e.getPlayer().getInventory().getItemInOffHand());
										if (ms2 == ms1) {
											e.getPlayer().getInventory().setItemInOffHand(null);
											QAMain.DEBUG("Item Duped. Got Rid of using offhand override (code=1)");
										}
									}
								}.runTaskLater(plugin, e.getPlayer(), 1);
							}
						}
					}
				} else {
					if (IronsightsHandler.isAiming(e.getPlayer())) {
						new FoliaRunnable() {

							@Override
							public void run() {
								MaterialStorage ms1 = MaterialStorage.getMS(e.getPlayer().getItemInHand());
								MaterialStorage ms2 = MaterialStorage.getMS(e.getPlayer().getInventory().getItemInOffHand());

								if (ms2 == ms1) {
									e.getPlayer().getInventory().setItemInOffHand(null);
									QAMain.DEBUG("Item Duped. Got Rid of using offhand override (code=2)");
								}
							}
						}.runTaskLater(plugin, e.getPlayer(), 5);

						IronsightsHandler.unAim(e.getPlayer());
						QAMain.DEBUG("Swap gun back to main hand");
					}
				}
			} catch (RuntimeException e2) {
				ErrorReporter.report("moving the gun to the off hand to aim", e2);
			}
		}

	}

	@EventHandler
	public void swap(PlayerItemHeldEvent e) {
		if (e.isCancelled())
			return;
		ItemStack prev = e.getPlayer().getInventory().getItem(e.getPreviousSlot());
		ItemStack newslot = e.getPlayer().getInventory().getItem(e.getNewSlot());
		if (QualityArmory.isIronSights(prev) && QualityArmory.isCustomItem(e.getPlayer().getInventory().getItemInOffHand())) {
			int ammoCount = Gun.getAmount(e.getPlayer());

			e.getPlayer().getInventory().setItem(e.getPreviousSlot(), e.getPlayer().getInventory().getItemInOffHand());
			e.getPlayer().getInventory().setItemInOffHand(null);
			QAMain.toggleNightvision(e.getPlayer(), null, false);

			Gun.updateAmmo(null, e.getPlayer().getInventory().getItem(e.getPreviousSlot()), ammoCount);
			// The slot had the iron sights, which are not an item of the registry. Now it has the gun
			prev = e.getPlayer().getInventory().getItem(e.getPreviousSlot());
		}
		CustomBaseObject previousBase = QualityArmory.getCustomItem(prev);
		if (previousBase != null)
			previousBase.onSwapAway(e.getPlayer(), prev);
		CustomBaseObject newBase = QualityArmory.getCustomItem(newslot);
		if (newBase != null) {
			newBase.onSwapTo(e.getPlayer(), newslot);
			if (!newBase.handlesEquipSound() && newBase.getSoundOnEquip() != null)
				e.getPlayer().getWorld().playSound(e.getPlayer().getLocation(), newBase.getSoundOnEquip(), newBase.getSoundOnEquipVolume(), 1);

			if (newBase instanceof Gun && e.getPlayer().isSneaking() && ((Gun) newBase).hasIronSights()) {
				FoliaRunnable.runEntityTaskLater(plugin, e.getPlayer(), () -> IronsightsHandler.aim(e.getPlayer()), 1);
			}

			QAMain.getPlayerState().getLastWeaponSwitch().put(e.getPlayer().getUniqueId(), System.currentTimeMillis());
		}

		if(QAMain.getConfiguration().ui.showAmmoInXpBar) {
			if (newBase instanceof Gun) {
				GunUtil.updateXPBar(e.getPlayer(), (Gun) newBase,Gun.getAmount(newslot));
			}else{
				e.getPlayer().setExp(0);
				e.getPlayer().setLevel(0);
			}
		}
	}
}
