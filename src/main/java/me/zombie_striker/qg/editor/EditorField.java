package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import org.bukkit.event.inventory.ClickType;

import java.util.List;
import java.util.function.Function;

/**
 * A setting of an item file that can be changed by clicking it.
 */
public abstract class EditorField {
    private final String path;
    private final XMaterial icon;
    private final Function<CustomBaseObject, Object> fallback;

    /**
     * @param path     where the value is in the file.
     * @param fallback finds the value that is used when the file doesn't have it, or null if there is none.
     */
    protected EditorField(String path, XMaterial icon, Function<CustomBaseObject, Object> fallback) {
        this.path = path;
        this.icon = icon;
        this.fallback = fallback;
    }

    /**
     * Changes the value.
     *
     * @param input asks for a text and then sets it with {@link #parse}.
     */
    protected abstract void click(ItemDraft draft, ClickType click, Runnable input);

    /**
     * @return The value for a text, or null if it isn't valid.
     */
    protected Object parse(String text) {
        return text;
    }

    /**
     * @return How to use it, one line each.
     */
    protected abstract List<String> getHints();

    protected String format(Object value) {
        return String.valueOf(value);
    }

    /**
     * @return The value in the file, or the one used because it's missing. Null if neither is known.
     */
    protected final Object get(ItemDraft draft) {
        Object value = draft.get(path);
        if (value != null || fallback == null) return value;
        return fallback.apply(draft.getPreview());
    }

    final String describe(ItemDraft draft) {
        Object value = get(draft);
        return value == null ? null : format(value);
    }

    public final String getPath() {
        return path;
    }

    public final XMaterial getIcon() {
        return icon;
    }

    /**
     * @return The path written as words: {@code sway.default-value} is Sway default value.
     */
    public final String getLabel() {
        String words = path.replace('.', ' ').replace('-', ' ');
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }
}
