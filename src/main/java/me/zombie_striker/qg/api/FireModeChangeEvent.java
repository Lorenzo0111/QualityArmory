package me.zombie_striker.qg.api;

import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.handling.FireMode;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Called before a player switches the fire mode of a gun.
 */
public class FireModeChangeEvent extends Event implements Cancellable {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final Gun gun;
    private final FireMode previous;
    private final FireMode mode;
    private boolean cancelled = false;

    public FireModeChangeEvent(Player player, Gun gun, FireMode previous, FireMode mode) {
        this.player = player;
        this.gun = gun;
        this.previous = previous;
        this.mode = mode;
    }

    public Player getPlayer() {
        return player;
    }

    public Gun getGun() {
        return gun;
    }

    public FireMode getPrevious() {
        return previous;
    }

    public FireMode getMode() {
        return mode;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    @Override
    public HandlerList getHandlers() {
        return handlers;
    }

    public static HandlerList getHandlerList() {
        return handlers;
    }
}
