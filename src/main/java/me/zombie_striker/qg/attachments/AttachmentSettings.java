package me.zombie_striker.qg.attachments;

import me.zombie_striker.customitemmanager.MaterialStorage;
import me.zombie_striker.qg.config.items.GunAttachmentDefinition;
import me.zombie_striker.qg.guns.parts.StatModifier;
import me.zombie_striker.qg.items.Rarity;
import org.bukkit.Color;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Everything an {@link AttachmentFactory} needs to create the attachment of a file.
 */
public final class AttachmentSettings {
    private final GunAttachmentDefinition definition;
    private final AttachmentSlot slot;
    private final MaterialStorage storage;
    private final String displayName;
    private final List<String> lore;
    private final Consumer<String> errors;

    public AttachmentSettings(GunAttachmentDefinition definition, AttachmentSlot slot, MaterialStorage storage,
                              String displayName, List<String> lore, Consumer<String> errors) {
        this.definition = definition;
        this.slot = slot;
        this.storage = storage;
        this.displayName = displayName;
        this.lore = lore;
        this.errors = errors;
    }

    public String getName() {
        return definition.name;
    }

    public AttachmentSlot getSlot() {
        return slot;
    }

    public MaterialStorage getStorage() {
        return storage;
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<String> getLore() {
        return lore;
    }

    /**
     * @return The name of the model shown on the gun by the resourcepack.
     */
    public String getModel() {
        return definition.model != null ? definition.model : definition.name;
    }

    public List<StatModifier> getModifiers() {
        return definition.modifiers == null ? Collections.emptyList()
                : Collections.unmodifiableList(StatModifier.parseAll(definition.modifiers, errors));
    }

    public AttachmentFilter getFilter() {
        return new AttachmentFilter(definition.fits.weaponTypes, definition.fits.guns, definition.fits.excludedGuns);
    }

    /**
     * Reads a value that only some attachment types have, from the {@code options} section.
     *
     * @return The value, or the default if it is missing or has another type.
     */
    @SuppressWarnings("unchecked")
    public <T> T getOption(String key, T defaultValue) {
        Map<String, Object> options = definition.options;
        Object value = options == null ? null : options.get(key);
        if (value == null) return defaultValue;
        if (defaultValue instanceof Double && value instanceof Number)
            return (T) (Double) ((Number) value).doubleValue();
        if (defaultValue.getClass().isInstance(value))
            return (T) value;
        errors.accept("options." + key + " can't be " + value);
        return defaultValue;
    }

    /**
     * Reads a hex color such as {@code "#ffd700"} from the {@code options} section.
     *
     * @return The color, or null if it is missing or invalid.
     */
    public Color getColor(String key) {
        String value = getOption(key, "");
        if (value.isEmpty()) return null;
        try {
            return Color.fromRGB(Integer.parseInt(value.replace("#", ""), 16));
        } catch (IllegalArgumentException e) {
            errors.accept("options." + key + " can't be " + value);
            return null;
        }
    }

    /**
     * @return How special the attachment is, or null if the file doesn't say it.
     */
    public Rarity getRarity() {
        if (definition.rarity == null) return null;
        Rarity rarity = Rarity.byName(definition.rarity);
        if (rarity == null) errors.accept("Unknown rarity " + definition.rarity);
        return rarity;
    }

    public void reportError(String error) {
        errors.accept(error);
    }
}
