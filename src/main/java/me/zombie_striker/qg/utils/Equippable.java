package me.zombie_striker.qg.utils;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.Method;

/**
 * Lets any item be worn, with the look the resourcepack gives it (1.21.2+). On older versions armor looks like its
 * material.
 */
public final class Equippable {
    private static final Method GET;
    private static final Method SET;
    private static final Method SET_SLOT;
    private static final Method SET_MODEL;

    static {
        Method get = null, set = null, setSlot = null, setModel = null;
        try {
            Class<?> component = Class.forName("org.bukkit.inventory.meta.components.EquippableComponent");
            get = ItemMeta.class.getMethod("getEquippable");
            setSlot = component.getMethod("setSlot", EquipmentSlot.class);
            setModel = component.getMethod("setModel", NamespacedKey.class);
            set = ItemMeta.class.getMethod("setEquippable", component);
        } catch (ReflectiveOperationException | LinkageError e) {
            // Older than 1.21.2
        }
        GET = get;
        SET = set;
        SET_SLOT = setSlot;
        SET_MODEL = setModel;
    }

    private Equippable() {
    }

    /**
     * @param model the {@code namespace:name} of the equipment in the resourcepack, or null to show the item itself.
     */
    public static void set(ItemMeta meta, EquipmentSlot slot, String model) {
        if (SET == null) return;
        try {
            Object component = GET.invoke(meta);
            SET_SLOT.invoke(component, slot);
            if (model != null) {
                String[] key = model.split(":", 2);
                SET_MODEL.invoke(component, new NamespacedKey(key.length > 1 ? key[0] : "qualityarmory", key[key.length - 1]));
            }
            SET.invoke(meta, component);
        } catch (ReflectiveOperationException | IllegalArgumentException e) {
            // The name of the model can be invalid
            ErrorReporter.report("making an item wearable", e);
        }
    }
}
