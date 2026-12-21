package me.zombie_striker.qg.hooks.protection.implementation;

import me.ryanhamshire.GriefPrevention.Claim;
import me.ryanhamshire.GriefPrevention.ClaimPermission;
import me.ryanhamshire.GriefPrevention.GriefPrevention;
import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.hooks.protection.ProtectionHook;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

public class GriefPreventionHook implements ProtectionHook {
    private static final String CONFIG_PATH = "hooks.GriefPrevention";

    private final GriefPrevention plugin;

    /**
     * Trust a player needs in a claim to use weapons there without restrictions.
     * {@code null} means nobody bypasses the claim protection.
     */
    private volatile @Nullable ClaimPermission bypassTrust;
    private volatile boolean protectPlayers;
    private volatile boolean protectEntities;
    private volatile boolean protectBlocks;
    private volatile boolean protectExplosions;

    public GriefPreventionHook() {
        this.plugin = GriefPrevention.instance;
        reload();
    }

    @Override
    public void reload() {
        // "hooks.GriefPrevention: true" (legacy) keeps the defaults; a section overrides them.
        ConfigurationSection section = QAMain.getInstance().getConfig().getConfigurationSection(CONFIG_PATH);
        if (section == null) section = new MemoryConfiguration();

        this.bypassTrust = parseTrust(section.getString("BypassTrust", "None"));
        this.protectPlayers = section.getBoolean("ProtectPlayers", true);
        this.protectEntities = section.getBoolean("ProtectEntities", true);
        this.protectBlocks = section.getBoolean("ProtectBlocks", true);
        this.protectExplosions = section.getBoolean("ProtectExplosions", true);
    }

    @Override
    public boolean canPvp(Location location) {
        return canPvp(location, null, null);
    }

    @Override
    public boolean canExplode(Location location) {
        return canExplode(location, null);
    }

    @Override
    public boolean canBreak(Location location) {
        return canBreak(location, null);
    }

    @Override
    public boolean canPvp(Location location, @Nullable Entity source, @Nullable Entity target) {
        boolean protectedTarget;
        // Without a target (e.g. checking whether a shot can be fired at all), only refuse when every
        // target type is protected; the hit itself is checked again with the real target.
        if (target == null) protectedTarget = protectPlayers && protectEntities;
        else if (target instanceof Player) protectedTarget = protectPlayers;
        else protectedTarget = protectEntities;

        return !protectedTarget || isAllowed(location, source);
    }

    @Override
    public boolean canExplode(Location location, @Nullable Entity source) {
        return !protectExplosions || isAllowed(location, source);
    }

    @Override
    public boolean canBreak(Location location, @Nullable Entity source) {
        return !protectBlocks || isAllowed(location, source);
    }

    /**
     * @return true if the location is outside any claim, or the source is a player with enough trust in that claim
     */
    private boolean isAllowed(Location location, @Nullable Entity source) {
        Claim claim = plugin.dataStore.getClaimAt(location, true, null);
        if (claim == null) return true;
        if (bypassTrust == null || !(source instanceof Player)) return false;

        return claim.checkPermission((Player) source, bypassTrust, null) == null;
    }

    private static @Nullable ClaimPermission parseTrust(String value) {
        switch (value.trim().toLowerCase()) {
            case "none":
                return null;
            case "access":
                return ClaimPermission.Access;
            case "container":
            case "inventory":
                return ClaimPermission.Inventory;
            case "build":
                return ClaimPermission.Build;
            case "manage":
            case "manager":
                return ClaimPermission.Manage;
            case "owner":
            case "edit":
                return ClaimPermission.Edit;
            default:
                QAMain.getInstance().getLogger().warning("Unknown " + CONFIG_PATH + ".BypassTrust value '" + value
                        + "', expected one of None, Access, Container, Build, Manage, Owner. Using None.");
                return null;
        }
    }
}
