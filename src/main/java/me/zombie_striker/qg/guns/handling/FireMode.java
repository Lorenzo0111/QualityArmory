package me.zombie_striker.qg.guns.handling;

import me.zombie_striker.qg.QAMain;
import me.zombie_striker.qg.config.MessagesConfig;
import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.guns.chargers.ChargingManager;
import me.zombie_striker.qg.guns.parts.GunLoadout;
import me.zombie_striker.qg.guns.parts.GunPart;
import org.bukkit.ChatColor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * What happens when the trigger is pulled. The mode of a gun item is stored in its {@link GunLoadout}.
 */
public enum FireMode implements GunPart {
    SEMI(messages -> messages.semi) {
        @Override
        public void apply(Gun gun) {
            // Guns that only fire bursts use the bullets per shot as the size of the burst
            if (stopBursts(gun))
                gun.setBulletsPerShot(1);
            gun.setAutomatic(false);
            super.apply(gun);
        }
    },
    BURST(messages -> messages.burst) {
        @Override
        public void apply(Gun gun) {
            gun.setAutomatic(false);
            gun.setChargingHandler(ChargingManager.getHandler(ChargingManager.BURSTFIRE));
            super.apply(gun);
        }
    },
    AUTO(messages -> messages.auto) {
        @Override
        public void apply(Gun gun) {
            if (stopBursts(gun))
                gun.setBulletsPerShot(1);
            gun.setAutomatic(true);
            super.apply(gun);
        }
    },
    SAFE(messages -> messages.safe);

    /** The key in the {@link GunLoadout}. */
    public static final String KEY = "mode";

    private final Function<MessagesConfig.FireModes, String> displayName;

    FireMode(Function<MessagesConfig.FireModes, String> displayName) {
        this.displayName = displayName;
    }

    public static void registerResolver() {
        GunLoadout.registerResolver(KEY, (gun, value) -> {
            // The mode can't be changed anymore, so guns must not stay on safe
            if (!QAMain.getConfiguration().weapons.fireModes.enabled) return null;
            FireMode mode = byName(value);
            return mode != null && gun.getFireModes().contains(mode) ? mode : null;
        });
    }

    /**
     * @return The mode of a gun type that isn't changed.
     */
    public static FireMode of(Gun gun) {
        if (firesBursts(gun)) return BURST;
        return gun.isAutomatic() ? AUTO : SEMI;
    }

    public static FireMode byName(String name) {
        for (FireMode mode : values())
            if (mode.name().equalsIgnoreCase(name))
                return mode;
        return null;
    }

    public static List<FireMode> parse(List<String> names, Consumer<String> onUnknown) {
        List<FireMode> modes = new ArrayList<>();
        for (String name : names) {
            FireMode mode = byName(name);
            if (mode != null)
                modes.add(mode);
            else
                onUnknown.accept(name);
        }
        return modes;
    }

    @Override
    public void apply(Gun gun) {
        gun.setFireMode(this);
    }

    @Override
    public void describe(Gun gun, List<String> lore) {
        lore.add(ChatColor.DARK_GRAY + "\u25b8 " + ChatColor.GRAY + QAMain.getMessages().fireModes.lore + ": " + getDisplayName());
    }

    public String getDisplayName() {
        return displayName.apply(QAMain.getMessages().fireModes);
    }

    private static boolean firesBursts(Gun gun) {
        return gun.getChargingHandler() != null && ChargingManager.BURSTFIRE.equals(gun.getChargingHandler().getName());
    }

    private static boolean stopBursts(Gun gun) {
        if (!firesBursts(gun)) return false;
        gun.setChargingHandler(null);
        return true;
    }

    @Override
    public String toString() {
        return name().toLowerCase(Locale.ROOT);
    }
}
