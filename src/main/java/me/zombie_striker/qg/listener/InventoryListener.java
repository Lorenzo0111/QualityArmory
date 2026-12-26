package me.zombie_striker.qg.listener;

import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.ammo.Ammo;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.handlers.GunRepairHandler;
import me.zombie_striker.qg.handlers.IronsightsHandler;
import me.zombie_striker.qg.miscitems.*;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.UUID;

/**
 * Moving, stacking and repairing custom items in inventories.
 */
public class InventoryListener implements Listener {
	private static final int OFFHAND_SLOT = 40;
	private static final int OFFHAND_RAW_SLOT = 45;
	private final QAMain plugin;

	public InventoryListener(QAMain plugin) {
		this.plugin = plugin;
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

			if (!QAMain.getPlayerState().getIgnoredDropReloads().contains(uuid)) {
				QAMain.getPlayerState().getIgnoredDropReloads().add(uuid);
				FoliaRunnable.runTaskLater(plugin, () -> QAMain.getPlayerState().getIgnoredDropReloads().remove(uuid), 2L);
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
				QAMain.DEBUG(() -> "Clicked ammo: Swap: " + e.getSlot());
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
								QAMain.DEBUG(() -> "Clicked ammo: Half-Merger: " + e.getSlot());
							} else {
								tempCur.setAmount(tempCur.getAmount() + e.getCursor().getAmount());
								e.getClickedInventory().setItem(e.getSlot(), tempCur);
								e.getWhoClicked().setItemOnCursor(null);
								QAMain.DEBUG(() -> "Clicked ammo: Full-Merger: " + e.getSlot());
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
							QAMain.DEBUG(() -> "Clicked ammo: Right click-Merger: " + e.getSlot());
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

	// Runs late so other plugins (e.g. GUI menus) can cancel the click before the items are modified
	@EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
	public void onRepairClick(final InventoryClickEvent e) {
		GunRepairHandler.handleRepairClick(e);
	}

	@EventHandler(priority = EventPriority.HIGH)
	public void onExpChange(final PlayerExpChangeEvent e) {
		GunRepairHandler.handleMending(e);
	}
}
