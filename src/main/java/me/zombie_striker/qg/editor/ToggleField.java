package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import org.bukkit.event.inventory.ClickType;

import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * On or off.
 */
final class ToggleField extends EditorField {
    ToggleField(String path, XMaterial icon, Function<CustomBaseObject, Object> fallback) {
        super(path, icon, fallback);
    }

    @Override
    protected void click(ItemDraft draft, ClickType click, Runnable input) {
        draft.set(getPath(), !Boolean.TRUE.equals(get(draft)));
    }

    @Override
    protected String format(Object value) {
        return Boolean.TRUE.equals(value) ? QAMain.getMessages().editor.on : QAMain.getMessages().editor.off;
    }

    @Override
    protected List<String> getHints() {
        return Collections.singletonList(QAMain.getMessages().editor.hintToggle);
    }
}
