package me.zombie_striker.qg.attachments.types;

import me.zombie_striker.qg.attachments.Attachment;
import me.zombie_striker.qg.attachments.AttachmentSettings;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.utils.GunUtil;
import me.zombie_striker.qg.handlers.ParticleHandlers;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Draws a dot where the gun points. Options {@code color}: a hex color, and {@code range}: in blocks.
 */
public class LaserAttachment extends Attachment {
    private static final Color DEFAULT_COLOR = Color.fromRGB(0xff2020);
    private static final double STEP = 0.25;
    /** The dot is drawn a bit in front of what it hits, or it would be half inside it. */
    private static final double SURFACE_OFFSET = 0.15;

    private final double range;
    private final Color color;

    public LaserAttachment(AttachmentSettings settings) {
        super(settings);
        this.range = settings.getOption("range", 40.0);
        Color color = settings.getColor("color");
        this.color = color != null ? color : DEFAULT_COLOR;
    }

    @Override
    public boolean ticksWhileHeld() {
        return true;
    }

    @Override
    public void onHeld(Player player, Gun gun) {
        Location eyes = player.getEyeLocation();
        Vector direction = eyes.getDirection();
        double distance = GunUtil.getVisibleTargetDistance(player, eyes, direction, range, STEP);
        if (distance >= range) return;
        Location dot = eyes.add(direction.multiply(Math.max(0, distance - STEP - SURFACE_OFFSET)));
        ParticleHandlers.spawnParticle(color.getRed() / 255.0, color.getGreen() / 255.0, color.getBlue() / 255.0, 0.5f, dot);
    }
}
