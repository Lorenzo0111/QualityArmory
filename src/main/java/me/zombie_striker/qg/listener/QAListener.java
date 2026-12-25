package me.zombie_striker.qg.listener;

import me.zombie_striker.qg.guns.utils.GunRefillerRunnable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;
import me.zombie_striker.qg.utils.FoliaRunnable;
import me.zombie_striker.qg.handlers.GunDamageHandler;
import me.zombie_striker.qg.items.ItemState;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.ErrorReporter;

import com.cryptomorin.xseries.reflection.XReflection;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.customitemmanager.CustomItemManager;
import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.ammo.Ammo;
import me.zombie_striker.qg.api.QACustomItemInteractEvent;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.attachments.AttachmentBase;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.utils.GunUtil;
import me.zombie_striker.qg.guns.utils.WeaponSounds;
import me.zombie_striker.qg.handlers.GunRepairHandler;
import me.zombie_striker.qg.handlers.IronsightsHandler;
import me.zombie_striker.qg.handlers.Update19OffhandChecker;
import me.zombie_striker.qg.hooks.ViaVersionHook;
import me.zombie_striker.qg.miscitems.*;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scoreboard.Scoreboard;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class QAListener implements Listener {
	private static final int OFFHAND_SLOT = 40;
	private static final int OFFHAND_RAW_SLOT = 45;
	private final Set<UUID> ignoreClick = ConcurrentHashMap.newKeySet();
	private final Set<UUID> ignoreDropReload = ConcurrentHashMap.newKeySet();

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
						DEBUG("Setting damage for " + aa.getName() + " to be equal to " + ((MeleeItems) aa).getDamage()
								+ ". was " + e.getDamage());
						e.setDamage(((MeleeItems) aa).getDamage());
					}
					if (aa.getSoundOnHit() != null) {
						e.getEntity().getWorld().playSound(e.getEntity().getLocation(), aa.getSoundOnHit(), aa.getSoundOnHitVolume(), 1);
					}
				}

				if (QAMain.getConfiguration().weapons.allowGunHitEntities && !ignoreClick.contains(d.getUniqueId())) {
					Gun g = QualityArmory.getGun(d.getItemInHand());
					if (IronsightsHandler.isAiming(d)) g = IronsightsHandler.getGunUsed(d);

					if (g == null || !d.getLocation().getWorld().equals(e.getEntity().getLocation().getWorld())) return;

					double distance = d.getLocation().distance(e.getEntity().getLocation());
					if (distance >= QAMain.getConfiguration().weapons.hitDistance) return;

					QACustomItemInteractEvent event = new QACustomItemInteractEvent(d, g);
					Bukkit.getPluginManager().callEvent(event);
					if (event.isCancelled())
						return;

					ignoreClick.add(d.getUniqueId());

					e.setCancelled(true);
					QAMain.DEBUG("Detected interact on entity, running LMB for " + g.getName());

					Gun finalG = g;
					FoliaRunnable.runEntityTaskLater(QAMain.getInstance(), d, () -> {
						try {
							if (d.isOnline() && !d.isDead())
								finalG.onLMB(d, d.getItemInHand());
						} finally {
							// Must always be removed, or the player's guns stop responding to clicks
							ignoreClick.remove(d.getUniqueId());
						}
					}, 1L);
				}
			}
		}
	}

	@EventHandler
	public void onHopperpickup(InventoryPickupItemEvent e) {
		if (e.isCancelled())
			return;
		if (e.getInventory().getType() == InventoryType.HOPPER) {
			if (QualityArmory.isGun(e.getItem().getItemStack()))
				e.setCancelled(true);

			if (Grenade.getGrenades().contains(e.getItem())) {
				e.setCancelled(true);
				QAMain.DEBUG("Cancelled item pickup event because it was a grenade");
			}
		}
	}

	@EventHandler
	public void onHopper(InventoryMoveItemEvent e) {
		if (e.isCancelled() || !QAMain.getConfiguration().interactions.preventGunsInHoppers)
			return;
		if (e.getSource().getType() == InventoryType.HOPPER || e.getSource().getType() == InventoryType.DISPENSER
				|| e.getSource().getType() == InventoryType.DROPPER)
			if (QualityArmory.isGun(e.getItem()))
				e.setCancelled(true);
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
			DEBUG("Sneak Toggle Called");
			try {
				if (e.isSneaking()) {
					if (QualityArmory.isGun(e.getPlayer().getItemInHand())) {
						DEBUG("Is Sneaking with gun in main hand");
						if ((QualityArmory.isCustomItem(e.getPlayer().getInventory().getItemInOffHand())) && !QualityArmory.isIronSights(e.getPlayer().getInventory().getItemInOffHand())) {
							Gun g = QualityArmory.getGun(e.getPlayer().getItemInHand());
							CustomBaseObject offhandObj = QualityArmory.getCustomItem(e.getPlayer().getInventory().getItemInOffHand());
							if (g != offhandObj)
								e.getPlayer().getInventory().addItem(e.getPlayer().getInventory().getItemInOffHand());
							e.getPlayer().getInventory().setItemInOffHand(null);
							DEBUG("Removing custom item from offhand when it shouldn't be there. Custom item = " + offhandObj.getName());
						}
					}
					Gun g = QualityArmory.getGun(e.getPlayer().getItemInHand());
					if (g != null) {
						DEBUG("Gun used " + g.getName() + " attach?= " + (g instanceof AttachmentBase));
						if (g.hasIronSights()) {
							DEBUG("Gun has ironsights");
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
											DEBUG("Item Duped. Got Rid of using offhand override (code=1)");
										}
									}
								}.runTaskLater(QAMain.getInstance(), e.getPlayer(), 1);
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
									DEBUG("Item Duped. Got Rid of using offhand override (code=2)");
								}
							}
						}.runTaskLater(QAMain.getInstance(), e.getPlayer(), 5);

						IronsightsHandler.unAim(e.getPlayer());
						QAMain.DEBUG("Swap gun back to main hand");
					}
				}
			} catch (RuntimeException e2) {
				ErrorReporter.report("moving the gun to the off hand to aim", e2);
			}
		}

	}

	@SuppressWarnings("deprecation")
	@EventHandler
	public void onBlockBreak(BlockBreakEvent e) {
		if (e.isCancelled())
			return;
		if (e.getPlayer().getItemInHand() != null && (QualityArmory.isCustomItem(e.getPlayer().getItemInHand()))) {
			e.setCancelled(true);
			return;
		}
	}

	@SuppressWarnings("deprecation")
	@EventHandler(priority = EventPriority.MONITOR)
	public void onBlockBreakMonitor(final BlockBreakEvent e) {
		if (e.isCancelled())
			return;
		if (CustomItemManager.isUsingCustomData())
			return;
		int k = 0;
		if (e.getPlayer().getItemInHand() != null)
			if ((k = Gun.getCalculatedExtraDurib(e.getPlayer().getItemInHand())) != -1) {
				ItemStack hand = e.getPlayer().getItemInHand();
				e.getBlock().breakNaturally(hand);
				e.setCancelled(true);
				final ItemStack t;
				if (k > 0) {
					t = Gun.decrementCalculatedExtra(hand);
				} else {
					t = Gun.removeCalculatedExtra(hand);
				}
				new FoliaRunnable() {

					@Override
					public void run() {
						e.getPlayer().setItemInHand(t);
					}
				}.runTaskLater(QAMain.getInstance(), e.getPlayer(), 1);

			}
	}


	@EventHandler(priority = EventPriority.LOWEST)
	public void onInvDrag(final InventoryDragEvent e) {
		if (e.isCancelled())
			return;
		if (!QualityArmory.isGun(e.getOldCursor()))
			return;

		if (e.getView().getType() == InventoryType.CRAFTING && e.getRawSlots().contains(OFFHAND_RAW_SLOT)) {
			e.setCancelled(true);
		}
	}

	@SuppressWarnings("deprecation")
	@EventHandler(priority = EventPriority.LOWEST)
	public void oninvClick(final InventoryClickEvent e) {
		if (e.isCancelled())
			return;

		if (e.getSlotType().equals(InventoryType.SlotType.OUTSIDE) && e.getCursor() != null && QualityArmory.isGun(e.getCursor())) {
			final UUID uuid = e.getWhoClicked().getUniqueId();

			if (!ignoreDropReload.contains(uuid)) {
				ignoreDropReload.add(uuid);
				FoliaRunnable.runTaskLater(QAMain.getInstance(), () -> ignoreDropReload.remove(uuid), 2L);
			}

			return;
		}

		// By name, since ClickType.SWAP_OFFHAND does not exist before 1.16
		if (e.getClick().name().equals("SWAP_OFFHAND")) {
			if (QualityArmory.isGun(e.getWhoClicked().getInventory().getItemInOffHand()) &&
					QualityArmory.isIronSights(e.getWhoClicked().getInventory().getItemInMainHand())) {
				e.setCancelled(true);
				IronsightsHandler.unAim((Player) e.getWhoClicked());
				return;
			}
			if (QualityArmory.isGun(e.getCurrentItem())) {
				e.setCancelled(true);
				return;
			}
		}

		if(e.getClickedInventory() instanceof PlayerInventory) {
			ItemStack cursor = e.getCursor();
			if(e.getSlot() == OFFHAND_SLOT && QualityArmory.isGun(cursor)) {
				e.setCancelled(true);
				// restore placed item because cancelling an event seems to wipe it.
				// it will make cursor item look disappeared, but it'll be dropped when inventory is closed
				e.getView().setCursor(cursor);
				return;
			}

			if (e.getSlot() == OFFHAND_SLOT && e.getClick() == ClickType.NUMBER_KEY && e.getHotbarButton() >= 0
					&& QualityArmory.isGun(e.getWhoClicked().getInventory().getItem(e.getHotbarButton()))) {
				e.setCancelled(true);
				return;
			}

			if (Compat.OFFHAND && e.getSlot() == OFFHAND_SLOT && QualityArmory.isGun(e.getCurrentItem())
					&& QualityArmory.isIronSights(e.getWhoClicked().getInventory().getItemInMainHand())) {
				e.setCancelled(true);
				return;
			}
		}

		// player inv

		if ((e.getCurrentItem() != null && QualityArmory.isIronSights(e.getCurrentItem()))) {
			e.setCancelled(true);
			return;
		}
		if (QualityArmory.isAmmo(e.getCurrentItem())) {
			Ammo current = QualityArmory.getAmmo(e.getCurrentItem());
			if (e.getCursor() == null) {
				e.setCursor(e.getCurrentItem());
				e.setCurrentItem(null);
				DEBUG("Clicked ammo: Swap: " + e.getSlot());
			} else if (QualityArmory.isAmmo(e.getCursor())) {
				Ammo cursor = QualityArmory.getAmmo(e.getCursor());
				if (current == cursor) {
					if (e.getCurrentItem().getAmount() < current.getMaxItemStack()) {
						e.setCancelled(true);
						ItemStack tempCur = e.getCurrentItem();
						if (e.isLeftClick()) {
							int required = current.getMaxItemStack() - e.getCurrentItem().getAmount();
							if (required <= e.getCursor().getAmount()) {
								tempCur.setAmount(current.getMaxItemStack());
								ItemStack tempCurs = e.getCursor();
								if (required == e.getCursor().getAmount()) {
									tempCurs = null;
								} else {
									tempCurs.setAmount(e.getCursor().getAmount() - required);
								}
								e.getClickedInventory().setItem(e.getSlot(), tempCur);
								e.getWhoClicked().setItemOnCursor(tempCurs);
								DEBUG("Clicked ammo: Half-Merger: " + e.getSlot());
							} else {
								tempCur.setAmount(tempCur.getAmount() + e.getCursor().getAmount());
								e.getClickedInventory().setItem(e.getSlot(), tempCur);
								e.getWhoClicked().setItemOnCursor(null);
								DEBUG("Clicked ammo: Full-Merger: " + e.getSlot());
							}
						} else if (e.isRightClick()) {
							ItemStack tempCurs = e.getCursor();
							tempCur.setAmount(tempCur.getAmount() + 1);
							if (tempCurs.getAmount() == 1)
								tempCurs = null;
							else
								tempCurs.setAmount(tempCurs.getAmount() - 1);
							e.getClickedInventory().setItem(e.getSlot(), tempCur);
							e.getWhoClicked().setItemOnCursor(tempCurs);
							DEBUG("Clicked ammo: Right click-Merger: " + e.getSlot());
						}
					}
				}
			}
			return;
		} else if (QualityArmory.isCustomItem(e.getCurrentItem())) {
			CustomBaseObject base = null;
			if ((base = QualityArmory.getCustomItem(e.getCurrentItem())) == QualityArmory.getCustomItem(e.getCursor())) {
				//Cursor and click are same custom item.
				if (e.getCursor() != null && e.getCurrentItem() != null && base != null)
					if (e.getCursor().getAmount() + e.getCurrentItem().getAmount() <= base.getMaxItemStack()) {
						e.getCursor().setAmount(e.getCurrentItem().getAmount() + e.getCursor().getAmount());
						e.getCurrentItem().setType(Material.AIR);
					} else {
						e.getCurrentItem().setAmount(e.getCursor().getAmount() + e.getCurrentItem().getAmount() - base.getMaxItemStack());
						e.getCursor().setAmount(base.getMaxItemStack());
					}
			}

		}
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
				QAMain.checkforDups(e.getPlayer(), e.getItem().getItemStack());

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

	@EventHandler(priority = EventPriority.LOW)
	public void onDropReload(PlayerDropItemEvent e) {
		if (ignoreDropReload.contains(e.getPlayer().getUniqueId()))
			return;

		ItemStack droppedItem = e.getItemDrop().getItemStack();

		Gun g = QualityArmory.getGun(droppedItem);
		if (g == null && QualityArmory.isIronSights(droppedItem))
			g = QualityArmory.getGun(e.getPlayer().getInventory().getItemInOffHand());

		if (g == null) return;

		Gun finalG = g;
		if (QAMain.getConfiguration().weapons.controls.unloadOnDrop) {
			e.setCancelled(true);

			ignoreClick.add(e.getPlayer().getUniqueId());

			FoliaRunnable.runEntityTaskLater(QAMain.getInstance(), e.getPlayer(), () -> {
				ignoreClick.remove(e.getPlayer().getUniqueId());

				if (e.getPlayer().isSneaking()) unloadAll(e.getPlayer(), finalG);
				else unloadOne(e.getPlayer(), finalG);
			}, 2L);
		} else if (QAMain.getConfiguration().weapons.controls.reloadOnDrop && !QAMain.getConfiguration().weapons.controls.reloadOnlyOnOffhandSwap) {
			e.setCancelled(true);

			ignoreClick.add(e.getPlayer().getUniqueId());

			FoliaRunnable.runEntityTaskLater(QAMain.getInstance(), e.getPlayer(), () -> {
				ignoreClick.remove(e.getPlayer().getUniqueId());
				reload(e.getPlayer(), finalG);
			}, 2L);
		}
	}

	public static void reload(Player player, Gun g) {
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

		QAMain.DEBUG("Unloading one bullet from " + g.getDisplayName());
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

		QAMain.DEBUG("Unloading all ammo from " + g.getDisplayName());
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

	@EventHandler
	public void onMove(PlayerMoveEvent e) {
		QAMain.getPlayerState().getLastMoveLocation().put(e.getPlayer().getUniqueId(), e.getTo());
	}

	@EventHandler
	public void onHeadPlace(BlockPlaceEvent e) {
		if (QualityArmory.isCustomItem(e.getItemInHand()))
			e.setCancelled(true);
	}


	@EventHandler
	public void onDeathChat(PlayerDeathEvent e) {
		if (QAMain.getConfiguration().combat.deathMessages.enabled) {
			if (e.getEntity().getKiller() != null && e.getEntity().getKiller() instanceof Player) {
				Player killer = e.getEntity().getKiller();
				if (e.getDeathMessage() != null && e.getDeathMessage().contains(" using ")) {
					Gun base = IronsightsHandler.getGunUsed(killer);
					if (base != null) {
						e.setDeathMessage(base.getDeathMessage()
								.replaceAll("%player%", e.getEntity().getDisplayName())
								.replaceAll("%killer%", killer.getDisplayName())
								.replaceAll("%name%", base.getDisplayName())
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

					DEBUG("Forced throw of armed grenade on player death");
				}
			}
		}

		for (ItemStack is : new ArrayList<>(e.getDrops())) {
			if (is == null)
				continue;
			if (QualityArmory.isIronSights(is)) {
				e.getDrops().remove(is);
				DEBUG("Removing IronSights");
			} else if (Gun.isReloading(is) && QualityArmory.getGun(is) != null) {
				Gun g = QualityArmory.getGun(is);
				ItemMeta im = is.getItemMeta();
				im.setDisplayName(g.getDisplayName());
				is.setItemMeta(im);
				ItemState.setReloading(is, false);
				DEBUG("Removed Reloading suffix");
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
				DEBUG("Removing ironsights from death message and replaced with gun's name");
			}
		}
		QAMain.getPlayerState().getBleedoutMultiplier().remove(e.getEntity().getUniqueId());
		GunUtil.stopRapidFire(e.getEntity());
		QAMain.getPlayerState().getRecoilCounter().remove(e.getEntity().getUniqueId());
		QAMain.getPlayerState().getBloodLevel().put(e.getEntity().getUniqueId(), QAMain.getConfiguration().combat.bleeding.initialBloodLevel);

		if (e.getEntity().getKiller() instanceof Player) {
			Player killer = e.getEntity().getKiller();
			if (QualityArmory.isGun(killer.getItemInHand()) || QualityArmory.isIronSights(killer.getItemInHand())) {
				DEBUG("This player \"" + e.getEntity().getName() + "\" was killed by a player with a gun");
			} else if (QualityArmory.isCustomItem(e.getEntity().getItemInHand())) {
				DEBUG("This player \"" + e.getEntity().getName() + "\" was killed by a player, but not with a gun");
			}
		}
	}

	@EventHandler
	public void onDeath(PlayerRespawnEvent e) {
		QAMain.getPlayerState().getBleedoutMultiplier().remove(e.getPlayer().getUniqueId());
		QAMain.getPlayerState().getBloodLevel().put(e.getPlayer().getUniqueId(), QAMain.getConfiguration().combat.bleeding.initialBloodLevel);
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
					QAMain.DEBUG("Safe Durib= " + (safeDurib) + "! ORG " + e.getPlayer().getItemInHand().getDurability());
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
						QAMain.DEBUG("Safe Durib= " + (safeDurib) + "! ORG "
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

	// Runs late so other plugins (e.g. GUI menus) can cancel the click before the items are modified
	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void onRepairClick(final InventoryClickEvent e) {
		GunRepairHandler.handleRepairClick(e);
	}

	@EventHandler(priority = EventPriority.HIGH)
	public void onExpChange(final PlayerExpChangeEvent e) {
		GunRepairHandler.handleMending(e);
	}

	@EventHandler
	public void onAnvilClick(final PlayerInteractEvent e) {
		if (e.getAction() == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock().getType() == Material.ANVIL
				&& QAMain.getConfiguration().interactions.overrideAnvil && !e.getPlayer().isSneaking()) {
			QAMain.DEBUG("ANVIL InteractEvent Called");
			if (QAMain.getConfiguration().resourcepack.enabled && !QAMain.getResourcepacks().hasAccepted(e.getPlayer().getUniqueId())) {
				QualityArmory.sendResourcepack(e.getPlayer(), true);
				e.setCancelled(true);
				QAMain.DEBUG("Resourcepack message being sent!");
				return;
			}

			if (!e.getPlayer().hasPermission("qualityarmory.craft")) {
				e.getPlayer().sendMessage(QAMain.getMessages().general.prefix + ChatColor.RED + QAMain.getMessages().crafting.noAnvilPermission);
				return;
			}
			QAMain.openCraftMenu(e.getPlayer());
			e.setCancelled(true);
			QAMain.DEBUG("Opening crafting menu");
		}
	}

	@SuppressWarnings({"deprecation"})
	@EventHandler(priority = EventPriority.LOWEST)
	public void onClick(final PlayerInteractEvent e) {
		// Prevent shooting/interaction immediately after unload/reload
		if (ignoreClick.contains(e.getPlayer().getUniqueId())) {
			return;
		}

		QAMain.DEBUG("InteractEvent Called. Custom item used = " + QualityArmory.isCustomItem(e.getPlayer().getItemInHand()));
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
							QAMain.DEBUG("Safe Durib= " + (safeDurib) + "! ORG "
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
							QAMain.DEBUG("Safe Durib= " + (safeDurib) + "! ORG "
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
							DEBUG("The item in the player's hand changed! Origin " + origin.getDurability() + " New "
									+ e.getPlayer().getItemInHand().getDurability());
						}

					}
				}.runTaskLater(QAMain.getInstance(), e.getPlayer(), 0);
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
						QAMain.DEBUG("Swapping " + g.getName() + " from offhand to main hand to reload!");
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
				QAMain.DEBUG(qaItem.getName() + " item is being used!");
				if (e.getAction() == Action.LEFT_CLICK_AIR || e.getAction() == Action.LEFT_CLICK_BLOCK) {
					if (qaItem.onLMB(e.getPlayer(), usedItem))
						e.setCancelled(true);
				} else {
					// Let the player use doors, trapdoors, buttons and levers instead of firing/reloading
					if (qaItem instanceof Gun && isHandInteractable(e)) {
						QAMain.DEBUG("Skipping RMB because block is interactable: " + e.getClickedBlock().getType().name());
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
			ignoreClick.add(healer.getUniqueId());

			FoliaRunnable.runTaskLater(QAMain.getInstance(), () -> ignoreClick.remove(healer.getUniqueId()), 2L);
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
		}
		if (QualityArmory.isCustomItem(prev)) {
			CustomBaseObject customBase = QualityArmory.getCustomItem(prev);
			customBase.onSwapAway(e.getPlayer(), prev);
		}
		if (QualityArmory.isCustomItem(newslot)) {
			CustomBaseObject customBase = QualityArmory.getCustomItem(newslot);
			customBase.onSwapTo(e.getPlayer(), newslot);
			if (!customBase.handlesEquipSound() && customBase.getSoundOnEquip() != null)
				e.getPlayer().getWorld().playSound(e.getPlayer().getLocation(), customBase.getSoundOnEquip(), customBase.getSoundOnEquipVolume(), 1);

			if (customBase instanceof Gun && e.getPlayer().isSneaking() && ((Gun) customBase).hasIronSights()) {
				FoliaRunnable.runEntityTaskLater(QAMain.getInstance(), e.getPlayer(), () -> IronsightsHandler.aim(e.getPlayer()), 1);
			}

			QAMain.getPlayerState().getLastWeaponSwitch().put(e.getPlayer().getUniqueId(), System.currentTimeMillis());
		}

		if(QAMain.getConfiguration().ui.showAmmoInXpBar) {
			CustomBaseObject customBase = QualityArmory.getCustomItem(newslot);
			if (customBase instanceof Gun) {
				GunUtil.updateXPBar(e.getPlayer(), (Gun) customBase,Gun.getAmount(newslot));
			}else{
				e.getPlayer().setExp(0);
				e.getPlayer().setLevel(0);
			}
		}
	}

	@EventHandler
	public void onQuit(final PlayerQuitEvent e) {
		QAMain.getResourcepacks().onQuit(e.getPlayer().getUniqueId());
		// Also cancels the player's timers: Folia retires them on quit without running them
		QAMain.getPlayerState().onQuit(e.getPlayer().getUniqueId());
		GunRefillerRunnable.removeAllFor(e.getPlayer().getUniqueId());
		ignoreClick.remove(e.getPlayer().getUniqueId());
		ignoreDropReload.remove(e.getPlayer().getUniqueId());

		if (Compat.OFFHAND && QualityArmory.isIronSights(e.getPlayer().getInventory().getItemInHand())) {
			e.getPlayer().getInventory().setItemInMainHand(e.getPlayer().getInventory().getItemInOffHand());
			e.getPlayer().getInventory().setItemInOffHand(new ItemStack(Material.AIR));
		}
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
							&& !QAMain.getInstance().getGlowScoreboards().contains(e.getPlayer().getScoreboard())) {
						QAMain.getInstance().getGlowScoreboards().add(QAMain.registerGlowTeams(e.getPlayer().getScoreboard()));
					}
				}
			}.runTaskLater(QAMain.getInstance(), e.getPlayer(), 20 * 15);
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

						}.runTaskLater(QAMain.getInstance(), e.getPlayer(), 0);
					}
					break;
				}
			}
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

		QAMain.checkforDups(e.getPlayer(), e.getItemDrop().getItemStack());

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
								}.runTaskLater(QAMain.getInstance(), e.getPlayer(), 1);
							}
						}

					} catch (LinkageError e2) {
						ErrorReporter.report("reloading a dropped gun", e2);
					}
				}
			}
		}

	}

	@EventHandler
	public void onDrop(ItemSpawnEvent event) {
		ItemStack item = event.getEntity().getItemStack();

		if (QualityArmory.isGun(item)) {
			Gun g = QualityArmory.getGun(item);
			if (g == null) return;

			if (g.getGlow() != null && QAMain.getInstance().getGlowScoreboards() != null) {
				for (Scoreboard s : QAMain.getInstance().getGlowScoreboards())
					if (s.getTeam("QA_" + g.getGlow().name()) != null)
						s.getTeam("QA_" + g.getGlow().name()).addEntry(event.getEntity().getUniqueId().toString());

				QAMain.DEBUG("Added Glow");
				event.getEntity().setGlowing(true);
			}
		}
	}

	private void DEBUG(String s) {
		QAMain.DEBUG(s);
	}
}
