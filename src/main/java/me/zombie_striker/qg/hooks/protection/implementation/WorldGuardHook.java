package me.zombie_striker.qg.hooks.protection.implementation;

import me.zombie_striker.qg.hooks.protection.ProtectionHook;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.codemc.worldguardwrapper.WorldGuardWrapper;
import org.codemc.worldguardwrapper.flag.IWrappedFlag;
import org.codemc.worldguardwrapper.flag.WrappedState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public class WorldGuardHook implements ProtectionHook {
    private final WorldGuardWrapper worldGuard;
    private final IWrappedFlag<WrappedState> pvp;
    private final IWrappedFlag<WrappedState> explosion;
    private final IWrappedFlag<WrappedState> blockBreak;

    public WorldGuardHook() {
        worldGuard = WorldGuardWrapper.getInstance();
        pvp = worldGuard.getFlag("PVP", WrappedState.class).orElse(createFlag("PVP"));
        explosion = worldGuard.getFlag("OTHER-EXPLOSION", WrappedState.class).orElse(createFlag("OTHER-EXPLOSION"));
        blockBreak = worldGuard.getFlag("BLOCK-BREAK", WrappedState.class).orElse(createFlag("BLOCK-BREAK"));
    }

    @Override
    public boolean canPvp(@NotNull Location location) {
        return canPvp(location, null, null);
    }

    @Override
    public boolean canPvp(Location location, @Nullable Entity source, @Nullable Entity target) {
        return isAllowed(pvp, location, source);
    }

    @Override
    public boolean canExplode(@NotNull Location location) {
        return canExplode(location, null);
    }

    @Override
    public boolean canExplode(Location location, @Nullable Entity source) {
        return isAllowed(explosion, location, source);
    }

    @Override
    public boolean canBreak(Location location) {
        return canBreak(location, null);
    }

    @Override
    public boolean canBreak(Location location, @Nullable Entity source) {
        return isAllowed(blockBreak, location, source);
    }

    /**
     * Resolves the flag the way WorldGuard does ({@code /rg flags}, its own PvP checks):
     * region priority, parent inheritance, region groups and {@code __global__} all apply.
     * No value set means allowed.
     */
    private boolean isAllowed(IWrappedFlag<WrappedState> flag, Location location, @Nullable Entity source) {
        if (location == null || location.getWorld() == null) return true;
        if (flag instanceof FallbackFlag) return true; // flag missing from WorldGuard: nothing can set it

        Player player = source instanceof Player ? (Player) source : null;
        return worldGuard.queryFlag(player, location, flag).orElse(WrappedState.ALLOW) != WrappedState.DENY;
    }

    private IWrappedFlag<WrappedState> createFlag(String name) {
        return new FallbackFlag(name);
    }

    private static final class FallbackFlag implements IWrappedFlag<WrappedState> {
        private final String name;

        private FallbackFlag(String name) {
            this.name = name;
        }

        @Override
        public String getName() {
            return name;
        }

        @Override
        public Optional<WrappedState> getDefaultValue() {
            return Optional.of(WrappedState.ALLOW);
        }
    }
}
