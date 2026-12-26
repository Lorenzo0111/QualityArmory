package me.zombie_striker.qg.api;

import me.zombie_striker.qg.attachments.Attachment;
import me.zombie_striker.qg.attachments.AttachmentSlot;
import me.zombie_striker.qg.guns.Gun;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

/**
 * Called before a player attaches, replaces or removes an attachment of a gun.
 */
public class AttachmentChangeEvent extends Event implements Cancellable {
    private static final HandlerList handlers = new HandlerList();
    private final Player player;
    private final Gun gun;
    private final AttachmentSlot slot;
    private final Attachment previous;
    private final Attachment attachment;
    private boolean cancelled = false;

    public AttachmentChangeEvent(Player player, Gun gun, AttachmentSlot slot, Attachment previous, Attachment attachment) {
        this.player = player;
        this.gun = gun;
        this.slot = slot;
        this.previous = previous;
        this.attachment = attachment;
    }

    public Player getPlayer() {
        return player;
    }

    /**
     * @return The gun before the change.
     */
    public Gun getGun() {
        return gun;
    }

    public AttachmentSlot getSlot() {
        return slot;
    }

    /**
     * @return The attachment that is removed, or null if the slot was empty.
     */
    public Attachment getPrevious() {
        return previous;
    }

    /**
     * @return The new attachment, or null if the slot is emptied.
     */
    public Attachment getAttachment() {
        return attachment;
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
