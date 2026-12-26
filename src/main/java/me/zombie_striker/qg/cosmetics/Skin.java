package me.zombie_striker.qg.cosmetics;

import com.cryptomorin.xseries.particles.XParticle;
import me.zombie_striker.qg.attachments.Attachment;
import me.zombie_striker.qg.attachments.AttachmentSettings;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.handlers.ParticleHandlers;
import me.zombie_striker.qg.utils.Compat;
import org.bukkit.ChatColor;
import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/**
 * Changes how a gun looks, without changing how it shoots. Options:
 * <ul>
 * <li>{@code trail}: the hex color of the bullet trail</li>
 * <li>{@code kill-effect}: the hex color of the burst where an enemy dies</li>
 * </ul>
 */
public class Skin extends Attachment {
    private final Color trail;
    private final Color killEffect;

    public Skin(AttachmentSettings settings) {
        super(settings);
        this.trail = settings.getColor("trail");
        this.killEffect = settings.getColor("kill-effect");
    }

    @Override
    protected void customize(Gun gun) {
        String color = getRarity() != null ? getRarity().getColor() : ChatColor.getLastColors(gun.getDisplayName());
        gun.setDisplayname(color + ChatColor.stripColor(gun.getDisplayName()) + " | " + ChatColor.stripColor(getDisplayName()));
        if (trail != null && Compat.PARTICLES)
            gun.setParticles(XParticle.DUST.get(), trail.getRed() / 255.0, trail.getGreen() / 255.0, trail.getBlue() / 255.0, Material.COAL_BLOCK);
    }

    @Override
    public void onKill(Player player, Gun gun, Entity killed) {
        if (killEffect != null)
            ParticleHandlers.spawnBurst(killed.getLocation().add(0, 1, 0), killEffect);
    }
}
