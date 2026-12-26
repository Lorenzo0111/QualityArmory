package me.zombie_striker.qg.utils;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.lang.reflect.Method;
import java.util.List;

/**
 * Reads and writes the number that identifies a custom item: custom model data on 1.14+,
 * durability before that, or when the item has no custom model data.
 */
public final class CustomModelData {
    /** {@code ItemMeta#setCustomModelData} (1.14+). */
    public static final boolean SUPPORTED = Compat.hasMethod("org.bukkit.inventory.meta.ItemMeta", "setCustomModelData", "java.lang.Integer");

    /** {@code ItemMeta#getCustomModelDataComponent} (1.21.4+): lets a model be built from several named pieces. */
    public static final boolean STRINGS_SUPPORTED;
    private static final Method GET_COMPONENT;
    private static final Method SET_COMPONENT;
    private static final Method SET_STRINGS;

    static {
        Method getComponent = null, setComponent = null, setStrings = null;
        try {
            Class<?> component = Class.forName("org.bukkit.inventory.meta.components.CustomModelDataComponent");
            getComponent = ItemMeta.class.getMethod("getCustomModelDataComponent");
            setComponent = ItemMeta.class.getMethod("setCustomModelDataComponent", component);
            setStrings = component.getMethod("setStrings", List.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            // Older than 1.21.4: models only have a number
        }
        GET_COMPONENT = getComponent;
        SET_COMPONENT = setComponent;
        SET_STRINGS = setStrings;
        STRINGS_SUPPORTED = setStrings != null;
    }

    private CustomModelData() {
    }

    /**
     * @return Whether the item has custom model data. Always false before 1.14.
     */
    public static boolean has(ItemStack item) {
        if (!SUPPORTED || item == null || !item.hasItemMeta()) return false;
        return item.getItemMeta().hasCustomModelData();
    }

    /**
     * @return The custom model data, or the durability if the item has none.
     */
    @SuppressWarnings("deprecation")
    public static int getOrDurability(ItemStack item) {
        return has(item) ? item.getItemMeta().getCustomModelData() : item.getDurability();
    }

    /**
     * Sets the custom model data, or the durability before 1.14 and on items without meta (air).
     */
    @SuppressWarnings("deprecation")
    public static void setOrDurability(ItemStack item, int data) {
        ItemMeta meta = SUPPORTED ? item.getItemMeta() : null;
        if (meta == null) {
            item.setDurability((short) data);
            return;
        }
        meta.setCustomModelData(data);
        item.setItemMeta(meta);
    }

    /**
     * Sets the named pieces the resourcepack adds to the model of the item. Does nothing before 1.21.4.
     */
    public static void setStrings(ItemMeta meta, List<String> strings) {
        if (!STRINGS_SUPPORTED) return;
        try {
            Object component = GET_COMPONENT.invoke(meta);
            SET_STRINGS.invoke(component, strings);
            SET_COMPONENT.invoke(meta, component);
        } catch (ReflectiveOperationException e) {
            ErrorReporter.report("setting the model parts of an item", e);
        }
    }
}
