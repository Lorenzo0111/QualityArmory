package me.zombie_striker.qg.editor;

import com.cryptomorin.xseries.XMaterial;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * A page of settings in the editor.
 */
public final class EditorTab {
    private final String name;
    private final XMaterial icon;
    private final List<EditorField> fields;

    EditorTab(String name, XMaterial icon, EditorField... fields) {
        this.name = name;
        this.icon = icon;
        this.fields = Collections.unmodifiableList(Arrays.asList(fields));
    }

    public String getName() {
        return name;
    }

    public XMaterial getIcon() {
        return icon;
    }

    public List<EditorField> getFields() {
        return fields;
    }
}
