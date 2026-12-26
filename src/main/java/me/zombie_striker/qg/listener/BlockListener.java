package me.zombie_striker.qg.listener;

import me.zombie_striker.customitemmanager.CustomItemManager;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;

/**
 * Custom items used on blocks.
 */
public class BlockListener implements Listener {
	private final QAMain plugin;

	public BlockListener(QAMain plugin) {
		this.plugin = plugin;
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
				}.runTaskLater(plugin, e.getPlayer(), 1);

			}
	}

	@EventHandler
	public void onHeadPlace(BlockPlaceEvent e) {
		if (QualityArmory.isCustomItem(e.getItemInHand()))
			e.setCancelled(true);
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
}
