package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.api.QAWeaponDamageEntityEvent;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.guns.parts.StatModifier;
import me.zombie_striker.qg.handlers.GunDamageHandler;
import me.zombie_striker.qg.utils.FoliaRunnable;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Zombie;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Targets in front of a player that can't die and show how much damage they take.
 */
public final class TestRange implements Listener {
    private static final int[] DISTANCES = {5, 15, 30, 50};
    /** The damage per second starts again after this time without hits. */
    private static final long BURST_END_MILLIS = 2000;
    private static final int RESET_TICKS = 60;
    private static final Map<UUID, List<Target>> RANGES = new ConcurrentHashMap<>();
    private static final Map<UUID, Target> TARGETS = new ConcurrentHashMap<>();

    /**
     * Places the targets where the player looks, or removes them if they are there.
     */
    static void toggle(Player player) {
        if (remove(player)) {
            ItemEditor.send(player, ItemEditor.messages().rangeRemoved);
            return;
        }
        Location start = player.getLocation();
        double yaw = Math.toRadians(start.getYaw());
        Vector direction = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        List<Target> range = new ArrayList<>();
        RANGES.put(player.getUniqueId(), range);
        for (int distance : DISTANCES) {
            Location location = start.clone().add(direction.clone().multiply(distance));
            FoliaRunnable.runRegionTask(QAMain.getInstance(), location, () -> {
                // Removed before this region got to run
                if (RANGES.get(player.getUniqueId()) != range) return;
                Target target = new Target(spawn(findGround(location)), distance);
                synchronized (range) {
                    range.add(target);
                }
                TARGETS.put(target.entity.getUniqueId(), target);
            });
        }
        ItemEditor.send(player, ItemEditor.messages().rangePlaced);
    }

    static boolean remove(Player player) {
        List<Target> range = RANGES.remove(player.getUniqueId());
        if (range == null) return false;
        synchronized (range) {
            for (Target target : range) {
                TARGETS.remove(target.entity.getUniqueId());
                FoliaRunnable.runEntityTask(QAMain.getInstance(), target.entity, target.entity::remove);
            }
        }
        return true;
    }

    static void removeAll() {
        RANGES.clear();
        // On Folia only the region of a target can remove it. They aren't saved, so they don't come back
        if (!FoliaRunnable.isFolia())
            for (Target target : TARGETS.values())
                target.entity.remove();
        TARGETS.clear();
    }

    private static Zombie spawn(Location location) {
        // Looks at the player
        location.setYaw(location.getYaw() + 180);
        location.setPitch(0);
        Zombie zombie = location.getWorld().spawn(location, Zombie.class);
        zombie.setBaby(false);
        zombie.setRemoveWhenFarAway(true);
        zombie.setCanPickupItems(false);
        zombie.setCustomNameVisible(true);
        ItemStack head = XMaterial.CARVED_PUMPKIN.parseItem();
        zombie.getEquipment().clear();
        zombie.getEquipment().setHelmet(head);
        zombie.getEquipment().setHelmetDropChance(0);
        try {
            zombie.setAI(false);
            zombie.setSilent(true);
            zombie.setPersistent(false);
        } catch (NoSuchMethodError e) {
            // Old versions: the targets can move
        }
        return zombie;
    }

    private static Location findGround(Location location) {
        for (int offset = 4; offset >= -8; offset--) {
            Location feet = location.clone().add(0, offset, 0);
            if (isFree(feet) && isFree(feet.clone().add(0, 1, 0)) && !isFree(feet.clone().subtract(0, 1, 0)))
                return feet;
        }
        return location;
    }

    private static boolean isFree(Location location) {
        return !location.getBlock().getType().isSolid();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBullet(QAWeaponDamageEntityEvent e) {
        Target target = TARGETS.get(e.getDamaged().getUniqueId());
        if (target != null) target.headshot = e.isHeadshot();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent e) {
        Target target = TARGETS.get(e.getEntity().getUniqueId());
        if (target == null) return;
        if (!GunDamageHandler.isWeaponDamage()) {
            e.setCancelled(true);
            return;
        }
        target.hit(e.getDamage());
        e.setDamage(0);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCombust(EntityCombustEvent e) {
        if (TARGETS.containsKey(e.getEntity().getUniqueId())) e.setCancelled(true);
    }

    private static final class Target {
        private final Entity entity;
        private final int distance;
        private boolean headshot;
        private double total;
        private int hits;
        private long firstHit;
        private long lastHit;

        private Target(Entity entity, int distance) {
            this.entity = entity;
            this.distance = distance;
            showDistance();
        }

        private void hit(double damage) {
            long now = System.currentTimeMillis();
            if (now - lastHit > BURST_END_MILLIS) {
                firstHit = now;
                total = 0;
            }
            lastHit = now;
            total += damage;
            hits++;
            // One shot is not a second of shooting
            double seconds = Math.max(1, (now - firstHit) / 1000.0);
            entity.setCustomName(MessagesConfig.format(headshot ? ItemEditor.messages().targetHeadshot : ItemEditor.messages().targetHit,
                    "damage", round(damage), "dps", round(total / seconds), "total", round(total)));

            int current = hits;
            FoliaRunnable.runEntityTaskLater(QAMain.getInstance(), entity, () -> {
                if (hits == current) showDistance();
            }, RESET_TICKS);
        }

        private void showDistance() {
            entity.setCustomName(MessagesConfig.format(ItemEditor.messages().target, "distance", distance));
        }

        private static String round(double value) {
            return StatModifier.format(Math.round(value * 10) / 10.0);
        }
    }
}
