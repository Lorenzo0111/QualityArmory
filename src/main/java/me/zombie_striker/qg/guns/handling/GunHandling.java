package me.zombie_striker.qg.guns.handling;

import com.cryptomorin.xseries.particles.XParticle;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.FireModeChangeEvent;
import me.zombie_striker.qg.api.QualityArmory;
import me.zombie_striker.qg.config.MainConfig;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.parts.GunItems;
import me.zombie_striker.qg.guns.utils.GunUtil;
import me.zombie_striker.qg.guns.utils.WeaponSounds;
import me.zombie_striker.qg.handlers.HotbarMessager;
import me.zombie_striker.qg.handlers.IronsightsHandler;
import me.zombie_striker.qg.handlers.Update19OffhandChecker;
import me.zombie_striker.qg.utils.Compat;
import me.zombie_striker.qg.utils.ErrorReporter;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Everything between pulling the trigger and the bullet: fire modes, heat and jams.
 */
public final class GunHandling {
    private static final int CLEAR_JAM_TICKS = 18;
    private static final int HEAT_BAR_LENGTH = 20;
    /** The last part of the durability, where guns jam more and more. */
    private static final double WORN = 0.5;

    private GunHandling() {
    }

    /**
     * Whether the gun can fire. Tells the player why when it can't, and starts clearing jams.
     */
    public static boolean tryFire(Player player, Gun gun) {
        if (canFire(player, gun)) return true;
        if (gun.getFireMode() == FireMode.SAFE) {
            playSound(player, WeaponSounds.OUT_OF_AMMO_CLICK, 1.6f);
            sendHotbar(player, messages().safetyOn);
        } else if (!clearJam(player, gun)) {
            playSound(player, WeaponSounds.OUT_OF_AMMO_CLICK, 0.7f);
        }
        return false;
    }

    public static boolean canFire(Player player, Gun gun) {
        if (gun.getFireMode() == FireMode.SAFE) return false;
        ShooterState.Condition condition = find(player, gun);
        return condition == null || !condition.jammed && (gun.getOverheating() == null || !condition.isOverheated(gun.getOverheating()));
    }

    /**
     * Has to be called after every shot.
     */
    public static void onShot(Player player, Gun gun) {
        // They don't aim or cool their guns
        if (player.hasMetadata("NPC")) return;
        Overheating overheating = gun.getOverheating();
        if (overheating != null && getState(player).get(gun).heat(overheating)) {
            playSound(player, WeaponSounds.OVERHEAT, 1);
            GunUtil.stopRapidFire(player);
        }
        if (QAMain.getConfiguration().weapons.jamming.enabled && ThreadLocalRandom.current().nextDouble() < getJamChance(player, gun)) {
            getState(player).get(gun).jammed = true;
            playSound(player, WeaponSounds.RELOAD_CLICK, 0.6f);
            GunUtil.stopRapidFire(player);
            sendHotbar(player, messages().jammed);
        }
    }

    private static double getJamChance(Player player, Gun gun) {
        MainConfig.Weapons.Jamming config = QAMain.getConfiguration().weapons.jamming;
        double chance = config.chance;
        if (QAMain.getConfiguration().weapons.durability && gun.getDurability() > 0) {
            double left = (double) Gun.getDamage(IronsightsHandler.getItemAiming(player)) / gun.getDurability();
            if (left >= 0 && left < WORN)
                chance += config.wornChance * (1 - left / WORN);
        }
        return chance * gun.getJamMultiplier();
    }

    /**
     * Starts clearing a jammed gun.
     *
     * @return Whether the gun was jammed.
     */
    public static boolean clearJam(Player player, Gun gun) {
        ShooterState.Condition condition = find(player, gun);
        if (condition == null || !condition.jammed) return false;
        if (condition.clearing) return true;
        condition.clearing = true;
        playSound(player, WeaponSounds.RELOAD_BOLT, 0.9f);
        sendHotbar(player, messages().clearingJam);
        new FoliaRunnable() {
            @Override
            public void run() {
                condition.clearing = false;
                // The gun has to stay in the hand
                Gun held = IronsightsHandler.getGunUsed(player);
                if (held == null || held.getBaseType() != gun.getBaseType()) return;
                condition.jammed = false;
                playSound(player, WeaponSounds.RELOAD_MAG_CLICK, 1.2f);
                sendHotbar(player, messages().jamCleared);
            }
        }.runTaskLater(QAMain.getInstance(), player, CLEAR_JAM_TICKS);
        return true;
    }

    /**
     * Shows the heat of the gun in the hand while it cools.
     */
    public static void onHeld(Player player, Gun gun) {
        if (gun.getOverheating() == null) return;
        ShooterState.Condition condition = find(player, gun);
        if (condition == null || !condition.isOverheated(gun.getOverheating())) return;
        sendHotbar(player, messages().overheated + " " + getHeatBar(player, gun));
        if (Compat.PARTICLES) {
            Location muzzle = player.getEyeLocation().add(player.getEyeLocation().getDirection().multiply(0.8));
            muzzle.getWorld().spawnParticle(XParticle.SMOKE.get(), muzzle.subtract(0, 0.25, 0), 1, 0.03, 0.03, 0.03, 0.01);
        }
    }

    /**
     * @return The heat drawn as a bar, or an empty text if the gun is cold or can't overheat.
     */
    public static String getHeatBar(Player player, Gun gun) {
        if (gun.getOverheating() == null) return "";
        ShooterState.Condition condition = find(player, gun);
        double heat = condition == null ? 0 : condition.getHeat(gun.getOverheating());
        if (heat <= 0) return "";
        int filled = (int) Math.ceil(heat * HEAT_BAR_LENGTH);
        StringBuilder bar = new StringBuilder(heat > 0.75 ? "&c" : heat > 0.45 ? "&6" : "&e");
        for (int i = 0; i < HEAT_BAR_LENGTH; i++) {
            if (i == filled) bar.append("&8");
            bar.append('|');
        }
        return bar.toString();
    }

    /**
     * Switches the gun in the hand to its next fire mode.
     *
     * @return Whether the gun has more than one mode.
     */
    public static boolean switchFireMode(Player player) {
        ItemStack item = IronsightsHandler.getItemAiming(player);
        Gun gun = QualityArmory.getGun(item);
        if (gun == null || !QAMain.getConfiguration().weapons.fireModes.enabled) return false;
        List<FireMode> modes = gun.getFireModes();
        if (modes.size() < 2) return false;
        if (Gun.isReloading(item)) return true;

        ItemStack changed = item.clone();
        if (!setFireMode(player, changed, modes.get((modes.indexOf(gun.getFireMode()) + 1) % modes.size()))) return true;
        if (IronsightsHandler.isAiming(player))
            Update19OffhandChecker.setOffhand(player, changed);
        else
            player.setItemInHand(changed);
        return true;
    }

    /**
     * Changes the fire mode of a gun item. The caller puts it back in the inventory.
     *
     * @return Whether the item was changed.
     */
    public static boolean setFireMode(Player player, ItemStack item, FireMode mode) {
        Gun gun = QualityArmory.getGun(item);
        if (gun == null || !gun.getFireModes().contains(mode)) return false;
        FireModeChangeEvent event = new FireModeChangeEvent(player, gun, gun.getFireMode(), mode);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) return false;

        GunUtil.stopRapidFire(player);
        boolean original = mode == FireMode.of(gun.getBaseType());
        GunItems.setLoadout(item, gun.getLoadout().with(FireMode.KEY, original ? null : mode.toString()));

        StringBuilder message = new StringBuilder();
        for (FireMode available : gun.getFireModes())
            message.append(message.length() > 0 ? " &8| " : "")
                    .append(available == mode ? available.getDisplayName() : "&8" + ChatColor.stripColor(available.getDisplayName()));
        sendHotbar(player, message.toString());
        playSound(player, WeaponSounds.RELOAD_MAG_CLICK, 1.5f);
        return true;
    }

    private static ShooterState getState(Player player) {
        return QAMain.getPlayerState().getShooter(player.getUniqueId());
    }

    private static ShooterState.Condition find(Player player, Gun gun) {
        return getState(player).find(gun);
    }

    private static MessagesConfig.FireModes messages() {
        return QAMain.getMessages().fireModes;
    }

    private static void playSound(Player player, WeaponSounds sound, float pitch) {
        if (Compat.WORLD_SOUND_BY_NAME)
            player.getWorld().playSound(player.getLocation(), sound.getSoundName(), 0.8f, pitch);
    }

    private static void sendHotbar(Player player, String message) {
        try {
            HotbarMessager.sendHotBarMessage(player, message);
        } catch (Exception | LinkageError e) {
            ErrorReporter.report("sending a hotbar message", e);
        }
    }
}
