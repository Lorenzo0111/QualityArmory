package me.zombie_striker.qg.guns.reloaders;

import java.util.UUID;

import org.bukkit.entity.Player;

import me.zombie_striker.qg.guns.Gun;

public interface ReloadingHandler {

	public boolean isReloading(Player player);
	public double reload(Player player, Gun g, int amountReloading);
	
	public String getName();

	String getDefaultReloadingSound();

	/**
	 * Called on Folia when a player leaves the server, to forget their state: tasks of a player who left never run there.
	 */
	default void onQuit(UUID player) {
	}
}
