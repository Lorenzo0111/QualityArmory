package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import org.bukkit.event.inventory.ClickType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * Several texts, written in the chat separated by a character.
 */
final class ListField extends EditorField {
    private final String separator;

    ListField(String path, XMaterial icon, char separator, Function<CustomBaseObject, Object> fallback) {
        super(path, icon, fallback);
        this.separator = "\\" + separator;
    }

    @Override
    protected void click(ItemDraft draft, ClickType click, Runnable input) {
        if (click.isRightClick()) {
            Object value = get(draft);
            if (!(value instanceof Collection) || ((Collection<?>) value).isEmpty()) return;
            draft.set(getPath(), withoutLast((Collection<?>) value));
            return;
        }
        input.run();
    }

    /**
     * @param values from the file, or the ones the gun uses, which can be anything that is written as its name.
     * @return The values that go in the file. It can only have texts, not objects of the plugin.
     */
    static List<String> withoutLast(Collection<?> values) {
        List<String> names = new ArrayList<>();
        for (Object value : values)
            names.add(String.valueOf(value));
        names.remove(names.size() - 1);
        return names;
    }

    @Override
    protected Object parse(String text) {
        List<String> values = new ArrayList<>();
        for (String value : Arrays.asList(text.split(separator)))
            values.add(value.trim());
        return values;
    }

    @Override
    protected String format(Object value) {
        if (!(value instanceof Collection)) return super.format(value);
        List<String> values = new ArrayList<>();
        for (Object element : (Collection<?>) value)
            values.add(String.valueOf(element));
        return values.isEmpty() ? "-" : String.join("&8, &f", values);
    }

    @Override
    protected List<String> getHints() {
        return Collections.singletonList(QAMain.getMessages().editor.hintList.replace("%separator%", separator.substring(1)));
    }
}
