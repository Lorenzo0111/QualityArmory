package me.zombie_striker.qg.guns.chargers;

import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import me.zombie_striker.qg.guns.Gun;

public interface ChargingHandler {

	public boolean isCharging(Player player);
	public boolean shoot(Gun g, Player player, ItemStack stack);
	
	public String getName();

	String getDefaultChargingSound();

	/**
	 * Called on Folia when a player leaves the server, to forget their state: tasks of a player who left never run there.
	 */
	default void onQuit(UUID player) {
	}
}
