package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import org.bukkit.event.inventory.ClickType;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * One of several values. They can also be typed, for example for the sounds of another resourcepack.
 */
final class ChoiceField extends EditorField {
    private final Supplier<List<String>> choices;
    private final boolean list;

    /**
     * @param list whether the file has a list, of which only one value is chosen.
     */
    ChoiceField(String path, XMaterial icon, boolean list, Supplier<List<String>> choices, Function<CustomBaseObject, Object> fallback) {
        super(path, icon, fallback);
        this.choices = choices;
        this.list = list;
    }

    @Override
    protected void click(ItemDraft draft, ClickType click, Runnable input) {
        if (click == ClickType.DROP) {
            input.run();
            return;
        }
        List<String> values = choices.get();
        if (values.isEmpty()) return;
        String current = format(get(draft));
        int index = 0;
        while (index < values.size() && !values.get(index).equalsIgnoreCase(current)) index++;
        int step = click.isRightClick() ? -1 : 1;
        // Something typed by hand comes before the first choice
        int next = index == values.size() ? (step > 0 ? 0 : values.size() - 1) : Math.floorMod(index + step, values.size());
        draft.set(getPath(), parse(values.get(next)));
    }

    @Override
    protected Object parse(String text) {
        return list ? Collections.singletonList(text) : text;
    }

    @Override
    protected String format(Object value) {
        if (value instanceof Collection)
            return ((Collection<?>) value).isEmpty() ? "" : String.valueOf(((Collection<?>) value).iterator().next());
        return String.valueOf(value);
    }

    @Override
    protected List<String> getHints() {
        return Collections.singletonList(QAMain.getMessages().editor.hintChoice);
    }
}
