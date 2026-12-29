package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;
import me.zombie_striker.customitemmanager.CustomBaseObject;
import me.zombie_striker.qg.QAMain;
import org.bukkit.event.inventory.ClickType;

import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/**
 * A text written in the chat.
 */
final class TextField extends EditorField {
    TextField(String path, XMaterial icon, Function<CustomBaseObject, Object> fallback) {
        super(path, icon, fallback);
    }

    @Override
    protected void click(ItemDraft draft, ClickType click, Runnable input) {
        input.run();
    }

    @Override
    protected List<String> getHints() {
        return Collections.singletonList(QAMain.getMessages().editor.hintText);
    }
}
