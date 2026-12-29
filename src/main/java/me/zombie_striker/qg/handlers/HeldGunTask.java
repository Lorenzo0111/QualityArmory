package me.zombie_striker.qg.handlers;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.handling.GunHandling;
import me.zombie_striker.qg.guns.parts.GunPart;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Runs the parts of held guns that do something all the time, such as lasers.
 */
public class HeldGunTask extends FoliaRunnable {
    public static final int PERIOD = 2;
    private final QAMain plugin;

    public HeldGunTask(QAMain plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (FoliaRunnable.isFolia())
                FoliaRunnable.runEntityTask(plugin, player, () -> tick(player));
            else
                tick(player);
        }
    }

    private static void tick(Player player) {
        if (player.isDead()) return;
        ItemStack held = player.getItemInHand();
        if (held == null || held.getType() == Material.AIR) return;
        Gun gun = QualityArmory.getGunInHand(player);
        if (gun == null) return;
        GunHandling.onHeld(player, gun);
        for (GunPart part : gun.getParts())
            if (part.ticksWhileHeld())
                part.onHeld(player, gun);
    }
}
