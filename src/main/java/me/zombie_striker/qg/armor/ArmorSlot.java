package me.zombie_striker.qg.armor;

import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Where armor is worn.
 */
public enum ArmorSlot {
    HEAD(EquipmentSlot.HEAD, HitZone.HEAD) {
        @Override
        public ItemStack get(PlayerInventory inventory) {
            return inventory.getHelmet();
        }

        @Override
        public void set(PlayerInventory inventory, ItemStack item) {
            inventory.setHelmet(item);
        }
    },
    CHEST(EquipmentSlot.CHEST, HitZone.CHEST) {
        @Override
        public ItemStack get(PlayerInventory inventory) {
            return inventory.getChestplate();
        }

        @Override
        public void set(PlayerInventory inventory, ItemStack item) {
            inventory.setChestplate(item);
        }
    },
    LEGS(EquipmentSlot.LEGS, HitZone.LEGS) {
        @Override
        public ItemStack get(PlayerInventory inventory) {
            return inventory.getLeggings();
        }

        @Override
        public void set(PlayerInventory inventory, ItemStack item) {
            inventory.setLeggings(item);
        }
    },
    FEET(EquipmentSlot.FEET, HitZone.FEET) {
        @Override
        public ItemStack get(PlayerInventory inventory) {
            return inventory.getBoots();
        }

        @Override
        public void set(PlayerInventory inventory, ItemStack item) {
            inventory.setBoots(item);
        }
    };

    private final EquipmentSlot equipmentSlot;
    private final Set<HitZone> zones;

    ArmorSlot(EquipmentSlot equipmentSlot, HitZone zone) {
        this.equipmentSlot = equipmentSlot;
        this.zones = Collections.unmodifiableSet(EnumSet.of(zone));
    }

    public abstract ItemStack get(PlayerInventory inventory);

    public abstract void set(PlayerInventory inventory, ItemStack item);

    public ItemStack get(Player player) {
        return get(player.getInventory());
    }

    public void set(Player player, ItemStack item) {
        set(player.getInventory(), item);
    }

    public EquipmentSlot getEquipmentSlot() {
        return equipmentSlot;
    }

    /**
     * @return What armor in this slot covers, unless its file says something else.
     */
    public Set<HitZone> getZones() {
        return zones;
    }

    /**
     * @return The slot with that name, or null if there is none.
     */
    public static ArmorSlot byName(String name) {
        try {
            return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
