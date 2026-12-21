package me.zombie_striker.qg.hooks.protection;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.hooks.protection.implementation.*;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ProtectionHandler {
    private final static Set<ProtectionHook> compatibilities = new HashSet<>();

    public static void init() {
        Map<String, CompatibilityConstructor> classes = new HashMap<>();
        classes.put("WorldGuard", WorldGuardHook::new);
        classes.put("Towny", TownyHook::new);
        classes.put("Residence", ResidenceHook::new);
        classes.put("GriefPrevention", GriefPreventionHook::new);
        classes.put("Kingdoms", KingdomsHook::new);

        for (Map.Entry<String, CompatibilityConstructor> entry : classes.entrySet()) {
            try {
                hook(entry.getKey(), entry.getValue());
            } catch (Throwable ignored) {
            }
        }
    }

    public static void reload() {
        compatibilities.forEach(ProtectionHook::reload);
    }

    public static boolean canPvp(Location target) {
        return canPvp(target, null, null);
    }

    public static boolean canPvp(Location location, @Nullable Entity source, @Nullable Entity target) {
        return compatibilities.stream().allMatch(compatibility -> compatibility.canPvp(location, source, target));
    }

    public static boolean canExplode(Location target) {
        return canExplode(target, null);
    }

    public static boolean canExplode(Location target, @Nullable Entity source) {
        return compatibilities.stream().allMatch(compatibility -> compatibility.canExplode(target, source));
    }

    public static boolean canBreak(Location target) {
        return canBreak(target, null);
    }

    public static boolean canBreak(Location target, @Nullable Entity source) {
        return compatibilities.stream().allMatch(compatibility -> compatibility.canBreak(target, source));
    }

    public static void hook(String plugin, CompatibilityConstructor constructor) throws InvocationTargetException, InstantiationException, IllegalAccessException {
        if (Bukkit.getPluginManager().isPluginEnabled(plugin) && isHookEnabled(plugin)) {
            compatibilities.add(constructor.create());

            QAMain.getInstance().getLogger().info("Hooked with " + plugin + "!");
        }
    }

    /**
     * "hooks.&lt;plugin&gt;" is either a boolean, or a section with the hook's settings
     * (enabled unless it sets "Enabled: false").
     */
    private static boolean isHookEnabled(String plugin) {
        Object value = QAMain.getInstance().a("hooks." + plugin, !plugin.equalsIgnoreCase("WorldGuard"));
        if (value instanceof ConfigurationSection)
            return ((ConfigurationSection) value).getBoolean("Enabled", true);
        if (value instanceof Boolean)
            return (Boolean) value;
        return Boolean.parseBoolean(String.valueOf(value));
    }

    @FunctionalInterface
    public interface CompatibilityConstructor {
        ProtectionHook create() throws InvocationTargetException, InstantiationException, IllegalAccessException;
    }
}
