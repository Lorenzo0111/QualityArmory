package me.zombie_striker.qg.guns.parts;

import me.zombie_striker.qg.guns.Gun;
import me.zombie_striker.qg.hooks.NBTHook;
import me.zombie_striker.qg.registration.RegistrationManager;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What a gun item is customized with: a value per kind of part, stored in the item as {@code barrel=suppressor;sight=acog}.
 * <p>
 * Loadouts can't be changed: {@link #with} returns another one, saved with {@link GunItems#setLoadout}. Anything can
 * be added to guns by registering a {@link GunPartResolver} for a new key.
 */
public final class GunLoadout {
    public static final GunLoadout EMPTY = new GunLoadout(Collections.emptyMap());

    private static final String TAG = "qa_loadout";
    private static final int MAX_CACHED = 4096;
    private static final RegistrationManager<GunPartResolver> RESOLVERS = new RegistrationManager<>();
    /** Loadouts by their text, so items are only parsed the first time they are seen. */
    private static final Map<String, GunLoadout> CACHE = new ConcurrentHashMap<>();

    private final Map<String, String> values;
    private final String text;

    private GunLoadout(Map<String, String> values) {
        this.values = values;
        StringBuilder builder = new StringBuilder();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (builder.length() > 0) builder.append(';');
            builder.append(entry.getKey()).append('=').append(entry.getValue());
        }
        this.text = builder.toString();
    }

    /**
     * Registers what the values of a key stand for.
     */
    public static void registerResolver(String key, GunPartResolver resolver) {
        RESOLVERS.register(checkText(key), resolver);
    }

    /**
     * @return The loadout of a gun item, empty if it isn't customized.
     */
    public static GunLoadout read(ItemStack item) {
        if (item == null || item.getType() == Material.AIR || !item.hasItemMeta()) return EMPTY;
        String text = NBTHook.getStringOrNull(item, TAG);
        return text == null || text.isEmpty() ? EMPTY : parse(text);
    }

    void write(ItemStack item) {
        if (values.isEmpty())
            NBTHook.remove(item, TAG);
        else
            NBTHook.setString(item, TAG, text);
    }

    private static GunLoadout parse(String text) {
        GunLoadout known = CACHE.get(text);
        if (known != null) return known;

        Map<String, String> values = new TreeMap<>();
        for (String entry : text.split(";")) {
            int separator = entry.indexOf('=');
            if (separator > 0)
                values.put(entry.substring(0, separator), entry.substring(separator + 1));
        }
        GunLoadout loadout = new GunLoadout(values);
        if (CACHE.size() >= MAX_CACHED) CACHE.clear();
        CACHE.put(text, loadout);
        return loadout;
    }

    /**
     * @return The value of a key, or null if it is not set.
     */
    public String get(String key) {
        return values.get(key);
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    /**
     * @param value the new value, or null to remove the key.
     */
    public GunLoadout with(String key, String value) {
        Map<String, String> changed = new TreeMap<>(values);
        if (value == null)
            changed.remove(checkText(key));
        else
            changed.put(checkText(key), checkText(value));
        return changed.isEmpty() ? EMPTY : new GunLoadout(changed);
    }

    /**
     * @return The parts of this loadout that exist and fit the gun.
     */
    public List<GunPart> resolve(Gun gun) {
        List<GunPart> parts = new ArrayList<>(values.size());
        for (Map.Entry<String, String> entry : values.entrySet()) {
            GunPartResolver resolver = RESOLVERS.get(entry.getKey());
            GunPart part = resolver == null ? null : resolver.resolve(gun, entry.getValue());
            if (part != null) parts.add(part);
        }
        parts.sort(Comparator.comparingInt(GunPart::getOrder));
        return parts;
    }

    private static String checkText(String text) {
        if (text.isEmpty() || text.indexOf(';') >= 0 || text.indexOf('=') >= 0)
            throw new IllegalArgumentException("\"" + text + "\" can't be stored in a gun: it is empty or contains ; or =");
        return text;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof GunLoadout && text.equals(((GunLoadout) other).text);
    }

    @Override
    public int hashCode() {
        return text.hashCode();
    }

    @Override
    public String toString() {
        return text;
    }
}
